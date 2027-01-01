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

import de.bixilon.minosoft.data.Axes
import de.bixilon.minosoft.data.direction.DirectionUtil.rotateY
import de.bixilon.minosoft.data.direction.Directions
import de.bixilon.minosoft.data.registries.blocks.properties.BlockProperties
import de.bixilon.minosoft.data.registries.blocks.properties.MultipartDirections
import de.bixilon.minosoft.data.registries.blocks.state.BlockState
import de.bixilon.minosoft.data.registries.blocks.state.BlockStateFlags
import de.bixilon.minosoft.data.registries.blocks.types.building.StairsBlock
import de.bixilon.minosoft.data.registries.blocks.types.properties.shape.collision.CollidableBlock
import de.bixilon.minosoft.data.registries.blocks.types.wood.LeavesBlock
import de.bixilon.minosoft.data.registries.shapes.aabb.AABB
import de.bixilon.minosoft.data.registries.shapes.aabb.AABBList
import de.bixilon.minosoft.data.world.World
import de.bixilon.minosoft.data.world.positions.BlockPosition

/**
 * Connects fences, panes, walls and stairs with the blocks next to them.
 *
 * Like in [PlacementOrientation], the rules use the names of blocks. Versions before the flattening do not store connections, nothing is changed there.
 */
object BlockConnections {
    /** nothing connects to them, even if they are full blocks */
    private val UNCONNECTABLE = setOf("barrier", "carved_pumpkin", "jack_o_lantern", "melon", "pumpkin")

    /** lower than a full block, but everything connects to them */
    private val SOLID = setOf("soul_sand", "mud")

    /** the post of a wall is visible below them */
    private val ON_POST = setOf("torch", "soul_torch", "redstone_torch", "tripwire")
    private val ON_POST_SUFFIX = arrayOf("_sign", "_banner", "_pressure_plate")

    private const val PIXELS = 16
    private val FULL = 0 until PIXELS

    /** The part in the middle that has to be covered by the block above a wall */
    private val CENTER = 7 until 9

    private val BlockState.name get() = block.identifier.path
    private val BlockState.isPane get() = name.endsWith("glass_pane") || name.endsWith("_bars")
    private val BlockState.isWall get() = name.endsWith("_wall")
    private val BlockState.isFence get() = name.endsWith("_fence")
    private val BlockState.isGate get() = name.endsWith("fence_gate")

    /** Their collision shape is a full block in the data, so it can not be used */
    private val BlockState.isThin get() = isFence || isWall || isGate || name == "piston_head"


    /**
     * Updates the block and everything around it. Must be called after a block was placed or removed.
     */
    fun update(world: World, position: BlockPosition) {
        val queue = ArrayDeque<BlockPosition>()

        fun add(position: BlockPosition) {
            queue += position
            for (direction in Directions.SIDES) queue += position + direction
            queue += position + Directions.DOWN // the shape of a wall depends on the block above
        }

        add(position)
        while (true) {
            val next = queue.removeFirstOrNull() ?: break
            val state = world[next] ?: continue
            if (!canConnect(state)) continue
            if (Directions.SIDES.any { world.chunks[(next + it).chunkPosition] == null }) continue // unknown neighbors

            val connected = connect(state, next) { world[it] }
            if (connected == state) continue
            world[next] = connected
            add(next)
        }
    }

    private fun canConnect(state: BlockState) = state.properties.isNotEmpty() && (state.block is StairsBlock || state.isFence || state.isPane || state.isWall || state.isGate)

    /**
     * @return the state the block has at this position
     */
    fun connect(state: BlockState, position: BlockPosition, world: (BlockPosition) -> BlockState?): BlockState {
        if (!canConnect(state)) return state
        val neighbor = { direction: Directions -> world(position + direction) }

        return when {
            state.block is StairsBlock -> connectStairs(state, neighbor)
            state.isGate -> connectGate(state, neighbor)
            state.isWall -> connectWall(state, neighbor)
            else -> connectSides(state, neighbor)
        }
    }

