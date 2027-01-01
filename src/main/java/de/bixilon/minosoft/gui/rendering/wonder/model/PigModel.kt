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
import kotlin.math.sin

/** @param bow Color of the bow on the head, null for none */
class PigModel(private val skin: Skin, private val bow: RGBColor?) {

    /**
     * @param stride position in the walk cycle, in radians
     * @param speed 0 is standing, 1 is full trot
     * @param wings size of the wings, 0 is none
     */
    fun draw(canvas: WonderCanvas, age: Float, stride: Float, speed: Float, wings: Float) = canvas.apply {
        for (side in SIDES) {
            leg(side * 0.27f, 0.4f, sin(stride + side * 1.57f) * 0.7f * speed, wings)
            leg(side * 0.27f, -0.4f, sin(stride - side * 1.57f) * 0.7f * speed, wings)
        }

        part(0.0f, 0.38f + kotlin.math.abs(sin(stride)) * 0.06f * speed, 0.0f, roll = sin(stride) * 0.07f * speed) {
            // round belly
            box(-0.46f, 0.08f, -0.62f, 0.46f, 0.66f, 0.6f, skin.main)
            box(-0.38f, 0.0f, -0.54f, 0.38f, 0.76f, 0.52f, skin.main)
            box(-0.36f, 0.12f, -0.7f, 0.36f, 0.62f, -0.6f, skin.main)

            head(age)
            tail(age)
            if (wings > 0.0f) wings(age, wings)
        }
    }

    private fun WonderCanvas.leg(x: Float, z: Float, swing: Float, tuck: Float) = part(x, 0.45f, z, pitch = swing + tuck * 0.6f) {
        box(-0.13f, -0.33f, -0.13f, 0.13f, 0.0f, 0.13f, skin.main)
        box(-0.14f, -0.45f, -0.14f, 0.14f, -0.33f, 0.14f, skin.dark)
    }

    private fun WonderCanvas.head(age: Float) = part(0.0f, 0.5f, 0.55f, pitch = sin(age * 1.9f) * 0.07f, roll = sin(age * 1.1f) * 0.09f) {
        box(-0.36f, -0.26f, 0.0f, 0.36f, 0.36f, 0.5f, skin.main)
        box(-0.3f, -0.3f, 0.04f, 0.3f, 0.42f, 0.44f, skin.main)

        // snout
        box(-0.19f, -0.18f, 0.5f, 0.19f, 0.08f, 0.64f, skin.dark)
        pair(0.05f, -0.1f, 0.64f, 0.11f, 0.02f, 0.65f, WonderColors.BLACK)
        box(-0.12f, -0.25f, 0.5f, 0.12f, -0.21f, 0.51f, skin.mouth)

        // eyes and cheeks
        pair(0.19f, 0.08f, 0.5f, 0.31f, 0.24f, 0.51f, WonderColors.BLACK)
        pair(0.2f, 0.17f, 0.51f, 0.25f, 0.22f, 0.52f, WonderColors.WHITE, glow = true)
        pair(0.23f, -0.08f, 0.5f, 0.34f, 0.02f, 0.51f, skin.cheek)

        for (side in SIDES) {
            // floppy ears
            part(side * 0.27f, 0.36f, 0.28f, pitch = 0.5f, roll = -side * (0.35f + sin(age * 4.3f) * 0.08f)) {
                box(-0.12f, 0.0f, -0.05f, 0.12f, 0.24f, 0.03f, skin.main)
                box(-0.07f, 0.02f, 0.03f, 0.07f, 0.18f, 0.04f, skin.dark)
            }
        }

        bow?.let {
            pair(0.04f, 0.42f, 0.12f, 0.2f, 0.6f, 0.22f, it)
            box(-0.05f, 0.43f, 0.1f, 0.05f, 0.55f, 0.24f, WonderColors.GOLD)
        }
    }

    /** Curly tail that wiggles */
    private fun WonderCanvas.tail(age: Float) = part(0.0f, 0.45f, -0.7f, roll = sin(age * 9.0f) * 0.25f) {
        box(-0.035f, 0.0f, -0.12f, 0.035f, 0.07f, 0.0f, skin.dark)
        box(-0.035f, 0.0f, -0.18f, 0.035f, 0.2f, -0.11f, skin.dark)
        box(-0.035f, 0.14f, -0.12f, 0.12f, 0.2f, -0.06f, skin.dark)
        box(0.06f, 0.06f, -0.12f, 0.12f, 0.2f, -0.06f, skin.dark)
    }

    private fun WonderCanvas.wings(age: Float, size: Float) {
        for (side in SIDES) {
            part(side * 0.36f, 0.68f, 0.05f, roll = side * (0.5f + sin(age * 16.0f) * 0.6f)) {
                for (feather in 0 until FEATHERS) {
                    val x0 = side * feather * 0.19f * size
                    val x1 = side * (feather + 1) * 0.19f * size
                    val back = (0.42f - feather * 0.07f) * size
                    box(minOf(x0, x1), -0.03f, -back, maxOf(x0, x1), 0.03f, 0.2f * size, if (feather == FEATHERS - 1) WonderColors.PINK else WonderColors.WHITE, glow = true)
                }
            }
        }
    }

    class Skin(val main: RGBColor, val dark: RGBColor) {
        val mouth get() = MOUTH
        val cheek get() = CHEEK
    }

    companion object {
        val MOTHER = Skin("#FFB3C7".rgb(), "#F589A6".rgb())
        val PIGLETS = arrayOf(
            Skin("#FFC9D8".rgb(), "#FF9DB8".rgb()),
            Skin("#FFA6C1".rgb(), "#EF7C9E".rgb()),
            Skin("#FFD9CF".rgb(), "#FFAE9E".rgb()),
            Skin("#F7B4E0".rgb(), "#E389C6".rgb()),
        )
        private val MOUTH = "#C4597A".rgb()
        private val CHEEK = "#FF7FA5".rgb()
        private const val FEATHERS = 4
    }
}
