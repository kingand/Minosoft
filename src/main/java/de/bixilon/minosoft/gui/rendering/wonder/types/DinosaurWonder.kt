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
import de.bixilon.minosoft.data.text.formatting.color.RGBColor.Companion.rgb
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath.between
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath.pick
import de.bixilon.minosoft.gui.rendering.wonder.WonderStage
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas
import de.bixilon.minosoft.gui.rendering.wonder.model.DinosaurModel
import kotlin.math.abs
import kotlin.math.sin

/** A T-rex stomps by, roars and dances if the player is brave enough to get close */
class DinosaurWonder(stage: WonderStage) : VisitorWonder(stage, "dinosaur") {
    override val maxSpeed get() = 4.5
    override val turnSpeed get() = 1.2f
    override val stopDistance get() = 13.0
    override val greetDistance get() = 6.0
    override val stepLength get() = 1.9
    override val size get() = 1.15f

    private val model = DinosaurModel(stage.random.pick(DinosaurModel.COLORS))
    private var roar = ROAR_TIME

    private fun roar() {
        roar = 0.0f
        stage.play(WonderSounds.ROAR, position.plus(y = 3.0), 0.7f, 1.2f)
    }

    override fun onStep() {
        stage.play(WonderSounds.STOMP, position, 0.9f, 0.7f)
        for (index in 0 until 10) {
            val direction = Vec3d(stage.random.between(-1.0, 1.0), stage.random.between(0.2, 0.8), stage.random.between(-1.0, 1.0))
            stage.sparkles.add(position + direction * 0.6, direction * 1.6, DUST, stage.random.between(0.12f, 0.25f), 0.7f, gravity = 2.0f)
        }
    }

    override fun onPhase(phase: Phases) {
        if (phase == Phases.VISIT) roar()
    }

    override fun onGreet() {
        roar()
        stage.sparkles.hearts(position.plus(y = 4.5), 10)
        stage.sparkles.burst(position.plus(y = 3.0), 40, speed = 5.0)
    }

    override fun onMove(delta: Float) {
        roar += delta
    }

    override fun draw(canvas: WonderCanvas) {
        val mouth = if (roar < ROAR_TIME) sin(roar / ROAR_TIME * PIf) else 0.0f
        val dancing = greeted in ROAR_TIME..ROAR_TIME + DANCE_TIME
        val height = if (dancing) maxOf(hop, abs(sin(greeted * 6.0f)) * 0.6) else hop
        val twist = if (dancing) sin(greeted * 3.0f) * 0.5f else 0.0f

        canvas.model(position.plus(y = height), heading + twist, scale) { model.draw(this, age, stride, speed, mouth) }
    }

    private companion object {
        val DUST = "#C9B48A".rgb()
        const val ROAR_TIME = 1.8f
        const val DANCE_TIME = 5.0f
    }
}