    private fun connectSides(state: BlockState, neighbor: (Directions) -> BlockState?): BlockState {
        return state.with(Directions.SIDES.associate { it.name.lowercase() to multipart(connects(state, neighbor(it), it)) })
    }

    private fun multipart(connected: Boolean) = if (connected) MultipartDirections.SIDE else MultipartDirections.NONE

    /**
     * @param direction from the block to the neighbor
     */
    private fun connects(state: BlockState, neighbor: BlockState?, direction: Directions): Boolean {
        if (neighbor == null) return false
        if (isSolid(neighbor, direction.inverted)) return true
        val gate = neighbor.isGate && neighbor.gateFacing?.let { it.axis != direction.axis } == true

        return when {
            state.isFence -> gate || (neighbor.isFence && state.isNetherFence == neighbor.isNetherFence)
            state.isWall -> gate || neighbor.isWall || neighbor.isPane
            else -> neighbor.isWall || neighbor.isPane
        }
    }

    /** Wooden fences do not connect to them */
    private val BlockState.isNetherFence get() = name == "nether_brick_fence"

    private fun isSolid(state: BlockState, side: Directions): Boolean {
        val name = state.name
        if (state.block is LeavesBlock || name in UNCONNECTABLE || name.endsWith("shulker_box") || state.isThin) return false
        if (BlockStateFlags.FULL_COLLISION in state.flags || name in SOLID) return true
        return state.covers(side, FULL, FULL)
    }

    private fun connectWall(state: BlockState, neighbor: (Directions) -> BlockState?): BlockState {
        val above = neighbor(Directions.UP)
        // older versions only have one height
        val heights = state.block.states.any { it.value("north") == MultipartDirections.TALL }
        val sides = Directions.SIDES.associateWith {
            when {
                !connects(state, neighbor(it), it) -> MultipartDirections.NONE
                !heights -> MultipartDirections.SIDE
                above?.coversWall(it) == true -> MultipartDirections.TALL
                else -> MultipartDirections.LOW
            }
        }
        val post = if (heights) hasPost(sides, above) else above != null || !isStraight(sides)

        return state.with(sides.mapKeys { it.key.name.lowercase() } + ("up" to multipart(post)))
    }

    private fun isStraight(sides: Map<Directions, MultipartDirections>): Boolean {
        val north = sides[Directions.NORTH] != MultipartDirections.NONE
        val south = sides[Directions.SOUTH] != MultipartDirections.NONE
        val west = sides[Directions.WEST] != MultipartDirections.NONE
        val east = sides[Directions.EAST] != MultipartDirections.NONE
        return north == south && west == east && (north || west)
    }

    private fun hasPost(sides: Map<Directions, MultipartDirections>, above: BlockState?): Boolean {
        if (above != null && above.isWall && above.value("up") == MultipartDirections.SIDE) return true
        if (!isStraight(sides)) return true

        fun tall(a: Directions, b: Directions) = sides[a] == MultipartDirections.TALL && sides[b] == MultipartDirections.TALL
        if (tall(Directions.NORTH, Directions.SOUTH) || tall(Directions.WEST, Directions.EAST)) return false

        if (above == null) return false
        return above.name in ON_POST || ON_POST_SUFFIX.any { above.name.endsWith(it) } || above.coversPost()
    }

    private fun BlockState.coversPost() = if (isThin) !isOpenGate else covers(Directions.DOWN, CENTER, CENTER)
    private val BlockState.gateFacing get() = value("facing") as? Directions
    private val BlockState.isOpenGate get() = getOrNull(BlockProperties.DOOR_OPEN) == true

