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

import de.bixilon.kutil.file.PathUtil.div
import de.bixilon.minosoft.data.entities.entities.player.local.LocalPlayerEntity
import de.bixilon.minosoft.data.world.World
import de.bixilon.minosoft.data.world.chunk.chunk.Chunk
import de.bixilon.minosoft.data.world.chunk.chunk.ChunkData
import de.bixilon.minosoft.data.world.chunk.update.WorldUpdateEvent
import de.bixilon.minosoft.data.world.chunk.update.block.ChunkLocalBlockUpdate
import de.bixilon.minosoft.data.world.chunk.update.block.SingleBlockUpdate
import de.bixilon.minosoft.data.world.positions.ChunkPosition
import de.bixilon.minosoft.local.storage.WorldStorage
import de.bixilon.minosoft.modding.event.listener.CallbackEventListener.Companion.listen
import de.bixilon.minosoft.protocol.network.session.play.PlaySession
import de.bixilon.minosoft.util.logging.Log
import de.bixilon.minosoft.util.logging.LogLevels
import de.bixilon.minosoft.util.logging.LogMessageType
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * Stores the player and all chunks that differ from the generated world in a folder.
 */
class DiskStorage(
    private val session: PlaySession,
    private val path: Path,
) : WorldStorage {
    private val changed: MutableMap<ChunkPosition, Chunk> = HashMap()
    private val player = PlayerSerializer(session)
    private lateinit var chunks: ChunkSerializer

    private val playerPath get() = path / "player.nbt"
    private val worldPath get() = path / "world.nbt"
    private fun getPath(position: ChunkPosition) = path / "chunks" / "${position.x}.${position.z}.nbt"


    override fun load(world: World) {
        Log.log(LogMessageType.OTHER, LogLevels.INFO) { "The world is stored in $path" }
        chunks = ChunkSerializer(session.registries, world.dimension.minSection, world.dimension.sections)

        session.events.listen<WorldUpdateEvent> {
            val update = it.update
            if (update !is SingleBlockUpdate && update !is ChunkLocalBlockUpdate) return@listen
            synchronized(changed) { changed[update.chunk.position] = update.chunk }
        }
    }

    @Synchronized
    override fun loadSeed(seed: Long): Long {
        read(worldPath) { nbt, _ -> (nbt["seed"] as Number).toLong() }?.let { return it }
        write(worldPath) { mapOf("seed" to seed) }
        return seed
    }

    @Synchronized
    override fun loadChunk(position: ChunkPosition): ChunkData? = read(getPath(position)) { nbt, path ->
        val unknown: MutableSet<String> = mutableSetOf()
        val data = chunks.deserialize(nbt) { unknown += it }

        if (unknown.isNotEmpty()) {
            Log.log(LogMessageType.OTHER, LogLevels.WARN) { "Chunk $position contains blocks that do not exist in ${session.version}: $unknown" }
            backup(path)
        }
        return@read data
    }

    @Synchronized
    override fun unloadChunk(chunk: Chunk): Boolean {
        synchronized(changed) { changed.remove(chunk.position) } ?: return true
        return save(chunk)
    }

    @Synchronized
    override fun loadPlayer(player: LocalPlayerEntity) = read(playerPath) { nbt, _ -> this.player.deserialize(nbt, player); true } ?: false

    @Synchronized
    override fun save(player: LocalPlayerEntity) {
        val chunks = synchronized(changed) { changed.values.toList().also { changed.clear() } }
        for (chunk in chunks) {
            save(chunk)
        }
        write(playerPath) { this.player.serialize(player) }
    }

    private fun save(chunk: Chunk): Boolean {
        if (write(getPath(chunk.position)) { chunks.serialize(chunk) }) return true

        synchronized(changed) { changed.putIfAbsent(chunk.position, chunk) } // try again next time
        return false
    }

    private fun write(path: Path, nbt: () -> Map<String, Any>): Boolean {
        try {
            NbtFile.write(path, nbt.invoke())
            return true
        } catch (error: Exception) {
            Log.log(LogMessageType.OTHER, LogLevels.WARN) { "Can not save $path: $error" }
            return false
        }
    }

    private fun <T> read(path: Path, reader: (Map<String, Any>, Path) -> T): T? {
        if (!Files.exists(path)) return null
        try {
            return reader.invoke(NbtFile.read(path), path)
        } catch (error: Exception) {
            Log.log(LogMessageType.OTHER, LogLevels.WARN) { "Can not load $path: $error" }
            backup(path)
            return null
        }
    }

    /**
     * Keeps a copy of a file that could not be read completely, because the next save replaces it
     */
    private fun backup(path: Path) {
        val backup = path.resolveSibling("${path.fileName}.bak")
        if (Files.exists(backup)) return
        Files.copy(path, backup, StandardCopyOption.COPY_ATTRIBUTES)
    }
}
