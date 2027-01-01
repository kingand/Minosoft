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

package de.bixilon.minosoft.data.registries.item.items.block.placement

import de.bixilon.minosoft.data.direction.Directions
import de.bixilon.minosoft.data.direction.Directions.*
import de.bixilon.minosoft.data.registries.blocks.state.BlockState
import de.bixilon.minosoft.data.registries.identified.Namespaces.minecraft
import de.bixilon.minosoft.data.world.positions.BlockPosition
import de.bixilon.minosoft.protocol.network.session.play.SessionTestUtil.createSession
import org.testng.Assert.assertEquals
import org.testng.Assert.assertSame
import org.testng.annotations.Test
import java.util.*

@Test(groups = ["block"])
class BlockConnectionsTest {
    private val center = BlockPosition(4, 5, 4)

    private class Area(version: String? = null) {
        val session = createSession(1, version = version)
        val world = session.world

        fun state(name: String, vararg properties: Pair<String, String>): BlockState {
            val block = session.registries.block[minecraft(name)]!!
            return block.states.filter { state -> properties.all { state.value(it.first) == it.second } }.maxBy { state -> state.properties.count { block.states.default.properties[it.key] == it.value } }
        }

        fun place(position: BlockPosition, state: BlockState?) {
            world[position] = state
            BlockConnections.update(world, position)
        }

        fun place(position: BlockPosition, name: String, vararg properties: Pair<String, String>) = place(position, state(name, *properties))

        /** Connected sides, e.g. `ne` */
        fun sides(position: BlockPosition) = Directions.SIDES.filter { world[position]!!.value(it.name.lowercase()) != "none" }.joinToString("") { it.name.take(1).lowercase() }
        fun value(position: BlockPosition, name: String) = world[position]!!.value(name)
    }

    /** Places the block in the middle and the other one to the east */
    private fun connects(block: String, other: String, vararg properties: Pair<String, String>): Boolean {
        val area = Area()
        area.place(center, block)
        area.place(center + EAST, other, *properties)
        val sides = area.sides(center)

        // other way around
        val second = Area()
        second.place(center + EAST, other, *properties)
        second.place(center, block)
        assertEquals(second.world[center], area.world[center], "$block next to $other depends on the order")

        area.place(center + EAST, null)
        assertEquals(area.sides(center), "", "$block is still connected to the removed $other")
        return sides == "e"
    }

    private fun assertConnects(block: String, vararg others: String) {
        for (other in others) assertEquals(connects(block, other), true, "$block next to $other")
    }

    private fun assertSeparate(block: String, vararg others: String) {
        for (other in others) assertEquals(connects(block, other), false, "$block next to $other")
    }

    fun `fences`() {
        assertConnects("oak_fence", "oak_fence", "birch_fence", "stone", "oak_planks", "glass", "soul_sand")
        assertSeparate("oak_fence", "nether_brick_fence", "glass_pane", "cobblestone_wall", "oak_leaves", "pumpkin", "melon", "shulker_box", "torch", "oak_slab", "chest")
        assertConnects("nether_brick_fence", "nether_brick_fence", "stone")
        assertSeparate("nether_brick_fence", "oak_fence")
    }

    fun `panes`() {
        assertConnects("glass_pane", "glass_pane", "red_stained_glass_pane", "iron_bars", "cobblestone_wall", "glass", "stone")
        assertConnects("iron_bars", "iron_bars", "glass_pane")
        assertSeparate("glass_pane", "oak_fence", "oak_leaves", "oak_fence_gate", "oak_slab")
    }

    fun `walls`() {
        assertConnects("cobblestone_wall", "cobblestone_wall", "brick_wall", "glass_pane", "iron_bars", "stone")
        assertSeparate("cobblestone_wall", "oak_fence", "oak_leaves", "pumpkin", "torch")
    }

