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
import de.bixilon.minosoft.data.text.formatting.color.RGBColor.Companion.rgb
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderColors
import kotlin.math.cos
import kotlin.math.sin

class UnicornModel(private val coat: RGBColor) {

    /**
     * @param stride position in the walk cycle, in radians
     * @param speed 0 is standing, 1 is full gallop
     * @param rear 0 is on all legs, 1 is standing on the hind legs
     */
    fun draw(canvas: WonderCanvas, age: Float, stride: Float, speed: Float, rear: Float) = canvas.apply {
        val bounce = speed * 0.12f * sin(stride * 2.0f)

        // everything rotates around the hind legs when rearing up
        part(0.0f, 1.0f + bounce, -0.55f, pitch = -rear * 0.75f - speed * 0.08f * cos(stride * 2.0f)) {
            box(-0.36f, 0.0f, -0.2f, 0.36f, 0.68f, 1.25f, coat)
            box(-0.3f, -0.06f, -0.05f, 0.3f, 0.0f, 1.1f, WonderColors.PINK)

            for (side in SIDES) {
                part(side * 0.22f, 0.05f, 1.05f, pitch = leg(stride + side * 0.5f, speed) - rear * 0.9f) { leg(rear * 1.1f) }
            }

            neck(age, speed)
            tail(age, speed)
        }
        for (side in SIDES) {
            part(side * 0.22f, 1.05f + bounce, -0.5f, pitch = leg(stride + 2.4f + side * 0.5f, speed)) { leg(0.0f) }
        }
    }

    private fun leg(stride: Float, speed: Float) = sin(stride) * 0.75f * speed

    private fun WonderCanvas.leg(bend: Float) {
        box(-0.12f, -0.55f, -0.13f, 0.12f, 0.1f, 0.13f, coat)
        part(0.0f, -0.5f, 0.0f, pitch = bend) {
            box(-0.1f, -0.36f, -0.1f, 0.1f, 0.0f, 0.1f, coat)
            box(-0.12f, -0.55f, -0.12f, 0.12f, -0.36f, 0.12f, HOOF)
        }
    }

    private fun WonderCanvas.neck(age: Float, speed: Float) = part(0.0f, 0.5f, 1.05f, pitch = 0.5f + speed * 0.25f + sin(age * 1.3f) * 0.05f) {
        box(-0.17f, -0.15f, -0.2f, 0.17f, 0.8f, 0.2f, coat)
        for ((index, color) in WonderColors.RAINBOW.withIndex()) {
            val y = 0.85f - index * 0.145f
            val sway = sin(age * 3.0f + index * 0.6f) * 0.04f
            box(-0.11f + sway, y - 0.15f, -0.42f - index % 2 * 0.05f, 0.11f + sway, y, -0.18f, color, glow = true)
        }

        part(0.0f, 0.75f, 0.0f, pitch = -0.2f + sin(age * 1.7f) * 0.06f) {
            box(-0.2f, -0.12f, -0.2f, 0.2f, 0.32f, 0.32f, coat)
            box(-0.15f, -0.12f, 0.32f, 0.15f, 0.14f, 0.62f, coat)
            box(-0.155f, -0.125f, 0.52f, 0.155f, 0.1f, 0.65f, WonderColors.PINK)
            pair(0.05f, 0.0f, 0.65f, 0.1f, 0.05f, 0.66f, WonderColors.BLACK)

            // eyes and cheeks
            pair(0.2f, 0.06f, 0.1f, 0.215f, 0.22f, 0.24f, WonderColors.BLACK)
            pair(0.215f, 0.15f, 0.18f, 0.225f, 0.2f, 0.23f, WonderColors.WHITE, glow = true)
            pair(0.2f, -0.04f, 0.16f, 0.21f, 0.03f, 0.3f, WonderColors.PINK)

            pair(0.1f, 0.32f, -0.15f, 0.2f, 0.5f, -0.05f, coat)
            // forelock
            box(-0.12f, 0.32f, -0.12f, 0.0f, 0.38f, 0.26f, WonderColors.RAINBOW[0], glow = true)
            box(0.0f, 0.32f, -0.12f, 0.12f, 0.38f, 0.22f, WonderColors.RAINBOW[4], glow = true)

            part(0.0f, 0.34f, 0.16f, pitch = 0.45f) {
                for (index in 0 until HORN_SEGMENTS) {
                    val width = 0.075f - index * 0.013f
                    box(-width, index * 0.12f, -width, width, (index + 1) * 0.12f, width, if (index % 2 == 0) WonderColors.GOLD else HORN_LIGHT, glow = true)
                }
            }
        }
    }

    private fun WonderCanvas.tail(age: Float, speed: Float) = part(0.0f, 0.6f, -0.18f, pitch = 0.45f + speed * 0.7f, roll = sin(age * 2.2f) * 0.18f) {
        for ((index, color) in WonderColors.RAINBOW.withIndex()) {
            val x = (index - 3) * 0.055f
            val length = 0.95f - kotlin.math.abs(index - 3) * 0.1f
            box(x - 0.028f, -length, -0.12f, x + 0.028f, 0.05f, 0.04f, color, glow = true)
        }
    }

    companion object {
        val COATS = arrayOf("#FFFAFD".rgb(), "#F3E4FF".rgb(), "#FFE3F1".rgb(), "#E3F4FF".rgb())
        private val HOOF = "#E6B8FF".rgb()
        private val HORN_LIGHT = "#FFF3B8".rgb()
        private const val HORN_SEGMENTS = 5
    }
}
