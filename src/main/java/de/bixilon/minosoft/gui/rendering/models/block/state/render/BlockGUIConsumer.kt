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

import de.bixilon.kmath.mat.mat4.f.MMat4f
import de.bixilon.kmath.vec.vec2.f.Vec2f
import de.bixilon.kmath.vec.vec3.f.Vec3f
import de.bixilon.minosoft.data.text.formatting.color.RGBColor
import de.bixilon.minosoft.gui.rendering.chunk.mesh.BlockVertexConsumer
import de.bixilon.minosoft.gui.rendering.gui.GUIRenderer
import de.bixilon.minosoft.gui.rendering.gui.mesh.GUIVertexOptions
import de.bixilon.minosoft.gui.rendering.gui.mesh.consumer.GuiVertexConsumer
import de.bixilon.minosoft.gui.rendering.models.block.element.FaceVertexData
import de.bixilon.minosoft.gui.rendering.models.raw.display.ModelDisplay
import de.bixilon.minosoft.gui.rendering.system.base.buffer.vertex.PrimitiveTypes
import de.bixilon.minosoft.gui.rendering.system.base.texture.shader.ShaderTexture
import de.bixilon.minosoft.gui.rendering.util.mesh.uv.array.PackedUVArray

/**
 * Draws a model like the original game: seen from the front and rotated, moved and scaled like the model wants to be displayed.
 * The GUI has no depth, so hidden faces are skipped and the others are drawn from back to front as soon as the model is complete ([finish]).
 */
class BlockGUIConsumer(
    val gui: GUIRenderer,
    val offset: Vec2f,
    val consumer: GuiVertexConsumer,
    val options: GUIVertexOptions?,
    val display: ModelDisplay,
    val size: Vec2f,
) : BlockVertexConsumer {
    private val matrix = MMat4f().apply {
        translateAssign(display.translation)
        rotateXAssign(display.rotation.x)
        rotateYAssign(display.rotation.y)
        rotateZAssign(display.rotation.z)
        scaleAssign(display.scale)
        translateAssign(ModelDisplay.N_CENTER)
    }.unsafe
    private val quads: MutableList<Quad> = ArrayList()

    override fun addQuad(offset: Vec3f, positions: FaceVertexData, uv: PackedUVArray, texture: ShaderTexture, light: Int, tint: RGBColor, ao: IntArray) {
        val output = FloatArray(PrimitiveTypes.QUAD.vertices * Vec2f.LENGTH)
        var depth = 0.0f

        for (index in 0 until PrimitiveTypes.QUAD.vertices) {
            val input = index * Vec3f.LENGTH
            val position = matrix * Vec3f(offset.x + positions[input + 0], offset.y + positions[input + 1], offset.z + positions[input + 2])

            output[index * Vec2f.LENGTH + 0] = this.offset.x + (0.5f + position.x) * size.x
            output[index * Vec2f.LENGTH + 1] = this.offset.y + (0.5f - position.y) * size.y
            depth += position.z
        }
        if (!output.isFront()) return

        quads += Quad(output, uv, texture, tint, depth)
    }

    fun finish() {
        quads.sortBy { it.depth }
        for (quad in quads) {
            consumer.addQuad(quad.positions, quad.uv, quad.texture, quad.tint.rgba(), options)
        }
        quads.clear()
    }

    private fun FloatArray.isFront(): Boolean {
        val first = (this[4] - this[0]) * (this[7] - this[3])
        val second = (this[5] - this[1]) * (this[6] - this[2])
        return first > second
    }

    private class Quad(
        val positions: FloatArray,
        val uv: PackedUVArray,
        val texture: ShaderTexture,
        val tint: RGBColor,
        val depth: Float,
    )
}
