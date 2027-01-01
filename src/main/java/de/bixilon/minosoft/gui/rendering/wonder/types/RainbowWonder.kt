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

package de.bixilon.minosoft.gui.rendering.wonder.types

import de.bixilon.minosoft.gui.rendering.wonder.Wonder
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath.between
import de.bixilon.minosoft.gui.rendering.wonder.WonderStage

/** A giant rainbow slowly appears in the sky */
class RainbowWonder(stage: WonderStage) : Wonder(stage) {

    init {
        stage.rainbowHeading = stage.heading + stage.random.between(-0.4f, 0.4f)
        stage.play(WonderSounds.CHIME, stage.player, 0.6f, 0.8f)
    }

    override fun tick(delta: Float) {
        stage.rainbow = minOf(age / FADE, (DURATION - age) / FADE, 1.0f).coerceAtLeast(0.0f)
        done = age >= DURATION
    }

    override fun end() {
        stage.rainbow = 0.0f
    }

    companion object {
        const val DURATION = 70.0f
        private const val FADE = 6.0f
    }
}
