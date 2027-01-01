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
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath.pick
import de.bixilon.minosoft.gui.rendering.wonder.WonderStage
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderColors
import de.bixilon.minosoft.gui.rendering.wonder.model.UnicornModel
import kotlin.math.sin

/** A unicorn gallops by and leaves a rainbow behind */
class UnicornWonder(stage: WonderStage) : VisitorWonder(stage, "unicorn") {
    override val maxSpeed get() = 8.5
    override val turnSpeed get() = 2.2f
    override val stopDistance get() = 8.0
    override val greetDistance get() = 3.5
    override val stepLength get() = 1.5
    override val size get() = 1.0f

    private val model = UnicornModel(stage.random.pick(UnicornModel.COATS))
    private var trail = 0.0f

    init {
        stage.play(WonderSounds.CHIME, position, 1.0f, 1.2f)
    }

    override fun onStep() {
        stage.play(WonderSounds.GALLOP, position, 0.5f)
    }

    override fun onPhase(phase: Phases) {
        if (phase == Phases.VISIT) stage.play(WonderSounds.NEIGH, position, 0.7f, 1.3f)
    }

    override fun onGreet() {
        stage.play(WonderSounds.CHIME, position, 1.0f, 1.5f)
        stage.sparkles.hearts(position.plus(y = 2.0), 14)
        stage.sparkles.burst(position.plus(y = 1.8), 40)
    }

    override fun onMove(delta: Float) {
        trail += delta * speed
        while (trail > TRAIL_INTERVAL) {
            trail -= TRAIL_INTERVAL
            // vertical stripes next to each other, so the trail looks like a ribbon
            val back = position - WonderMath.forward(heading) * 1.0
            for ((index, color) in WonderColors.RAINBOW.withIndex()) {
                stage.sparkles.add(back.plus(y = 1.35 - index * 0.13), Vec3d(0.0, 0.05, 0.0), color, 0.17f, 1.6f)
            }
        }
    }

    override fun draw(canvas: WonderCanvas) {
        // stands up twice when greeted
        val rear = if (greeted in 0.0f..REAR_TIME) sin(greeted / REAR_TIME * PIf * 2.0f).let { it * it } else 0.0f
        canvas.model(position.plus(y = hop), heading, scale) { model.draw(this, age, stride, speed, rear) }
    }

    private companion object {
        const val TRAIL_INTERVAL = 0.03f
        const val REAR_TIME = 3.0f
    }
}
