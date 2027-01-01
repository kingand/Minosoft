/*
 * Minosoft
 * Copyright (C) 2020-2025 Moritz Zwerger
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * This software is not affiliated with Mojang AB, the original developer of Minecraft.
 */

package de.bixilon.minosoft.local.generator.landscape

import kotlin.math.floor

/**
 * Smooth random values, roughly between -1 and 1
 * @param scale size of the features in blocks
 */
class GradientNoise(seed: Long, salt: Int, scale: Double, private val octaves: Int = 1, scaleY: Double = scale) {
    private val permutation = IntArray(SIZE * 2)
    private val frequency = 1.0 / scale
    private val frequencyY = 1.0 / scaleY
    private val normalize = (0 until octaves).sumOf { 1.0 / (1 shl it) }.let { AMPLITUDE / it }

    init {
        val random = LandscapeRandom(seed, salt, 0, 0)
        for (index in 0 until SIZE) permutation[index] = index
        for (index in SIZE - 1 downTo 1) {
            val other = random.nextInt(index + 1)
            val previous = permutation[index]
            permutation[index] = permutation[other]
            permutation[other] = previous
        }
        for (index in 0 until SIZE) permutation[index + SIZE] = permutation[index]
    }

    operator fun get(x: Int, z: Int) = get(x, 0, z)

    operator fun get(x: Int, y: Int, z: Int): Double {
        var frequency = this.frequency
        var frequencyY = this.frequencyY
        var amplitude = normalize
        var sum = 0.0
        for (octave in 0 until octaves) {
            // gradient noise is always 0 at integer positions, the offset avoids that they line up
            val offset = octave * 17.37 + 0.31
            sum += sample(x * frequency + offset, y * frequencyY + offset, z * frequency + offset) * amplitude
            frequency *= 2.0
            frequencyY *= 2.0
            amplitude *= 0.5
        }
        return sum
    }

    private fun sample(x: Double, y: Double, z: Double): Double {
        val floorX = floor(x)
        val floorY = floor(y)
        val floorZ = floor(z)
        val cellX = floorX.toInt() and MASK
        val cellY = floorY.toInt() and MASK
        val cellZ = floorZ.toInt() and MASK
        val dx = x - floorX
        val dy = y - floorY
        val dz = z - floorZ
        val u = fade(dx)
        val v = fade(dy)
        val w = fade(dz)

        val a = permutation[cellX] + cellY
        val b = permutation[cellX + 1] + cellY
        val aa = permutation[a] + cellZ
        val ab = permutation[a + 1] + cellZ
        val ba = permutation[b] + cellZ
        val bb = permutation[b + 1] + cellZ

        return lerp(
            w,
            lerp(
                v,
                lerp(u, gradient(permutation[aa], dx, dy, dz), gradient(permutation[ba], dx - 1, dy, dz)),
                lerp(u, gradient(permutation[ab], dx, dy - 1, dz), gradient(permutation[bb], dx - 1, dy - 1, dz)),
            ),
            lerp(
                v,
                lerp(u, gradient(permutation[aa + 1], dx, dy, dz - 1), gradient(permutation[ba + 1], dx - 1, dy, dz - 1)),
                lerp(u, gradient(permutation[ab + 1], dx, dy - 1, dz - 1), gradient(permutation[bb + 1], dx - 1, dy - 1, dz - 1)),
            ),
        )
    }

    private fun gradient(hash: Int, x: Double, y: Double, z: Double): Double {
        val type = hash and 15
        val u = if (type < 8) x else y
        val v = if (type < 4) y else if (type == 12 || type == 14) x else z
        return (if (type and 1 == 0) u else -u) + (if (type and 2 == 0) v else -v)
    }

    companion object {
        private const val SIZE = 256
        private const val MASK = SIZE - 1
        private const val AMPLITUDE = 1.4

        private fun fade(value: Double) = value * value * value * (value * (value * 6.0 - 15.0) + 10.0)
        fun lerp(delta: Double, a: Double, b: Double) = a + (b - a) * delta
        fun smoothStep(from: Double, to: Double, value: Double): Double {
            val delta = ((value - from) / (to - from)).coerceIn(0.0, 1.0)
            return delta * delta * (3.0 - 2.0 * delta)
        }
    }
}
