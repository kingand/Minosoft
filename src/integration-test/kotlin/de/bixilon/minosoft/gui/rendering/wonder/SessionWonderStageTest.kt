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

import de.bixilon.kutil.reflection.ReflectionUtil.forceSet
import de.bixilon.minosoft.data.registries.identified.Namespaces.minecraft
import de.bixilon.minosoft.data.world.positions.BlockPosition
import de.bixilon.minosoft.gui.rendering.RenderContext
import de.bixilon.minosoft.protocol.network.session.play.PlaySession
import de.bixilon.minosoft.protocol.network.session.play.SessionTestUtil.createSession
import de.bixilon.minosoft.test.ITUtil.allocate
import org.testng.Assert.assertEquals
import org.testng.Assert.assertNull
import org.testng.annotations.Test

@Test(groups = ["world"])
class SessionWonderStageTest {

    private fun ground(y: Double, vararg blocks: Pair<Int, String>): Double? {
        val session = createSession(1)
        for ((height, name) in blocks) session.world[BlockPosition(2, height, 2)] = session.registries.block[minecraft(name)]!!.states.default
        return session.stage().getGround(2.5, 2.5, y)
    }

    private fun PlaySession.stage(): SessionWonderStage {
        val context = RenderContext::class.java.allocate()
        context::session.forceSet(this)
        return SessionWonderStage(context)
    }

    fun `flat ground`() = assertEquals(ground(11.0, 10 to "stone"), 11.0)

    fun `downhill`() = assertEquals(ground(30.0, 10 to "stone"), 11.0)

    fun `inside of a hill`() = assertEquals(ground(10.0, *(5..20).map { it to "stone" }.toTypedArray()), 21.0)

    fun `below a tree`() = assertEquals(ground(13.0, 10 to "stone", 14 to "oak_leaves", 15 to "oak_log"), 11.0)

    fun `on water`() = assertEquals(ground(11.0, 9 to "stone", 10 to "water"), 11.0)

    fun `no ground`() = assertNull(ground(11.0))
}
