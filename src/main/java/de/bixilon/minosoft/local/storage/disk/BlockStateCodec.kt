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

import de.bixilon.minosoft.data.registries.blocks.state.BlockState
import de.bixilon.minosoft.data.registries.identified.ResourceLocation
import de.bixilon.minosoft.data.registries.registries.Registries

/**
 * Converts block states to text (e.g. `minecraft:oak_door[half=upper,open=true]`).
 * Numeric ids change between versions, names mostly do not.
 */
object BlockStateCodec {

    private fun encode(value: Any) = when (value) {
        is Enum<*> -> value.name.lowercase()
        else -> value.toString()
    }

    fun encode(state: BlockState): String {
        val identifier = state.block.identifier.toString()
        if (state.properties.isEmpty()) return identifier

        return state.properties.map { (property, value) -> "${property.name}=${encode(value)}" }.sorted().joinToString(",", "$identifier[", "]")
    }

    /**
     * @return null if the block does not exist in this version
     */
    fun decode(text: String, registries: Registries): BlockState? {
        val block = registries.block[ResourceLocation.of(text.substringBefore('['))] ?: return null

        return block.states.find { encode(it) == text } ?: block.states.default
    }
}
