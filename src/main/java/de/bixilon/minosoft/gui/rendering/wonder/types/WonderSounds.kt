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

import de.bixilon.minosoft.data.registries.identified.Namespaces.minecraft

/** Sounds of the original game. Older versions don't have all of them, they stay silent there. */
object WonderSounds {
    val CHIME = minecraft("block.amethyst_block.chime")
    val POWER_UP = minecraft("entity.player.levelup")
    val PICKUP = minecraft("entity.experience_orb.pickup")

    val GALLOP = minecraft("entity.horse.gallop")
    val NEIGH = minecraft("entity.horse.ambient")

    val OINK = minecraft("entity.pig.ambient")
    val TROT = minecraft("entity.pig.step")

    val PAWS = minecraft("entity.wolf.step")
    val PURR = minecraft("entity.cat.purreow")

    val STOMP = minecraft("entity.ravager.step")
    val ROAR = minecraft("entity.ravager.roar")

    val WINGS = minecraft("entity.ender_dragon.flap")
    val TWINKLE = minecraft("entity.firework_rocket.twinkle")
}
