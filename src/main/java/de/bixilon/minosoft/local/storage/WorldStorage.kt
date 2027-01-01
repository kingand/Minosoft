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

package de.bixilon.minosoft.local.storage

import de.bixilon.minosoft.data.entities.entities.player.local.LocalPlayerEntity
import de.bixilon.minosoft.data.world.World
import de.bixilon.minosoft.data.world.chunk.chunk.Chunk
import de.bixilon.minosoft.data.world.chunk.chunk.ChunkData
import de.bixilon.minosoft.data.world.positions.ChunkPosition

interface WorldStorage {

    fun load(world: World)

    /**
     * @param seed used if the world is new
     * @return the seed this world was created with
     */
    fun loadSeed(seed: Long): Long = seed

    /**
     * @return the stored blocks, or null if the chunk was never stored and should be generated
     */
    fun loadChunk(position: ChunkPosition): ChunkData? = null

    /**
     * Called before a chunk is removed from the world
     * @return false if the chunk could not be stored and has to stay in the world
     */
    fun unloadChunk(chunk: Chunk): Boolean = true

    /**
     * @return true if the player was restored, false if it is new in this world
     */
    fun loadPlayer(player: LocalPlayerEntity): Boolean = false

    fun save(player: LocalPlayerEntity) = Unit
}
