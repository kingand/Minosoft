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

import de.bixilon.minosoft.camera.target.targets.BlockTarget
import de.bixilon.minosoft.data.direction.Directions
import de.bixilon.minosoft.data.entities.EntityRotation
import de.bixilon.minosoft.data.registries.blocks.state.BlockState
import de.bixilon.minosoft.data.registries.blocks.state.BlockStateFlags
import de.bixilon.minosoft.data.registries.blocks.types.properties.ReplaceableBlock
import de.bixilon.minosoft.data.world.positions.BlockPosition
import de.bixilon.minosoft.protocol.network.session.play.PlaySession
import kotlin.math.abs

/**
 * Where a block gets placed and from which side
 */
class PlacementContext(
    val session: PlaySession,
    val target: BlockTarget,
    rotation: EntityRotation,
) {
    /**
     * The targeted block (e.g. grass) is replaced, nothing is placed next to it
     */
    val replaces = isReplaceable(session, target.blockPosition, target.state)
    val position: BlockPosition = if (replaces) target.blockPosition else target.blockPosition + target.direction

    /**
     * The side that was clicked
     */
    val side: Directions get() = target.direction

    /**
     * The direction the player is looking in
     */
    val look: Directions
    val horizontalLook: Directions
    val yaw = rotation.yaw

    init {
        val front = rotation.front
        horizontalLook = when {
            abs(front.x) > abs(front.z) -> if (front.x > 0.0f) Directions.EAST else Directions.WEST
            else -> if (front.z < 0.0f) Directions.NORTH else Directions.SOUTH
        }
        look = when {
            abs(front.y) <= maxOf(abs(front.x), abs(front.z)) -> horizontalLook
            front.y > 0.0f -> Directions.UP
            else -> Directions.DOWN
        }
    }

    /**
     * There is a block behind the clicked side that something can be attached to
     */
    val attachable: Boolean get() = !replaces || isSolid(position + side.inverted)

    /**
     * Clicked position, relative to the placed block
     */
    val x get() = target.position.x - position.x
    val y get() = target.position.y - position.y
    val z get() = target.position.z - position.z

    /**
     * The clicked position is in the upper half of the placed block
     */
    val upper: Boolean
        get() = when (side) {
            Directions.UP -> false
            Directions.DOWN -> true
            else -> y > 0.5
        }

    operator fun get(position: BlockPosition): BlockState? = session.world[position]

    fun isSolid(position: BlockPosition): Boolean {
        val state = this[position] ?: return false
        return BlockStateFlags.FULL_COLLISION in state.flags
    }

    companion object {

        fun isReplaceable(session: PlaySession, position: BlockPosition, state: BlockState?): Boolean {
            if (state == null) return true
            val block = state.block
            return block is ReplaceableBlock && block.canReplace(session, state, position)
        }
    }
}
