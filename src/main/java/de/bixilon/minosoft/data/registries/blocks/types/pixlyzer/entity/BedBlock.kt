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

package de.bixilon.minosoft.data.registries.blocks.types.pixlyzer.entity

import de.bixilon.minosoft.data.entities.block.BedBlockEntity
import de.bixilon.minosoft.data.entities.block.BlockEntity
import de.bixilon.minosoft.data.registries.blocks.factory.PixLyzerBlockFactory
import de.bixilon.minosoft.data.registries.blocks.handler.entity.landing.BouncingHandler
import de.bixilon.minosoft.data.registries.blocks.properties.BedParts
import de.bixilon.minosoft.data.registries.blocks.properties.BlockProperties
import de.bixilon.minosoft.data.registries.blocks.state.BlockState
import de.bixilon.minosoft.data.registries.blocks.types.properties.size.MultiSizeBlock
import de.bixilon.minosoft.data.registries.identified.ResourceLocation
import de.bixilon.minosoft.data.registries.registries.Registries
import de.bixilon.minosoft.data.world.positions.BlockPosition
import de.bixilon.minosoft.protocol.network.session.play.PlaySession

open class BedBlock(identifier: ResourceLocation, registries: Registries, data: Map<String, Any>) : PixLyzerBlockWithEntity<BedBlockEntity>(identifier, registries, data), BouncingHandler, MultiSizeBlock {
    override val bounceStrength: Double get() = 0.66f.toDouble()

    override fun getOther(session: PlaySession, position: BlockPosition, state: BlockState): BlockPosition {
        val facing = state[BlockProperties.FACING]
        return position + if (state[BlockProperties.BED_PART] == BedParts.HEAD) facing.inverted else facing
    }

    override fun onPlace(session: PlaySession, position: BlockPosition, state: BlockState, entity: BlockEntity?) {
        val other = if (state[BlockProperties.BED_PART] == BedParts.HEAD) BedParts.FOOT else BedParts.HEAD
        session.world[getOther(session, position, state)] = state.withProperties(BlockProperties.BED_PART to other)
    }

    override fun onBreak(session: PlaySession, position: BlockPosition, state: BlockState, entity: BlockEntity?) {
        val other = getOther(session, position, state)
        if (session.world[other]?.block !== this) return
        session.world[other] = null
    }

    companion object : PixLyzerBlockFactory<BedBlock> {

        override fun build(identifier: ResourceLocation, registries: Registries, data: Map<String, Any>): BedBlock {
            return BedBlock(identifier, registries, data)
        }
    }
}

