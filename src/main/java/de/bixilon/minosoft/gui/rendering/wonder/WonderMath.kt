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
import java.util.*
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object WonderMath {
    private const val CIRCLE = PIf * 2.0f

    /** Horizontal unit vector of a heading, 0 is +z and a quarter turn is +x */
    fun forward(heading: Float) = Vec3d(sin(heading).toDouble(), 0.0, cos(heading).toDouble())

    fun heading(from: Vec3d, to: Vec3d) = atan2(to.x - from.x, to.z - from.z).toFloat()

    fun distance(a: Vec3d, b: Vec3d) = hypot(a.x - b.x, a.z - b.z)

    /** Turns to the target heading using the shorter side, at most by [max] */
    fun turn(heading: Float, target: Float, max: Float): Float {
        var delta = (target - heading) % CIRCLE
        if (delta > PIf) delta -= CIRCLE
        if (delta < -PIf) delta += CIRCLE
        return heading + delta.coerceIn(-max, max)
    }

    /** Heading to run around the center, corrected to stay on the circle. The side is 1 or -1 */
    fun circle(center: Vec3d, position: Vec3d, radius: Double, side: Float): Float {
        val error = ((distance(center, position) - radius) / radius).toFloat().coerceIn(-0.7f, 0.7f)
        return heading(center, position) + side * (PIf / 2.0f + error)
    }

    /** Moves the value smoothly to the target, independent of the frame rate */
    fun approach(value: Double, target: Double, speed: Double, delta: Float): Double {
        return value + (target - value) * (speed * delta).coerceAtMost(1.0)
    }

    fun Random.between(min: Float, max: Float) = min + nextFloat() * (max - min)
    fun Random.between(min: Double, max: Double) = min + nextDouble() * (max - min)
    fun <T> Random.pick(values: Array<T>) = values[nextInt(values.size)]
}
