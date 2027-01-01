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
import de.bixilon.kutil.primitive.FloatUtil.rad
import de.bixilon.minosoft.assets.IntegratedAssets
import de.bixilon.minosoft.assets.util.InputStreamUtil.readJson
import de.bixilon.minosoft.data.chat.message.SimpleChatMessage
import de.bixilon.minosoft.data.chat.type.DefaultMessageTypes
import de.bixilon.minosoft.data.entities.StatusEffectInstance
import de.bixilon.minosoft.data.registries.blocks.state.BlockState
import de.bixilon.minosoft.data.registries.blocks.state.BlockStateFlags
import de.bixilon.minosoft.data.registries.blocks.types.wood.LeavesBlock
import de.bixilon.minosoft.data.registries.effects.attributes.AttributeOperations
import de.bixilon.minosoft.data.registries.effects.attributes.MinecraftAttributes
import de.bixilon.minosoft.data.registries.effects.attributes.integrated.IntegratedAttribute
import de.bixilon.minosoft.data.registries.effects.movement.MovementEffect
import de.bixilon.minosoft.data.registries.identified.Namespaces.minosoft
import de.bixilon.minosoft.data.registries.identified.ResourceLocation
import de.bixilon.minosoft.data.text.ChatComponent
import de.bixilon.minosoft.data.world.positions.BlockPosition
import de.bixilon.minosoft.data.world.time.DayPhases
import de.bixilon.minosoft.gui.rendering.RenderContext
import de.bixilon.minosoft.gui.rendering.util.vec.vec3.Vec3dUtil.blockPosition
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.DialogueBook
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.PlayerActionWatcher
import de.bixilon.minosoft.gui.rendering.wonder.draw.Sparkles
import de.bixilon.minosoft.gui.rendering.wonder.types.SuperheroWonder
import de.bixilon.minosoft.local.LocalConnection
import de.bixilon.minosoft.modding.event.events.chat.ChatMessageEvent
import de.bixilon.minosoft.protocol.network.session.play.tick.Ticks.Companion.ticks
import java.util.*
import kotlin.math.floor

class SessionWonderStage(
    private val context: RenderContext,
) : WonderStage {
    private val session = context.session
    override val random = Random()
    override val sparkles = Sparkles(random)
    override val dialogue = DialogueBook(IntegratedAssets.DEFAULT[DIALOGUE].readJson(), random)
    private val watcher = PlayerActionWatcher(session)

    override val player: Vec3d get() = session.player.renderInfo.position
    override val heading: Float get() = -session.player.renderInfo.rotation.yaw.rad
    override val playerVisible: Boolean get() = context.camera.view.view.renderSelf
    override val superpowers: Boolean = session.connection is LocalConnection

    override val night: Boolean get() = session.world.time.phase == DayPhases.NIGHT
    override val raining: Boolean get() = session.world.weather.raining

    @Volatile
    override var rainbow = 0.0f

    @Volatile
    override var rainbowHeading = 0.0f

    @Volatile
    override var superhero = false
    private var isSuperhero = false

    fun init() {
        watcher.init()
        if (!superpowers) return
        // attributes must not be modified while the physics are using them
        session.ticker += { tickSuperhero() }
    }

    private fun tickSuperhero() {
        val superhero = superhero
        if (superhero == isSuperhero) return
        isSuperhero = superhero

        val player = session.player
        if (superhero) {
            player.attributes += SPEED
            player.effects += StatusEffectInstance(MovementEffect.JumpBoost, JUMP_AMPLIFIER, JUMP_DURATION)
            player.abilities = player.abilities.copy(flyingSpeed = player.abilities.flyingSpeed * FLYING_MULTIPLIER)
        } else {
            player.attributes -= SPEED
            player.effects -= MovementEffect.JumpBoost
            player.abilities = player.abilities.copy(flyingSpeed = player.abilities.flyingSpeed / FLYING_MULTIPLIER)
        }
    }

    override fun isReady(): Boolean {
        val dimension = session.world.dimension
        if (!dimension.effects.skyLight || !dimension.effects.daylightCycle) return false

        val position = player.blockPosition
        val chunk = session.world.chunks[position.chunkPosition] ?: return false
        if (chunk.light.heightmap[position.inChunkPosition] > position.y + 1) return false // cave or building

        return getGround(player.x, player.z, player.y) != null
    }

    override fun getGround(x: Double, z: Double, y: Double): Double? {
        val blockX = floor(x).toInt()
        val blockZ = floor(z).toInt()
        val chunk = session.world.chunks[BlockPosition(blockX, 0, blockZ).chunkPosition] ?: return null

        val dimension = session.world.dimension
        fun isGround(y: Int) = chunk[BlockPosition(blockX, y, blockZ).inChunkPosition]?.isGround() == true

        val top = minOf(floor(y).toInt() + STEP_UP, dimension.maxY)
        if (isGround(top)) { // in a hill
            return (top + 1..minOf(top + SEARCH_HEIGHT, dimension.maxY)).find { !isGround(it) }?.toDouble()
        }
        return (top - 1 downTo maxOf(top - SEARCH_DEPTH, dimension.minY)).find { isGround(it) }?.let { it + 1.0 }
    }

    private fun BlockState.isGround(): Boolean {
        if (block is LeavesBlock || block.identifier.path.endsWith("_log")) return false // nobody walks on trees
        return BlockStateFlags.COLLISIONS in flags || BlockStateFlags.FLUID in flags
    }

    /** Brightness of the world, but always a bit magical: Something nobody can see is no surprise */
    fun getLight(position: Vec3d): Float {
        val light = session.world.getLight(position.plus(y = 1.0).blockPosition)
        val color = context.light.map.buffer[light.index]
        return maxOf(color.redf, color.greenf, color.bluef).coerceIn(MIN_LIGHT, 1.0f)
    }

    override fun play(sound: ResourceLocation, position: Vec3d, volume: Float, pitch: Float) {
        session.world.audio?.play(sound, position, volume, pitch)
    }

    private fun show(message: String, type: ResourceLocation) {
        val type = session.registries.messageType[type] ?: return
        session.events.fire(ChatMessageEvent(session, SimpleChatMessage(ChatComponent.of(message), type)))
    }

    /** Short text above the hotbar */
    override fun announce(message: String) = show(message, DefaultMessageTypes.GAME)

    override fun say(speaker: String, line: String) {
        if (!session.profiles.rendering.wonder.dialogue) return
        show("$speaker§f: $line", DefaultMessageTypes.SYSTEM) // chat, stays long enough to read it
    }

    override fun pollActions() = watcher.poll()

    private companion object {
        val DIALOGUE = minosoft("wonder/dialogue.json")

        const val STEP_UP = 3
        const val SEARCH_DEPTH = 48
        const val SEARCH_HEIGHT = 48
        const val MIN_LIGHT = 0.8f

        const val JUMP_AMPLIFIER = 5
        val JUMP_DURATION = (SuperheroWonder.HERO_TIME.toInt() * 20 + 100).ticks
        const val FLYING_MULTIPLIER = 2.5f
        val SPEED = IntegratedAttribute(MinecraftAttributes.MOVEMENT_SPEED, "Superhero speed", "5d1c5b0e-3a55-4c0f-9d3b-6f1f0a7c2b11", 1.2, AttributeOperations.MULTIPLY_TOTAL)
    }
}
