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

import de.bixilon.kmath.vec.vec3.d.Vec3d
import de.bixilon.minosoft.camera.target.targets.BlockTarget
import de.bixilon.minosoft.data.abilities.Gamemodes
import de.bixilon.minosoft.data.container.stack.ItemStack
import de.bixilon.minosoft.data.direction.Directions
import de.bixilon.minosoft.data.direction.Directions.*
import de.bixilon.minosoft.data.entities.EntityRotation
import de.bixilon.minosoft.data.entities.entities.player.Hands
import de.bixilon.minosoft.data.registries.blocks.state.BlockState
import de.bixilon.minosoft.data.registries.identified.Namespaces.minecraft
import de.bixilon.minosoft.data.registries.item.items.block.PlaceableItem
import de.bixilon.minosoft.data.world.positions.BlockPosition
import de.bixilon.minosoft.input.interaction.InteractionResults
import de.bixilon.minosoft.protocol.network.session.play.PlaySession
import de.bixilon.minosoft.protocol.network.session.play.SessionTestUtil.createSession
import de.bixilon.minosoft.test.IT
import org.testng.Assert.*
import org.testng.annotations.Test

@Test(groups = ["block"])
class PlacementOrientationTest {
    private val clicked = BlockPosition(4, 5, 4)

    private fun session() = createSession(1).apply { world[clicked] = state("stone") }
    private fun PlaySession.state(name: String) = registries.block[minecraft(name)]!!.states.default

    private fun yaw(look: Directions) = when (look) {
        SOUTH -> 0.0f
        WEST -> 90.0f
        NORTH -> 180.0f
        else -> -90.0f
    }

    private fun PlaySession.target(side: Directions, x: Double = 0.5, y: Double = 0.5, z: Double = 0.5): BlockTarget {
        val offset = Vec3d(if (side.x == 0) x else maxOf(side.x, 0).toDouble(), if (side.y == 0) y else maxOf(side.y, 0).toDouble(), if (side.z == 0) z else maxOf(side.z, 0).toDouble())
        return BlockTarget(Vec3d(clicked.x + offset.x, clicked.y + offset.y, clicked.z + offset.z), 1.0, side, world[clicked]!!, null, clicked)
    }

    private fun PlaySession.orient(name: String, look: Directions = NORTH, side: Directions = UP, pitch: Float = 20.0f, yaw: Float = yaw(look), x: Double = 0.5, y: Double = 0.5, z: Double = 0.5): BlockState {
        return PlacementOrientation.orient(registries.block[minecraft(name)]!!, PlacementContext(this, target(side, x, y, z), EntityRotation(yaw, pitch)))
    }

    private fun BlockState.value(name: String) = properties.entries.find { it.key.name == name }?.value?.toString()?.lowercase()

    private fun assertFacing(name: String, look: Directions, side: Directions, expected: Directions, pitch: Float = 20.0f) {
        assertEquals(session().orient(name, look, side, pitch).value("facing"), expected.name.lowercase(), "$name look=$look side=$side")
    }

    fun `front points away from the player`() {
        for (name in listOf("oak_stairs", "oak_door", "red_bed", "oak_fence_gate", "campfire")) {
            for (look in Directions.SIDES) assertFacing(name, look, UP, look)
        }
    }

    fun `front points to the player`() {
        for (name in listOf("furnace", "chest", "ender_chest", "carved_pumpkin", "jack_o_lantern", "red_glazed_terracotta", "repeater", "lectern", "loom", "oak_trapdoor")) {
            for (look in Directions.SIDES) assertFacing(name, look, UP, look.inverted)
        }
    }

    fun `attached to the clicked side`() {
        for (name in listOf("end_rod", "shulker_box", "amethyst_cluster", "lightning_rod")) {
            for (side in Directions.VALUES) assertFacing(name, NORTH, side, side)
        }
        for (name in listOf("ladder", "tripwire_hook", "oak_trapdoor", "oak_button", "lever")) {
            for (side in Directions.SIDES) assertFacing(name, NORTH, side, side)
        }
    }

