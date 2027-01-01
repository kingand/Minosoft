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

package de.bixilon.minosoft.gui.rendering.wonder

import de.bixilon.kmath.vec.vec3.d.Vec3d
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath.between
import kotlin.math.abs

/**
 * Finds places that the player can see. In the mountains, most places are behind a ridge.
 */
object WonderPlaces {
    private const val EYE_HEIGHT = 1.6
    private const val ATTEMPTS = 8

    /** If no hill is between the player and [height] blocks above the position. Trees are ignored. */
    fun WonderStage.canSee(position: Vec3d, height: Double): Boolean {
        val eyes = player.plus(y = EYE_HEIGHT)
        val way = position.plus(y = height) - eyes
        val steps = WonderMath.distance(player, position).toInt()
        for (step in 1 until steps) {
            val point = eyes + way * (step.toDouble() / steps)
            val ground = getGround(point.x, point.z, point.y) ?: continue
            if (ground > point.y) return false
        }
        return true
    }

    /**
     * Searches a place on the ground in front of the player.
     * If there is no visible one, it is the one that is closest to the height of the player.
     */
    fun WonderStage.findPlace(distance: Double, spread: Float, height: Double): Vec3d {
        var best: Vec3d? = null
        for (attempt in 0 until ATTEMPTS) {
            val spot = player + WonderMath.forward(heading + random.between(-spread, spread)) * distance
            val place = Vec3d(spot.x, getGround(spot.x, spot.z, player.y) ?: player.y, spot.z)
            if (canSee(place, height)) return place
            if (best == null || abs(place.y - player.y) < abs(best.y - player.y)) best = place
        }
        return best!!
    }
}
