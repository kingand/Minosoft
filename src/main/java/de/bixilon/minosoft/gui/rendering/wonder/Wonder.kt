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
 * A single surprise. It lives from its creation until [done] is set.
 */
abstract class Wonder(protected val stage: WonderStage) {
    protected var age = 0.0f
        private set
    var done = false
        protected set

    fun update(delta: Float) {
        age += delta
        tick(delta)
    }

    protected abstract fun tick(delta: Float)

    open fun draw(canvas: WonderCanvas) = Unit

    /** Called exactly once, also if the wonder gets aborted */
    open fun end() = Unit
}