    fun `up and down`() {
        assertFacing("piston", EAST, UP, UP, pitch = 80.0f)
        assertFacing("piston", EAST, UP, DOWN, pitch = -80.0f)
        assertFacing("piston", EAST, UP, WEST)
        assertFacing("observer", EAST, UP, DOWN, pitch = 80.0f)
        assertFacing("barrel", EAST, UP, UP, pitch = 80.0f)
        assertFacing("furnace", EAST, UP, WEST, pitch = 80.0f)
    }

    fun `special blocks`() {
        assertFacing("anvil", NORTH, UP, EAST)
        assertFacing("hopper", NORTH, UP, DOWN)
        assertFacing("hopper", NORTH, DOWN, DOWN)
        assertFacing("hopper", NORTH, EAST, WEST)
        assertFacing("cocoa", NORTH, EAST, WEST)
    }

    fun `logs follow the clicked side`() {
        for (name in listOf("oak_log", "hay_block", "quartz_pillar", "deepslate", "chain")) {
            for (side in Directions.VALUES) assertEquals(session().orient(name, side = side).value("axis"), side.axis.name.lowercase())
        }
    }

    fun `upper and lower half`() {
        for ((name, property) in listOf("oak_slab" to "type", "oak_stairs" to "half", "oak_trapdoor" to "half")) {
            val session = session()
            assertEquals(session.orient(name, side = UP).value(property), "lower")
            assertEquals(session.orient(name, side = DOWN).value(property), "upper")
            assertEquals(session.orient(name, side = EAST, y = 0.2).value(property), "lower")
            assertEquals(session.orient(name, side = EAST, y = 0.8).value(property), "upper")
        }
    }

    fun `tall blocks start with the lower half`() {
        for (name in listOf("oak_door", "lilac")) {
            assertEquals(session().orient(name, side = DOWN).value("half"), "lower")
        }
    }

    fun `torches and signs on walls`() {
        for ((name, wall) in listOf("torch" to "wall_torch", "soul_torch" to "soul_wall_torch", "redstone_torch" to "redstone_wall_torch", "oak_sign" to "oak_wall_sign", "red_banner" to "red_wall_banner", "creeper_head" to "creeper_wall_head", "tube_coral_fan" to "tube_coral_wall_fan")) {
            val session = session()
            assertEquals(session.orient(name, side = UP).block.identifier, minecraft(name))
            for (side in Directions.SIDES) {
                val state = session.orient(name, side = side)
                assertEquals(state.block.identifier, minecraft(wall))
                assertEquals(state.value("facing"), side.name.lowercase())
            }
        }
    }

    fun `torch in grass`() {
        val session = session()
        session.world[clicked] = session.state("grass")
        assertEquals(session.orient("torch", side = EAST).block.identifier, minecraft("torch"))

        session.world[clicked + WEST] = session.state("stone")
        assertEquals(session.orient("torch", side = EAST).block.identifier, minecraft("wall_torch"))
    }

    fun `signs turn in small steps`() {
        val session = session()
        assertEquals(session.orient("oak_sign", yaw = 0.0f).value("rotation"), "8")
        assertEquals(session.orient("oak_sign", yaw = 180.0f).value("rotation"), "0")
        assertEquals(session.orient("oak_sign", yaw = -180.0f).value("rotation"), "0")
        assertEquals(session.orient("oak_sign", yaw = -157.5f).value("rotation"), "1")
        assertEquals(session.orient("creeper_head", yaw = 90.0f).value("rotation"), "4")
    }

    fun `buttons on floor and ceiling`() {
        val session = session()
        assertEquals(session.orient("oak_button", side = UP).value("face"), "floor")
        assertEquals(session.orient("oak_button", side = DOWN).value("face"), "ceiling")
        assertEquals(session.orient("oak_button", side = EAST).value("face"), "wall")
        assertEquals(session.orient("oak_button", EAST, UP).value("facing"), "east")
    }

