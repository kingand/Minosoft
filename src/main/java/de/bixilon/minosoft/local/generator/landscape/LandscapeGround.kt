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
import de.bixilon.minosoft.local.generator.landscape.LandscapeShape.Companion.SEA_LEVEL

/**
 * Stone, soil, water, ores and the holes of the caves
 */
class LandscapeGround(
    private val seed: Long,
    private val shape: LandscapeShape,
    private val blocks: LandscapeBlocks,
) {
    private val rocks = GradientNoise(seed, 30, 26.0)
    private val patches = GradientNoise(seed, 31, 24.0)


    fun fill(chunk: LandscapeChunk) {
        for (z in 0 until ChunkSize.SECTION_WIDTH_Z) {
            for (x in 0 until ChunkSize.SECTION_WIDTH_X) {
                fill(chunk, x, z)
            }
        }
        placeOres(chunk)
    }

    private fun fill(chunk: LandscapeChunk, x: Int, z: Int) {
        val height = chunk.heights[x, z]
        val biome = chunk.getBiome(x, z)
        val worldX = chunk.offsetX + x
        val worldZ = chunk.offsetZ + z
        val patch = patches[worldX, worldZ]
        val steep = height - chunk.heights.lowest(x, z) > 2
        val random = LandscapeRandom(seed, worldX, worldZ, 2)
        val depth = 3 + random.nextInt(2)
        val deepslate = 16 + random.nextInt(3)

        for (y in 0..height) {
            chunk[x, y, z] = when {
                y == 0 || y < 3 && random.chance(0.5f) -> blocks.bedrock
                y > height - depth -> getSoil(biome, height, height - y, steep, patch)
                biome == LandscapeBiomes.DESERT && y > height - depth - 4 -> blocks.sandstone
                y < deepslate -> blocks.deepslate
                else -> getRock(worldX, y, worldZ)
            }
        }

        for (y in height + 1..SEA_LEVEL) {
            chunk[x, y, z] = if (y == SEA_LEVEL && shape.isFrozen(worldX, worldZ)) blocks.ice else blocks.water
        }
    }

    private fun getSoil(biome: LandscapeBiomes, height: Int, depth: Int, steep: Boolean, patch: Double): BlockState? = when (biome) {
        LandscapeBiomes.OCEAN, LandscapeBiomes.RIVER -> if (patch > 0.35) blocks.clay else if (patch < -0.3) blocks.gravel else if (height > 48) blocks.sand else blocks.dirt
        LandscapeBiomes.BEACH, LandscapeBiomes.DESERT -> blocks.sand
        LandscapeBiomes.STONY_PEAKS -> if (patch < -0.35) blocks.gravel else blocks.stone
        LandscapeBiomes.SNOWY_SLOPES -> if (steep) blocks.stone else blocks.snowBlock
        else -> when {
            steep -> blocks.stone
            depth > 0 -> blocks.dirt
            biome.snow -> blocks.snowyGrass
            else -> blocks.grass
        }
    }

    private fun getRock(x: Int, y: Int, z: Int): BlockState? {
        if (y and 3 == 0 && y > 100) return blocks.stone // layers in mountains
        val value = rocks[x, y, z]
        if (value < 0.5 && value > -0.5) return blocks.stone
        return blocks.rocks[(if (value > 0.0) 0 else 2) + (if (y > 40) 0 else 1)]
    }

    private fun placeOres(chunk: LandscapeChunk) {
        val random = LandscapeRandom(seed, chunk.chunkX, chunk.chunkZ, 3)
        for (ore in blocks.ores) {
            for (vein in 0 until ore.count) {
                var x = random.nextInt(ChunkSize.SECTION_WIDTH_X)
                var y = ore.height.first + random.nextInt(ore.height.last - ore.height.first + 1)
                var z = random.nextInt(ChunkSize.SECTION_WIDTH_Z)
                for (step in 0 until ore.size) {
                    if (x in 0 until ChunkSize.SECTION_WIDTH_X && z in 0 until ChunkSize.SECTION_WIDTH_Z && y > 2) {
                        val state = chunk[x, y, z]
                        if (state != null) {
                            if (state == blocks.stone) chunk[x, y, z] = ore.stone ?: state
                            if (state == blocks.deepslate) chunk[x, y, z] = ore.deepslate ?: state
                        }
                    }
                    when (random.nextInt(6)) {
                        0 -> x++
                        1 -> x--
                        2 -> y++
                        3 -> y--
                        4 -> z++
                        else -> z--
                    }
                }
            }
        }
    }
}
