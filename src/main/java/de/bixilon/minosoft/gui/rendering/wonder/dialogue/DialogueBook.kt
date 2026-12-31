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

import java.util.*

/**
 * All lines that creatures can say. They are written in advance (see assets/minosoft/wonder/dialogue.json), nothing is generated while playing.
 * Every line of a topic is used before one repeats.
 */
class DialogueBook(
    private val scripts: Map<String, Script>,
    private val random: Random,
) {
    private val bags: MutableMap<Pair<String, DialogueTopics>, ArrayDeque<String>> = HashMap()

    fun getName(speaker: String): String = scripts[speaker]?.name ?: speaker

    fun next(speaker: String, topic: DialogueTopics): String? {
        val lines = scripts[speaker]?.lines?.get(topic.key)
        if (lines.isNullOrEmpty()) return null

        val bag = bags.getOrPut(speaker to topic) { ArrayDeque() }
        if (bag.isEmpty()) bag += lines.shuffled(random)
        return bag.poll()
    }

    /** @param lines [DialogueTopics.key] to everything that can be said about it */
    data class Script(
        val name: String,
        val lines: Map<String, List<String>>,
    )
}
