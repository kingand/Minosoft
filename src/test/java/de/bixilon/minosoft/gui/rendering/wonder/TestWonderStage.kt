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
import de.bixilon.minosoft.assets.util.InputStreamUtil.readJson
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.DialogueBook
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.PlayerAction
import de.bixilon.minosoft.gui.rendering.wonder.draw.Sparkles
import java.util.*

/** Flat world with a player that stands still, unless it is moved */
class TestWonderStage(seed: Long = 0L, override val superpowers: Boolean = true) : WonderStage {
    override val random = Random(seed)
    override val sparkles = Sparkles(random)
    override val dialogue = DialogueBook(SCRIPTS, random)
    override var player = Vec3d(1000.5, GROUND, -500.5)
    override var heading = 0.3f
    override val playerVisible get() = true
    override var rainbow = 0.0f
    override var rainbowHeading = 0.0f

    var ready = true
    var ground: (x: Double, z: Double) -> Double = { _, _ -> GROUND }
    override var superhero = false
    var announcements = 0

    override var night = false
    override var raining = false
    val actions: MutableList<PlayerAction> = mutableListOf()
    val said: MutableList<String> = mutableListOf()

    override fun isReady() = ready
    override fun getGround(x: Double, z: Double, y: Double): Double? = ground(x, z)
    override fun play(sound: ResourceLocation, position: Vec3d, volume: Float, pitch: Float) = Unit

    override fun announce(message: String) {
        announcements++
    }

    override fun say(speaker: String, line: String) {
        said += line
    }

    override fun pollActions() = actions.toList().also { actions.clear() }

    companion object {
        val SCRIPTS: Map<String, DialogueBook.Script> = TestWonderStage::class.java.getResourceAsStream("/assets/minosoft/wonder/dialogue.json")!!.readJson()
        const val GROUND = 64.0
    }
}
