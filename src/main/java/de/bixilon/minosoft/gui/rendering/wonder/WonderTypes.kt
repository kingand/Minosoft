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

import de.bixilon.minosoft.gui.rendering.wonder.types.*

/**
 * All surprises that can happen while playing.
 * @param superpowers The wonder changes the player physics. Servers would see that as cheating, so it is only used in local worlds
 */
enum class WonderTypes(
    val theme: WonderThemes,
    val superpowers: Boolean = false,
    val create: (WonderStage) -> Wonder,
) {
    RAINBOW(WonderThemes.MAGIC, create = ::RainbowWonder),
    UNICORN(WonderThemes.MAGIC, create = ::UnicornWonder),
    BUTTERFLIES(WonderThemes.MAGIC, create = ::ButterflyWonder),
    PIGS(WonderThemes.MAGIC, create = ::PigWonder),

    DINOSAUR(WonderThemes.ADVENTURE, create = ::DinosaurWonder),
    DRAGON(WonderThemes.ADVENTURE, create = ::DragonWonder),
    CHEETAH(WonderThemes.ADVENTURE, create = ::CheetahWonder),
    SUPERHERO(WonderThemes.ADVENTURE, superpowers = true, create = ::SuperheroWonder),
    ;

    companion object {
        val VALUES = values()
    }
}
