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
import de.bixilon.minosoft.gui.rendering.wonder.draw.Sparkles
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas
import de.bixilon.minosoft.gui.rendering.wonder.types.DragonWonder
import de.bixilon.minosoft.gui.rendering.wonder.types.PigWonder
import de.bixilon.minosoft.gui.rendering.wonder.types.SuperheroWonder
import de.bixilon.minosoft.gui.rendering.wonder.types.UnicornWonder
import de.bixilon.minosoft.gui.rendering.wonder.types.VisitorWonder
import org.junit.jupiter.api.Assertions.*
import java.util.*
import kotlin.test.Test

class WonderTest {
    private val delta = 0.05f

    private fun canvas(stage: WonderStage, quads: () -> Unit) = WonderCanvas(stage.player, { 1.0f }) { positions, _ ->
        assertTrue(positions.all { it.isFinite() && it in -200.0f..200.0f })
        quads.invoke()
    }

    private fun Wonder.run(seconds: Float, stop: () -> Boolean = { false }) {
        var time = 0.0f
        while (time < seconds && !done && !stop()) {
            update(delta)
            time += delta
        }
    }

    @Test
    fun `every wonder is visible and finishes by itself`() {
        for (type in WonderTypes.VALUES) {
            for (seed in 0L until 5L) {
                val stage = TestWonderStage(seed)
                val wonder = type.create(stage)
                var visible = false
                val canvas = canvas(stage) { visible = true }
                wonder.run(200.0f) {
                    stage.sparkles.update(delta)
                    wonder.draw(canvas)
                    if (stage.rainbow > 0.0f) visible = true
                    assertTrue(stage.sparkles.size <= Sparkles.MAX)
                    false
                }
                wonder.end()
                assertTrue(visible, "$type is not visible")
                assertTrue(wonder.done, "$type does not end")
                assertEquals(0.0f, stage.rainbow)
                assertFalse(stage.superhero)
            }
        }
    }

    @Test
    fun `director shows one wonder at a time with breaks`() {
        val stage = TestWonderStage()
        val director = WonderDirector(stage, WonderSchedule(Random(1), true) { 90.0f..210.0f })
        val seen: MutableList<WonderTypes> = mutableListOf()
        var pause = 0.0f
        var previous: WonderTypes? = null
        for (tick in 0 until (3600 / delta).toInt()) {
            director.update(delta)
            val active = director.active
            if (active == null) {
                pause += delta
            } else if (previous == null) {
                assertTrue(pause >= if (seen.isEmpty()) 29.0f else 89.0f)
                seen += active
                pause = 0.0f
            }
            if (previous != null && active != null) assertSame(previous, active)
            previous = active
        }
        assertEquals(WonderTypes.VALUES.toSet(), seen.toSet())
    }

    @Test
    fun `director waits until the player can see something`() {
        val stage = TestWonderStage().apply { ready = false }
        val director = WonderDirector(stage, WonderSchedule(Random(1), true) { 90.0f..210.0f })
        repeat((300 / delta).toInt()) { director.update(delta); assertNull(director.active) }
        director.summon()
        assertNull(director.active)

        stage.ready = true
        repeat((10 / delta).toInt()) { director.update(delta) }
        assertNotNull(director.active)
    }

    @Test
    fun `touching the star gives superpowers for a limited time`() {
        val stage = TestWonderStage()
        val wonder = SuperheroWonder(stage)
        wonder.run(10.0f) { wonder.phase == SuperheroWonder.Phases.WAITING }
        assertFalse(stage.superhero)

        stage.player += WonderMath.forward(stage.heading) * 7.5
        // the star is slightly off the view direction
        wonder.run(1.0f)
        if (!stage.superhero) {
            for (x in -4..4) for (z in -4..4) {
                if (stage.superhero) break
                val before = stage.player
                stage.player += Vec3d(x, 0, z)
                wonder.update(delta)
                if (!stage.superhero) stage.player = before
            }
        }
        assertTrue(stage.superhero)
        assertEquals(1, stage.announcements)

        wonder.run(SuperheroWonder.HERO_TIME + 1.0f)
        assertTrue(wonder.done)
        wonder.end()
        assertFalse(stage.superhero)
    }

    @Test
    fun `superpowers are removed when the wonder is aborted`() {
        val stage = TestWonderStage()
        var type: WonderTypes?
        val director = WonderDirector(stage, WonderSchedule(Random(1), true) { 0.0f..0.0f })
        do {
            director.stop()
            director.update(delta)
            type = director.active
        } while (type != WonderTypes.SUPERHERO)

        repeat((4 / delta).toInt()) { director.update(delta) }
        search@ for (x in -10..10) for (z in -10..10) {
            val before = stage.player
            stage.player += Vec3d(x, 0, z)
            director.update(delta)
            if (stage.superhero) break@search
            stage.player = before
        }
        assertTrue(stage.superhero)
        director.stop()
        assertFalse(stage.superhero)
    }

    @Test
    fun `unicorn stops in front of the player and leaves again`() {
        val stage = TestWonderStage()
        val wonder = UnicornWonder(stage)
        wonder.run(30.0f) { wonder.phase == VisitorWonder.Phases.VISIT }
        assertEquals(VisitorWonder.Phases.VISIT, wonder.phase)
        wonder.run(40.0f)
        assertTrue(wonder.done)
    }

    @Test
    fun `piglets fly for a moment when greeted`() {
        val stage = TestWonderStage()
        val wonder = PigWonder(stage)
        fun height(): Float {
            var max = 0.0f
            wonder.draw(WonderCanvas(stage.player, { 1.0f }) { positions, _ -> for (index in 0 until 4) max = maxOf(max, positions[index * 3 + 1]) })
            return max
        }
        wonder.run(30.0f) { wonder.phase == VisitorWonder.Phases.VISIT }
        wonder.run(2.0f)
        assertTrue(height() < 2.0f)

        stage.player += WonderMath.forward(stage.heading) * 3.0
        wonder.run(4.0f)
        assertTrue(height() > 2.5f)

        wonder.run(PigWonder.FLY_TIME)
        assertTrue(height() < 2.0f)
    }

    @Test
    fun `dragon comes down and is happy to see the player`() {
        val stage = TestWonderStage()
        val greetings = TestWonderStage.SCRIPTS["dragon"]!!.lines["greet"]!!
        val wonder = DragonWonder(stage)
        var lowest = Float.MAX_VALUE
        val canvas = WonderCanvas(stage.player, { 1.0f }) { positions, _ -> for (index in 0 until 4) lowest = minOf(lowest, positions[index * 3 + 1]) }

        wonder.run(DragonWonder.VISIT_START + 14.0f) { wonder.draw(canvas); false }
        assertTrue(lowest < 3.0f)
        assertTrue(stage.said.none { it in greetings })

        stage.player += WonderMath.forward(WonderMath.heading(stage.player, wonder.position)) * 5.0
        wonder.run(1.0f)
        assertTrue(stage.said.any { it in greetings })
    }
}
