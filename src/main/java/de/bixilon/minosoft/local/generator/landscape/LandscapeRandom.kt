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

/**
 * Random numbers that only depend on the seed of the world and the position, so every chunk can be generated on its own.
 */
class LandscapeRandom(private var state: Long) {

    constructor(seed: Long, x: Int, z: Int, salt: Int) : this(mix(mix(mix(seed + salt * GOLDEN) + x * GOLDEN) + z * GOLDEN))

    private fun nextLong(): Long {
        state += GOLDEN
        return mix(state)
    }

    /** 0 (inclusive) until 1 (exclusive) */
    fun nextFloat() = (nextLong() ushr 40) * (1.0f / (1 shl 24))

    /** 0 (inclusive) until bound (exclusive) */
    fun nextInt(bound: Int) = ((nextLong() ushr 33) * bound ushr 31).toInt()

    fun chance(chance: Float) = nextFloat() < chance
    fun <T> pick(values: List<T>) = values[nextInt(values.size)]

    companion object {
        private const val GOLDEN = -7046029254386353131L // splitmix64

        private fun mix(value: Long): Long {
            var value = value
            value = (value xor (value ushr 30)) * -4658895280553007687L
            value = (value xor (value ushr 27)) * -7723592293110705685L
            return value xor (value ushr 31)
        }
    }
}
