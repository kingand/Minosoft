/*
 * Minosoft
 * Copyright (C) 2026 kingand (added in a fork of Minosoft, Copyright (C) 2020-2026 Moritz Zwerger)
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * This software is not affiliated with Mojang AB, the original developer of Minecraft.
 */

package de.bixilon.minosoft.local.storage.disk

import de.bixilon.kmath.vec.vec3.d.Vec3d
import de.bixilon.minosoft.data.container.stack.ItemStack
import de.bixilon.minosoft.data.entities.EntityRotation
import de.bixilon.minosoft.data.entities.entities.player.local.Abilities
import de.bixilon.minosoft.data.registries.blocks.state.BlockState
import de.bixilon.minosoft.data.registries.identified.Namespaces.minecraft
import de.bixilon.minosoft.data.world.positions.BlockPosition
import de.bixilon.minosoft.data.world.positions.ChunkPosition
import de.bixilon.minosoft.local.LocalChunkManager
import de.bixilon.minosoft.local.generator.flat.FlatGenerator
import de.bixilon.minosoft.protocol.network.session.play.PlaySession
import de.bixilon.minosoft.protocol.network.session.play.SessionTestUtil.createSession
import org.testng.Assert.assertEquals
import org.testng.Assert.assertFalse
import org.testng.Assert.assertNotNull
import org.testng.Assert.assertNull
import org.testng.Assert.assertTrue
import org.testng.annotations.AfterMethod
import org.testng.annotations.BeforeMethod
import org.testng.annotations.Test
import java.nio.file.Files
import java.nio.file.Path

@Test(groups = ["chunk"], singleThreaded = true)
class DiskStorageTest {
    private lateinit var path: Path

    @BeforeMethod
    fun create() {
        path = Files.createTempDirectory("minosoft-world")
    }

    @AfterMethod(alwaysRun = true)
    fun delete() {
        path.toFile().deleteRecursively()
    }

    private class Game(path: Path) {
        val session: PlaySession = createSession()
        val storage = DiskStorage(session, path)
        val chunks = LocalChunkManager(session, storage, FlatGenerator.default(session))

        init {
            storage.load(session.world)
            chunks.forceUpdate(ChunkPosition(0, 0))
        }

        fun block(name: String): BlockState = session.registries.block[minecraft(name)]!!.states.default

        operator fun get(x: Int, y: Int, z: Int) = session.world[BlockPosition(x, y, z)]
        operator fun set(x: Int, y: Int, z: Int, state: BlockState?) {
            session.world[BlockPosition(x, y, z)] = state
        }

        fun save() = storage.save(session.player)
    }

    private fun chunkFiles() = (path.resolve("chunks").toFile().list() ?: emptyArray()).toSet()


    fun `placed and removed blocks survive a restart`() {
        val first = Game(path)
        assertNotNull(first[1, 9, 1])
        first[3, 12, 4] = first.block("gold_block")
        first[-1, 40, -1] = first.block("red_wool")
        first[1, 9, 1] = null
        first.save()

        val second = Game(path)
        assertEquals(second[3, 12, 4], second.block("gold_block"))
        assertEquals(second[-1, 40, -1], second.block("red_wool"))
        assertNull(second[1, 9, 1])
        assertEquals(second[2, 9, 1], second.block("grass_block"))
        assertEquals(second[1, 0, 1], second.block("bedrock"))
    }

    fun `only changed chunks are written`() {
        val game = Game(path)
        game.save()
        assertEquals(chunkFiles(), emptySet<String>())

        game[20, 12, -4] = game.block("gold_block")
        game.save()
        assertEquals(chunkFiles(), setOf("1.-1.nbt"))
    }

    fun `changed again after a restart`() {
        Game(path).apply { this[3, 12, 4] = block("gold_block"); save() }
        Game(path).apply { this[3, 13, 4] = block("red_wool"); save() }

        val game = Game(path)
        assertEquals(game[3, 12, 4], game.block("gold_block"))
        assertEquals(game[3, 13, 4], game.block("red_wool"))
    }

    fun `walking away and coming back`() {
        val game = Game(path)
        game[3, 12, 4] = game.block("gold_block")

        game.chunks.forceUpdate(ChunkPosition(1000, 0))
        assertNull(game.session.world.chunks[ChunkPosition(0, 0)])

        game.chunks.forceUpdate(ChunkPosition(0, 0))
        assertEquals(game[3, 12, 4], game.block("gold_block"))
    }

