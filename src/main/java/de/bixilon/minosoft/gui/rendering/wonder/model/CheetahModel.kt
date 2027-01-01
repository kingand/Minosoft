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
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderColors
import kotlin.math.cos
import kotlin.math.sin

object CheetahModel {
    private val FUR = "#FFC04D".rgb()
    private val BELLY = "#FFF0D0".rgb()
    private val SPOT = "#4A2C1A".rgb()
    private val NOSE = "#E88A8A".rgb()
    private val EYE = "#8BE05A".rgb()

    private const val TAIL_SEGMENTS = 6

    /** y and z of the spots on the sides */
    private val SIDE_SPOTS = arrayOf(0.1f to -0.6f, 0.3f to -0.42f, 0.12f to -0.22f, 0.32f to -0.05f, 0.1f to 0.15f, 0.3f to 0.34f, 0.12f to 0.52f, 0.33f to 0.66f)

    /** x and z of the spots on the back */
    private val BACK_SPOTS = arrayOf(-0.12f to -0.6f, 0.1f to -0.42f, -0.1f to -0.2f, 0.13f to 0.0f, -0.13f to 0.2f, 0.09f to 0.4f, -0.08f to 0.6f)

    /**
     * @param stride position in the run cycle, in radians
     * @param speed 0 is standing, 1 is full sprint
     */
    fun draw(canvas: WonderCanvas, age: Float, stride: Float, speed: Float) = canvas.apply {
        // both front legs and both hind legs move together, the back bends between them
        val stretch = cos(stride) * speed
        part(0.0f, 0.78f + sin(stride) * 0.12f * speed, 0.0f, pitch = -stretch * 0.12f) {
            box(-0.24f, 0.0f, -0.72f, 0.24f, 0.42f, 0.78f, FUR)
            box(-0.27f, -0.08f, 0.2f, 0.27f, 0.4f, 0.74f, FUR)
            box(-0.18f, -0.1f, -0.6f, 0.18f, 0.0f, 0.7f, BELLY)
            for ((y, z) in SIDE_SPOTS) pair(0.2f, y, z, 0.28f, y + 0.09f, z + 0.1f, SPOT)
            for ((x, z) in BACK_SPOTS) box(x - 0.05f, 0.41f, z, x + 0.05f, 0.43f, z + 0.1f, SPOT)

            for (side in SIDES) {
                part(side * 0.17f, 0.1f, 0.58f, pitch = -stretch * 1.1f + side * 0.12f * speed) { leg(0.0f) }
                part(side * 0.17f, 0.1f, -0.55f, pitch = stretch * 1.1f + side * 0.12f * speed) { leg(0.08f) }
            }
            head(age, speed)
            tail(age, speed, 0)
        }
    }

    private fun WonderCanvas.leg(thigh: Float) {
        box(-0.09f - thigh * 0.5f, -0.4f, -0.1f - thigh, 0.09f + thigh * 0.5f, 0.12f, 0.1f + thigh, FUR)
        box(-0.07f, -0.8f, -0.07f, 0.07f, -0.4f, 0.07f, FUR)
        box(-0.09f, -0.88f, -0.08f, 0.09f, -0.78f, 0.14f, BELLY)
        pair(0.06f, -0.2f, -0.04f, 0.1f + thigh * 0.5f, -0.12f, 0.04f, SPOT)
    }

    private fun WonderCanvas.head(age: Float, speed: Float) = part(0.0f, 0.32f, 0.68f, pitch = 0.6f + speed * 0.4f) {
        box(-0.15f, -0.1f, -0.15f, 0.15f, 0.4f, 0.13f, FUR)
        part(0.0f, 0.36f, 0.02f, pitch = -0.6f - speed * 0.4f, yaw = sin(age * 0.9f) * 0.15f * (1.0f - speed)) {
            box(-0.24f, -0.1f, -0.16f, 0.24f, 0.32f, 0.24f, FUR)
            box(-0.14f, -0.1f, 0.24f, 0.14f, 0.09f, 0.4f, BELLY)
            box(-0.06f, 0.04f, 0.4f, 0.06f, 0.11f, 0.42f, NOSE)

            // eyes and the typical black stripes below
            pair(0.07f, 0.12f, 0.24f, 0.2f, 0.25f, 0.25f, EYE)
            pair(0.1f, 0.13f, 0.25f, 0.16f, 0.24f, 0.26f, WonderColors.BLACK)
            pair(0.14f, 0.2f, 0.26f, 0.17f, 0.23f, 0.265f, WonderColors.WHITE, glow = true)
            pair(0.08f, -0.08f, 0.24f, 0.115f, 0.12f, 0.25f, SPOT)
            pair(0.14f, -0.08f, 0.24f, 0.15f, 0.06f, 0.41f, SPOT)

            for (side in SIDES) {
                part(side * 0.17f, 0.3f, -0.02f, roll = -side * 0.2f) {
                    box(-0.08f, 0.0f, -0.04f, 0.08f, 0.13f, 0.04f, FUR)
                    box(-0.045f, 0.02f, 0.04f, 0.045f, 0.1f, 0.05f, BELLY)
                }
            }
            box(-0.13f, 0.32f, 0.02f, -0.06f, 0.33f, 0.1f, SPOT)
            box(0.05f, 0.32f, 0.06f, 0.12f, 0.33f, 0.14f, SPOT)
        }
    }

    private fun WonderCanvas.tail(age: Float, speed: Float, segment: Int) {
        if (segment >= TAIL_SEGMENTS) return
        val pitch = if (segment == 0) -0.5f + speed * 0.6f else 0.16f
        part(0.0f, if (segment == 0) 0.32f else 0.0f, if (segment == 0) -0.7f else -0.2f, pitch = pitch, yaw = sin(age * 3.0f - segment * 0.7f) * 0.18f) {
            box(-0.06f, -0.06f, -0.22f, 0.06f, 0.06f, 0.02f, if (segment == TAIL_SEGMENTS - 1) WonderColors.WHITE else FUR)
            if (segment >= 2 && segment < TAIL_SEGMENTS - 1) box(-0.065f, -0.065f, -0.16f, 0.065f, 0.065f, -0.07f, SPOT)
            tail(age, speed, segment + 1)
        }
    }
}
