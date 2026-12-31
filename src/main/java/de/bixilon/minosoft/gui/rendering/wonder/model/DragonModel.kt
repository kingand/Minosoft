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

import de.bixilon.kmath.vec.vec3.d.Vec3d
import de.bixilon.minosoft.data.text.formatting.color.RGBColor
import de.bixilon.minosoft.data.text.formatting.color.RGBColor.Companion.rgb
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderColors
import kotlin.math.sin

class DragonModel(private val colors: Colors) {

    /**
     * @param flap position in the wing cycle, in radians
     * @param bank leans into curves
     * @param mouth 0 is closed, 1 is wide open
     * @param bow 1 lowers the head to look at somebody on the ground
     */
    fun draw(canvas: WonderCanvas, age: Float, flap: Float, bank: Float, mouth: Float, bow: Float) = canvas.part(0.0f, sin(flap + 1.0f) * 0.2f, 0.0f, roll = bank) {
        box(-0.65f, -0.5f, -1.3f, 0.65f, 0.55f, 1.2f, colors.skin)
        box(-0.5f, -0.62f, -1.2f, 0.5f, -0.5f, 1.2f, colors.belly)
        for (index in 0 until 4) {
            val z = -1.1f + index * 0.6f
            box(-0.07f, 0.55f, z, 0.07f, 0.85f, z + 0.3f, colors.spikes)
        }

        for (side in SIDES) {
            wing(side, flap)
            part(side * 0.5f, -0.45f, -0.8f, pitch = 0.9f) { leg() }
            part(side * 0.5f, -0.45f, 0.8f, pitch = 0.7f) { leg() }
        }

        neck(age, mouth, bow, 0)
        tail(age, 0)
    }

    private fun WonderCanvas.leg() {
        box(-0.16f, -0.7f, -0.16f, 0.16f, 0.1f, 0.16f, colors.skin)
        box(-0.18f, -0.85f, -0.1f, 0.18f, -0.7f, 0.25f, colors.spikes)
    }

    private fun WonderCanvas.wing(side: Float, flap: Float) {
        // roll is positive to +y for the +x side, mirrored for the other one
        part(side * 0.6f, 0.4f, 0.5f, roll = side * (0.15f + sin(flap) * 0.55f)) {
            wingSegment(side, INNER_WING, 2.2f)
            part(side * INNER_WING, 0.0f, 0.0f, roll = side * (sin(flap - 0.9f) * 0.6f - 0.1f)) {
                wingSegment(side, OUTER_WING, 1.6f)
                sideBox(side, OUTER_WING, OUTER_WING + 0.25f, 0.0f, 0.12f, -0.1f, 0.1f, colors.spikes)
            }
        }
    }

    private fun WonderCanvas.wingSegment(side: Float, length: Float, depth: Float) {
        sideBox(side, 0.0f, length, -0.08f, 0.12f, -0.12f, 0.14f, colors.skin)
        for (index in 0 until WING_FINGERS) {
            val start = length * index / WING_FINGERS
            val end = length * (index + 1) / WING_FINGERS
            sideBox(side, start, end, -0.02f, 0.04f, -depth + (index % 2) * 0.3f, -0.1f, colors.membrane)
            sideBox(side, end - 0.08f, end, -0.05f, 0.07f, -depth - 0.1f, -0.1f, colors.skin)
        }
    }

    private fun WonderCanvas.sideBox(side: Float, start: Float, end: Float, y0: Float, y1: Float, z0: Float, z1: Float, color: RGBColor) {
        if (side > 0.0f) box(start, y0, z0, end, y1, z1, color) else box(-end, y0, z0, -start, y1, z1, color)
    }

    private fun WonderCanvas.neck(age: Float, mouth: Float, bow: Float, segment: Int) {
        if (segment >= NECK_SEGMENTS) return head(mouth)
        val size = 0.42f - segment * 0.04f
        part(0.0f, if (segment == 0) 0.2f else 0.0f, if (segment == 0) 1.1f else 0.5f, pitch = (if (segment < 2) -0.35f else 0.3f) + bow * 0.2f, yaw = sin(age * 1.4f + segment * 0.5f) * 0.06f) {
            box(-size, -size, -0.05f, size, size, 0.6f, colors.skin)
            box(-size * 0.75f, -size - 0.06f, -0.05f, size * 0.75f, -size, 0.6f, colors.belly)
            box(-0.06f, size, 0.1f, 0.06f, size + 0.22f, 0.35f, colors.spikes)
            neck(age, mouth, bow, segment + 1)
        }
    }

