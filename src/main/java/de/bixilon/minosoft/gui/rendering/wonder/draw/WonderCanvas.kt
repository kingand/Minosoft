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

package de.bixilon.minosoft.gui.rendering.wonder.draw

import de.bixilon.kmath.mat.mat4.f.MMat4f
import de.bixilon.kmath.vec.vec3.d.Vec3d
import de.bixilon.minosoft.data.text.formatting.color.RGBColor
import kotlin.math.sqrt

/**
 * Draws models that are made of colored boxes. Models look to +z, +y is up and +x is left of them.
 *
 * @param origin World position that is (0, 0, 0) in the output. Keeps the numbers small enough for floats
 */
class WonderCanvas(
    private val origin: Vec3d,
    private val light: (Vec3d) -> Float,
    private val consumer: QuadColorConsumer,
) {
    private var matrix = MMat4f()
    private var brightness = 1.0f
    private val corners = FloatArray(8 * 3)
    private val quad = FloatArray(4 * 3)

    /** Places a model in the world */
    fun model(position: Vec3d, heading: Float, scale: Float = 1.0f, draw: WonderCanvas.() -> Unit) {
        brightness = light.invoke(position)
        matrix = MMat4f()
        matrix.translateAssign((position.x - origin.x).toFloat(), (position.y - origin.y).toFloat(), (position.z - origin.z).toFloat())
        matrix.rotateYAssign(heading)
        matrix.scaleAssign(scale)
        draw.invoke(this)
    }

    /**
     * Adds a movable part to a model (e.g. a leg). It rotates around the given point, which is (0, 0, 0) inside of it.
     * A positive pitch tilts +y to +z, a positive yaw turns +z to +x and a positive roll tilts +x to +y
     */
    fun part(x: Float, y: Float, z: Float, pitch: Float = 0.0f, yaw: Float = 0.0f, roll: Float = 0.0f, draw: WonderCanvas.() -> Unit) {
        val previous = matrix
        matrix = MMat4f(previous)
        matrix.translateAssign(x, y, z)
        if (yaw != 0.0f) matrix.rotateYAssign(yaw)
        if (pitch != 0.0f) matrix.rotateXAssign(pitch)
        if (roll != 0.0f) matrix.rotateZAssign(roll)
        draw.invoke(this)
        matrix = previous
    }

    /** @param glow Ignores light and shadow */
    fun box(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, color: RGBColor, glow: Boolean = false) {
        for (index in 0 until 8) {
            val x = if (index and X != 0) x1 else x0
            val y = if (index and Y != 0) y1 else y0
            val z = if (index and Z != 0) z1 else z0
            for (axis in 0 until 3) {
                corners[index * 3 + axis] = matrix[axis, 0] * x + matrix[axis, 1] * y + matrix[axis, 2] * z + matrix[axis, 3]
            }
        }
        face(0, Y, Y or Z, Z, X_AXIS, -1.0f, color, glow)
        face(X, X or Y, X or Y or Z, X or Z, X_AXIS, 1.0f, color, glow)
        face(0, X, X or Z, Z, Y_AXIS, -1.0f, color, glow)
        face(Y, X or Y, X or Y or Z, Y or Z, Y_AXIS, 1.0f, color, glow)
        face(0, X, X or Y, Y, Z_AXIS, -1.0f, color, glow)
        face(Z, X or Z, X or Y or Z, Y or Z, Z_AXIS, 1.0f, color, glow)
    }

    /** Box that is mirrored on the x axis, for everything that exists twice (e.g. eyes) */
    fun pair(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, color: RGBColor, glow: Boolean = false) {
        box(x0, y0, z0, x1, y1, z1, color, glow)
        box(-x1, y0, z0, -x0, y1, z1, color, glow)
    }

    private fun face(a: Int, b: Int, c: Int, d: Int, axis: Int, sign: Float, color: RGBColor, glow: Boolean) {
        corners.copyInto(quad, 0, a * 3, a * 3 + 3)
        corners.copyInto(quad, 3, b * 3, b * 3 + 3)
        corners.copyInto(quad, 6, c * 3, c * 3 + 3)
        corners.copyInto(quad, 9, d * 3, d * 3 + 3)

        val shade = if (glow) 1.0f else brightness * shade(axis, sign)
        consumer.addQuad(quad, RGBColor((color.red * shade).toInt(), (color.green * shade).toInt(), (color.blue * shade).toInt()))
    }

    private fun shade(axis: Int, sign: Float): Float {
        val x = matrix[0, axis]
        val y = matrix[1, axis]
        val z = matrix[2, axis]
        val length = sqrt(x * x + y * y + z * z)
        if (length <= 0.0f) return 1.0f

        return 0.84f + 0.16f * (y / length) * sign + 0.06f * (z / length) * sign
    }

    fun interface QuadColorConsumer {
        fun addQuad(positions: FloatArray, color: RGBColor)
    }

    private companion object {
        const val X = 1
        const val Y = 2
        const val Z = 4

        const val X_AXIS = 0
        const val Y_AXIS = 1
        const val Z_AXIS = 2
    }
}
