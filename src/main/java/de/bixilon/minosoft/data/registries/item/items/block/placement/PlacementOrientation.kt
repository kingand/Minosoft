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
import de.bixilon.minosoft.data.registries.blocks.properties.Attachments
import de.bixilon.minosoft.data.registries.blocks.properties.Halves
import de.bixilon.minosoft.data.registries.blocks.properties.MultipartDirections
import de.bixilon.minosoft.data.registries.blocks.properties.Shapes
import de.bixilon.minosoft.data.registries.blocks.properties.Sides
import de.bixilon.minosoft.data.registries.blocks.properties.VerticalDirections
import de.bixilon.minosoft.data.registries.blocks.state.BlockState
import de.bixilon.minosoft.data.registries.blocks.types.Block
import de.bixilon.minosoft.data.registries.identified.ResourceLocation
import de.bixilon.minosoft.data.world.positions.BlockPosition
import kotlin.math.floor

/**
 * Turns blocks depending on where the player looks and which side was clicked.
 *
 * Most blocks are loaded from data and do not have a class of their own, so the rules use the names of blocks and properties.
 */
object PlacementOrientation {
    /** front points away from the player */
    private val LOOKING = setOf("campfire", "soul_campfire", "decorated_pot", "calibrated_sculk_sensor")
    private val LOOKING_SUFFIX = arrayOf("_stairs", "_door", "_bed", "fence_gate")

    /** attached to the clicked block */
    private val SIDE = setOf("end_rod", "lightning_rod", "amethyst_cluster", "ladder", "tripwire_hook", "skull")
    private val SIDE_SUFFIX = arrayOf("shulker_box", "amethyst_bud", "wall_torch", "wall_sign", "wall_banner", "wall_head", "wall_skull", "wall_fan")

    /** can also face up and down */
    private val VERTICAL = setOf("piston", "sticky_piston", "dispenser", "dropper", "barrel", "command_block", "chain_command_block", "repeating_command_block")

    private val WALL_SUFFIX = setOf("torch", "sign", "banner", "head", "skull", "fan")
    private val LANTERNS = setOf("lantern", "soul_lantern")
    private val CLINGING = setOf("vine", "glow_lichen", "sculk_vein")

    private const val ROTATIONS = 16


    fun orient(block: Block, context: PlacementContext): BlockState {
        return BlockConnections.connect(turn(block, context), context.position) { context[it] }
    }

    private fun turn(block: Block, context: PlacementContext): BlockState {
        val placed = getWallBlock(block, context) ?: block
        val default = placed.states.default
        if (default.properties.isEmpty()) return default

        val wanted: MutableMap<String, Any> = hashMapOf()
        wanted.collect(placed, default.properties.keys.mapTo(hashSetOf()) { it.name }, context)
        if (wanted.isEmpty()) return default

        return closest(placed, default, wanted)
    }

    /**
     * Not every block supports every value (and old versions split them over multiple states), so this never fails
     */
    private fun closest(block: Block, default: BlockState, wanted: Map<String, Any>): BlockState {
        var best = default
        var bestScore = -1

        for (state in block.states) {
            var score = 0
            for ((property, value) in state.properties) {
                val target = wanted[property.name]
                if (target == value) score += 100
                if (target == null && default.properties[property] == value) score++
            }
            if (score > bestScore) {
                best = state
                bestScore = score
            }
        }

        return best
    }

    /**
     * Torches, signs, ... are a different block if they are attached to a wall
     */
    private fun getWallBlock(block: Block, context: PlacementContext): Block? {
        if (context.side.axis == Axes.Y || !context.attachable) return null
        val name = block.identifier.path
        val suffix = name.substringAfterLast('_')
        if (suffix !in WALL_SUFFIX || name.endsWith("hanging_sign")) return null

        return context.session.registries.block[ResourceLocation(block.identifier.namespace, name.removeSuffix(suffix) + "wall_" + suffix)]
    }

