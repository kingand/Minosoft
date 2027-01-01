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
import de.bixilon.minosoft.data.text.formatting.color.RGBColor.Companion.rgb
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath.between
import de.bixilon.minosoft.gui.rendering.wonder.WonderStage
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.PlayerAction
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas
import de.bixilon.minosoft.gui.rendering.wonder.model.CheetahModel

/** A cheetah that loves to race. It runs around the player when it is greeted or when the player sprints */
class CheetahWonder(stage: WonderStage) : VisitorWonder(stage, "cheetah") {
    override val maxSpeed get() = 15.0
    override val turnSpeed get() = 5.0f
    override val stopDistance get() = 11.0 // needs some space to slow down
    override val greetDistance get() = 3.5
    override val stepLength get() = 2.6
    override val size get() = 1.1f

    /** Time left to run around the player */
    private var race = 0.0f

    override fun onAction(action: PlayerAction) {
        if (action.type == PlayerAction.Types.SPRINT && race <= 0.0f) race = RACE_TIME
    }

    override fun getRunHeading(): Float? {
        if (race <= 0.0f) return null
        return WonderMath.circle(stage.player, position, RACE_RADIUS, 1.0f)
    }

    override fun onStep() {
        stage.play(WonderSounds.PAWS, position, 0.4f, 1.4f)
        if (speed < 0.5f) return
        val back = WonderMath.forward(heading) * -2.0
        for (index in 0 until 4) {
            val spread = Vec3d(stage.random.between(-0.6, 0.6), stage.random.between(0.3, 1.0), stage.random.between(-0.6, 0.6))
            stage.sparkles.add(position.plus(y = 0.1), back + spread, DUST, stage.random.between(0.1f, 0.2f), 0.6f, gravity = 1.0f)
        }
    }

    override fun onPhase(phase: Phases) {
        if (phase == Phases.VISIT) stage.play(WonderSounds.PURR, position, 0.8f, 0.8f)
    }

    override fun onGreet() {
        race = RACE_TIME
        stage.play(WonderSounds.PURR, position, 1.0f, 0.8f)
        stage.sparkles.hearts(position.plus(y = 1.5), 12)
    }

    override fun onMove(delta: Float) {
        race -= delta
    }

    override fun draw(canvas: WonderCanvas) {
        canvas.model(position.plus(y = hop), heading, scale) { CheetahModel.draw(this, age, stride, speed) }
    }

    private companion object {
        val DUST = "#D9C79A".rgb()
        const val RACE_TIME = 6.0f
        const val RACE_RADIUS = 6.0
    }
}
