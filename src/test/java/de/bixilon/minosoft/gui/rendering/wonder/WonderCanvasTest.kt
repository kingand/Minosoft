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

package de.bixilon.minosoft.gui.rendering.wonder

import de.bixilon.kmath.vec.vec3.d.Vec3d
import de.bixilon.kutil.math.MathConstants.PIf
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderColors
import org.junit.jupiter.api.Assertions.assertEquals
import kotlin.test.Test

class WonderCanvasTest {

    /** Draws a tiny box at the given position and returns where it ends up */
    private fun trace(draw: (WonderCanvas, WonderCanvas.() -> Unit) -> Unit): FloatArray {
        val sum = FloatArray(3)
        var count = 0
        val canvas = WonderCanvas(Vec3d(10.0, 0.0, 0.0), { 1.0f }) { positions, _ ->
            for ((index, value) in positions.withIndex()) sum[index % 3] += value
            count += positions.size / 3
        }
        draw.invoke(canvas) { box(-0.01f, -0.01f, -0.01f, 0.01f, 0.01f, 0.01f, WonderColors.WHITE) }
        assertEquals(24, count)
        return FloatArray(3) { sum[it] / count }
    }

    private fun assertPosition(x: Float, y: Float, z: Float, actual: FloatArray) {
        assertEquals(x, actual[0], 0.001f)
        assertEquals(y, actual[1], 0.001f)
        assertEquals(z, actual[2], 0.001f)
    }

    @Test
    fun `origin, position and scale`() {
        assertPosition(2.0f, 3.0f, 8.0f, trace { canvas, box -> canvas.model(Vec3d(12.0, 3.0, 4.0), 0.0f, 2.0f) { part(0.0f, 0.0f, 2.0f) { box() } } })
    }

    @Test
    fun `model looks in the direction of its heading`() {
        val heading = 0.7f
        val forward = WonderMath.forward(heading)
        assertPosition(forward.x.toFloat() - 10.0f, 0.0f, forward.z.toFloat(), trace { canvas, box -> canvas.model(Vec3d(0.0, 0.0, 0.0), heading) { part(0.0f, 0.0f, 1.0f) { box() } } })
    }

    @Test
    fun `positive pitch tilts up to the front`() {
        assertPosition(0.0f, 0.0f, 1.0f, trace { canvas, box -> canvas.part(0.0f, 0.0f, 0.0f, pitch = PIf / 2) { part(0.0f, 1.0f, 0.0f) { box() } } })
    }

    @Test
    fun `positive yaw turns front to x`() {
        assertPosition(1.0f, 0.0f, 0.0f, trace { canvas, box -> canvas.part(0.0f, 0.0f, 0.0f, yaw = PIf / 2) { part(0.0f, 0.0f, 1.0f) { box() } } })
    }

    @Test
    fun `positive roll tilts x up`() {
        assertPosition(0.0f, 1.0f, 0.0f, trace { canvas, box -> canvas.part(0.0f, 0.0f, 0.0f, roll = PIf / 2) { part(1.0f, 0.0f, 0.0f) { box() } } })
    }

    @Test
    fun `turn uses the shorter side`() {
        assertEquals(-3.2f, WonderMath.turn(-3.0f, 3.0f, 0.2f), 0.001f)
        assertEquals(1.0f, WonderMath.turn(0.9f, 1.0f, 0.5f), 0.001f)
    }
}
