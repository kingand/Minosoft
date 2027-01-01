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

package de.bixilon.minosoft.data.registries.blocks.types.properties.size

import de.bixilon.minosoft.data.direction.Directions
import de.bixilon.minosoft.data.registries.blocks.properties.BedParts
import de.bixilon.minosoft.data.registries.blocks.properties.BlockProperties
import de.bixilon.minosoft.data.registries.blocks.properties.Halves
import de.bixilon.minosoft.data.registries.blocks.state.BlockState
import de.bixilon.minosoft.data.registries.identified.Namespaces.minecraft
import de.bixilon.minosoft.data.world.positions.BlockPosition
import de.bixilon.minosoft.protocol.network.session.play.PlaySession
import de.bixilon.minosoft.protocol.network.session.play.SessionTestUtil.createSession
import org.testng.Assert.*
import org.testng.annotations.Test

@Test(groups = ["block"])
class MultiSizeBlockTest {
    private val position = BlockPosition(4, 5, 4)

    private fun PlaySession.state(name: String) = registries.block[minecraft(name)]!!.states.default

    private fun PlaySession.place(position: BlockPosition, state: BlockState) {
        world[position] = state
        (state.block as MultiSizeBlock).onPlace(this, position, state, null)
    }

    private fun PlaySession.destroy(position: BlockPosition) {
        val state = world[position]!!
        world[position] = null
        (state.block as MultiSizeBlock).onBreak(this, position, state, null)
    }

    private fun doubleSize(name: String) {
        val session = createSession(1)
        val lower = session.state(name).withProperties(DoubleSizeBlock.HALF to Halves.LOWER)
        val upper = lower.withProperties(DoubleSizeBlock.HALF to Halves.UPPER)
        assertNotEquals(lower, upper)

        session.place(position, lower)
        assertEquals(session.world[position], lower)
        assertEquals(session.world[position + Directions.UP], upper)

        session.destroy(position + Directions.UP)
        assertNull(session.world[position])

        session.place(position, upper)
        assertEquals(session.world[position + Directions.DOWN], lower)
    }

    fun door() = doubleSize("oak_door")
    fun plant() = doubleSize("lilac")
    fun `tall grass`() = doubleSize("tall_grass")

    fun bed() {
        val session = createSession(1)
        val foot = session.state("red_bed").withProperties(BlockProperties.FACING to Directions.EAST, BlockProperties.BED_PART to BedParts.FOOT)
        val head = foot.withProperties(BlockProperties.BED_PART to BedParts.HEAD)

        session.place(position, foot)
        assertEquals(session.world[position], foot)
        assertEquals(session.world[position + Directions.EAST], head)

        session.destroy(position + Directions.EAST)
        assertNull(session.world[position])
    }

    fun `broken bed does not remove other blocks`() {
        val session = createSession(1)
        val bed = session.state("red_bed").withProperties(BlockProperties.FACING to Directions.EAST, BlockProperties.BED_PART to BedParts.FOOT)
        val stone = session.state("stone")
        session.world[position] = bed
        session.world[position + Directions.EAST] = stone

        session.destroy(position)
        assertEquals(session.world[position + Directions.EAST], stone)
    }
}
