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
import kotlin.math.abs

/**
 * @param clearing no tree grows there
 *
 * Trees reach into neighbour chunks. Every chunk also grows the trees of its neighbours and only keeps its own blocks.
 */
class LandscapeTrees(
    private val seed: Long,
    private val shape: LandscapeShape,
    private val blocks: LandscapeBlocks,
    private val clearing: Pair<Int, Int>,
) {

    fun grow(chunk: LandscapeChunk) {
        for (chunkX in chunk.chunkX - 1..chunk.chunkX + 1) {
            for (chunkZ in chunk.chunkZ - 1..chunk.chunkZ + 1) {
                grow(chunk, chunkX, chunkZ)
            }
        }
    }

    private fun grow(chunk: LandscapeChunk, chunkX: Int, chunkZ: Int) {
        val random = LandscapeRandom(seed, chunkX, chunkZ, 1)
        val positions = IntArray(ATTEMPTS)
        var count = 0

        for (attempt in 0 until ATTEMPTS) {
            val inX = random.nextInt(ChunkSize.SECTION_WIDTH_X)
            val inZ = random.nextInt(ChunkSize.SECTION_WIDTH_Z)
            val chance = random.nextFloat()
            val treeSeed = random.nextInt(Int.MAX_VALUE)
            if (chance >= MAX_CHANCE) continue

            val close = (0 until count).any { abs((positions[it] shr 4) - inX) < DISTANCE && abs((positions[it] and 15) - inZ) < DISTANCE }
            positions[count++] = (inX shl 4) or inZ
            if (close) continue

            val x = chunkX * ChunkSize.SECTION_WIDTH_X + inX
            val z = chunkZ * ChunkSize.SECTION_WIDTH_Z + inZ
            if (x < chunk.offsetX - REACH || x >= chunk.offsetX + ChunkSize.SECTION_WIDTH_X + REACH) continue
            if (z < chunk.offsetZ - REACH || z >= chunk.offsetZ + ChunkSize.SECTION_WIDTH_Z + REACH) continue

            if (maxOf(abs(x - clearing.first), abs(z - clearing.second)) < CLEARING) continue

            val height = shape.getHeight(x, z)
            if (height <= LandscapeShape.SEA_LEVEL) continue
            val biome = shape.getBiome(x, z, height)
            if (chance >= biome.trees) continue
            if (isSteep(x, z, height) || CaveField.isCave(shape, x, height, z) || CaveField.isCave(shape, x, height - 1, z)) continue

            val canvas = Canvas(chunk, x, height + 1, z, LandscapeRandom(treeSeed.toLong()))
            when (biome) {
                LandscapeBiomes.TAIGA, LandscapeBiomes.SNOWY_TAIGA, LandscapeBiomes.SNOWY_PLAINS -> canvas.spruce()
                LandscapeBiomes.CHERRY_GROVE -> canvas.cherry()
                LandscapeBiomes.BIRCH_FOREST -> canvas.round(blocks.birch, 6)
                LandscapeBiomes.FOREST, LandscapeBiomes.FLOWER_FOREST -> if (treeSeed % 5 == 0) canvas.round(blocks.birch, 6) else canvas.oak(treeSeed % 7 == 0)
                else -> canvas.oak(treeSeed % 3 == 0)
            }
        }
    }

    private fun isSteep(x: Int, z: Int, height: Int): Boolean {
        return abs(shape.getHeight(x + 1, z) - height) > 2 || abs(shape.getHeight(x, z + 1) - height) > 2
    }

    private fun Canvas.oak(large: Boolean) {
        if (!large) return round(blocks.oak, 5)

        val height = 8 + random.nextInt(4)
        trunk(blocks.oak, height)
        blob(blocks.oak.leaves, 0, height, 0, 2.9)
        for (branch in 0 until 3 + random.nextInt(2)) {
            val (dx, dz) = DIRECTIONS[(branch + random.nextInt(2)) % DIRECTIONS.size]
            val y = height - 2 - random.nextInt(3)
            val length = 2 + random.nextInt(2)
            for (step in 1..length) set(dx * step, y + step / 2, dz * step, if (dx != 0) blocks.oak.logX else blocks.oak.logZ, true)
            blob(blocks.oak.leaves, dx * length, y + length / 2 + 1, dz * length, 2.4)
        }
    }

    private fun Canvas.round(tree: LandscapeBlocks.Tree, minHeight: Int) {
        val height = minHeight + random.nextInt(3)
        trunk(tree, height)
        for (y in height - 2..height + 1) {
            val radius = if (y >= height) 1 else 2
            for (dx in -radius..radius) {
                for (dz in -radius..radius) {
                    val corner = abs(dx) == radius && abs(dz) == radius
                    if (corner && (y > height || random.chance(0.5f))) continue
                    set(dx, y, dz, tree.leaves)
                }
            }
        }
    }

    private fun Canvas.spruce() {
        val height = 7 + random.nextInt(6)
        trunk(blocks.spruce, height)
        set(0, height, 0, blocks.spruce.leaves)
        set(0, height + 1, 0, blocks.spruce.leaves)
        var radius = 1
        var maxRadius = 2
        for (y in height - 1 downTo 2 + random.nextInt(2)) {
            for (dx in -radius..radius) {
                for (dz in -radius..radius) {
                    if (radius > 0 && abs(dx) == radius && abs(dz) == radius) continue
                    set(dx, y, dz, blocks.spruce.leaves)
                }
            }
            if (radius < maxRadius) {
                radius++
            } else {
                radius = 1
                maxRadius = minOf(maxRadius + 1, 3)
            }
        }
    }

    private fun Canvas.cherry() {
        val height = 5 + random.nextInt(2)
        trunk(blocks.cherry, height)
        val first = random.nextInt(DIRECTIONS.size)
        for (branch in 0 until 2 + random.nextInt(2)) {
            val (dx, dz) = DIRECTIONS[(first + branch) % DIRECTIONS.size]
            val length = 2 + random.nextInt(2)
            for (step in 1..length) set(dx * step, height - 2 + branch % 2, dz * step, if (dx != 0) blocks.cherry.logX else blocks.cherry.logZ, true)
            val top = height - 1 + branch % 2
            set(dx * length, top, dz * length, blocks.cherry.log, true)
            canopy(dx * length, top + 1, dz * length)
        }
        canopy(0, height, 0)
    }

    private fun Canvas.canopy(x: Int, y: Int, z: Int) {
        for (dy in -1..2) {
            val radius = if (dy == 0 || dy == 1) 3.3 else 2.4
            for (dx in -3..3) for (dz in -3..3) {
                if (dx * dx + dz * dz > radius * radius) continue
                if (dy == -1 && random.chance(0.6f)) continue // hanging leaves
                set(x + dx, y + dy, z + dz, blocks.cherry.leaves)
            }
        }
    }

    private fun Canvas.trunk(tree: LandscapeBlocks.Tree, height: Int) {
        for (y in 0 until height) set(0, y, 0, tree.log, true)
    }

    private fun Canvas.blob(leaves: BlockState?, x: Int, y: Int, z: Int, radius: Double) {
        for (dx in -3..3) for (dy in -2..2) for (dz in -3..3) {
            if (dx * dx + dy * dy * 1.6 + dz * dz > radius * radius) continue
            set(x + dx, y + dy, z + dz, leaves)
        }
    }

    private class Canvas(val chunk: LandscapeChunk, val x: Int, val y: Int, val z: Int, val random: LandscapeRandom) {

        fun set(dx: Int, dy: Int, dz: Int, state: BlockState?, log: Boolean = false) {
            val inX = x + dx - chunk.offsetX
            val inZ = z + dz - chunk.offsetZ
            if (inX !in 0 until ChunkSize.SECTION_WIDTH_X || inZ !in 0 until ChunkSize.SECTION_WIDTH_Z) return
            if (y + dy <= chunk.heights[inX, inZ]) return // in a hill
            if (!log && chunk[inX, y + dy, inZ] != null) return
            chunk[inX, y + dy, inZ] = state
        }
    }

    private companion object {
        const val ATTEMPTS = 16
        const val MAX_CHANCE = 0.55f
        const val DISTANCE = 3
        const val CLEARING = 6

        /** Furthest distance between the trunk and the leaves */
        const val REACH = 7

        val DIRECTIONS = listOf(1 to 0, 0 to 1, -1 to 0, 0 to -1)
    }
}
