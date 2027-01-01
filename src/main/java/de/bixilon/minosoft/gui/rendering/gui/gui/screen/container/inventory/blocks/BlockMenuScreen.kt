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
import de.bixilon.minosoft.config.key.KeyCodes
import de.bixilon.minosoft.data.container.types.PlayerInventory
import de.bixilon.minosoft.data.registries.blocks.types.Block
import de.bixilon.minosoft.data.registries.blocks.types.entity.BlockWithEntity
import de.bixilon.minosoft.data.text.TextComponent
import de.bixilon.minosoft.data.text.formatting.color.ChatColors
import de.bixilon.minosoft.data.world.positions.BlockPosition
import de.bixilon.minosoft.gui.rendering.font.renderer.element.TextRenderProperties
import de.bixilon.minosoft.gui.rendering.gui.GUIRenderer
import de.bixilon.minosoft.gui.rendering.gui.atlas.Atlas.Companion.get
import de.bixilon.minosoft.gui.rendering.gui.atlas.AtlasArea
import de.bixilon.minosoft.gui.rendering.gui.elements.Element
import de.bixilon.minosoft.gui.rendering.gui.elements.primitive.AtlasImageElement
import de.bixilon.minosoft.gui.rendering.gui.elements.text.TextElement
import de.bixilon.minosoft.gui.rendering.gui.gui.GUIBuilder
import de.bixilon.minosoft.gui.rendering.gui.gui.LayoutedGUIElement
import de.bixilon.minosoft.gui.rendering.gui.gui.elements.input.TextInputElement
import de.bixilon.minosoft.gui.rendering.gui.gui.dragged.Dragged
import de.bixilon.minosoft.gui.rendering.gui.gui.screen.container.ContainerScreen
import de.bixilon.minosoft.gui.rendering.gui.gui.screen.container.generic.GenericContainerScreen
import de.bixilon.minosoft.gui.rendering.gui.gui.screen.container.text.ContainerText
import de.bixilon.minosoft.gui.rendering.gui.input.mouse.MouseActions
import de.bixilon.minosoft.gui.rendering.gui.input.mouse.MouseButtons
import de.bixilon.minosoft.gui.rendering.gui.mesh.GUIVertexOptions
import de.bixilon.minosoft.gui.rendering.gui.mesh.consumer.GuiVertexConsumer
import de.bixilon.minosoft.gui.rendering.models.block.state.render.property.FullBlockPropertyRenderer
import de.bixilon.minosoft.gui.rendering.system.window.KeyChangeTypes
import de.bixilon.minosoft.gui.rendering.util.vec.vec2.Vec2Util.isGreater
import de.bixilon.minosoft.gui.rendering.util.vec.vec2.Vec2Util.isSmaller
import it.unimi.dsi.fastutil.ints.Int2ObjectMap
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap
import kotlin.math.roundToInt

/**
 * Lists all blocks above the inventory of the player. It looks like a chest with six rows.
 */
