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

package de.bixilon.minosoft.gui.rendering.wonder.draw

import de.bixilon.minosoft.data.text.formatting.color.RGBColor

private val RUN = "#+".toRegex() // not in the companion, that one is initialized after the enum values

/**
 * Flat pixel art, drawn as boxes and centered around (0, 0, 0).
 */
enum class VoxelShape(vararg rows: String) {
    CUBE("#"),
    HEART(
        ".#.#.",
        "#####",
        "#####",
        ".###.",
        "..#..",
    ),
    STAR(
        "....#....",
        "...###...",
        "#########",
        ".#######.",
        "..#####..",
        ".###.###.",
        ".#.....#.",
    ),
    ;

    private val runs: List<Run> = rows.flatMapIndexed { index, row -> RUN.findAll(row).map { Run(index, it.range.first, it.range.last + 1) } }
    private val width = rows.first().length
    private val height = rows.size

    /** @param size width of the whole shape */
    fun draw(canvas: WonderCanvas, size: Float, color: RGBColor, depth: Float = size / width) {
        val pixel = size / width
        val left = -width / 2.0f
        val top = height / 2.0f
        for (run in runs) {
            canvas.box((left + run.start) * pixel, (top - run.row - 1) * pixel, -depth / 2, (left + run.end) * pixel, (top - run.row) * pixel, depth / 2, color, glow = true)
        }
    }

    private class Run(val row: Int, val start: Int, val end: Int)
}
