/*
 * Minosoft
 * Copyright (C) 2020-2026 Moritz Zwerger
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
import de.bixilon.minosoft.data.entities.block.BlockEntity
import de.bixilon.minosoft.data.registries.blocks.properties.EnumProperty
import de.bixilon.minosoft.data.registries.blocks.properties.Halves
import de.bixilon.minosoft.data.registries.blocks.state.BlockState
import de.bixilon.minosoft.data.world.positions.BlockPosition
import de.bixilon.minosoft.protocol.network.session.play.PlaySession

interface DoubleSizeBlock : MultiSizeBlock {


    fun isTop(state: BlockState, session: PlaySession) = state[HALF] == Halves.UPPER
    fun getTop(state: BlockState, session: PlaySession): BlockState = state.withProperties(HALF to Halves.UPPER)
    fun getBottom(state: BlockState, session: PlaySession): BlockState = state.withProperties(HALF to Halves.LOWER)

    override fun getOther(session: PlaySession, position: BlockPosition, state: BlockState): BlockPosition {
        return position + if (isTop(state, session)) Directions.DOWN else Directions.UP
    }

    override fun onBreak(session: PlaySession, position: BlockPosition, state: BlockState, entity: BlockEntity?) {
        session.world[getOther(session, position, state)] = null
    }

    override fun onPlace(session: PlaySession, position: BlockPosition, state: BlockState, entity: BlockEntity?) {
        val otherState = if (isTop(state, session)) getBottom(state, session) else getTop(state, session)

        session.world[getOther(session, position, state)] = otherState
    }

    companion object {
        val HALF = EnumProperty("half", Halves, Halves.set(Halves.UPPER, Halves.LOWER))
    }
}
