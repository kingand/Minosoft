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

import de.bixilon.minosoft.gui.rendering.wonder.WonderStage
import java.util.*

/** Lets a creature talk about what the player does, without talking all the time */
class Dialogue(
    private val stage: WonderStage,
    private val speaker: String,
) {
    private val cooldowns: MutableMap<DialogueTopics, Float> = EnumMap(DialogueTopics::class.java)
    private var silence = 0.0f

    fun update(delta: Float, actions: List<PlayerAction>) {
        silence += delta
        for (entry in cooldowns) entry.setValue(entry.value - delta)

        if (silence < MIN_SILENCE) return
        for (action in actions) {
            if (trySay(action.type.topic, action.block)) return
        }

        if (silence < IDLE_SILENCE) return
        if (stage.raining && trySay(DialogueTopics.RAIN)) return
        if (stage.night && trySay(DialogueTopics.NIGHT)) return
        trySay(DialogueTopics.IDLE)
    }

    private fun trySay(topic: DialogueTopics, block: String? = null): Boolean {
        if ((cooldowns[topic] ?: 0.0f) > 0.0f) return false
        return say(topic, block)
    }

    fun say(topic: DialogueTopics, block: String? = null): Boolean {
        val line = stage.dialogue.next(speaker, topic) ?: return false
        cooldowns[topic] = COOLDOWN
        silence = 0.0f
        stage.say(stage.dialogue.getName(speaker), line.replace(BLOCK, block ?: "that"))
        return true
    }

    companion object {
        const val BLOCK = "{block}"
        const val MIN_SILENCE = 3.0f
        const val IDLE_SILENCE = 9.0f
        const val COOLDOWN = 10.0f
    }
}
