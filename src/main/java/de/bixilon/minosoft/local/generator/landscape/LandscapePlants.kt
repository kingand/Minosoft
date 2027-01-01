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
 * Everything small that grows on the ground
 */
class LandscapePlants(
    private val seed: Long,
    private val blocks: LandscapeBlocks,
) {
    private val patches = GradientNoise(seed, 50, 18.0)
    private val kinds = GradientNoise(seed, 51, 45.0)


    fun plant(chunk: LandscapeChunk) {
        for (z in 0 until ChunkSize.SECTION_WIDTH_Z) {
            for (x in 0 until ChunkSize.SECTION_WIDTH_X) {
                plant(chunk, x, z)
            }
        }
    }

    private fun plant(chunk: LandscapeChunk, x: Int, z: Int) {
        val y = chunk.heights[x, z]
        val ground = chunk[x, y, z] ?: return // cave entrance
        val worldX = chunk.offsetX + x
        val worldZ = chunk.offsetZ + z
        val random = LandscapeRandom(seed, worldX, worldZ, 5)

        if (y < SEA_LEVEL) return plantWater(chunk, x, y, z, random)
        if (chunk[x, y + 1, z] != null) return

        val biome = chunk.getBiome(x, z)
        if (biome.snow) {
            chunk[x, y + 1, z] = blocks.snow
            return
        }

        if (y == SEA_LEVEL && chunk.heights.lowest(x, z) < SEA_LEVEL && random.chance(0.12f)) {
            for (index in 1..1 + random.nextInt(3)) chunk[x, y + index, z] = blocks.sugarCane
            return
        }

        if (biome == LandscapeBiomes.DESERT) {
            if (random.chance(0.008f)) chunk[x, y + 1, z] = blocks.deadBush
            // needs space on all sides
            else if (x and 3 == 1 && z and 3 == 2 && chunk.heights.highest(x, z) == y && random.chance(0.05f)) {
                for (index in 1..1 + random.nextInt(3)) chunk[x, y + index, z] = blocks.cactus
            }
            return
        }
        if (ground != blocks.grass) return

        val patch = patches[worldX, worldZ]
        if (patch > 0.1 && random.chance(biome.flowers * 0.5f)) return plantFlower(chunk, x, y + 1, z, biome, random)
        if (random.chance(biome.grass)) return plantGrass(chunk, x, y + 1, z, biome, random)
        when (biome) {
            LandscapeBiomes.PLAINS, LandscapeBiomes.FOREST -> if (patch > 0.55 && random.chance(0.08f)) chunk[x, y + 1, z] = blocks.pumpkin
            LandscapeBiomes.TAIGA -> if (patch > 0.4 && random.chance(0.1f)) chunk[x, y + 1, z] = blocks.berryBush
            else -> Unit
        }
    }

    private fun plantWater(chunk: LandscapeChunk, x: Int, y: Int, z: Int, random: LandscapeRandom) {
        if (chunk[x, y + 1, z] != blocks.water || chunk[x, SEA_LEVEL, z] != blocks.water) return
        if (random.chance(0.12f)) blocks.seagrass?.let { chunk[x, y + 1, z] = it }
        if (chunk.getBiome(x, z) == LandscapeBiomes.RIVER && y > SEA_LEVEL - 4 && random.chance(0.03f)) chunk[x, SEA_LEVEL + 1, z] = blocks.lilyPad
    }

    private fun plantFlower(chunk: LandscapeChunk, x: Int, y: Int, z: Int, biome: LandscapeBiomes, random: LandscapeRandom) {
        if (biome == LandscapeBiomes.CHERRY_GROVE && blocks.petals.isNotEmpty()) {
            chunk[x, y, z] = random.pick(blocks.petals)
            return
        }
        // the same flowers grow next to each other
        val kind = ((kinds[chunk.offsetX + x, chunk.offsetZ + z] + 1.0) * 8.0).toInt() + random.nextInt(2)
        if (random.chance(0.12f)) return plantTall(chunk, x, y, z, blocks.tallFlowers[kind % blocks.tallFlowers.size])
        if (blocks.flowers.isEmpty()) return
        chunk[x, y, z] = blocks.flowers[kind % blocks.flowers.size]
    }

    private fun plantGrass(chunk: LandscapeChunk, x: Int, y: Int, z: Int, biome: LandscapeBiomes, random: LandscapeRandom) {
        val fern = biome == LandscapeBiomes.TAIGA && random.chance(0.6f)
        if (random.chance(0.12f)) return plantTall(chunk, x, y, z, if (fern) blocks.largeFern else blocks.tallGrass)
        chunk[x, y, z] = if (fern) blocks.fern else blocks.shortGrass
    }

    private fun plantTall(chunk: LandscapeChunk, x: Int, y: Int, z: Int, plant: LandscapeBlocks.Tall) {
        if (chunk[x, y + 1, z] != null) return
        setTall(chunk, x, y, z, plant.lower ?: return, plant.upper ?: return)
    }

    private fun setTall(chunk: LandscapeChunk, x: Int, y: Int, z: Int, lower: BlockState, upper: BlockState) {
        chunk[x, y, z] = lower
        chunk[x, y + 1, z] = upper
    }
}
