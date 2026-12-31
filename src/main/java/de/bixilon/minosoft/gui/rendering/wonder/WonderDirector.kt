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

import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas

/**
 * Runs the show: at most one wonder at a time, with a break after each of them.
 */
class WonderDirector(
    private val stage: WonderStage,
    private val schedule: WonderSchedule,
) {
    private var wonder: Wonder? = null
    var active: WonderTypes? = null
        private set

    fun update(delta: Float) {
        stage.sparkles.update(delta)

        wonder?.let {
            it.update(delta)
            if (it.done) stop()
            return
        }

        if (!schedule.update(delta)) return
        if (!stage.isReady()) return schedule.postpone()
        start(schedule.next())
    }

    private fun start(type: WonderTypes) {
        active = type
        wonder = type.create(stage)
    }

    /** Starts the next wonder now, unless there is already one. */
    fun summon() {
        if (wonder != null || !stage.isReady()) return
        start(schedule.next())
    }

    fun stop() {
        val wonder = this.wonder ?: return
        this.wonder = null
        this.active = null
        wonder.end()
        schedule.rest()
    }

    fun draw(canvas: WonderCanvas) {
        wonder?.draw(canvas)
        stage.sparkles.draw(canvas)
    }
}
