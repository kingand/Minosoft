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

package de.bixilon.minosoft.local

import de.bixilon.kutil.concurrent.pool.DefaultThreadPool
import de.bixilon.minosoft.data.world.chunk.ChunkUtil.isInViewDistance
import de.bixilon.minosoft.data.world.chunk.chunk.Chunk
import de.bixilon.minosoft.data.world.positions.ChunkPosition
import de.bixilon.minosoft.local.generator.ChunkBuilder
import de.bixilon.minosoft.local.generator.ChunkGenerator
import de.bixilon.minosoft.local.storage.WorldStorage
import de.bixilon.minosoft.protocol.network.session.play.PlaySession
import java.util.concurrent.atomic.AtomicBoolean

class LocalChunkManager(
    val session: PlaySession,
    val storage: WorldStorage,
    val generator: ChunkGenerator,
) {
    private var previous: ChunkPosition? = null

    @Volatile
    private var stopped = false
    private val updating = AtomicBoolean()

    private val position get() = session.player.physics.positionInfo.chunkPosition

    /**
     * Loads the chunks around the player in the background
     */
    fun update() {
        if (stopped || position == previous || !updating.compareAndSet(false, true)) return
        DefaultThreadPool += {
            try {
                while (!stopped && position != previous) {
                    val position = position
                    previous = position
                    forceUpdate(position) { this.position != position } // moved on, other chunks are more important now
                }
            } finally {
                updating.set(false)
            }
            update() // moved in between
        }
    }

    fun stop() {
        stopped = true
    }

    fun forceUpdate(position: ChunkPosition = this.position, cancel: () -> Boolean = { false }) {
        val distance = session.profiles.block.viewDistance

        // TODO: This is rather slow and only catches the player, but works
        unloadAll(position, distance)
        load(position, distance, cancel)
    }


    private fun unloadAll(center: ChunkPosition, distance: Int) {
        session.world.lock.lock()
        val unload: MutableSet<Chunk> = mutableSetOf()
        for ((position, chunk) in session.world.chunks.chunks.unsafe) {
            if (position.isInViewDistance(distance, center)) continue
            unload += chunk
        }
        session.world.lock.unlock()
        for (chunk in unload) {
            if (!storage.unloadChunk(chunk)) continue
            session.world.chunks.unload(chunk.position)
        }
    }

    private fun load(center: ChunkPosition, distance: Int, cancel: () -> Boolean) {
        val missing: MutableList<ChunkPosition> = mutableListOf()
        for (x in center.x - distance..center.x + distance) {
            for (z in center.z - distance..center.z + distance) {
                val position = ChunkPosition(x, z)
                if (session.world.chunks[position] != null) continue
                missing += position
            }
        }
        missing.sortBy { (it.x - center.x) * (it.x - center.x) + (it.z - center.z) * (it.z - center.z) }

        for (position in missing) {
            if (stopped || cancel.invoke()) return
            load(position)
        }
    }

    private fun load(position: ChunkPosition) {
        val builder = ChunkBuilder(session.world, position)
        generator.generate(builder)

        val data = builder.toData()
        storage.loadChunk(position)?.let { data.blocks = it.blocks; data.entities = it.entities }

        session.world.chunks.update(position, data, false)
    }
}
