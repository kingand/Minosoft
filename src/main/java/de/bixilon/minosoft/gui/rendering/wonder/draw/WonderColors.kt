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

package de.bixilon.minosoft.gui.rendering.wonder.draw

import de.bixilon.minosoft.data.text.formatting.color.RGBColor
import de.bixilon.minosoft.data.text.formatting.color.RGBColor.Companion.rgb

object WonderColors {
    val RAINBOW = arrayOf("#FF4D5E".rgb(), "#FF9A3D".rgb(), "#FFE14D".rgb(), "#5FE06A".rgb(), "#4DC3FF".rgb(), "#6C7BFF".rgb(), "#C86BFF".rgb())
    val FIRE = arrayOf("#FFF7B0".rgb(), "#FFD23D".rgb(), "#FF8A1F".rgb(), "#E8431A".rgb())

    val WHITE = "#FFFFFF".rgb()
    val BLACK = "#1B1622".rgb()
    val GOLD = "#FFD23D".rgb()
    val PINK = "#FF9AC8".rgb()
    val HEART = "#FF4D7E".rgb()

    fun Array<RGBColor>.at(index: Int) = this[Math.floorMod(index, size)]
}
