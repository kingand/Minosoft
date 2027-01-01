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
package de.bixilon.minosoft.gui.rendering.gui.gui.screen.container.inventory.blocks

import de.bixilon.kmath.vec.vec2.f.Vec2f
import de.bixilon.minosoft.data.text.formatting.color.ChatColors
import de.bixilon.minosoft.data.text.formatting.color.RGBAColor
import de.bixilon.minosoft.gui.rendering.gui.GUIRenderer
import de.bixilon.minosoft.gui.rendering.gui.elements.Element
import de.bixilon.minosoft.gui.rendering.gui.elements.primitive.ColorElement
import de.bixilon.minosoft.gui.rendering.gui.input.mouse.MouseActions
import de.bixilon.minosoft.gui.rendering.gui.input.mouse.MouseButtons
import de.bixilon.minosoft.gui.rendering.gui.mesh.GUIVertexOptions
import de.bixilon.minosoft.gui.rendering.gui.mesh.consumer.GuiVertexConsumer
import kotlin.math.roundToInt

class BlockMenuScrollbar(
    guiRenderer: GUIRenderer,
    private val menu: BlockMenu,
    size: Vec2f,
    parent: Element,
    private val onScroll: (row: Int) -> Unit,
) : Element(guiRenderer) {
    private val track = ColorElement(guiRenderer, size, TRACK_COLOR)
    private val thumb = ColorElement(guiRenderer, size, ChatColors.WHITE)
    var dragging = false
        private set

    init {
        this._parent = parent
        _size = size
    }

    private val thumbHeight: Float get() = maxOf(MIN_THUMB_HEIGHT, size.y * menu.rows / (menu.maxRow + menu.rows))

    override fun forceRender(offset: Vec2f, consumer: GuiVertexConsumer, options: GUIVertexOptions?) {
        if (menu.maxRow == 0) return
        val height = thumbHeight
        thumb.size = Vec2f(size.x, height)

        track.render(offset, consumer, options)
        thumb.render(offset + Vec2f(0.0f, (size.y - height) * menu.row / menu.maxRow), consumer, options)
    }

    override fun forceSilentApply() {
        cacheUpToDate = false
    }

    fun scrollTo(y: Float) {
        if (menu.maxRow == 0) return
        val height = thumbHeight
        onScroll(((y - height / 2) / (size.y - height) * menu.maxRow).roundToInt())
    }

    override fun onMouseAction(position: Vec2f, button: MouseButtons, action: MouseActions, count: Int): Boolean {
        if (button != MouseButtons.LEFT) return true
        dragging = action == MouseActions.PRESS
        if (dragging) scrollTo(position.y)
        return true
    }

    fun release() {
        dragging = false
    }

    private companion object {
        const val MIN_THUMB_HEIGHT = 12.0f
        val TRACK_COLOR = RGBAColor(0xFF, 0xFF, 0xFF, 0x30)
    }
}