    fun `gates only connect at their sides`() {
        for (block in listOf("oak_fence", "cobblestone_wall")) {
            assertEquals(connects(block, "oak_fence_gate", "facing" to "north"), true)
            assertEquals(connects(block, "oak_fence_gate", "facing" to "east"), false)
        }
    }

    fun `back of stairs and double slabs`() {
        for (block in listOf("oak_fence", "glass_pane", "cobblestone_wall")) {
            assertEquals(connects(block, "oak_stairs", "facing" to "west"), true, block)
            assertEquals(connects(block, "oak_stairs", "facing" to "east"), false, block)
            assertEquals(connects(block, "oak_slab", "type" to "double"), true, block)
        }
    }

    fun `all directions`() {
        for (block in listOf("oak_fence", "glass_pane", "cobblestone_wall")) {
            val area = Area()
            area.place(center, block)
            for (direction in Directions.SIDES) area.place(center + direction, block)
            assertEquals(area.sides(center), "nswe")
            for (direction in Directions.SIDES) assertEquals(area.sides(center + direction), direction.inverted.name.take(1).lowercase())
        }
    }

    fun `across chunks`() {
        val area = Area()
        val border = BlockPosition(15, 5, 4)
        area.place(border, "oak_fence")
        area.place(border + EAST, "oak_fence")
        assertEquals(area.sides(border), "e")
        assertEquals(area.sides(border + EAST), "w")
    }

    fun `gate between walls`() {
        val area = Area()
        area.place(center, "oak_fence_gate", "facing" to "north")
        assertEquals(area.value(center, "in_wall"), "false")
        area.place(center + EAST, "cobblestone_wall")
        assertEquals(area.value(center, "in_wall"), "true")
        area.place(center + EAST, null)
        assertEquals(area.value(center, "in_wall"), "false")
    }

    fun `post of a wall`() {
        val area = Area()
        area.place(center, "cobblestone_wall")
        assertEquals(area.value(center, "up"), "side")
        area.place(center + EAST, "cobblestone_wall")
        assertEquals(area.value(center, "up"), "side")
        area.place(center + WEST, "cobblestone_wall")
        assertEquals(area.value(center, "up"), "none") // straight
        assertEquals(area.value(center, "east"), "low")
        area.place(center + UP, "torch")
        assertEquals(area.value(center, "up"), "side")
        area.place(center + UP, null)
        assertEquals(area.value(center, "up"), "none")
        area.place(center + NORTH, "cobblestone_wall")
        assertEquals(area.value(center, "up"), "side") // T
    }

    fun `wall below other blocks`() {
        val area = Area()
        for (direction in listOf(EAST, WEST)) area.place(center + direction, "cobblestone_wall")
        area.place(center, "cobblestone_wall")
        area.place(center + UP, "stone")
        assertEquals(area.value(center, "east"), "tall")
        assertEquals(area.value(center, "west"), "tall")
        assertEquals(area.value(center, "up"), "none")

        area.place(center + UP, "cobblestone_wall")
        assertEquals(area.value(center, "up"), "side")
        assertEquals(area.value(center, "east"), "low")
        for (direction in listOf(EAST, WEST)) area.place(center + UP + direction, "cobblestone_wall")
        assertEquals(area.value(center, "east"), "tall")
        assertEquals(area.value(center, "up"), "none")
    }

    fun `wall below fences and gates`() {
        val area = Area()
        for (direction in listOf(WEST, EAST)) area.place(center + direction, "cobblestone_wall")
        area.place(center, "cobblestone_wall")
        area.place(center + UP, "oak_fence")
        assertEquals(area.value(center, "up"), "side")
        assertEquals(area.value(center, "east"), "low")

        area.place(center + UP, "oak_fence_gate", "facing" to "north", "open" to "false")
        assertEquals(area.value(center, "east"), "tall")
        area.place(center + UP, "oak_fence_gate", "facing" to "north", "open" to "true")
        assertEquals(area.value(center, "east"), "low")
        assertEquals(area.value(center, "up"), "none")
    }

