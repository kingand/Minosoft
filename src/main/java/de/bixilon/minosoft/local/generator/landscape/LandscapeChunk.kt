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

import de.bixilon.minosoft.data.registries.blocks.state.BlockState
import de.bixilon.minosoft.data.world.chunk.ChunkSize
import de.bixilon.minosoft.local.generator.ChunkBuilder

/**
 * A chunk that is currently generated. All positions are relative to the chunk.
 */
class LandscapeChunk(
    private val builder: ChunkBuilder,
    shape: LandscapeShape,
) {
    val chunkX = builder.position.x
    val chunkZ = builder.position.z
    val offsetX = chunkX * ChunkSize.SECTION_WIDTH_X
    val offsetZ = chunkZ * ChunkSize.SECTION_WIDTH_Z

    val heights = Heights(shape, offsetX, offsetZ)
    val biomes = Array(ChunkSize.SECTION_WIDTH_X * ChunkSize.SECTION_WIDTH_Z) {
        val x = it and 15
        val z = it shr 4
        shape.getBiome(offsetX + x, offsetZ + z, heights[x, z])
    }

    fun getBiome(x: Int, z: Int) = biomes[(z shl 4) or x]

    operator fun get(x: Int, y: Int, z: Int): BlockState? = builder[x, y, z]
    operator fun set(x: Int, y: Int, z: Int, state: BlockState?) {
        builder[x, y, z] = state
    }

    /** Also contains the blocks next to the chunk */
    class Heights(shape: LandscapeShape, offsetX: Int, offsetZ: Int) {
        private val heights = IntArray(WIDTH * WIDTH) { shape.getHeight(offsetX + it % WIDTH - 1, offsetZ + it / WIDTH - 1) }
        val max = heights.max()

        operator fun get(x: Int, z: Int) = heights[(z + 1) * WIDTH + x + 1]

        /** Lowest ground here and next to it */
        fun lowest(x: Int, z: Int) = minOf(minOf(this[x, z], this[x - 1, z], this[x + 1, z]), this[x, z - 1], this[x, z + 1])
        fun highest(x: Int, z: Int) = maxOf(maxOf(this[x, z], this[x - 1, z], this[x + 1, z]), this[x, z - 1], this[x, z + 1])

        private companion object {
            const val WIDTH = ChunkSize.SECTION_WIDTH_X + 2
        }
    }
}
