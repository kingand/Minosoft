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

package de.bixilon.minosoft.gui.rendering.gui.mesh

import de.bixilon.kmath.vec.vec2.f.Vec2f
import de.bixilon.minosoft.data.text.formatting.color.ChatColors
import de.bixilon.minosoft.gui.rendering.gui.test.GuiRenderTestUtil
import de.bixilon.minosoft.util.collections.floats.FloatListUtil
import de.bixilon.minosoft.util.collections.ints.IntListUtil
import org.testng.Assert.assertEquals
import org.testng.annotations.Test

@Test(groups = ["gui"])
class GuiMeshBuilderTest {
    private val context = GuiRenderTestUtil.create().context
    private val data = FloatListUtil.direct(16)
    private val index = IntListUtil.direct(16)

    private fun assertIndices(quads: Int) {
        val builder = GuiMeshBuilder(context, Vec2f(100, 100), data, index)
        for (i in 0 until quads) {
            builder.addQuad(Vec2f(i, 0), Vec2f(i + 1, 1), ChatColors.WHITE, null)
        }
        builder.fixIndex()
        val vertices = data.size / GuiMeshBuilder.GUIMeshStruct.floats
        assertEquals(vertices, quads * 4)
        assertEquals(index.size, quads * builder.primitive.vertices * if (builder.primitive.vertices == 3) 2 else 1)

        val used = (0 until index.size).map { index[it] }.toSet()
        assertEquals(used, (0 until vertices).toSet()) // never outside the buffer
    }

    fun `only existing vertices are used`() = assertIndices(3)

    fun `reused buffers`() {
        for (quads in listOf(2, 20, 5, 0, 7)) assertIndices(quads)
    }
}
