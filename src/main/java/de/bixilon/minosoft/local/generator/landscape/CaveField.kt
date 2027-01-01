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

import de.bixilon.minosoft.data.world.chunk.ChunkSize
import de.bixilon.minosoft.local.generator.landscape.GradientNoise.Companion.lerp

/**
 * Caves of a chunk. They are only calculated for some positions, everything in between is interpolated.
 */
class CaveField(
    private val shape: LandscapeShape,
    private val offsetX: Int,
    private val offsetZ: Int,
    height: Int,
) {
    private val layers = height / STEP + 2
    private val values = DoubleArray(WIDTH * WIDTH * layers)

    init {
        for (y in 0 until layers) {
            for (z in 0 until WIDTH) {
                for (x in 0 until WIDTH) {
                    values[index(x, y, z)] = shape.getCave(offsetX + x * STEP, y * STEP, offsetZ + z * STEP)
                }
            }
        }
    }

    private fun index(x: Int, y: Int, z: Int) = (y * WIDTH + z) * WIDTH + x

    /** @param x and z are relative to the chunk */
    fun isCave(x: Int, y: Int, z: Int): Boolean {
        val index = index(x / STEP, y / STEP, z / STEP)
        return interpolate(x, y, z) { dx, dy, dz -> values[index + index(dx, dy, dz)] } > 0.0
    }

    companion object {
        private const val STEP = 4
        private const val WIDTH = ChunkSize.SECTION_WIDTH_X / STEP + 1

        private inline fun interpolate(x: Int, y: Int, z: Int, value: (x: Int, y: Int, z: Int) -> Double): Double {
            val dx = Math.floorMod(x, STEP) / STEP.toDouble()
            val dy = Math.floorMod(y, STEP) / STEP.toDouble()
            val dz = Math.floorMod(z, STEP) / STEP.toDouble()
            return lerp(
                dy,
                lerp(dz, lerp(dx, value(0, 0, 0), value(1, 0, 0)), lerp(dx, value(0, 0, 1), value(1, 0, 1))),
                lerp(dz, lerp(dx, value(0, 1, 0), value(1, 1, 0)), lerp(dx, value(0, 1, 1), value(1, 1, 1))),
            )
        }

        /** Same result as in the field of the chunk, but for a single position anywhere in the world */
        fun isCave(shape: LandscapeShape, x: Int, y: Int, z: Int): Boolean {
            val baseX = Math.floorDiv(x, STEP)
            val baseY = Math.floorDiv(y, STEP)
            val baseZ = Math.floorDiv(z, STEP)
            return interpolate(x, y, z) { dx, dy, dz -> shape.getCave((baseX + dx) * STEP, (baseY + dy) * STEP, (baseZ + dz) * STEP) } > 0.0
        }
    }
}
