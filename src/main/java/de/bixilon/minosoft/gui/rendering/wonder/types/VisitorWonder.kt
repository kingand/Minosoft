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
import de.bixilon.minosoft.gui.rendering.wonder.WonderPlaces.canSee
import de.bixilon.minosoft.gui.rendering.wonder.WonderPlaces.findPlace
import de.bixilon.minosoft.gui.rendering.wonder.WonderStage
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.Dialogue
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.DialogueTopics
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.PlayerAction
import kotlin.math.abs
import kotlin.math.sin

/**
 * A creature that comes by, stays for a while and leaves again. It is happy if the player gets close.
 */
abstract class VisitorWonder(stage: WonderStage, speaker: String) : Wonder(stage) {
    private val dialogue = Dialogue(stage, speaker)
    protected abstract val maxSpeed: Double
    protected abstract val turnSpeed: Float
    protected abstract val stopDistance: Double
    protected abstract val greetDistance: Double
    protected abstract val stepLength: Double
    protected abstract val size: Float

    protected var position: Vec3d
        private set
    protected var heading: Float
        private set

    /** 0..1 */
    protected var speed = 0.0f
        private set
    protected var stride = 0.0f
        private set
    var phase = Phases.APPROACH
        private set
    private var phaseAge = 0.0f

    /** Time since the player was greeted, negative if not greeted yet */
    protected var greeted = -1.0f
        private set
    private var exit = 0.0f

    /** Time since the creature copied a jump of the player */
    private var jump = JUMP_TIME
    private var steps = 0

    init {
        position = stage.findPlace(SPAWN_DISTANCE, 0.7f, VISIBLE_HEIGHT)
        heading = WonderMath.heading(position, stage.player)
    }

    /** Height above the ground */
    protected val hop: Double
        get() = if (jump in 0.0f..JUMP_TIME) sin(jump / JUMP_TIME * PIf) * JUMP_HEIGHT else 0.0

    /** The creature grows and shrinks when it appears and leaves */
    protected val scale: Float
        get() = size * when (phase) {
            Phases.APPROACH -> (phaseAge / FADE).coerceIn(0.05f, 1.0f)
            Phases.VISIT -> 1.0f
            Phases.LEAVE -> ((LEAVE_TIME - phaseAge) / FADE).coerceIn(0.05f, 1.0f)
        }

    override fun tick(delta: Float) {
        if (phaseAge == 0.0f && phase == Phases.APPROACH) {
            stage.sparkles.burst(position.plus(y = 1.0), 30)
        }
        phaseAge += delta
        if (greeted >= 0.0f) greeted += delta

        react(delta)

        val player = stage.player
        val distance = WonderMath.distance(position, player)
        // keep more distance if the player is flying, directly below nobody would see it
        val comfortDistance = maxOf(stopDistance, (player.y - position.y) * 1.8).coerceAtMost(SPAWN_DISTANCE)
        val hidden = phase != Phases.LEAVE && distance <= comfortDistance + stopDistance && !stage.canSee(position, VISIBLE_HEIGHT)
        // come closer if there is a hill in between
        val stopDistance = if (hidden) greetDistance else comfortDistance
        when (phase) {
            Phases.APPROACH -> {
                move(delta, WonderMath.heading(position, player), 1.0f)
                if (distance <= stopDistance || phaseAge > APPROACH_TIME) next(Phases.VISIT)
            }

            Phases.VISIT -> {
                // follow if the player walks away, but don't push
                val follow = if (distance > stopDistance + (if (hidden) 0.0 else this.stopDistance)) 0.6f else 0.0f
                val run = getRunHeading()
                if (run != null) move(delta, run, 1.0f) else move(delta, WonderMath.heading(position, player), follow)
                if (greeted < 0.0f && distance <= greetDistance && abs(player.y - position.y) < greetDistance) {
                    greeted = 0.0f
                    phaseAge = 0.0f // stay a bit longer
                    dialogue.say(DialogueTopics.GREET)
                    onGreet()
                }
                if (phaseAge > VISIT_TIME) {
                    exit = WonderMath.heading(player, position) + stage.random.between(-0.8f, 0.8f)
                    next(Phases.LEAVE)
                }
            }

            Phases.LEAVE -> {
                move(delta, exit, 1.0f)
                if (phaseAge > LEAVE_TIME) {
                    stage.sparkles.burst(position.plus(y = 1.0), 50)
                    done = true
                }
            }
        }
        onMove(delta)
    }

    private fun next(phase: Phases) {
        this.phase = phase
        phaseAge = 0.0f
        when (phase) {
            Phases.VISIT -> dialogue.say(DialogueTopics.HELLO)
            Phases.LEAVE -> dialogue.say(DialogueTopics.BYE)
            Phases.APPROACH -> Unit
        }
        onPhase(phase)
    }

    private fun react(delta: Float) {
        val actions = stage.pollActions()

        val landed = jump < JUMP_TIME && jump + delta >= JUMP_TIME
        jump += delta
        if (landed) onStep()
        if (jump >= JUMP_TIME && actions.any { it.type == PlayerAction.Types.JUMP }) jump = -JUMP_DELAY

        if (phase != Phases.VISIT) return
        for (action in actions) onAction(action)
        dialogue.update(delta, actions)
    }

    private fun move(delta: Float, target: Float, targetSpeed: Float) {
        heading = WonderMath.turn(heading, target, turnSpeed * delta)
        speed = WonderMath.approach(speed.toDouble(), targetSpeed.toDouble(), 2.5, delta).toFloat()
        if (speed < 0.01f) return

        val distance = maxSpeed * speed * delta
        val next = position + WonderMath.forward(heading) * distance
        val ground = stage.getGround(next.x, next.z, position.y) ?: position.y
        position = Vec3d(next.x, WonderMath.approach(position.y, ground, maxOf(8.0, abs(ground - position.y) * 6.0), delta), next.z)

        stride += (distance / stepLength * Math.PI).toFloat()
        val steps = (stride / Math.PI).toInt()
        if (steps != this.steps) {
            this.steps = steps
            onStep()
        }
    }

    /** Direction to run to while visiting, null to stay */
    protected open fun getRunHeading(): Float? = null

    protected open fun onAction(action: PlayerAction) = Unit
    protected open fun onStep() = Unit
    protected open fun onMove(delta: Float) = Unit
    protected open fun onPhase(phase: Phases) = Unit
    protected abstract fun onGreet()

    enum class Phases {
        APPROACH,
        VISIT,
        LEAVE,
    }

    companion object {
        const val SPAWN_DISTANCE = 30.0

        /** Above the feet, the player has to see at least this much */
        private const val VISIBLE_HEIGHT = 0.8
        const val APPROACH_TIME = 20.0f
        const val VISIT_TIME = 14.0f
        const val LEAVE_TIME = 5.0f
        private const val FADE = 1.0f

        private const val JUMP_DELAY = 0.2f
        private const val JUMP_TIME = 0.6f
        private const val JUMP_HEIGHT = 0.9
    }
}
