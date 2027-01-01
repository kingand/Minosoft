/*
 * Minosoft
 * Copyright (C) 2020-2025 Moritz Zwerger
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

import de.bixilon.kmath.vec.vec3.d.Vec3d
import de.bixilon.minosoft.gui.rendering.wonder.TestWonderStage.Companion.GROUND
import de.bixilon.minosoft.gui.rendering.wonder.WonderPlaces.canSee
import de.bixilon.minosoft.gui.rendering.wonder.WonderPlaces.findPlace
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas
import de.bixilon.minosoft.gui.rendering.wonder.types.UnicornWonder
import de.bixilon.minosoft.gui.rendering.wonder.types.VisitorWonder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs

class WonderPlacesTest {
    private val stage = TestWonderStage().apply { heading = 0.0f }

    private fun ahead(distance: Double, y: Double = GROUND) = Vec3d(stage.player.x, y, stage.player.z + distance)

    @Test
    fun `flat ground is visible`() {
        assertTrue(stage.canSee(ahead(20.0), 0.8))
    }

    @Test
    fun `hill in between`() {
        stage.ground = { _, z -> if (abs(z - stage.player.z - 10.0) < 2.0) GROUND + 5.0 else GROUND }
        assertFalse(stage.canSee(ahead(20.0), 0.8))
        assertTrue(stage.canSee(ahead(5.0), 0.8))
    }

    @Test
    fun `behind the edge of a mountain`() {
        stage.ground = { _, z -> if (z - stage.player.z > 4.0) GROUND - 15.0 else GROUND }
        assertFalse(stage.canSee(ahead(12.0, GROUND - 15.0), 0.8))
    }

    @Test
    fun `visible places are preferred`() {
        // the left side is below the edge of a cliff
        stage.ground = { x, z -> if (x < stage.player.x && z - stage.player.z > 5.0) GROUND - 30.0 else GROUND }
        repeat(20) { assertEquals(GROUND, stage.findPlace(22.0, 0.7f, 0.8).y) }
    }

    @Test
    fun `creatures climb up until they are visible`() {
        // small plateau with a steep slope around it
        stage.ground = { x, z -> GROUND - maxOf(0.0, WonderMath.distance(Vec3d(x, GROUND, z), stage.player) - 5.0) * 2.0 }
        val wonder = UnicornWonder(stage)
        for (step in 0 until 600) {
            if (wonder.phase == VisitorWonder.Phases.VISIT) break
            wonder.update(0.05f)
        }
        assertEquals(VisitorWonder.Phases.VISIT, wonder.phase)
        var height = Double.NEGATIVE_INFINITY
        wonder.draw(WonderCanvas(stage.player, { 1.0f }) { positions, _ -> for (index in 0 until 4) height = maxOf(height, positions[index * 3 + 1].toDouble()) })
        assertTrue(height > 0.0, "Highest point is $height")
    }
}
