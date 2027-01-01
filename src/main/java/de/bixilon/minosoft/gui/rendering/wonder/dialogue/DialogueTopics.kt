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

package de.bixilon.minosoft.gui.rendering.wonder.dialogue

enum class DialogueTopics {
    /** The creature arrives */
    HELLO,

    /** The player came close */
    GREET,
    BYE,

    JUMP,
    SNEAK,
    SPRINT,
    FLY,
    BUILD,
    DIG,

    NIGHT,
    RAIN,

    /** Nothing happened for a while */
    IDLE,
    ;

    /** Name in the dialogue file */
    val key = name.lowercase()
}