    private fun WonderCanvas.head(mouth: Float) = part(0.0f, 0.0f, 0.5f, pitch = 0.1f) {
        box(-0.42f, -0.25f, -0.05f, 0.42f, 0.45f, 0.7f, colors.skin)
        box(-0.32f, -0.12f, 0.7f, 0.32f, 0.25f, 1.35f, colors.skin)
        pair(0.12f, 0.25f, 1.1f, 0.24f, 0.33f, 1.28f, colors.spikes)

        // big friendly eyes, visible from the front and the side
        pair(0.14f, 0.3f, 0.5f, 0.46f, 0.66f, 0.74f, WonderColors.WHITE)
        pair(0.2f, 0.33f, 0.74f, 0.38f, 0.6f, 0.755f, WonderColors.BLACK)
        pair(0.46f, 0.33f, 0.54f, 0.475f, 0.6f, 0.7f, WonderColors.BLACK)
        pair(0.29f, 0.48f, 0.755f, 0.36f, 0.57f, 0.765f, WonderColors.WHITE, glow = true)
        pair(0.42f, 0.02f, 0.4f, 0.44f, 0.18f, 0.62f, WonderColors.PINK)

        for (side in SIDES) {
            part(side * 0.27f, 0.4f, 0.05f, pitch = -0.9f) {
                box(-0.09f, 0.0f, -0.09f, 0.09f, 0.4f, 0.09f, colors.horns)
                box(-0.05f, 0.4f, -0.05f, 0.05f, 0.7f, 0.05f, colors.horns)
            }
        }
        // smile
        pair(0.32f, -0.12f, 0.8f, 0.33f, -0.07f, 1.3f, WonderColors.BLACK)
        pair(0.32f, -0.07f, 0.72f, 0.33f, 0.03f, 0.8f, WonderColors.BLACK)
        part(0.0f, -0.14f, 0.45f, pitch = mouth * 0.6f) {
            box(-0.29f, -0.18f, 0.0f, 0.29f, -0.04f, 0.85f, colors.skin)
            box(-0.22f, -0.04f, 0.1f, 0.22f, -0.01f, 0.8f, TONGUE)
        }
    }

    private fun WonderCanvas.tail(age: Float, segment: Int) {
        if (segment >= TAIL_SEGMENTS) {
            part(0.0f, 0.0f, -0.6f) {
                box(-0.4f, -0.05f, -0.4f, 0.4f, 0.05f, 0.0f, colors.spikes)
                box(-0.2f, -0.05f, -0.65f, 0.2f, 0.05f, -0.4f, colors.spikes)
            }
            return
        }
        val size = 0.45f - segment * 0.052f
        part(0.0f, 0.0f, if (segment == 0) -1.2f else -0.6f, yaw = sin(age * 2.0f - segment * 0.55f) * 0.14f, pitch = sin(age * 1.5f - segment * 0.5f) * 0.08f) {
            box(-size, -size, -0.65f, size, size, 0.05f, colors.skin)
            box(-0.05f, size, -0.45f, 0.05f, size + 0.2f, -0.2f, colors.spikes)
            tail(age, segment + 1)
        }
    }

    class Colors(val skin: RGBColor, val belly: RGBColor, val membrane: RGBColor, val spikes: RGBColor, val horns: RGBColor = "#FFF1D0".rgb())

    companion object {
        val COLORS = arrayOf(
            Colors("#FF6B5E".rgb(), "#FFE29A".rgb(), "#FFB05E".rgb(), "#FFD23D".rgb()),
            Colors("#4F9BF5".rgb(), "#DDF0FF".rgb(), "#9BE0FF".rgb(), "#FFE14D".rgb()),
            Colors("#A66BF0".rgb(), "#F6E2FF".rgb(), "#F0A0FF".rgb(), "#FF9AC8".rgb()),
            Colors("#4CC97E".rgb(), "#F2FBC4".rgb(), "#B4EE84".rgb(), "#FF9A3D".rgb()),
        )
        private val TONGUE = "#FF6B7A".rgb()

        private const val INNER_WING = 2.2f
        private const val OUTER_WING = 2.4f
        private const val WING_FINGERS = 4
        private const val NECK_SEGMENTS = 4
        private const val TAIL_SEGMENTS = 7

        private const val MOUTH_FORWARD = 4.6
        private const val MOUTH_UP = 1.5

        /** Position of the mouth in the world, where the rainbow fire comes from */
        fun getMouth(position: Vec3d, heading: Float, scale: Float): Vec3d {
            return (position + WonderMath.forward(heading) * (MOUTH_FORWARD * scale)).plus(y = MOUTH_UP * scale)
        }
    }
}
