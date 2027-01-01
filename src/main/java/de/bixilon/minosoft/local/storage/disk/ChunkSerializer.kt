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

import de.bixilon.kutil.concurrent.lock.LockUtil.acquired
import de.bixilon.kutil.json.JsonObject
import de.bixilon.kutil.primitive.IntUtil.toInt
import de.bixilon.minosoft.data.registries.blocks.state.BlockState
import de.bixilon.minosoft.data.registries.registries.Registries
import de.bixilon.minosoft.data.world.chunk.ChunkSection
import de.bixilon.minosoft.data.world.chunk.ChunkSize
import de.bixilon.minosoft.data.world.chunk.chunk.Chunk
import de.bixilon.minosoft.data.world.chunk.chunk.ChunkData
import de.bixilon.minosoft.data.world.positions.InChunkPosition
import de.bixilon.minosoft.data.world.positions.InSectionPosition
import de.bixilon.minosoft.gui.rendering.util.VecUtil.sectionHeight
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap

/**
 * Stores all blocks and block entities of a chunk. Each section has its own palette, 0 is always air.
 */
class ChunkSerializer(
    private val registries: Registries,
    private val minSection: Int,
    private val sections: Int,
) {

    fun serialize(chunk: Chunk): JsonObject = chunk.lock.acquired {
        val sections: MutableList<JsonObject> = mutableListOf()
        val entities: MutableList<JsonObject> = mutableListOf()

        chunk.sections.forEach { section ->
            if (section.blocks.isEmpty) return@forEach
            sections += section.serialize()
            section.serializeEntities(entities)
        }

        return@acquired mapOf("sections" to sections, "entities" to entities)
    }

    private fun ChunkSection.serialize(): JsonObject {
        val palette: LinkedHashMap<BlockState, Int> = linkedMapOf()
        val data = IntArray(ChunkSize.BLOCKS_PER_SECTION)

        for (index in data.indices) {
            val state = blocks[InSectionPosition(index)] ?: continue
            data[index] = palette.getOrPut(state) { palette.size + 1 }
        }

        return mapOf("y" to height, "palette" to palette.keys.map { BlockStateCodec.encode(it) }, "blocks" to data)
    }

    private fun ChunkSection.serializeEntities(entities: MutableList<JsonObject>) {
        if (blocks.entityCount == 0) return

        for (index in 0 until ChunkSize.BLOCKS_PER_SECTION) {
            val position = InSectionPosition(index)
            val nbt = this.entities[position]?.toNbt() ?: continue
            if (nbt.isEmpty()) continue

            entities += mapOf("x" to position.x, "y" to height * ChunkSize.SECTION_HEIGHT_Y + position.y, "z" to position.z, "nbt" to nbt)
        }
    }

    /**
     * @param unknown called with every block that does not exist in this version. It is replaced with air.
     */
    fun deserialize(nbt: JsonObject, unknown: (String) -> Unit): ChunkData {
        val blocks: Array<Array<BlockState?>?> = arrayOfNulls(sections)
        for (section in nbt.compounds("sections")) {
            val index = section["y"].toInt() - minSection
            if (index !in blocks.indices) continue

            blocks[index] = deserializeSection(section, unknown)
        }

        val entities: Int2ObjectOpenHashMap<JsonObject> = Int2ObjectOpenHashMap()
        for (entity in nbt.compounds("entities")) {
            val y = entity["y"].toInt()
            if (y.sectionHeight - minSection !in blocks.indices) continue

            entities.put(InChunkPosition(entity["x"].toInt(), y, entity["z"].toInt()).raw, entity.compound("nbt"))
        }

        return ChunkData(blocks = blocks, entities = entities)
    }

    private fun deserializeSection(section: JsonObject, unknown: (String) -> Unit): Array<BlockState?> {
        val palette = (section["palette"] as List<*>).map { name ->
            val name = name.toString()
            BlockStateCodec.decode(name, registries).also { if (it == null) unknown.invoke(name) }
        }
        val data = section["blocks"] as IntArray
        require(data.size == ChunkSize.BLOCKS_PER_SECTION) { "Invalid section size: ${data.size}" }

        return Array(data.size) { if (data[it] == 0) null else palette[data[it] - 1] }
    }

    @Suppress("UNCHECKED_CAST")
    private fun JsonObject.compounds(key: String) = this[key] as List<JsonObject>

    @Suppress("UNCHECKED_CAST")
    private fun JsonObject.compound(key: String) = this[key] as JsonObject
}
