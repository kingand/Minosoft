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
import de.bixilon.minosoft.gui.rendering.wonder.Wonder
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath.between
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath.pick
import de.bixilon.minosoft.gui.rendering.wonder.WonderStage
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.Dialogue
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.DialogueTopics
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.PlayerAction
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderColors
import de.bixilon.minosoft.gui.rendering.wonder.model.DragonModel
import kotlin.math.abs
import kotlin.math.sin

/**
 * A friendly dragon. It circles around the player and breathes rainbow fire, comes down to say hello and flies away again.
 * The fire is just for the show, it does not burn anything.
 */
class DragonWonder(stage: WonderStage) : Wonder(stage) {
    private val model = DragonModel(stage.random.pick(DragonModel.COLORS))
    private val turn = if (stage.random.nextBoolean()) 1.0f else -1.0f
    var position: Vec3d
        private set
    private var heading: Float
    private var bank = 0.0f
    private var flap = 0.0f
    private var flaps = 0
    private var mouth = 0.0f
    private var fire = 0.0f
    private val dialogue = Dialogue(stage, "dragon")
    private var arrived = false
    private var greeted = false
    private var speed = 1.0f
    private var bow = 0.0f

    /** Time since the last roll in the air */
    private var roll = ROLL_TIME

    private val leaving get() = age > DURATION - LEAVE_TIME
    private val visiting get() = !leaving && age > VISIT_START
    private var goodbye = false

    init {
        val player = stage.player
        position = (player + WonderMath.forward(stage.heading + stage.random.between(-0.5f, 0.5f)) * SPAWN_DISTANCE).plus(y = HEIGHT + 8.0)
        heading = WonderMath.heading(position, player)
        stage.play(WonderSounds.CHIME, player, 1.0f, 0.8f)
    }

    private fun steer(delta: Float) {
        val player = stage.player
        val distance = WonderMath.distance(position, player)
        val target = when {
            leaving -> WonderMath.heading(player, position)
            visiting || distance > RADIUS * 1.6 -> WonderMath.heading(position, player)
            else -> WonderMath.circle(player, position, RADIUS, turn)
        }
        // hovers in front of the player
        val stay = visiting && distance < VISIT_DISTANCE
        speed = WonderMath.approach(speed.toDouble(), if (stay) 0.0 else 1.0, 2.0, delta).toFloat()

        bow = WonderMath.approach(bow.toDouble(), if (visiting) 1.0 else 0.0, 1.5, delta).toFloat()

        val previous = heading
        heading = WonderMath.turn(heading, target, 1.1f * delta)
        val lean = if (delta > 0.0f) (previous - heading) / delta * 0.5f else 0.0f
        bank = WonderMath.approach(bank.toDouble(), lean.toDouble(), 2.0, delta).toFloat()

        val height = player.y + when {
            leaving -> HEIGHT + 25.0
            visiting -> VISIT_HEIGHT
            else -> HEIGHT + sin(age * 0.45f) * 4.0
        }
        val ground = stage.getGround(position.x, position.z, position.y) ?: Double.NEGATIVE_INFINITY
        val y = WonderMath.approach(position.y, maxOf(height, ground + VISIT_HEIGHT), 0.8, delta)

        val next = position + WonderMath.forward(heading) * (SPEED * speed * delta)
        position = Vec3d(next.x, y, next.z)
    }

    private fun flap(delta: Float) {
        flap += delta * 5.0f
        val flaps = (flap / (Math.PI * 2.0)).toInt()
        if (flaps == this.flaps) return
        this.flaps = flaps
        stage.play(WonderSounds.WINGS, position, 0.8f)
    }

    /** Rainbow fire while flying, never next to the player */
    private fun fire(delta: Float) {
        val breathing = age > FIRE_START && age < VISIT_START && (age - FIRE_START) % FIRE_INTERVAL < FIRE_TIME
        if (breathing && mouth < 0.02f) stage.play(WonderSounds.TWINKLE, position, 1.0f, 0.8f)
        mouth = WonderMath.approach(mouth.toDouble(), if (breathing) 1.0 else 0.0, 7.0, delta).toFloat()
        if (!breathing || mouth < 0.5f) return

        fire += delta * FIRE_AMOUNT
        val direction = WonderMath.forward(heading).plus(y = -0.25)
        while (fire >= 1.0f) {
            fire--
            val spread = Vec3d(stage.random.between(-1.0, 1.0), stage.random.between(-1.0, 1.0), stage.random.between(-1.0, 1.0))
            stage.sparkles.add(DragonModel.getMouth(position, heading, SCALE) + spread * 0.2, direction * (SPEED + stage.random.between(8.0, 13.0)) + spread * 1.8, stage.random.pick(WonderColors.RAINBOW), stage.random.between(0.35f, 0.9f), stage.random.between(0.5f, 1.0f), gravity = -2.0f)
        }
    }

    private fun greet() {
        if (greeted || !visiting) return
        val player = stage.player
        if (WonderMath.distance(position, player) > GREET_DISTANCE || abs(position.y - player.y) > GREET_DISTANCE) return
        greeted = true
        dialogue.say(DialogueTopics.GREET)
        stage.play(WonderSounds.CHIME, position, 1.0f, 1.2f)
        stage.sparkles.hearts(DragonModel.getMouth(position, heading, SCALE), 20)
        stage.sparkles.burst(position.plus(y = 2.0), 50, speed = 6.0)
    }

    private fun react(delta: Float) {
        val actions = stage.pollActions()
        roll += delta
        if (roll >= ROLL_TIME && actions.any { it.type == PlayerAction.Types.JUMP }) roll = 0.0f

        if (!arrived) {
            if (age < HELLO_DELAY) return
            arrived = true
            dialogue.say(DialogueTopics.HELLO)
        }
        if (!leaving) return dialogue.update(delta, actions)
        if (goodbye) return
        goodbye = true
        dialogue.say(DialogueTopics.BYE)
    }

    override fun tick(delta: Float) {
        react(delta)
        steer(delta)
        flap(delta)
        fire(delta)
        greet()
        done = age >= DURATION
    }

    override fun draw(canvas: WonderCanvas) {
        val spin = if (roll < ROLL_TIME) roll / ROLL_TIME * PIf * 2.0f else 0.0f
        val scale = SCALE * minOf(age / FADE, (DURATION - age) / FADE, 1.0f).coerceAtLeast(0.05f)
        canvas.model(position, heading, scale) { model.draw(this, age, flap, bank + spin, mouth, bow) }
    }

    companion object {
        const val DURATION = 50.0f
        const val VISIT_START = 24.0f
        const val VISIT_HEIGHT = 1.8
        private const val VISIT_DISTANCE = 13.0
        private const val GREET_DISTANCE = 8.5
        private const val ROLL_TIME = 1.2f
        private const val LEAVE_TIME = 7.0f
        private const val HELLO_DELAY = 3.0f
        private const val FADE = 2.0f
        private const val SCALE = 1.2f

        private const val SPAWN_DISTANCE = 55.0
        private const val RADIUS = 20.0
        private const val HEIGHT = 11.0
        private const val SPEED = 9.0

        private const val FIRE_START = 7.0f
        private const val FIRE_INTERVAL = 8.0f
        private const val FIRE_TIME = 2.5f
        private const val FIRE_AMOUNT = 110.0f
    }
}
