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

import de.bixilon.minosoft.data.registries.identified.Namespaces.minecraft
import de.bixilon.minosoft.protocol.network.session.play.SessionTestUtil.createSession
import org.testng.Assert.*
import org.testng.annotations.Test

@Test(groups = ["gui"])
class BlockMenuTest {
    private val blocks by lazy { BlockMenu.collect(createSession()) }

    private fun create() = BlockMenu(blocks, 9, 6)
    private val BlockMenu.visible get() = (0 until columns * rows).mapNotNull { this[it]?.item?.identifier?.path }

    private fun has(name: String) = blocks.any { it.stack.item.identifier == minecraft(name) }

    fun `lists blocks`() {
        for (name in listOf("stone", "oak_planks", "red_wool", "oak_door", "red_bed", "chest")) {
            assertTrue(has(name), name)
        }
    }

    fun `no items, invisible or incomplete blocks`() {
        for (name in listOf("air", "barrier", "diamond", "wheat_seeds", "redstone", "pitcher_plant", "small_dripleaf", "copper_door")) {
            assertFalse(has(name), name)
        }
    }

    fun `custom filter`() {
        val blocks = BlockMenu.collect(createSession()) { it.identifier == minecraft("stone") }
        assertEquals(blocks.map { it.stack.item.identifier }, listOf(minecraft("stone")))
    }

    fun `starts at the top`() {
        val menu = create()
        assertEquals(menu.row, 0)
        assertSame(menu[0], blocks[0].stack)
        assertSame(menu[53], blocks[53].stack)
        assertNull(menu[-1])
        assertNull(menu[54])
    }

    fun `scroll down`() {
        val menu = create()
        menu.row = 2
        assertSame(menu[0], blocks[18].stack)
    }

    fun `scroll too far`() {
        val menu = create()
        menu.row = 10000
        assertEquals(menu.row, menu.maxRow)
        assertTrue(blocks.last().stack.item.identifier.path in menu.visible)
        menu.row = -3
        assertEquals(menu.row, 0)
    }

    fun `search one word`() {
        val menu = create()
        menu.row = 5
        menu.search = "Wool"
        assertEquals(menu.size, 16)
        assertEquals(menu.row, 0)
        assertEquals(menu.maxRow, 0)
        assertTrue(menu.visible.all { it.endsWith("_wool") })
        assertNull(menu[16])
    }

    fun `search multiple words in any order`() {
        val menu = create()
        menu.search = "door  spruce trap"
        assertEquals(menu.visible, listOf("spruce_trapdoor"))
    }

    fun `search nothing found`() {
        val menu = create()
        menu.search = "unicorn"
        assertEquals(menu.size, 0)
        assertEquals(menu.maxRow, 0)
        assertNull(menu[0])
    }

    fun `clear search`() {
        val menu = create()
        menu.search = "wool"
        menu.search = ""
        assertEquals(menu.size, blocks.size)
    }
}
