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
package de.bixilon.minosoft.gui.rendering.gui.gui.screen.container.inventory.blocks

import de.bixilon.minosoft.data.container.stack.ItemStack
import de.bixilon.minosoft.data.registries.blocks.types.Block
import de.bixilon.minosoft.data.registries.blocks.types.properties.size.DoubleSizeBlock
import de.bixilon.minosoft.data.registries.identified.Namespaces.minecraft
import de.bixilon.minosoft.data.registries.item.items.Item
import de.bixilon.minosoft.data.registries.item.items.block.BlockItem
import de.bixilon.minosoft.data.registries.item.items.block.legacy.PixLyzerBlockItem
import de.bixilon.minosoft.data.registries.item.items.block.legacy.TallBlockItem
import de.bixilon.minosoft.protocol.network.session.play.PlaySession

/**
 * All blocks that can be placed and the part of them that is currently visible
 */
class BlockMenu(
    val blocks: List<Entry>,
    val columns: Int,
    val rows: Int,
) {
    private var matches = blocks

    val size: Int get() = matches.size
    val maxRow: Int get() = maxOf(0, (matches.size + columns - 1) / columns - rows)

    /**
     * First visible row
     */
    var row = 0
        set(value) {
            field = value.coerceIn(0, maxRow)
        }

    var search: String = ""
        set(value) {
            if (field == value) return
            field = value
            val words = value.lowercase().split(' ').filter { it.isNotEmpty() }
            matches = if (words.isEmpty()) blocks else blocks.filter { entry -> words.all { it in entry.name } }
            row = 0
        }

    /**
     * @param slot visible slot, starting at the top left
     */
    operator fun get(slot: Int): ItemStack? {
        if (slot !in 0 until columns * rows) return null
        return matches.getOrNull(row * columns + slot)?.stack
    }

    /**
     * @param name lowercase, only used for searching
     */
    class Entry(val stack: ItemStack, val name: String)

    companion object {
        /**
         * They are invisible, do nothing without a server or can only be placed partly
         */
        private val HIDDEN = setOf("air", "barrier", "light", "structure_void", "structure_block", "jigsaw", "command_block", "chain_command_block", "repeating_command_block", "pitcher_plant").map { minecraft(it) }.toSet()

        private val Item.placedBlock: Block?
            get() = when (this) {
                is BlockItem<*> -> block
                is PixLyzerBlockItem -> block
                else -> null
            }

        private fun Item.isListed(): Boolean {
            val block = placedBlock ?: return false
            if (block.identifier != identifier) return false // seeds, redstone, ...
            if (this is TallBlockItem && block !is DoubleSizeBlock) return false // only the lower half would be placed
            return identifier !in HIDDEN
        }

        /**
         * @param visible filters blocks that can not be drawn
         */
        fun collect(session: PlaySession, visible: (Block) -> Boolean = { true }): List<Entry> {
            val registry = session.registries.item

            return registry
                .filter { it.isListed() && visible(it.placedBlock!!) }
                .sortedBy { registry.getId(it) }
                .map { ItemStack(it) }
                .map { Entry(it, it.getDisplayName(session.language).message.lowercase()) }
        }
    }
}
