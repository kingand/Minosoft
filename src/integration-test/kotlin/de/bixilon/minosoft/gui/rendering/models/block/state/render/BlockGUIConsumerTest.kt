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

package de.bixilon.minosoft.gui.rendering.models.block.state.render

import de.bixilon.kmath.vec.vec2.f.Vec2f
import de.bixilon.kmath.vec.vec3.f.Vec3f
import de.bixilon.kutil.cast.CastUtil.unsafeCast
import de.bixilon.kutil.exception.Broken
import de.bixilon.minosoft.gui.rendering.util.vec.vec3.Vec3fUtil.rad
import de.bixilon.minosoft.data.direction.Directions
import de.bixilon.minosoft.data.text.formatting.color.ChatColors
import de.bixilon.minosoft.data.text.formatting.color.RGBAColor
import de.bixilon.minosoft.data.text.formatting.color.RGBColor
import de.bixilon.minosoft.gui.rendering.gui.GUIRenderer
import de.bixilon.minosoft.gui.rendering.gui.mesh.GUIVertexOptions
import de.bixilon.minosoft.gui.rendering.gui.mesh.consumer.GuiVertexConsumer
import de.bixilon.minosoft.gui.rendering.light.ao.AmbientOcclusionUtil
import de.bixilon.minosoft.gui.rendering.models.raw.display.ModelDisplay
import de.bixilon.minosoft.gui.rendering.models.util.CuboidUtil
import de.bixilon.minosoft.gui.rendering.system.base.texture.shader.ShaderTexture
import de.bixilon.minosoft.gui.rendering.system.dummy.texture.DummyTexture
import de.bixilon.minosoft.gui.rendering.util.mesh.uv.array.PackedUVArray
import de.bixilon.minosoft.gui.rendering.util.mesh.uv.array.UnpackedUVArray
import de.bixilon.minosoft.test.ITUtil.allocate
import org.testng.Assert.assertEquals
import org.testng.Assert.assertTrue
import org.testng.annotations.Test

@Test(groups = ["models"])
class BlockGUIConsumerTest {

    private val uv = UnpackedUVArray(floatArrayOf(0f, 0f, 0f, 1f, 1f, 1f, 1f, 0f)).pack()

    private fun create(display: ModelDisplay = ModelDisplay.DEFAULT) = BlockGUIConsumer(GUIRenderer::class.java.allocate(), Vec2f(11, 12), GuiConsumer(), null, display, Vec2f(16))

    private fun BlockGUIConsumer.add(direction: Directions, from: Vec3f = Vec3f(0, 0, 0), to: Vec3f = Vec3f(1, 1, 1), tint: RGBColor = ChatColors.WHITE.rgb()) {
        addQuad(Vec3f.EMPTY, CuboidUtil.positions(direction, from, to), uv, DummyTexture(), 0, tint, AmbientOcclusionUtil.EMPTY)
    }

    private fun BlockGUIConsumer.quads(): List<Pair<FloatArray, RGBAColor>> {
        finish()
        return this.consumer.unsafeCast<GuiConsumer>().quads
    }

    fun `front fills the slot`() {
        val consumer = create()
        consumer.add(Directions.SOUTH)
        val quad = consumer.quads().single().first
        val expected = floatArrayOf(11f, 28f, 11f, 12f, 27f, 12f, 27f, 28f)
        for (index in expected.indices) assertEquals(quad[index], expected[index], 0.01f)
    }

    fun `back is hidden`() {
        val consumer = create()
        consumer.add(Directions.NORTH)
        assertEquals(consumer.quads().size, 0)
    }

    fun `rotated block shows three sides and stays in the slot`() {
        val consumer = create(BLOCK)
        Directions.VALUES.forEach { consumer.add(it) }
        val quads = consumer.quads()
        assertEquals(quads.size, 3)
        val x = quads.flatMap { it.first.filterIndexed { index, _ -> index % 2 == 0 } }
        val y = quads.flatMap { it.first.filterIndexed { index, _ -> index % 2 == 1 } }
        assertTrue(x.min() >= 11.0f && x.max() <= 27.0f)
        assertTrue(y.min() >= 12.0f && y.max() <= 28.0f)
        assertEquals((x.min() + x.max()) / 2.0f, 19.0f, 0.01f)
        assertEquals((y.min() + y.max()) / 2.0f, 20.0f, 0.01f)
    }

    fun `top is visible and the bottom is not`() {
        val top = create(BLOCK).apply { add(Directions.UP) }
        assertEquals(top.quads().size, 1)
        val bottom = create(BLOCK).apply { add(Directions.DOWN) }
        assertEquals(bottom.quads().size, 0)
    }

    fun `near faces are drawn last`() {
        val consumer = create()
        consumer.add(Directions.SOUTH, tint = ChatColors.RED.rgb())
        consumer.add(Directions.SOUTH, to = Vec3f(1.0f, 1.0f, 0.5f), tint = ChatColors.BLUE.rgb())
        assertEquals(consumer.quads().map { it.second.rgb() }, listOf(ChatColors.BLUE.rgb(), ChatColors.RED.rgb()))
    }

    private class GuiConsumer : GuiVertexConsumer {
        val quads: MutableList<Pair<FloatArray, RGBAColor>> = mutableListOf()

        override fun addQuad(startX: Float, startY: Float, endX: Float, endY: Float, texture: ShaderTexture, uvStartX: Float, uvStartY: Float, uvEndX: Float, uvEndY: Float, tint: RGBAColor, options: GUIVertexOptions?) = Broken()

        override fun ensureSize(primitives: Int) = Unit
        override fun addQuad(start: Vec2f, end: Vec2f, tint: RGBAColor, options: GUIVertexOptions?) = Broken()

        override fun addChar(start: Vec2f, end: Vec2f, texture: ShaderTexture, uvStart: Vec2f, uvEnd: Vec2f, italic: Boolean, tint: RGBAColor, options: GUIVertexOptions?) = Broken()
        override fun addQuad(positions: FloatArray, uv: PackedUVArray, texture: ShaderTexture, tint: RGBAColor, options: GUIVertexOptions?) {
            quads += Pair(positions, tint)
        }
    }

    private companion object {
        val BLOCK = ModelDisplay(rotation = Vec3f(30.0f, 225.0f, 0.0f).rad, scale = Vec3f(0.625f))
    }
}
