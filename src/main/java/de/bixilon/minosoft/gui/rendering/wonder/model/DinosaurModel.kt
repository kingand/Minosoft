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
import kotlin.math.abs
import kotlin.math.sin

/** A (friendly) T-rex */
class DinosaurModel(private val colors: Colors) {

    /**
     * @param stride position in the walk cycle, in radians
     * @param speed 0 is standing, 1 is walking
     * @param roar 0 is a closed mouth, 1 is roaring
     */
    fun draw(canvas: WonderCanvas, age: Float, stride: Float, speed: Float, roar: Float) = canvas.apply {
        val bob = abs(sin(stride)) * 0.12f * speed + sin(age * 1.8f) * 0.03f

        for (side in SIDES) {
            leg(side, stride + if (side > 0) 0.0f else HALF_CYCLE, speed)
        }

        part(0.0f, 2.2f + bob, -0.2f, pitch = -roar * 0.2f, roll = sin(stride) * 0.05f * speed) {
            box(-0.75f, -0.35f, -1.0f, 0.75f, 0.95f, 1.0f, colors.skin)
            box(-0.6f, 0.0f, 0.9f, 0.6f, 1.15f, 1.35f, colors.skin)
            box(-0.55f, -0.45f, -0.8f, 0.55f, -0.35f, 1.0f, colors.belly)
            box(-0.45f, -0.15f, 1.35f, 0.45f, 0.75f, 1.42f, colors.belly)
            for (index in 0 until 3) {
                val z = -0.8f + index * 0.6f
                box(-0.77f, 0.35f, z, 0.77f, 0.97f, z + 0.22f, colors.stripes)
                box(-0.08f, 0.95f, z, 0.08f, 1.2f, z + 0.3f, colors.spikes)
            }

            for (side in SIDES) {
                part(side * 0.65f, 0.25f, 1.25f, pitch = -0.9f + sin(age * 4.0f + side) * (0.15f + roar * 0.5f)) {
                    box(-0.1f, -0.5f, -0.1f, 0.1f, 0.05f, 0.1f, colors.skin)
                    box(-0.09f, -0.62f, -0.05f, -0.02f, -0.5f, 0.05f, CLAW)
                    box(0.02f, -0.62f, -0.05f, 0.09f, -0.5f, 0.05f, CLAW)
                }
            }

            tail(age, 0)
            head(age, roar)
        }
    }

    private fun WonderCanvas.leg(side: Float, stride: Float, speed: Float) {
        val swing = sin(stride) * 0.5f * speed
        val lift = maxOf(0.0f, sin(stride + 1.6f)) * 0.3f * speed

        part(side * 0.62f, 2.1f + lift, -0.3f, pitch = -0.25f + swing) {
            box(-0.32f, -1.0f, -0.42f, 0.32f, 0.35f, 0.42f, colors.skin)
            part(0.0f, -0.9f, 0.1f, pitch = 0.5f) {
                box(-0.2f, -1.0f, -0.22f, 0.2f, 0.1f, 0.22f, colors.skin)
                part(0.0f, -1.0f, 0.0f, pitch = -0.25f - swing) {
                    box(-0.32f, -0.25f, -0.25f, 0.32f, 0.05f, 0.6f, colors.skin)
                    for (toe in -1..1) {
                        val x = toe * 0.21f
                        box(x - 0.07f, -0.25f, 0.6f, x + 0.07f, -0.1f, 0.75f, CLAW)
                    }
                }
            }
        }
    }

    private fun WonderCanvas.tail(age: Float, segment: Int) {
        if (segment >= TAIL_SEGMENTS) return
        val size = 0.58f - segment * 0.085f
        part(0.0f, if (segment == 0) 0.35f else 0.02f, if (segment == 0) -0.9f else -0.6f, yaw = sin(age * 1.6f - segment * 0.6f) * 0.13f, pitch = -0.05f) {
            box(-size, -size, -0.7f, size, size, 0.05f, if (segment % 2 == 0) colors.skin else colors.stripes)
            box(-size * 0.7f, -size - 0.05f, -0.7f, size * 0.7f, -size, 0.0f, colors.belly)
            box(-0.06f, size, -0.5f, 0.06f, size + 0.2f, -0.2f, colors.spikes)
            tail(age, segment + 1)
        }
    }

    private fun WonderCanvas.head(age: Float, roar: Float) = part(0.0f, 0.85f, 1.1f, pitch = -roar * 0.25f + sin(age * 1.1f) * 0.05f, yaw = sin(age * 0.8f) * 0.2f * (1.0f - roar)) {
        box(-0.42f, -0.2f, -0.35f, 0.42f, 0.95f, 0.4f, colors.skin)
        part(0.0f, 0.75f, 0.1f) {
            box(-0.6f, 0.0f, -0.35f, 0.6f, 0.85f, 0.65f, colors.skin)
            box(-0.52f, 0.0f, 0.65f, 0.52f, 0.6f, 1.65f, colors.skin)
            pair(0.15f, 0.42f, 1.65f, 0.28f, 0.52f, 1.67f, WonderColors.BLACK)
            box(-0.5f, 0.85f, -0.3f, 0.5f, 0.91f, 0.1f, colors.stripes)
            box(-0.07f, 0.85f, -0.3f, 0.07f, 1.1f, 0.0f, colors.spikes)

            // big eyes make it look friendly
            pair(0.6f, 0.35f, 0.15f, 0.64f, 0.72f, 0.52f, WonderColors.WHITE)
            pair(0.64f, 0.4f, 0.28f, 0.66f, 0.64f, 0.5f, WonderColors.BLACK)
            pair(0.66f, 0.54f, 0.4f, 0.67f, 0.61f, 0.47f, WonderColors.WHITE, glow = true)

            for (index in 0 until 5) {
                val z = 0.7f + index * 0.19f
                pair(0.42f, -0.12f, z, 0.5f, 0.0f, z + 0.1f, WonderColors.WHITE)
            }

            part(0.0f, 0.0f, -0.1f, pitch = 0.08f + roar * 0.55f) {
                box(-0.48f, -0.3f, 0.0f, 0.48f, -0.1f, 1.65f, colors.skin)
                box(-0.4f, -0.1f, 0.1f, 0.4f, -0.06f, 1.55f, TONGUE)
                box(-0.44f, -0.34f, 0.0f, 0.44f, -0.3f, 1.55f, colors.belly)
            }
        }
    }

    class Colors(val skin: RGBColor, val stripes: RGBColor, val belly: RGBColor, val spikes: RGBColor)

    companion object {
        val COLORS = arrayOf(
            Colors("#5DBB4A".rgb(), "#3E8F3A".rgb(), "#F2E6A0".rgb(), "#FF9A3D".rgb()),
            Colors("#4AA3C7".rgb(), "#2F7399".rgb(), "#DDF2E8".rgb(), "#FFD23D".rgb()),
            Colors("#E08A3C".rgb(), "#B5602A".rgb(), "#FBE8B8".rgb(), "#4DB6AC".rgb()),
        )
        private val CLAW = "#FFF6DC".rgb()
        private val TONGUE = "#E8607A".rgb()
        private const val HALF_CYCLE = 3.1415927f
        private const val TAIL_SEGMENTS = 6
    }
}
