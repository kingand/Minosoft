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

package de.bixilon.minosoft.input.interaction

import de.bixilon.minosoft.data.container.stack.ItemStack
import de.bixilon.minosoft.data.registries.identified.Namespaces.minecraft
import de.bixilon.minosoft.input.interaction.InteractionTestUtil.createSession
import de.bixilon.minosoft.protocol.network.session.play.PlaySession
import org.testng.Assert.assertEquals
import org.testng.annotations.Test

@Test(groups = ["input"])
class ItemPickHandlerTest {
    private val names = listOf("stone", "dirt", "oak_planks", "red_wool", "blue_wool", "lime_wool", "pink_wool", "white_wool", "black_wool")

    private fun PlaySession.pick(name: String) = camera.interactions.pick.pick(ItemStack(registries.item[minecraft(name)]!!))
    private val PlaySession.hotbar get() = (0 until 9).map { player.items.inventory.getHotbarSlot(it)?.item?.identifier?.path }

    fun `first one goes to the selected slot`() {
        val session = createSession()
        session.pick("stone")
        assertEquals(session.hotbar[0], "stone")
        assertEquals(session.player.items.hotbar, 0)
    }

    fun `uses empty slots`() {
        val session = createSession()
        names.forEach { session.pick(it) }
        assertEquals(session.hotbar, names)
        assertEquals(session.player.items.hotbar, 8)
    }

    fun `selects existing one`() {
        val session = createSession()
        names.take(3).forEach { session.pick(it) }
        session.pick("dirt")
        assertEquals(session.hotbar.filterNotNull(), names.take(3))
        assertEquals(session.player.items.hotbar, 1)
    }

    fun `replaces the selected one if full`() {
        val session = createSession()
        names.forEach { session.pick(it) }
        session.pick("dirt")
        session.pick("glass")
        assertEquals(session.hotbar, names.toMutableList().apply { this[1] = "glass" })
    }
}