    fun `every block state can be restored`() {
        val registries = createSession().registries
        var count = 0
        for (block in registries.block) {
            for (state in block.states) {
                assertEquals(BlockStateCodec.decode(BlockStateCodec.encode(state), registries), state)
                count++
            }
        }
        assertTrue(count > 10000)
    }

    fun `unknown block`() {
        assertNull(BlockStateCodec.decode("minecraft:block_from_the_future[lit=true]", createSession().registries))
    }

    fun `known block with unknown property`() {
        val registries = createSession().registries
        assertEquals(BlockStateCodec.decode("minecraft:stone[future=true]", registries), registries.block[minecraft("stone")]!!.states.default)
    }

    fun `block entity data`() {
        Game(path).apply {
            this[3, 12, 4] = block("campfire")
            assertNotNull(session.world.getBlockEntity(BlockPosition(3, 12, 4)))
            save()
        }
        assertNotNull(Game(path).session.world.getBlockEntity(BlockPosition(3, 12, 4)))
    }

    fun `player survives a restart`() {
        Game(path).apply {
            val player = session.player
            player.abilities = Abilities(flying = false, allowFly = true)
            player.physics.forceTeleport(Vec3d(12.5, 33.0, -7.25))
            player.physics.forceSetRotation(EntityRotation(90.0f, -20.0f))
            player.items.inventory.items[37] = ItemStack(session.registries.item[minecraft("gold_block")]!!, 12)
            player.items.hotbar = 1
            save()
        }

        val game = Game(path)
        val player = game.session.player
        player.abilities = Abilities(flying = true, allowFly = true)
        assertTrue(game.storage.loadPlayer(player))

        assertEquals(player.physics.position.x, 12.5)
        assertEquals(player.physics.position.y, 33.0)
        assertEquals(player.physics.position.z, -7.25)
        assertEquals(player.physics.rotation, EntityRotation(90.0f, -20.0f))
        assertEquals(player.abilities, Abilities(flying = false, allowFly = true))
        assertEquals(player.items.hotbar, 1)
        assertEquals(player.items.inventory.items[37], ItemStack(game.session.registries.item[minecraft("gold_block")]!!, 12))
    }

    fun `new player`() {
        val game = Game(path)
        assertFalse(game.storage.loadPlayer(game.session.player))
    }

    fun `broken files are kept and do not prevent loading`() {
        Game(path).apply { this[3, 12, 4] = block("gold_block"); save() }
        val chunk = path.resolve("chunks").resolve("0.0.nbt")
        Files.write(chunk, byteArrayOf(1, 2, 3))
        Files.write(path.resolve("player.nbt"), byteArrayOf(1, 2, 3))

        val game = Game(path)
        assertNull(game[3, 12, 4])
        assertEquals(game[1, 9, 1], game.block("grass_block"))
        assertFalse(game.storage.loadPlayer(game.session.player))
        assertEquals(Files.readAllBytes(chunk.resolveSibling("0.0.nbt.bak")), byteArrayOf(1, 2, 3))
        assertTrue(Files.exists(path.resolve("player.nbt.bak")))
    }

    fun `a chunk that can not be saved stays in the world`() {
        val game = Game(path)
        Files.write(path.resolve("chunks"), byteArrayOf()) // not a folder
        game[3, 12, 4] = game.block("gold_block")

        game.chunks.forceUpdate(ChunkPosition(1000, 0))
        assertEquals(game[3, 12, 4], game.block("gold_block"))

        Files.delete(path.resolve("chunks"))
        game.save()
        assertEquals(chunkFiles(), setOf("0.0.nbt"))
    }

    fun `world keeps its seed`() {
        val session = createSession()
        assertEquals(DiskStorage(session, path).loadSeed(1234L), 1234L)
        assertEquals(DiskStorage(session, path).loadSeed(5678L), 1234L)
    }

    fun `negative seed`() {
        val session = createSession()
        assertEquals(DiskStorage(session, path).loadSeed(Long.MIN_VALUE), Long.MIN_VALUE)
        assertEquals(DiskStorage(session, path).loadSeed(1L), Long.MIN_VALUE)
    }
}
