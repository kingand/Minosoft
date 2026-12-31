/*
 * Minosoft
 * Copyright (C) 2026 kingand (added in a fork of Minosoft, Copyright (C) 2020-2026 Moritz Zwerger)
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * This software is not affiliated with Mojang AB, the original developer of Minecraft.
 */

package de.bixilon.minosoft.gui.rendering.wonder.types

import de.bixilon.kmath.vec.vec3.d.Vec3d
import de.bixilon.minosoft.gui.rendering.wonder.Wonder
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath.between
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath.pick
import de.bixilon.minosoft.gui.rendering.wonder.WonderStage
import de.bixilon.minosoft.gui.rendering.wonder.draw.VoxelShape
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderColors
import de.bixilon.minosoft.gui.rendering.wonder.model.CapeModel
import kotlin.math.sin

/**
 * A star falls from the sky. Whoever touches it turns into a superhero for a short time: running fast, jumping high and wearing a cape.
 */
class SuperheroWonder(stage: WonderStage) : Wonder(stage) {
    private val target: Vec3d
    private var position: Vec3d
    var phase = Phases.FALLING
        private set
    private var phaseAge = 0.0f
    private var glitter = 0.0f

    private var previous = stage.player
    private var speed = 0.0f

    init {
        val player = stage.player
        val spot = player + WonderMath.forward(stage.heading + stage.random.between(-0.3f, 0.3f)) * DISTANCE
        target = Vec3d(spot.x, (stage.getGround(spot.x, spot.z, player.y) ?: player.y) + 1.3, spot.z)
        position = getFallPosition(0.0f)
        stage.play(WonderSounds.CHIME, target, 1.0f, 0.6f)
    }

    private fun getFallPosition(progress: Float): Vec3d {
        val remaining = (1.0f - progress).toDouble()
        return target + Vec3d(FALL_HEIGHT * 0.5, FALL_HEIGHT, FALL_HEIGHT * 0.3) * remaining
    }

    private fun next(phase: Phases) {
        this.phase = phase
        phaseAge = 0.0f
    }

    override fun tick(delta: Float) {
        phaseAge += delta
        when (phase) {
            Phases.FALLING -> tickFalling()
            Phases.WAITING -> tickWaiting(delta)
            Phases.HERO -> tickHero(delta)
        }
    }

    private fun tickFalling() {
        position = getFallPosition((phaseAge / FALL_TIME).coerceAtMost(1.0f))
        for (index in 0 until 3) {
            stage.sparkles.add(position, Vec3d(stage.random.between(-0.6, 0.6), stage.random.between(0.0, 1.0), stage.random.between(-0.6, 0.6)), WonderColors.FIRE, stage.random.between(0.2f, 0.45f), 0.9f)
        }
        if (phaseAge < FALL_TIME) return

        stage.sparkles.burst(target, 60, speed = 5.0)
        stage.play(WonderSounds.PICKUP, target, 1.0f, 0.6f)
        next(Phases.WAITING)
    }

    private fun tickWaiting(delta: Float) {
        position = target.plus(y = sin(phaseAge * 2.0f) * 0.15)
        glitter += delta * 12.0f
        while (glitter >= 1.0f) {
            glitter--
            val offset = Vec3d(stage.random.between(-0.8, 0.8), stage.random.between(-0.8, 0.8), stage.random.between(-0.8, 0.8))
            stage.sparkles.add(position + offset, Vec3d(0.0, 0.8, 0.0), WonderColors.GOLD, 0.08f, 1.0f)
        }

        val player = stage.player
        // the player might also fly through it
        if (WonderMath.distance(player, position) < TOUCH_DISTANCE && position.y - player.y in -1.5..3.5) {
            activate(player)
        } else if (phaseAge > WAIT_TIME) {
            stage.sparkles.burst(position, 30)
            done = true
        }
    }

    private fun activate(player: Vec3d) {
        stage.superhero = true
        stage.announce("§6§lSUPERHERO! §eRun fast and jump high!")
        stage.play(WonderSounds.POWER_UP, player)
        stage.sparkles.burst(player.plus(y = 1.0), 90, speed = 6.0)
        previous = player
        next(Phases.HERO)
    }

    private fun tickHero(delta: Float) {
        val player = stage.player
        if (delta > 0.0f) {
            val current = (player - previous).length() / delta
            speed = WonderMath.approach(speed.toDouble(), (current / 8.0).coerceAtMost(1.0), 5.0, delta).toFloat()
        }
        previous = player

        glitter += delta * (4.0f + speed * 40.0f)
        while (glitter >= 1.0f) {
            glitter--
            val offset = Vec3d(stage.random.between(-0.4, 0.4), stage.random.between(0.1, 1.2), stage.random.between(-0.4, 0.4))
            val star = stage.random.nextInt(4) == 0
            stage.sparkles.add(player + offset, Vec3d(0.0, 0.3, 0.0), stage.random.pick(WonderColors.RAINBOW), if (star) 0.3f else 0.12f, 1.0f, shape = if (star) VoxelShape.STAR else VoxelShape.CUBE)
        }

        if (phaseAge < HERO_TIME) return
        stage.play(WonderSounds.CHIME, player, 0.8f, 0.7f)
        stage.sparkles.burst(player.plus(y = 1.0), 40)
        done = true
    }

    override fun draw(canvas: WonderCanvas) {
        if (phase == Phases.HERO) {
            if (stage.playerVisible) canvas.model(stage.player, stage.heading) { CapeModel.draw(this, age, speed) }
            return
        }
        canvas.model(position, age * 2.0f) {
            VoxelShape.STAR.draw(this, 1.3f, WonderColors.GOLD, 0.25f)
            // smiling face on both sides
            for (z in FACES) {
                pair(0.1f, 0.02f, z - 0.01f, 0.18f, 0.16f, z + 0.01f, WonderColors.BLACK)
                box(-0.12f, -0.12f, z - 0.01f, 0.12f, -0.07f, z + 0.01f, WonderColors.BLACK)
                pair(0.12f, -0.07f, z - 0.01f, 0.16f, -0.02f, z + 0.01f, WonderColors.BLACK)
            }
        }
    }

    override fun end() {
        if (phase == Phases.HERO) stage.superhero = false
    }

    enum class Phases {
        FALLING,
        WAITING,
        HERO,
    }

    companion object {
        const val HERO_TIME = 45.0f
        const val WAIT_TIME = 60.0f
        const val FALL_TIME = 2.5f
        private const val FALL_HEIGHT = 30.0
        private const val DISTANCE = 8.0
        private const val TOUCH_DISTANCE = 1.8
        private val FACES = floatArrayOf(-0.13f, 0.13f)
    }
}
