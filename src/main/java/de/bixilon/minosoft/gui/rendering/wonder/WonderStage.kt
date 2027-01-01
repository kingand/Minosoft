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

package de.bixilon.minosoft.gui.rendering.wonder

import de.bixilon.kmath.vec.vec3.d.Vec3d
import de.bixilon.minosoft.data.registries.identified.ResourceLocation
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.DialogueBook
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.PlayerAction
import de.bixilon.minosoft.gui.rendering.wonder.draw.Sparkles
import java.util.*

/**
 * Everything a wonder can see and do. Abstracts the session, so wonders are testable without a world or a gpu.
 */
interface WonderStage {
    val random: Random
    val sparkles: Sparkles
    val dialogue: DialogueBook

    /** Feet position of the player */
    val player: Vec3d

    /** Direction the player is looking at, in radians. See [WonderMath.forward] */
    val heading: Float

    /** The player model is visible (i.e. third person view) */
    val playerVisible: Boolean

    /** If [Wonder]s are allowed to change the player physics */
    val superpowers: Boolean

    val night: Boolean
    val raining: Boolean

    /** Opacity of the rainbow in the sky */
    var rainbow: Float
    var rainbowHeading: Float

    /** Gives the player superpowers */
    var superhero: Boolean

    /** If the player is at a place where a surprise can be seen (e.g. not in a cave) */
    fun isReady(): Boolean

    /** Searches the ground around the given height, null if there is none close */
    fun getGround(x: Double, z: Double, y: Double): Double?

    fun play(sound: ResourceLocation, position: Vec3d, volume: Float = 1.0f, pitch: Float = 1.0f)
    fun announce(message: String)
    fun say(speaker: String, line: String)

    /** Everything the player did since the last call */
    fun pollActions(): List<PlayerAction>
}
