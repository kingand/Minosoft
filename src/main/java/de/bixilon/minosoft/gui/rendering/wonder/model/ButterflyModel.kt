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

import de.bixilon.minosoft.data.text.formatting.color.RGBColor
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderColors
import kotlin.math.sin

object ButterflyModel {

    fun draw(canvas: WonderCanvas, flap: Float, primary: RGBColor, secondary: RGBColor) = canvas.apply {
        box(-0.015f, -0.015f, -0.12f, 0.015f, 0.025f, 0.12f, WonderColors.BLACK)
        for (side in SIDES) {
            part(side * 0.012f, 0.02f, 0.1f, pitch = 1.0f, roll = -side * 0.35f) { box(-0.005f, 0.0f, -0.005f, 0.005f, 0.12f, 0.005f, WonderColors.BLACK) }
            part(side * 0.015f, 0.01f, 0.0f, roll = side * (0.45f + sin(flap) * 0.8f)) { wing(side, primary, secondary) }
        }
    }

    /** Layers of small boxes make the wings look round */
    private fun WonderCanvas.wing(side: Float, primary: RGBColor, secondary: RGBColor) {
        // front
        wingBox(side, 0.0f, 0.06f, 0.0f, 0.1f, 0, primary)
        wingBox(side, 0.06f, 0.14f, 0.0f, 0.18f, 0, primary)
        wingBox(side, 0.14f, 0.22f, 0.02f, 0.22f, 0, primary)
        wingBox(side, 0.22f, 0.26f, 0.06f, 0.2f, 0, primary)
        wingBox(side, 0.14f, 0.2f, 0.1f, 0.16f, 1, WonderColors.WHITE)
        // back
        wingBox(side, 0.0f, 0.06f, -0.1f, 0.0f, 0, secondary)
        wingBox(side, 0.06f, 0.14f, -0.16f, 0.0f, 0, secondary)
        wingBox(side, 0.14f, 0.18f, -0.13f, -0.03f, 0, secondary)
        wingBox(side, 0.08f, 0.12f, -0.11f, -0.07f, 1, WonderColors.GOLD)
    }

    private fun WonderCanvas.wingBox(side: Float, start: Float, end: Float, z0: Float, z1: Float, layer: Int, color: RGBColor) {
        // spots are visible from both sides
        val height = 0.005f + layer * 0.004f
        if (side > 0.0f) box(start, -height, z0, end, height, z1, color, glow = true) else box(-end, -height, z0, -start, height, z1, color, glow = true)
    }
}
