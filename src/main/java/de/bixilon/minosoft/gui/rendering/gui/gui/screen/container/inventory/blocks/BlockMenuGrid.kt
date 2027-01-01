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
import de.bixilon.minosoft.data.text.formatting.color.RGBAColor
import de.bixilon.minosoft.gui.rendering.gui.GUIRenderer
import de.bixilon.minosoft.gui.rendering.gui.atlas.AtlasArea
import de.bixilon.minosoft.gui.rendering.gui.elements.Element
import de.bixilon.minosoft.gui.rendering.gui.elements.items.RawItemElement
import de.bixilon.minosoft.gui.rendering.gui.elements.primitive.ColorElement
import de.bixilon.minosoft.gui.rendering.gui.gui.dragged.Dragged
import de.bixilon.minosoft.gui.rendering.gui.gui.dragged.elements.item.FloatingItem
import de.bixilon.minosoft.gui.rendering.gui.gui.popper.item.ItemInfoPopper
import de.bixilon.minosoft.gui.rendering.gui.input.mouse.MouseActions
import de.bixilon.minosoft.gui.rendering.gui.input.mouse.MouseButtons
import de.bixilon.minosoft.gui.rendering.gui.mesh.GUIVertexOptions
import de.bixilon.minosoft.gui.rendering.gui.mesh.consumer.GuiVertexConsumer
import de.bixilon.minosoft.gui.rendering.system.window.CursorShapes
import de.bixilon.minosoft.gui.rendering.util.vec.vec2.Vec2Util.isGreater
import de.bixilon.minosoft.gui.rendering.util.vec.vec2.Vec2Util.isSmaller

/**
 * The visible blocks of the menu. Clicking one puts it into the hotbar, dropping an item here discards it.
 */
class BlockMenuGrid(
    guiRenderer: GUIRenderer,
    private val menu: BlockMenu,
    private val slots: List<AtlasArea>,
    parent: Element,
) : Element(guiRenderer) {
    private val items = slots.mapIndexed { index, area -> RawItemElement(guiRenderer, area.size, menu[index], this) }
    private var popper: ItemInfoPopper? = null
    private var hovered: Int? = null

    init {
        this._parent = parent
        _size = Vec2f(slots.maxOfOrNull { it.end.x } ?: 0.0f, slots.maxOfOrNull { it.end.y } ?: 0.0f)
    }

    private fun getSlot(position: Vec2f): Int? {
        val index = slots.indexOfFirst { !(position isSmaller it.start) && !(position isGreater it.end) }
        return if (index < 0) null else index
    }

    /**
     * Shows the currently visible blocks, must be called after the menu was changed
     */
    fun update() {
        for ((index, item) in items.withIndex()) {
            item._stack = menu[index]
        }
        showInfo(guiRenderer.currentMousePosition)
        cacheUpToDate = false
    }

    private fun showInfo(absolute: Vec2f) {
        val stack = hovered?.let { menu[it] }
        if (popper?.stack === stack) return

        popper?.hide()
        popper = stack?.let { ItemInfoPopper(guiRenderer, absolute, it).apply { show() } }

        if (stack == null) context.window.resetCursor() else context.window.cursorShape = CursorShapes.HAND
    }

    private fun hover(slot: Int?, absolute: Vec2f) {
        if (hovered == slot) return
        hovered = slot
        showInfo(absolute)
        cacheUpToDate = false
    }

    override fun forceRender(offset: Vec2f, consumer: GuiVertexConsumer, options: GUIVertexOptions?) {
        for ((index, item) in items.withIndex()) {
            val start = offset + slots[index].start
            item.render(start, consumer, options)
            if (index == hovered) {
                ColorElement(guiRenderer, slots[index].size, HOVER_COLOR).render(start, consumer, options)
            }
        }
    }

    override fun forceSilentApply() {
        cacheUpToDate = false
    }

    override fun onMouseEnter(position: Vec2f, absolute: Vec2f) = onMouseMove(position, absolute)

    override fun onMouseMove(position: Vec2f, absolute: Vec2f): Boolean {
        hover(getSlot(position), absolute)
        return true
    }

    override fun onMouseLeave(): Boolean {
        hover(null, Vec2f.EMPTY)
        return true
    }

    override fun onMouseAction(position: Vec2f, button: MouseButtons, action: MouseActions, count: Int): Boolean {
        if (action != MouseActions.PRESS) return true
        val stack = getSlot(position)?.let { menu[it] } ?: return true

        context.session.camera.interactions.pick.pick(stack)
        return true
    }

    override fun onDragMouseAction(position: Vec2f, button: MouseButtons, action: MouseActions, count: Int, draggable: Dragged): Element {
        if (action == MouseActions.PRESS && draggable is FloatingItem) {
            draggable.container?.floating = null
        }
        return this
    }

    private companion object {
        val HOVER_COLOR = RGBAColor(0xFF, 0xFF, 0xFF, 0x80)
    }
}
