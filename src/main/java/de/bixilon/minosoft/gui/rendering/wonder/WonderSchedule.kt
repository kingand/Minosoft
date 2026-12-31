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

import de.bixilon.minosoft.gui.rendering.wonder.WonderMath.between
import java.util.*

/**
 * Decides when the next wonder happens and which one it is.
 * The themes take turns and all wonders of a theme are shown before one repeats, so everybody gets something and nothing stays hidden.
 */
class WonderSchedule(
    private val random: Random,
    private val superpowers: Boolean,
    private val pause: () -> ClosedFloatingPointRange<Float>,
) {
    private val bags: MutableMap<WonderThemes, ArrayDeque<WonderTypes>> = EnumMap(WonderThemes::class.java)
    private var theme = if (random.nextBoolean()) WonderThemes.MAGIC else WonderThemes.ADVENTURE
    private val last: MutableMap<WonderThemes, WonderTypes> = EnumMap(WonderThemes::class.java)
    private var requested: WonderTypes? = null

    var remaining = random.between(FIRST_MIN, FIRST_MAX)
        private set

    fun update(delta: Float): Boolean {
        remaining -= delta
        return remaining <= 0.0f
    }

    fun postpone() {
        remaining = RETRY
    }

    fun rest() {
        val pause = pause.invoke()
        remaining = random.between(pause.start, pause.endInclusive)
    }

    /** Lets a specific wonder happen soon */
    fun request(type: WonderTypes) {
        requested = type
        remaining = minOf(remaining, REQUEST_DELAY)
    }

    fun next(): WonderTypes {
        requested?.let { requested = null; return it }

        val theme = theme
        this.theme = theme.next()

        val bag = bags.getOrPut(theme) { ArrayDeque() }
        if (bag.isEmpty()) {
            bag += fill(theme)
        }
        return bag.poll().also { last[theme] = it }
    }

    private fun fill(theme: WonderThemes): List<WonderTypes> {
        val types = WonderTypes.VALUES.filter { it.theme == theme && (superpowers || !it.superpowers) }.shuffled(random)
        if (types.size > 1 && types.first() == last[theme]) {
            return types.drop(1) + types.first()
        }
        return types
    }

    companion object {
        const val FIRST_MIN = 30.0f
        const val FIRST_MAX = 60.0f
        const val RETRY = 5.0f
        const val REQUEST_DELAY = 3.0f
    }
}