    private fun stairs(facing: Directions, other: Directions, side: Directions, half: String = "lower", vararg more: Pair<Directions, Directions>): String {
        val area = Area()
        area.place(center, "oak_stairs", "facing" to facing.name.lowercase())
        area.place(center + side, "stone_stairs", "facing" to other.name.lowercase(), "half" to half)
        for ((direction, looking) in more) area.place(center + direction, "oak_stairs", "facing" to looking.name.lowercase())
        return area.value(center, "shape")!!
    }

    fun `corners of stairs`() {
        assertEquals(stairs(NORTH, WEST, NORTH), "outer_left")
        assertEquals(stairs(NORTH, EAST, NORTH), "outer_right")
        assertEquals(stairs(NORTH, WEST, SOUTH), "inner_left")
        assertEquals(stairs(NORTH, EAST, SOUTH), "inner_right")
        assertEquals(stairs(EAST, NORTH, EAST), "outer_left")
        assertEquals(stairs(WEST, NORTH, WEST), "outer_right")
    }

    fun `stairs without a corner`() {
        assertEquals(stairs(NORTH, NORTH, NORTH), "straight")
        assertEquals(stairs(NORTH, SOUTH, NORTH), "straight")
        assertEquals(stairs(NORTH, WEST, EAST), "straight")
        assertEquals(stairs(NORTH, WEST, NORTH, half = "upper"), "straight")
        // part of a row
        assertEquals(stairs(NORTH, WEST, NORTH, "lower", EAST to NORTH), "straight")
        assertEquals(stairs(NORTH, WEST, NORTH, "lower", WEST to NORTH), "outer_left")
    }

    fun `stairs are straight again`() {
        val area = Area()
        area.place(center, "oak_stairs", "facing" to "north")
        area.place(center + NORTH, "oak_stairs", "facing" to "west")
        assertEquals(area.value(center, "shape"), "outer_left")
        area.place(center + NORTH, null)
        assertEquals(area.value(center, "shape"), "straight")
    }

    fun `other properties and blocks stay the same`() {
        val area = Area()
        area.place(center, "oak_fence", "waterlogged" to "true")
        area.place(center + EAST, "oak_fence")
        assertEquals(area.value(center, "waterlogged"), "true")

        val chest = area.state("chest", "facing" to "west")
        area.place(center + NORTH, chest)
        assertSame(area.world[center + NORTH], chest)
    }

    fun `order of building does not matter`() {
        val random = Random(1234L)
        val names = listOf("oak_fence", "nether_brick_fence", "glass_pane", "iron_bars", "cobblestone_wall", "brick_wall", "oak_fence_gate", "oak_stairs", "stone_stairs", "stone", "torch", "oak_slab")
        val area = Area()
        val blocks = names.flatMap { name -> area.session.registries.block[minecraft(name)]!!.states.toList().shuffled(random).take(8) }

        val positions = (0 until 5).flatMap { x -> (0 until 5).flatMap { z -> (0 until 3).map { y -> BlockPosition(13 + x, 5 + y, 13 + z) } } }
        for (step in 0 until 2000) {
            area.place(positions[random.nextInt(positions.size)], if (random.nextInt(4) == 0) null else blocks[random.nextInt(blocks.size)])
        }
        for (position in positions) {
            val state = area.world[position] ?: continue
            assertEquals(BlockConnections.connect(state, position) { area.world[it] }, state, "$position")
        }
    }

    fun `old version`() {
        val area = Area("1.12.2")
        for (name in listOf("oak_fence", "glass_pane", "cobblestone_wall", "oak_stairs", "oak_fence_gate")) {
            area.place(center, name)
            area.place(center + EAST, name)
            assertEquals(area.world[center]!!.block, area.state(name).block)
        }
    }

    private companion object {
        fun BlockState.value(name: String) = properties.entries.find { it.key.name == name }?.value?.toString()?.lowercase()
    }
}
