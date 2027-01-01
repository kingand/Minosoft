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

import de.bixilon.kmath.vec.vec3.d.Vec3d
import de.bixilon.kutil.enums.inline.enums.IntInlineEnumSet
import de.bixilon.minosoft.data.registries.biomes.Biome
import de.bixilon.minosoft.data.world.biome.source.BiomeSource
import de.bixilon.minosoft.data.world.biome.source.BiomeSourceFlags
import de.bixilon.minosoft.data.world.positions.InChunkPosition
import de.bixilon.minosoft.local.generator.ChunkBuilder
import de.bixilon.minosoft.local.generator.ChunkGenerator
import de.bixilon.minosoft.protocol.network.session.play.PlaySession
import kotlin.math.abs
import kotlin.math.floor

/**
 * Hills, mountains, rivers, oceans, forests and caves.
 *
 * Only changed chunks are saved. If the result for a seed changes, existing worlds get visible borders between saved and new chunks.
 */
class LandscapeGenerator(session: PlaySession, seed: Long) : ChunkGenerator {
    private val shape = LandscapeShape(seed)
    private val blocks = LandscapeBlocks(session.registries)
    private val ground = LandscapeGround(seed, shape, blocks)
    private val caves = LandscapeCaves(seed, shape, blocks)
    private val plants = LandscapePlants(seed, blocks)
    private val biomes = LandscapeBiomes.entries.map { session.registries.biome[it.identifier] ?: it.create() }

    override val spawn = findSpawn()
    private val trees = LandscapeTrees(seed, shape, blocks, clearing = Pair(floor(spawn.x).toInt(), floor(spawn.z).toInt()))


    override fun generate(builder: ChunkBuilder) {
        val chunk = LandscapeChunk(builder, shape)
        ground.fill(chunk)
        caves.dig(chunk)
        trees.grow(chunk)
        plants.plant(chunk)

        builder.biomes = ColumnBiomeSource(Array(chunk.biomes.size) { biomes[chunk.biomes[it].ordinal] })
    }

    /**
     * Searches a friendly place close to the center of the world
     */
    private fun findSpawn(): Vec3d {
        for (radius in 0..SPAWN_RADIUS step SPAWN_STEP) {
            for (x in -radius..radius step SPAWN_STEP) {
                for (z in -radius..radius step SPAWN_STEP) {
                    if (maxOf(abs(x), abs(z)) != radius) continue
                    val height = shape.getHeight(x, z)
                    if (!isFriendly(x, z, height)) continue
                    return Vec3d(x + 0.5, height + 1.0, z + 0.5)
                }
            }
        }
        return Vec3d(0.5, maxOf(shape.getHeight(0, 0), LandscapeShape.SEA_LEVEL) + 1.0, 0.5)
    }

    private fun isFriendly(x: Int, z: Int, height: Int): Boolean {
        if (shape.getBiome(x, z, height) !in SPAWN_BIOMES) return false
        for (dx in -SPAWN_SPACE..SPAWN_SPACE) {
            for (dz in -SPAWN_SPACE..SPAWN_SPACE) {
                if (abs(shape.getHeight(x + dx, z + dz) - height) > 2) return false
                if (CaveField.isCave(shape, x + dx, height, z + dz)) return false
            }
        }
        return true
    }

    class ColumnBiomeSource(private val biomes: Array<Biome?>) : BiomeSource {
        override val flags = IntInlineEnumSet<BiomeSourceFlags>() + BiomeSourceFlags.HORIZONTAL

        override fun get(position: InChunkPosition) = biomes[(position.z shl 4) or position.x]
    }

    private companion object {
        const val SPAWN_RADIUS = 1600
        const val SPAWN_STEP = 16
        const val SPAWN_SPACE = 4
        val SPAWN_BIOMES = setOf(LandscapeBiomes.PLAINS, LandscapeBiomes.FLOWER_FOREST, LandscapeBiomes.CHERRY_GROVE)
    }
}
