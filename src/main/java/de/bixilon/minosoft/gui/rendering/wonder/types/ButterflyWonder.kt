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

package de.bixilon.minosoft.gui.rendering.wonder.types

import de.bixilon.kmath.vec.vec3.d.Vec3d
import de.bixilon.minosoft.gui.rendering.wonder.Wonder
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath.between
import de.bixilon.minosoft.gui.rendering.wonder.WonderMath.pick
import de.bixilon.minosoft.gui.rendering.wonder.WonderStage
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderColors
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderColors.at
import de.bixilon.minosoft.gui.rendering.wonder.model.ButterflyModel
import kotlin.math.cos
import kotlin.math.sin

/** Butterflies in all colors flutter around the player and leave some glitter */
class ButterflyWonder(stage: WonderStage) : Wonder(stage) {
    private var center = stage.player
    private var glitter = 0.0f
    private val butterflies = Array(COUNT) {
        Butterfly(
            index = it,
            radius = stage.random.between(2.2f, 6.0f),
            height = stage.random.between(0.8f, 3.2f),
            speed = stage.random.between(0.35f, 0.7f) * if (stage.random.nextBoolean()) 1.0f else -1.0f,
            offset = stage.random.between(0.0f, 6.28f),
        )
    }

    init {
        stage.play(WonderSounds.CHIME, stage.player, 0.8f, 1.6f)
    }

    /** Butterflies fly in from far away and leave the same way */
    private val spread: Float
        get() {
            val edge = minOf(age / FLY_IN, (DURATION - age) / FLY_IN, 1.0f).coerceAtLeast(0.0f)
            return 1.0f + (1.0f - edge) * (1.0f - edge) * 7.0f
        }

    override fun tick(delta: Float) {
        val player = stage.player
        val follow = (delta * 1.2).coerceAtMost(1.0)
        center += (player - center) * follow

        glitter += delta * 14.0f
        while (glitter >= 1.0f) {
            glitter--
            val butterfly = stage.random.pick(butterflies)
            stage.sparkles.add(butterfly.position, Vec3d(0.0, -0.3, 0.0), WonderColors.RAINBOW.at(butterfly.index), 0.06f, 1.4f)
        }
        done = age >= DURATION
    }

    override fun draw(canvas: WonderCanvas) {
        val scale = minOf(age, DURATION - age, 1.0f).coerceAtLeast(0.05f)
        for (butterfly in butterflies) {
            canvas.model(butterfly.position, butterfly.heading, scale) {
                ButterflyModel.draw(this, age * 14.0f + butterfly.offset, WonderColors.RAINBOW.at(butterfly.index), WonderColors.RAINBOW.at(butterfly.index + 2))
            }
        }
    }

    private inner class Butterfly(val index: Int, val radius: Float, val height: Float, val speed: Float, val offset: Float) {
        private val angle get() = offset + age * speed
        private val wobble get() = sin(age * 1.7f + offset * 3.0f)

        val position: Vec3d
            get() {
                val radius = radius * spread + wobble * 0.6f
                return center + Vec3d(sin(angle) * radius, height + sin(age * 2.3f + offset) * 0.35f + (spread - 1.0f), cos(angle) * radius)
            }

        val heading: Float get() = angle + (if (speed > 0) QUARTER else -QUARTER) + wobble * 0.4f
    }

    companion object {
        const val DURATION = 40.0f
        private const val COUNT = 21
        private const val FLY_IN = 5.0f
        private const val QUARTER = 1.5707964f
    }
}