    fun `hanging blocks`() {
        val session = session()
        assertEquals(session.orient("lantern", side = DOWN).value("hanging"), "true")
        assertEquals(session.orient("lantern", side = UP).value("hanging"), "false")
        assertEquals(session.orient("pointed_dripstone", side = DOWN).value("vertical_direction"), "down")
        assertEquals(session.orient("bell", side = DOWN).value("attachment"), "ceiling")
        assertEquals(session.orient("bell", side = EAST).value("attachment"), "single_wall")
        assertEquals(session.orient("bell", side = EAST).value("facing"), "west")
        session.world[clicked + EAST + EAST] = session.state("stone")
        assertEquals(session.orient("bell", side = EAST).value("attachment"), "double_wall")
    }

    fun vines() {
        val state = session().orient("vine", side = EAST)
        assertEquals(state.value("west"), "side")
        assertEquals(state.value("east"), "none")
        assertEquals(session().orient("vine", NORTH, UP).value("north"), "side")
    }

    fun rails() {
        assertEquals(session().orient("rail", EAST).value("shape"), "east_west")
        assertEquals(session().orient("powered_rail", SOUTH).value("shape"), "north_south")
    }

    fun `door hinge`() {
        val session = session()
        assertEquals(session.orient("oak_door", x = 0.2).value("hinge"), "left")
        assertEquals(session.orient("oak_door", x = 0.8).value("hinge"), "right")

        val position = clicked + UP
        session.world[position + EAST] = session.state("stone")
        assertEquals(session.orient("oak_door", x = 0.2).value("hinge"), "right")

        session.world[position + WEST] = session.state("oak_door")
        session.world[position + EAST] = null
        assertEquals(session.orient("oak_door", x = 0.2).value("hinge"), "right")
    }

    fun `unrelated properties stay the same`() {
        val session = session()
        for (name in listOf("stone", "oak_leaves", "redstone_lamp", "cake", "mangrove_propagule", "oak_fence")) {
            assertSame(session.orient(name, EAST, DOWN), session.state(name))
        }
        val door = session.orient("oak_door", EAST)
        assertEquals(door.value("open"), "false")
        assertEquals(door.value("powered"), "false")
    }

    fun `every block in every direction`() {
        for (registries in listOf(IT.REGISTRIES, IT.REGISTRIES_LEGACY)) {
            val session = session()
            for (block in registries.block) {
                for (side in Directions.VALUES) {
                    for (look in Directions.SIDES) {
                        val state = PlacementOrientation.orient(block, PlacementContext(session, session.target(side), EntityRotation(yaw(look), 0.0f)))
                        assertNotNull(state)
                    }
                }
            }
        }
    }

    private fun PlaySession.place(name: String, look: Directions): InteractionResults {
        player.physics.forceSetRotation(EntityRotation(yaw(look), 20.0f))
        player.additional.gamemode = Gamemodes.CREATIVE
        val item = registries.item[minecraft(name)]!!
        val result = (item as PlaceableItem).place(player, target(UP), Hands.MAIN, ItemStack(item))
        Thread.sleep(50L) // placed async
        return result
    }

    fun `place bed`() {
        val session = session()
        assertEquals(session.place("red_bed", EAST), InteractionResults.SUCCESS)
        assertEquals(session.world[clicked + UP]?.value("part"), "foot")
        assertEquals(session.world[clicked + UP + EAST]?.value("part"), "head")
        assertEquals(session.world[clicked + UP + EAST]?.value("facing"), "east")
    }

    fun `bed does not replace a wall`() {
        val session = session()
        session.world[clicked + UP + EAST] = session.state("stone")
        assertEquals(session.place("red_bed", EAST), InteractionResults.INVALID)
        assertNull(session.world[clicked + UP])
        assertEquals(session.world[clicked + UP + EAST], session.state("stone"))
    }

    fun `door does not replace the ceiling`() {
        val session = session()
        session.world[clicked + UP + UP] = session.state("stone")
        assertEquals(session.place("oak_door", EAST), InteractionResults.INVALID)
        assertNull(session.world[clicked + UP])
    }
}
