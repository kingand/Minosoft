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
import de.bixilon.kutil.math.MathConstants.PIf
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath.between
import de.bixilon.minosoft.gui.rendering.wonder.WonderStage
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderColors
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderColors.at
import de.bixilon.minosoft.gui.rendering.wonder.model.PigModel
import kotlin.math.abs
import kotlin.math.sin

/** A pig takes its piglets for a walk. The piglets grow wings and fly for a moment if the player says hello */
class PigWonder(stage: WonderStage) : VisitorWonder(stage, "pigs") {
    override val maxSpeed get() = 4.0
    override val turnSpeed get() = 1.6f
    override val stopDistance get() = 5.5
    override val greetDistance get() = 3.5
    override val stepLength get() = 0.7
    override val size get() = 1.1f

    private val mother = PigModel(PigModel.MOTHER, WonderColors.HEART)

    /** Where the mother walked, the latest point is the first one */
    private val path = ArrayDeque<Vec3d>()
    private val piglets: List<Piglet>
    private var oink = 1.0f

    /** 0..1, how much the piglets are in the air */
    private val flight: Float
        get() {
            if (greeted !in 0.0f..FLY_TIME) return 0.0f
            return minOf(greeted / TAKE_OFF, (FLY_TIME - greeted) / TAKE_OFF, 1.0f)
        }

    init {
        val back = WonderMath.forward(heading) * -PATH_STEP
        for (index in 0..PIGLETS * PATH_GAP) path += position + back * index.toDouble()
        piglets = List(PIGLETS) { Piglet(it, path[(it + 1) * PATH_GAP]) }
        stage.play(WonderSounds.OINK, position, 1.0f)
    }

    override fun onStep() = stage.play(WonderSounds.TROT, position, 0.3f)

    override fun onGreet() {
        stage.play(WonderSounds.CHIME, position, 1.0f, 1.4f)
        stage.sparkles.hearts(position.plus(y = 1.3), 12)
        for (piglet in piglets) stage.sparkles.burst(piglet.position.plus(y = 0.5), 10, speed = 2.0, size = 0.1f)
    }

    override fun onMove(delta: Float) {
        while (WonderMath.distance(path.first(), position) >= PATH_STEP) {
            val direction = WonderMath.forward(WonderMath.heading(path.first(), position)) * PATH_STEP
            path.addFirst(Vec3d(path.first().x + direction.x, position.y, path.first().z + direction.z))
            path.removeLast()
        }
        for (piglet in piglets) piglet.update(delta)

        oink -= delta
        if (oink <= 0.0f) {
            oink = stage.random.between(1.5f, 4.0f)
            val piglet = piglets[stage.random.nextInt(piglets.size)]
            stage.play(WonderSounds.OINK, piglet.position, 0.6f, stage.random.between(1.5f, 1.9f))
        }
    }

    override fun draw(canvas: WonderCanvas) {
        canvas.model(position.plus(y = hop), heading, scale) { mother.draw(this, age, stride, speed, 0.0f) }
        for (piglet in piglets) piglet.draw(canvas)
    }

    private inner class Piglet(private val index: Int, var position: Vec3d) {
        private val model = PigModel(PigModel.PIGLETS[index % PigModel.PIGLETS.size], if (index % 2 == 0) WonderColors.RAINBOW.at(index * 2 + 3) else null)
        private var heading = this@PigWonder.heading
        private var stride = 0.0f
        private var speed = 0.0f
        private var glitter = 0.0f

        fun update(delta: Float) {
            val flight = flight
            val ground = if (phase == Phases.VISIT) waitingSpot() else path[(index + 1) * PATH_GAP]
            val angle = greeted * 1.8f + index * PIf * 2.0f / PIGLETS
            val sky = this@PigWonder.position + WonderMath.forward(angle) * FLY_RADIUS + Vec3d(0.0, 2.2 + sin(age * 2.0f + index) * 0.4, 0.0)
            val target = if (flight > 0.0f) ground + (sky - ground) * smooth(flight).toDouble() else ground

            val previous = position
            val way = target - position
            position += way * minOf(delta * 7.0, delta * MAX_SPEED / way.length().coerceAtLeast(0.001), 1.0)

            val distance = WonderMath.distance(previous, position)
            val moving = distance > delta * 0.3
            heading = WonderMath.turn(heading, if (moving) WonderMath.heading(previous, position) else this@PigWonder.heading, delta * 6.0f)
            speed = WonderMath.approach(speed.toDouble(), if (moving && flight <= 0.0f) 1.0 else 0.0, 6.0, delta).toFloat()
            stride += (distance / (stepLength * SIZE) * Math.PI).toFloat()

            if (flight <= 0.0f) return
            glitter += delta * 12.0f
            while (glitter >= 1.0f) {
                glitter--
                stage.sparkles.add(position.plus(y = 0.3), Vec3d(0.0, -0.4, 0.0), WonderColors.RAINBOW.at(index * 2), 0.08f, 1.0f)
            }
        }

        /** Next to the mother, nobody would see them behind her */
        private fun waitingSpot(): Vec3d {
            val side = if (index % 2 == 0) 1.0 else -1.0
            val mother = this@PigWonder.position
            val spot = mother + WonderMath.forward(this@PigWonder.heading + PIf / 2.0f) * (side * (1.2 + index / 2 * 0.9)) + WonderMath.forward(this@PigWonder.heading) * 0.3
            return Vec3d(spot.x, stage.getGround(spot.x, spot.z, mother.y) ?: mother.y, spot.z)
        }

        fun draw(canvas: WonderCanvas) {
            // can't stand still while waiting
            val bounce = if (flight > 0.0f) 0.0 else abs(sin(age * 5.0f + index * 1.3f)) * 0.22 * (1.0f - speed)
            canvas.model(position.plus(y = maxOf(bounce, hop)), heading, scale * SIZE) { model.draw(this, age + index, stride, speed, smooth(flight)) }
        }
    }

    private fun smooth(value: Float) = value * value * (3.0f - 2.0f * value)

    companion object {
        const val FLY_TIME = 10.0f
        private const val TAKE_OFF = 1.5f
        private const val FLY_RADIUS = 2.2
        private const val PIGLETS = 4
        private const val SIZE = 0.5f
        private const val MAX_SPEED = 6.0

        /** Distance between the points of the path */
        private const val PATH_STEP = 0.1

        /** Points between two piglets */
        private const val PATH_GAP = 12
    }
}
