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

package de.bixilon.minosoft.config.profile.profiles.rendering.wonder

import de.bixilon.minosoft.config.profile.delegate.primitive.BooleanDelegate
import de.bixilon.minosoft.config.profile.delegate.primitive.IntDelegate
import de.bixilon.minosoft.config.profile.profiles.rendering.RenderingProfile

class WonderC(profile: RenderingProfile) {

    /**
     * Enables surprises (e.g. unicorns, dragons) that appear from time to time
     */
    var enabled by BooleanDelegate(profile, true)

    /**
     * Lets the creatures talk in the chat. They react to what the player does
     */
    var dialogue by BooleanDelegate(profile, true)

    /**
     * Shortest break between two surprises in seconds
     */
    var minPause by IntDelegate(profile, 90, arrayOf(0..3600))

    /**
     * Longest break between two surprises in seconds
     */
    var maxPause by IntDelegate(profile, 210, arrayOf(0..3600))
}
