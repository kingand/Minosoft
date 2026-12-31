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

import de.bixilon.minosoft.gui.rendering.wonder.TestWonderStage.Companion.SCRIPTS
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.Dialogue
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.DialogueBook
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.DialogueTopics
import de.bixilon.minosoft.gui.rendering.wonder.dialogue.PlayerAction
import de.bixilon.minosoft.gui.rendering.wonder.types.UnicornWonder
import de.bixilon.minosoft.gui.rendering.wonder.types.VisitorWonder
import org.junit.jupiter.api.Assertions.*
import java.util.*
import kotlin.test.Test

class DialogueTest {

    private fun lines(speaker: String, topic: DialogueTopics) = SCRIPTS[speaker]!!.lines[topic.key]!!

    @Test
    fun `every creature has something to say about everything`() {
        assertEquals(setOf("unicorn", "pigs", "dinosaur", "dragon", "cheetah"), SCRIPTS.keys)
        for ((speaker, script) in SCRIPTS) {
            assertEquals(DialogueTopics.values().map { it.key }.toSet(), script.lines.keys, speaker)

            for ((topic, lines) in script.lines) {
                assertTrue(lines.size >= 4, "$speaker: $topic")
                assertEquals(lines.size, lines.toSet().size, "$speaker: $topic")
                for (line in lines) {
                    assertTrue(line.length in 1..60, line)
                    if (topic != "build" && topic != "dig") assertFalse(Dialogue.BLOCK in line, line)
                }
            }
        }
    }

    @Test
    fun `no line repeats before all were used`() {
        val book = DialogueBook(SCRIPTS, Random(3))
        val lines = lines("dinosaur", DialogueTopics.JUMP)
        assertEquals(lines.toSet(), List(lines.size) { book.next("dinosaur", DialogueTopics.JUMP) }.toSet())
    }

    @Test
    fun `reacts to the player but not all the time`() {
        val stage = TestWonderStage()
        val dialogue = Dialogue(stage, "unicorn")
        dialogue.update(5.0f, listOf(PlayerAction(PlayerAction.Types.JUMP)))
        assertTrue(stage.said.single() in lines("unicorn", DialogueTopics.JUMP))

        dialogue.update(1.0f, listOf(PlayerAction(PlayerAction.Types.SNEAK)))
        assertEquals(1, stage.said.size)
        dialogue.update(3.0f, listOf(PlayerAction(PlayerAction.Types.JUMP), PlayerAction(PlayerAction.Types.SNEAK)))
        assertEquals(2, stage.said.size)
        assertTrue(stage.said.last() in lines("unicorn", DialogueTopics.SNEAK))
    }

    @Test
    fun `names the block`() {
        val stage = TestWonderStage()
        repeat(20) {
            Dialogue(stage, "dinosaur").update(5.0f, listOf(PlayerAction(PlayerAction.Types.BUILD, "oak planks")))
        }
        assertTrue(stage.said.any { "oak planks" in it })
        assertTrue(stage.said.none { Dialogue.BLOCK in it })
    }

    @Test
    fun `talks about the weather if nothing happens`() {
        val stage = TestWonderStage().apply { raining = true }
        Dialogue(stage, "pigs").update(10.0f, emptyList())
        assertTrue(stage.said.single() in lines("pigs", DialogueTopics.RAIN))
    }

    @Test
    fun `visitor says hello, reacts and says goodbye`() {
        val stage = TestWonderStage()
        val wonder = UnicornWonder(stage)
        while (wonder.phase != VisitorWonder.Phases.VISIT) wonder.update(0.05f)
        assertTrue(stage.said.single() in lines("unicorn", DialogueTopics.HELLO))

        repeat(80) { wonder.update(0.05f) }
        stage.actions += PlayerAction(PlayerAction.Types.FLY)
        wonder.update(0.05f)
        assertTrue(stage.said.last() in lines("unicorn", DialogueTopics.FLY))

        while (!wonder.done) wonder.update(0.05f)
        assertTrue(stage.said.last() in lines("unicorn", DialogueTopics.BYE))
    }
}
