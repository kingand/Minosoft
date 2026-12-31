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

package de.bixilon.minosoft.gui.rendering.wonder.model

import de.bixilon.minosoft.data.text.formatting.color.RGBColor.Companion.rgb
import de.bixilon.minosoft.gui.rendering.wonder.draw.VoxelShape
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderColors
import kotlin.math.sin

/** Superhero cape, worn by the player */
object CapeModel {
    private val RED = "#E5283C".rgb()
    private const val SEGMENTS = 5
    private const val LENGTH = 0.24f

    /** @param speed 0 is standing, 1 lets the cape fly behind the player */
    fun draw(canvas: WonderCanvas, age: Float, speed: Float) = canvas.apply {
        box(-0.27f, 1.36f, -0.17f, 0.27f, 1.44f, 0.17f, WonderColors.GOLD)
        part(0.0f, 1.42f, -0.17f, pitch = 0.12f + speed * 0.75f) { segment(age, speed, 0) }
    }

    private fun WonderCanvas.segment(age: Float, speed: Float, index: Int) {
        if (index >= SEGMENTS) return
        val width = 0.28f + index * 0.025f
        box(-width, -LENGTH - 0.01f, -0.04f, width, 0.0f, 0.0f, RED)
        if (index == 1) {
            part(0.0f, -LENGTH / 2, -0.05f) { VoxelShape.STAR.draw(this, 0.36f, WonderColors.GOLD, 0.04f) }
        }
        part(0.0f, -LENGTH, 0.0f, pitch = sin(age * (4.0f + speed * 6.0f) - index * 0.9f) * (0.05f + speed * 0.14f)) { segment(age, speed, index + 1) }
    }
}
