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

import de.bixilon.kmath.vec.vec3.d.Vec3d
import de.bixilon.minosoft.data.text.formatting.color.RGBColor
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath.between
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderColors.at
import java.util.*

/**
 * Tiny glowing things that fly around and shrink until they are gone.
 */
class Sparkles(private val random: Random) {
    private val sparkles: ArrayDeque<Sparkle> = ArrayDeque()

    val size: Int get() = sparkles.size

    fun add(position: Vec3d, velocity: Vec3d, colors: Array<RGBColor>, size: Float = 0.12f, life: Float = 1.0f, gravity: Float = 0.0f, shape: VoxelShape = VoxelShape.CUBE) {
        if (sparkles.size >= MAX) sparkles.poll()
        sparkles += Sparkle(position, velocity, colors, size, life, gravity, shape, random.between(0.0f, 6.0f))
    }

    fun add(position: Vec3d, velocity: Vec3d, color: RGBColor, size: Float = 0.12f, life: Float = 1.0f, gravity: Float = 0.0f, shape: VoxelShape = VoxelShape.CUBE) {
        add(position, velocity, arrayOf(color), size, life, gravity, shape)
    }

    fun burst(position: Vec3d, count: Int, speed: Double = 3.0, size: Float = 0.16f) {
        for (index in 0 until count) {
            add(position, randomDirection() * random.between(speed * 0.3, speed), WonderColors.RAINBOW.at(index), size, random.between(0.8f, 1.6f), gravity = 2.0f)
        }
    }

    fun hearts(position: Vec3d, count: Int) {
        for (index in 0 until count) {
            val velocity = Vec3d(random.between(-0.6, 0.6), random.between(0.6, 1.4), random.between(-0.6, 0.6))
            add(position + velocity * 0.6, velocity, if (index % 2 == 0) WonderColors.HEART else WonderColors.PINK, random.between(0.25f, 0.4f), random.between(1.2f, 2.2f), shape = VoxelShape.HEART)
        }
    }

    private fun randomDirection() = Vec3d(random.between(-1.0, 1.0), random.between(-0.2, 1.0), random.between(-1.0, 1.0))

    fun update(delta: Float) {
        val iterator = sparkles.iterator()
        for (sparkle in iterator) {
            sparkle.age += delta
            if (sparkle.age >= sparkle.life) {
                iterator.remove()
                continue
            }
            sparkle.velocity = sparkle.velocity.plus(y = -(sparkle.gravity * delta).toDouble())
            sparkle.position += sparkle.velocity * delta
        }
    }

    fun draw(canvas: WonderCanvas) {
        for (sparkle in sparkles) {
            val progress = sparkle.age / sparkle.life
            val color = sparkle.colors[(progress * sparkle.colors.size).toInt().coerceAtMost(sparkle.colors.size - 1)]
            canvas.model(sparkle.position, sparkle.spin + sparkle.age * SPIN) {
                sparkle.shape.draw(this, sparkle.size * (1.0f - progress * progress), color)
            }
        }
    }

    fun clear() = sparkles.clear()

    private class Sparkle(
        var position: Vec3d,
        var velocity: Vec3d,
        val colors: Array<RGBColor>,
        val size: Float,
        val life: Float,
        val gravity: Float,
        val shape: VoxelShape,
        val spin: Float,
    ) {
        var age = 0.0f
    }

    companion object {
        const val MAX = 800
        private const val SPIN = 2.5f
    }
}
