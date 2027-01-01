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

package de.bixilon.minosoft.gui.rendering.wonder.dialogue

import de.bixilon.minosoft.data.registries.blocks.state.BlockState
import de.bixilon.minosoft.data.registries.blocks.state.BlockStateFlags
import de.bixilon.minosoft.data.world.chunk.update.WorldUpdateEvent
import de.bixilon.minosoft.data.world.chunk.update.block.SingleBlockUpdate
import de.bixilon.minosoft.modding.event.listener.CallbackEventListener.Companion.listen
import de.bixilon.minosoft.protocol.network.session.play.PlaySession
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.abs

/** Watches what the local player does */
class PlayerActionWatcher(private val session: PlaySession) {
    private val blocks = ConcurrentLinkedQueue<PlayerAction>()
    private var jumping = false
    private var sneaking = false
    private var sprinting = false
    private var flying = false

    fun init() {
        session.events.listen<WorldUpdateEvent> { onUpdate(it.update as? SingleBlockUpdate ?: return@listen) }
    }

    private fun onUpdate(update: SingleBlockUpdate) {
        val player = session.player.physics.position
        val position = update.position
        // blocks out of reach were changed by somebody else
        if (abs(position.x - player.x) > REACH || abs(position.y - player.y) > REACH || abs(position.z - player.z) > REACH) return

        val previous = update.previous
        val state = update.state
        when {
            previous == null && state != null -> add(PlayerAction.Types.BUILD, state)
            previous != null && state == null -> add(PlayerAction.Types.DIG, previous)
        }
    }

    private fun add(type: PlayerAction.Types, state: BlockState) {
        if (BlockStateFlags.FLUID in state.flags) return // flows on its own
        if (blocks.size >= MAX_BLOCKS) blocks.poll()
        blocks += PlayerAction(type, state.block.identifier.path.replace('_', ' '))
    }

    /** Returns everything that happened since the last call */
    fun poll(): List<PlayerAction> {
        val player = session.player
        val actions: MutableList<PlayerAction> = ArrayList(0)

        val flying = player.abilities.flying
        val jumping = player.input.jump && !player.physics.onGround && !flying
        val sneaking = player.isSneaking && !flying
        val sprinting = player.isSprinting

        if (flying && !this.flying) actions += PlayerAction(PlayerAction.Types.FLY)
        if (jumping && !this.jumping) actions += PlayerAction(PlayerAction.Types.JUMP)
        if (sneaking && !this.sneaking) actions += PlayerAction(PlayerAction.Types.SNEAK)
        if (sprinting && !this.sprinting) actions += PlayerAction(PlayerAction.Types.SPRINT)

        this.flying = flying
        this.jumping = jumping
        this.sneaking = sneaking
        this.sprinting = sprinting

        while (true) actions += blocks.poll() ?: break
        return actions
    }

    private companion object {
        const val REACH = 7.0
        const val MAX_BLOCKS = 8
    }
}