    private fun MutableMap<String, Any>.collect(block: Block, properties: Set<String>, context: PlacementContext) {
        val name = block.identifier.path
        val side = context.side

        if ("facing" in properties) this["facing"] = getFacing(name, context)
        if ("axis" in properties) this["axis"] = side.axis
        if ("type" in properties && name.endsWith("_slab")) this["type"] = context.half
        if ("half" in properties && name.endsWith("_stairs")) this["half"] = context.half
        if ("shape" in properties && name.endsWith("rail")) this["shape"] = if (context.horizontalLook.axis == Axes.X) Shapes.EAST_WEST else Shapes.NORTH_SOUTH
        if ("rotation" in properties) this["rotation"] = getRotation(name, context)
        if ("hinge" in properties) this["hinge"] = getHinge(context)
        if ("vertical_direction" in properties) this["vertical_direction"] = if (side == Directions.DOWN) VerticalDirections.DOWN else VerticalDirections.UP
        if (name in LANTERNS) this["hanging"] = side == Directions.DOWN

        if (name.endsWith("trapdoor")) {
            val wall = side.axis != Axes.Y && !context.replaces
            this["facing"] = if (wall) side else context.horizontalLook.inverted
            this["half"] = context.half
        }
        if ("face" in properties) {
            val wall = side.axis != Axes.Y && context.attachable
            this["face"] = if (wall) Attachments.WALL else if (side == Directions.DOWN) Attachments.CEILING else Attachments.FLOOR
            this["facing"] = if (wall) side else context.horizontalLook
        }
        if (name == "bell") {
            val wall = side.axis != Axes.Y && context.attachable
            this["facing"] = if (wall) side.inverted else context.horizontalLook
            this["attachment"] = when {
                wall -> if (context.isSolid(context.position + side) && context.isSolid(context.position + side.inverted)) Attachments.DOUBLE_WALL else Attachments.SINGLE_WALL
                side == Directions.DOWN -> Attachments.CEILING
                else -> Attachments.FLOOR
            }
        }
        if (name in CLINGING) {
            val attached = side.inverted.name.lowercase().takeIf { it in properties } ?: context.horizontalLook.name.lowercase()
            this[attached] = MultipartDirections.SIDE
        }
    }

    private val PlacementContext.half get() = if (upper) Halves.UPPER else Halves.LOWER

    private fun getFacing(name: String, context: PlacementContext): Directions {
        val side = context.side
        val look = context.horizontalLook

        return when {
            name in LOOKING || LOOKING_SUFFIX.any { name.endsWith(it) } -> look
            name == "ladder" -> if (side.axis == Axes.Y || !context.attachable) look.inverted else side
            name in SIDE || SIDE_SUFFIX.any { name.endsWith(it) } -> side
            name in VERTICAL -> context.look.inverted
            name == "observer" -> context.look
            name == "hopper" -> if (side.axis == Axes.Y) Directions.DOWN else side.inverted
            name == "cocoa" -> if (side.axis == Axes.Y) look else side.inverted
            name.endsWith("anvil") -> look.rotateY(1)
            else -> look.inverted
        }
    }

    private fun getRotation(name: String, context: PlacementContext): Int {
        val yaw = if (name.endsWith("_head") || name.endsWith("_skull")) context.yaw else context.yaw + 180.0f
        return floor(yaw * ROTATIONS / 360.0f + 0.5f).toInt().mod(ROTATIONS)
    }

    /**
     * Doors next to each other open like a double door, otherwise the hinge is at the wall or the clicked side
     */
    private fun getHinge(context: PlacementContext): Sides {
        val facing = context.horizontalLook
        val left = context.position + facing.rotateY(-1)
        val right = context.position + facing.rotateY(1)

        val leftDoor = context.isDoor(left)
        val rightDoor = context.isDoor(right)
        if (leftDoor != rightDoor) return if (leftDoor) Sides.RIGHT else Sides.LEFT

        val leftWalls = context.countSolid(left)
        val rightWalls = context.countSolid(right)
        if (leftWalls != rightWalls) return if (rightWalls > leftWalls) Sides.RIGHT else Sides.LEFT

        val clickedRight = when (facing) {
            Directions.NORTH -> context.x > 0.5
            Directions.SOUTH -> context.x < 0.5
            Directions.WEST -> context.z < 0.5
            else -> context.z > 0.5
        }
        return if (clickedRight) Sides.RIGHT else Sides.LEFT
    }

    private fun PlacementContext.isDoor(position: BlockPosition) = this[position]?.block?.identifier?.path?.endsWith("_door") == true
    private fun PlacementContext.countSolid(position: BlockPosition) = (if (isSolid(position)) 1 else 0) + (if (isSolid(position + Directions.UP)) 1 else 0)
}