    private fun BlockState.coversWall(side: Directions): Boolean {
        if (isGate) return !isOpenGate && gateFacing?.axis != side.axis
        if (isThin) return (value(side.name.lowercase()) ?: MultipartDirections.NONE) != MultipartDirections.NONE

        val length = if (side.negative) 0 until CENTER.last + 1 else CENTER.first until PIXELS
        return if (side.axis == Axes.X) covers(Directions.DOWN, length, CENTER) else covers(Directions.DOWN, CENTER, length)
    }

    /** Gates are lower between walls */
    private fun connectGate(state: BlockState, neighbor: (Directions) -> BlockState?): BlockState {
        val facing = state.gateFacing ?: return state
        if (BlockProperties.FENCE_IN_WALL !in state.properties) return state
        val wall = neighbor(facing.rotateY(-1))?.isWall == true || neighbor(facing.rotateY(1))?.isWall == true
        return state.with(mapOf("in_wall" to wall))
    }

    private fun connectStairs(state: BlockState, neighbor: (Directions) -> BlockState?): BlockState {
        if (StairsBlock.SHAPE !in state.properties) return state
        return state.with(mapOf("shape" to getStairsShape(state, neighbor)))
    }

    private fun getStairsShape(state: BlockState, neighbor: (Directions) -> BlockState?): StairsBlock.Shapes {
        val facing = state[StairsBlock.FACING]
        val half = state[StairsBlock.HALF]

        fun stairs(direction: Directions) = neighbor(direction)?.takeIf { it.block is StairsBlock && it[StairsBlock.HALF] == half }?.get(StairsBlock.FACING)

        // A row of stairs is not interrupted by stairs that touch it
        fun turned(direction: Directions, free: (Directions) -> Directions) = stairs(direction)?.takeIf { it.axis != facing.axis && stairs(free(it)) != facing }

        turned(facing) { it.inverted }?.let { return if (it == facing.rotateY(-1)) StairsBlock.Shapes.OUTER_LEFT else StairsBlock.Shapes.OUTER_RIGHT }
        turned(facing.inverted) { it }?.let { return if (it == facing.rotateY(-1)) StairsBlock.Shapes.INNER_LEFT else StairsBlock.Shapes.INNER_RIGHT }
        return StairsBlock.Shapes.STRAIGHT
    }


    private fun BlockState.value(name: String) = properties.entries.find { it.key.name == name }?.value

    private fun BlockState.with(values: Map<String, Any>): BlockState {
        val wanted = properties.mapValues { (property, value) -> values[property.name] ?: value }
        if (wanted == properties) return this
        return block.states.find { it.properties == wanted } ?: this
    }

    /**
     * If the shape touches every pixel of an area on a side of the block
     * @param a x, or z for [Directions.WEST] and [Directions.EAST]
     * @param b y, or z for [Directions.DOWN] and [Directions.UP]
     */
    private fun BlockState.covers(side: Directions, a: IntRange, b: IntRange): Boolean {
        val boxes = when (val shape = (block as? CollidableBlock)?.getCollisionShape(this)) {
            is AABB -> listOf(shape)
            is AABBList -> shape.aabbs.asList()
            else -> return false
        }.filter { it.touches(side) }

        return a.all { pixelA ->
            val first = (pixelA + 0.5) / PIXELS
            b.all { pixelB ->
                val second = (pixelB + 0.5) / PIXELS
                boxes.any { it.contains(side.axis, first, second) }
            }
        }
    }

    private fun AABB.touches(side: Directions) = when (side) {
        Directions.DOWN -> min.y <= 0.0
        Directions.UP -> max.y >= 1.0
        Directions.NORTH -> min.z <= 0.0
        Directions.SOUTH -> max.z >= 1.0
        Directions.WEST -> min.x <= 0.0
        Directions.EAST -> max.x >= 1.0
    }

    private fun AABB.contains(axis: Axes, a: Double, b: Double) = when (axis) {
        Axes.X -> a in min.z..max.z && b in min.y..max.y
        Axes.Y -> a in min.x..max.x && b in min.z..max.z
        Axes.Z -> a in min.x..max.x && b in min.y..max.y
    }
}
