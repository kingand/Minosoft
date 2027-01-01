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
import de.bixilon.minosoft.data.registries.blocks.types.wood.LeavesBlock
import de.bixilon.minosoft.data.world.positions.ChunkPosition
import de.bixilon.minosoft.data.world.positions.InChunkPosition
import de.bixilon.minosoft.local.generator.ChunkBuilder
import de.bixilon.minosoft.local.generator.landscape.LandscapeShape.Companion.SEA_LEVEL
import de.bixilon.minosoft.protocol.network.session.play.PlaySession
import de.bixilon.minosoft.protocol.network.session.play.SessionTestUtil.createSession
import org.testng.Assert.assertEquals
import org.testng.Assert.assertFalse
import org.testng.Assert.assertNotEquals
import org.testng.Assert.assertNotNull
import org.testng.Assert.assertNull
import org.testng.Assert.assertTrue
import org.testng.annotations.Test
import kotlin.math.floor

@Test(groups = ["chunk"])
class LandscapeGeneratorTest {
    private val session by lazy { createSession() }

    /** Chunks around the center of the world */
    private class Area(val session: PlaySession, val seed: Long, val radius: Int = 6) {
        val shape = LandscapeShape(seed)
        val generator = LandscapeGenerator(session, seed)
        val chunks = Array((radius * 2) * (radius * 2)) {
            ChunkBuilder(session.world, ChunkPosition(it % (radius * 2) - radius, it / (radius * 2) - radius)).apply { generator.generate(this) }
        }
        val range = -radius * 16 until radius * 16

        operator fun get(x: Int, y: Int, z: Int): BlockState? {
            return chunks[((z shr 4) + radius) * radius * 2 + (x shr 4) + radius][x and 15, y, z and 15]
        }

        fun name(x: Int, y: Int, z: Int) = this[x, y, z]?.block?.identifier?.path
    }

    private val areas by lazy { listOf(1L, 2L, 3L).map { Area(session, it) } }


    fun `same seed gives the same chunk`() {
        val position = ChunkPosition(3, -7)
        fun build(seed: Long) = ChunkBuilder(session.world, position).apply { LandscapeGenerator(session, seed).generate(this) }.toData().blocks

        assertEquals(build(5L), build(5L))
        assertNotEquals(build(5L).contentDeepHashCode(), build(6L).contentDeepHashCode())
    }

    fun `water never borders a cave`() {
        var water = 0
        for (area in areas) {
            for (x in area.range.first + 1 until area.range.last) for (z in area.range.first + 1 until area.range.last) {
                if (area.shape.getHeight(x, z) >= SEA_LEVEL) continue
                for (y in 1..SEA_LEVEL) {
                    if (area.name(x, y, z) != "water") continue
                    water++
                    val neighbours = listOf(area[x, y - 1, z], area[x - 1, y, z], area[x + 1, y, z], area[x, y, z - 1], area[x, y, z + 1])
                    assertFalse(neighbours.any { it == null }, "Leak at $x $y $z, seed ${area.seed}")
                }
            }
        }
        assertTrue(water > 1000, "Only $water blocks of water")
    }

    fun `world has a solid floor`() {
        for (area in areas) for (x in area.range) for (z in area.range) assertEquals(area.name(x, 0, z), "bedrock")
    }

    fun `caves and ores exist`() {
        for (area in areas) {
            var caves = 0
            val names: MutableSet<String> = mutableSetOf()
            for (x in area.range) for (z in area.range) for (y in 8 until area.shape.getHeight(x, z)) {
                area.name(x, y, z)?.let { names += it } ?: caves++
            }
            assertTrue(caves > 1000, "Only $caves blocks of caves, seed ${area.seed}")
            assertTrue(names.containsAll(listOf("coal_ore", "iron_ore", "gold_ore", "shroomlight")), "$names")
        }
    }

    fun `trees continue in the next chunk`() {
        // leaves at a border continue about as often as leaves in the middle of a chunk
        fun continues(inChunk: Int): Double {
            var leaves = 0
            var next = 0
            for (area in areas) for (x in area.range.first until area.range.last) {
                if (x and 15 != inChunk) continue
                for (z in area.range) for (y in SEA_LEVEL..area.shape.getHeight(x, z) + 20) {
                    if (area[x, y, z]?.block !is LeavesBlock) continue
                    leaves++
                    if (area[x + 1, y, z]?.block is LeavesBlock) next++
                }
            }
            assertTrue(leaves > 200, "Only $leaves leaves")
            return next.toDouble() / leaves
        }
        assertEquals(continues(15), continues(7), 0.12)
    }

    fun `trees and plants do not float`() {
        for (area in areas) for (x in area.range) for (z in area.range) {
            val height = area.shape.getHeight(x, z)
            val plant = area[x, height + 1, z] ?: continue
            if (height < SEA_LEVEL || plant.block is LeavesBlock) continue
            assertNotNull(area[x, height, z], "$plant floats at $x $height $z, seed ${area.seed}")
        }
    }

    fun `biomes have grass and water colors`() {
        val chunk = areas.first().chunks.first()
        for (x in 0 until 16) for (z in 0 until 16) assertNotNull(chunk.biomes!!.get(InChunkPosition(x, 64, z)))
    }

    fun `spawn on free and dry ground`() {
        for (seed in 0L until 10L) {
            val spawn = LandscapeGenerator(session, seed).spawn
            val x = floor(spawn.x).toInt()
            val y = spawn.y.toInt()
            val z = floor(spawn.z).toInt()
            val builder = ChunkBuilder(session.world, ChunkPosition(x shr 4, z shr 4))
            LandscapeGenerator(session, seed).generate(builder)

            assertTrue(y > SEA_LEVEL, "seed $seed")
            assertNotNull(builder[x and 15, y - 1, z and 15], "seed $seed")
            for (head in y + 2..y + 8) assertNull(builder[x and 15, head, z and 15], "seed $seed")
        }
    }

    fun `old versions use the blocks they have`() {
        val session = createSession(version = "1.12.2")
        val area = Area(session, 2L, radius = 2)
        for (x in area.range) for (z in area.range) {
            assertNotNull(area[x, 1, z])
            if (area.shape.hasEntrance(x, z)) continue
            assertNotNull(area[x, area.shape.getHeight(x, z), z])
        }
    }
}