class BlockMenuScreen(guiRenderer: GUIRenderer) : ContainerScreen<PlayerInventory>(
    guiRenderer,
    guiRenderer.session.player.items.inventory,
    inventorySlots(guiRenderer),
) {
    private val atlas = guiRenderer.atlas[GenericContainerScreen.ATLAS]
    private val header = AtlasImageElement(guiRenderer, atlas["header"])
    private val row = AtlasImageElement(guiRenderer, atlas["row"])
    private val footer = AtlasImageElement(guiRenderer, atlas["footer"])
    private val panelSize = Vec2f(header.size.x, header.size.y + row.size.y * ROWS + footer.size.y)

    private val title = ContainerText.of(guiRenderer, atlas["header"]?.areas?.get("text"), TextComponent("Blocks"))
    private val inventoryTitle = ContainerText.createInventoryTitle(guiRenderer, atlas["footer"]?.areas?.get("text"))

    private val menu = BlockMenu(BlockMenu.collect(guiRenderer.session) { isVisible(it) }, PlayerInventory.MAIN_SLOTS_PER_ROW, ROWS)
    private val grid = BlockMenuGrid(guiRenderer, menu, blockSlots(guiRenderer), this)
    private val scrollbar = BlockMenuScrollbar(guiRenderer, menu, Vec2f(SCROLLBAR_WIDTH, row.size.y * ROWS), this) { scrollTo(it) }
    private val scrollbarOffset = Vec2f(panelSize.x + SCROLLBAR_MARGIN, header.size.y)

    private val search = TextInputElement(guiRenderer, maxLength = MAX_SEARCH_LENGTH, onChangeCallback = { onSearch() }, properties = TextRenderProperties(allowNewLine = false), cutAtSize = true, parent = this).apply { prefMaxSize = SEARCH_SIZE; hideCursor(); forceSilentApply() }
    private val searchHint = TextElement(guiRenderer, TextComponent("Search", color = ChatColors.GRAY), background = null, parent = this)
    private var searching = false

    override val customRenderer: Boolean get() = true
    private val panelOffset: Vec2f get() = (size - panelSize) / 2

    private fun isVisible(block: Block): Boolean {
        val state = block.states.default
        val model = block.model ?: state.model
        if (model is FullBlockPropertyRenderer) return false // shulker boxes have no icon
        if (model != null) return true
        if (block !is BlockWithEntity<*>) return false
        return block.createBlockEntity(guiRenderer.session, BlockPosition.EMPTY, state)?.createRenderer(context) != null
    }

    private fun scrollTo(row: Int) {
        menu.row = row
        grid.update()
        scrollbar.forceSilentApply()
    }

    private fun onSearch() {
        menu.search = search.value
        scrollTo(0)
    }

    private fun setSearching(searching: Boolean) {
        if (this.searching == searching) return
        this.searching = searching
        if (searching) search.showCursor() else search.hideCursor()
        cacheUpToDate = false
    }

    override fun forceRender(offset: Vec2f, consumer: GuiVertexConsumer, options: GUIVertexOptions?) {
        super.forceRender(offset, consumer, options)
        val panel = offset + panelOffset

        header.render(panel, consumer, options)
        for (index in 0 until ROWS) {
            row.render(panel + Vec2f(0.0f, header.size.y + index * row.size.y), consumer, options)
        }
        val footerOffset = panel + Vec2f(0.0f, panelSize.y - footer.size.y)
        footer.render(footerOffset, consumer, options)

        title?.render(panel, consumer, options)
        inventoryTitle?.render(footerOffset, consumer, options)
        search.render(panel + SEARCH_OFFSET, consumer, options)
        if (!searching && search.value.isEmpty()) {
            searchHint.render(panel + SEARCH_OFFSET, consumer, options)
        }

        grid.render(panel, consumer, options)
        scrollbar.render(panel + scrollbarOffset, consumer, options)
        forceRenderContainerScreen(panel, consumer, options)
    }

    private fun getAt(position: Vec2f, element: Element, offset: Vec2f, size: Vec2f): Pair<Element, Vec2f>? {
        val inner = position - offset
        if (inner isSmaller Vec2f.EMPTY || inner isGreater size) return null
        return Pair(element, inner)
    }

    override fun getAt(position: Vec2f): Pair<Element, Vec2f>? {
        val inner = position - panelOffset
        getAt(inner, scrollbar, scrollbarOffset, scrollbar.size)?.let { return it }
        getAt(inner, search, SEARCH_OFFSET, SEARCH_SIZE)?.let { return it }
        getAt(inner, grid, Vec2f(0.0f, header.size.y), Vec2f(panelSize.x, row.size.y * ROWS))?.let { return Pair(grid, inner) }

        if (inner isSmaller Vec2f.EMPTY) return null
        return super.getAt(inner)
    }

    override fun onMouseMove(position: Vec2f, absolute: Vec2f): Boolean {
        if (scrollbar.dragging) {
            scrollbar.scrollTo(position.y - panelOffset.y - scrollbarOffset.y)
            return true
        }
        return super.onMouseMove(position, absolute)
    }

    override fun onMouseAction(position: Vec2f, button: MouseButtons, action: MouseActions, count: Int): Boolean {
        if (action == MouseActions.PRESS) {
            setSearching(getAt(position)?.first === search)
        } else {
            scrollbar.release()
        }
        return super.onMouseAction(position, button, action, count)
    }

    private fun scroll(offset: Vec2f) {
        val rows = offset.y.roundToInt().let { if (it == 0) if (offset.y < 0.0f) -1 else 1 else it }
        scrollTo(menu.row - rows)
    }

    override fun onScroll(position: Vec2f, scrollOffset: Vec2f): Boolean {
        scroll(scrollOffset)
        return true
    }

    override fun onDragScroll(position: Vec2f, scrollOffset: Vec2f, draggable: Dragged): Element? {
        scroll(scrollOffset)
        return getAt(position)?.first
    }

    override fun onKey(key: KeyCodes, type: KeyChangeTypes): Boolean {
        if (type == KeyChangeTypes.RELEASE) return true
        when (key) {
            KeyCodes.KEY_UP -> scrollTo(menu.row - 1)
            KeyCodes.KEY_DOWN -> scrollTo(menu.row + 1)
            KeyCodes.KEY_PAGE_UP -> scrollTo(menu.row - ROWS)
            KeyCodes.KEY_PAGE_DOWN -> scrollTo(menu.row + ROWS)
            KeyCodes.KEY_ENTER, KeyCodes.KEY_KP_ENTER -> setSearching(false)
            else -> {
                if (searching) return search.onKey(key, type)
                if (key == KeyCodes.KEY_E && type == KeyChangeTypes.PRESS) {
                    guiRenderer.gui.pop()
                    return true
                }
                return super.onKey(key, type)
            }
        }
        return true
    }

    override fun onCharPress(char: Int): Boolean {
        if (!searching) return false
        return search.onCharPress(char)
    }

    override fun tick() {
        super.tick()
        if (searching) search.tick()
    }

    override fun onClose() {
        super.onClose()
        scrollbar.release()
        setSearching(false)
        if (search.value.isNotEmpty()) {
            search.value = ""
        }
    }

    companion object : GUIBuilder<LayoutedGUIElement<BlockMenuScreen>> {
        private const val ROWS = 6
        private const val MAX_SEARCH_LENGTH = 32
        private val SEARCH_OFFSET = Vec2f(79, 4)
        private val SEARCH_SIZE = Vec2f(90, 11)
        private const val SCROLLBAR_WIDTH = 8.0f
        private const val SCROLLBAR_MARGIN = 3.0f

        override fun build(guiRenderer: GUIRenderer) = LayoutedGUIElement(BlockMenuScreen(guiRenderer))

        private fun AtlasArea.move(y: Float) = AtlasArea(start + Vec2f(0.0f, y), end + Vec2f(0.0f, y))

        private fun blockSlots(guiRenderer: GUIRenderer): List<AtlasArea> {
            val atlas = guiRenderer.atlas[GenericContainerScreen.ATLAS]
            val header = atlas["header"] ?: return emptyList()
            val row = atlas["row"] ?: return emptyList()
            val slots = row.slots?.entries?.sortedBy { it.key }?.map { it.value } ?: return emptyList()

            return (0 until ROWS).flatMap { index -> slots.map { it.move(header.size.y.toFloat() + index * row.size.y) } }
        }

        private fun inventorySlots(guiRenderer: GUIRenderer): Int2ObjectMap<AtlasArea> {
            val slots = Int2ObjectOpenHashMap<AtlasArea>()
            val atlas = guiRenderer.atlas[GenericContainerScreen.ATLAS]
            val header = atlas["header"] ?: return slots
            val row = atlas["row"] ?: return slots
            val footer = atlas["footer"]?.slots ?: return slots

            for ((slot, area) in footer) {
                slots[slot + PlayerInventory.MAIN_SLOTS_START] = area.move(header.size.y.toFloat() + ROWS * row.size.y)
            }
            return slots
        }
    }
}
