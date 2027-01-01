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

import org.junit.jupiter.api.Assertions.*
import java.util.*
import kotlin.test.Test

class WonderScheduleTest {

    private fun create(seed: Long = 0L, superpowers: Boolean = true) = WonderSchedule(Random(seed), superpowers) { 90.0f..210.0f }

    @Test
    fun `first wonder happens within the first minute`() {
        for (seed in 0L until 50L) {
            assertTrue(create(seed).remaining in WonderSchedule.FIRST_MIN..WonderSchedule.FIRST_MAX)
        }
    }

    @Test
    fun `pause is in the configured range`() {
        val schedule = create()
        for (index in 0 until 50) {
            schedule.rest()
            assertTrue(schedule.remaining in 90.0f..210.0f)
        }
    }

    @Test
    fun `themes take turns`() {
        val schedule = create()
        val themes = List(20) { schedule.next().theme }
        for ((previous, next) in themes.zipWithNext()) {
            assertNotEquals(previous, next)
        }
    }

    @Test
    fun `everything is shown before something repeats`() {
        for (seed in 0L until 50L) {
            val schedule = create(seed)
            assertEquals(WonderTypes.VALUES.toSet(), List(WonderTypes.VALUES.size) { schedule.next() }.toSet())
        }
    }

    @Test
    fun `same wonder is never shown twice in a row within its theme`() {
        for (seed in 0L until 50L) {
            val schedule = create(seed)
            for (types in List(40) { schedule.next() }.groupBy { it.theme }.values) {
                for ((previous, next) in types.zipWithNext()) {
                    assertNotEquals(previous, next)
                }
            }
        }
    }

    @Test
    fun `no superpowers on servers`() {
        val schedule = create(superpowers = false)
        assertTrue(List(50) { schedule.next() }.none { it.superpowers })
    }

    @Test
    fun `requested wonder is next`() {
        val schedule = create()
        schedule.request(WonderTypes.RAINBOW)
        assertTrue(schedule.remaining <= WonderSchedule.REQUEST_DELAY)
        assertEquals(WonderTypes.RAINBOW, schedule.next())
    }
}
