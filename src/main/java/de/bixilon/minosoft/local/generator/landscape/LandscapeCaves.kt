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
 * Digs caves and decorates them. Glowing plants and crystals make sure that they are not completely dark.
 */
class LandscapeCaves(
    private val seed: Long,
    private val shape: LandscapeShape,
    private val blocks: LandscapeBlocks,
) {
    private val themes = GradientNoise(seed, 40, 70.0, scaleY = 50.0)


    fun dig(chunk: LandscapeChunk) {
        val field = CaveField(shape, chunk.offsetX, chunk.offsetZ, chunk.heights.max)
        for (z in 0 until ChunkSize.SECTION_WIDTH_Z) {
            for (x in 0 until ChunkSize.SECTION_WIDTH_X) {
                dig(chunk, field, x, z)
            }
        }
    }

    private fun dig(chunk: LandscapeChunk, field: CaveField, x: Int, z: Int) {
        val worldX = chunk.offsetX + x
        val worldZ = chunk.offsetZ + z
        val height = chunk.heights[x, z]
        val top = if (shape.hasEntrance(worldX, worldZ)) height else height - ROOF
        val dry = chunk.heights.lowest(x, z) - SEAL // never open a cave to the water
        val random = LandscapeRandom(seed, worldX, worldZ, 4)

        var ceiling = -1 // highest air block of the current cave
        for (y in top downTo BOTTOM) {
            val cave = (y > SEA_LEVEL || y <= dry) && field.isCave(x, y, z)
            if (cave) {
                chunk[x, y, z] = if (y <= LAVA_LEVEL) blocks.lava else null
                if (ceiling < 0) ceiling = y
                continue
            }
            if (ceiling < 0) continue
            decorate(chunk, x, y, z, ceiling, random)
            ceiling = -1
        }
    }

    /**
     * @param floor highest solid block below the cave
     * @param ceiling highest air block of the cave
     */
    private fun decorate(chunk: LandscapeChunk, x: Int, floor: Int, z: Int, ceiling: Int, random: LandscapeRandom) {
        if (floor < LAVA_LEVEL || floor >= chunk.heights[x, z] - ROOF) return
        val space = ceiling - floor
        if (space < 2) return
        val roof = ceiling < chunk.heights[x, z] // something can hang from the ceiling
        val theme = themes[chunk.offsetX + x, floor, chunk.offsetZ + z]

        when {
            theme > 0.3 -> { // crystals
                set(chunk, x, floor, z, blocks.amethyst)
                if (roof) set(chunk, x, ceiling + 1, z, blocks.amethyst)
                light(chunk, x, floor, z, ceiling, roof, blocks.crystalLamp, random)
                if (random.chance(0.16f)) set(chunk, x, floor + 1, z, blocks.crystal)
            }

            theme < -0.15 -> { // garden
                set(chunk, x, floor, z, blocks.moss)
                light(chunk, x, floor, z, ceiling, roof, blocks.gardenLamp, random)
                if (random.chance(0.12f)) set(chunk, x, floor + 1, z, blocks.mossCarpet) else if (random.chance(0.05f)) set(chunk, x, floor + 1, z, blocks.fern)
                if (roof && space > 3 && random.chance(0.06f)) {
                    val length = 1 + random.nextInt(minOf(space - 2, 6))
                    for (index in 0 until length) {
                        val end = index == length - 1
                        set(chunk, x, ceiling - index, z, if (end) blocks.vineEnd else if (random.chance(0.4f)) blocks.vineBerries else blocks.vinePlant)
                    }
                }
            }

            else -> {
                light(chunk, x, floor, z, ceiling, roof, blocks.caveLamp, random)
                if (random.chance(0.035f)) set(chunk, x, floor + 1, z, blocks.lichen)
                else if (random.chance(0.02f)) set(chunk, x, floor + 1, z, blocks.stalagmite)
                else if (blocks.mushrooms.isNotEmpty() && random.chance(0.006f)) set(chunk, x, floor + 1, z, random.pick(blocks.mushrooms))
                if (roof && space > 2 && random.chance(0.03f)) set(chunk, x, ceiling, z, blocks.stalactite)
            }
        }
    }

    /** Replaces some blocks of the floor and ceiling with lamps */
    private fun light(chunk: LandscapeChunk, x: Int, floor: Int, z: Int, ceiling: Int, roof: Boolean, lamp: BlockState?, random: LandscapeRandom) {
        if (random.chance(LAMPS)) set(chunk, x, floor, z, lamp)
        if (roof && random.chance(LAMPS)) set(chunk, x, ceiling + 1, z, lamp)
    }

    private fun set(chunk: LandscapeChunk, x: Int, y: Int, z: Int, state: BlockState?) {
        if (state == null) return
        chunk[x, y, z] = state
    }

    private companion object {
        const val BOTTOM = 4
        const val LAVA_LEVEL = 7
        const val ROOF = 6
        const val SEAL = 3
        const val LAMPS = 0.012f
    }
}
