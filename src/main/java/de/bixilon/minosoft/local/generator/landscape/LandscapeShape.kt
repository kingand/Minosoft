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

package de.bixilon.minosoft.local.generator.landscape

import de.bixilon.minosoft.local.generator.landscape.GradientNoise.Companion.lerp
import de.bixilon.minosoft.local.generator.landscape.GradientNoise.Companion.smoothStep
import kotlin.math.abs

/**
 * Decides how high the ground is, where caves are and what grows where. Everything only depends on the seed and the position.
 */
class LandscapeShape(seed: Long) {
    private val continents = GradientNoise(seed, 1, 620.0, 4)
    private val hills = GradientNoise(seed, 2, 130.0, 4)
    private val roughness = GradientNoise(seed, 3, 480.0)
    private val mountains = GradientNoise(seed, 4, 520.0, 2)
    private val ridges = GradientNoise(seed, 5, 210.0, 4)
    private val rivers = GradientNoise(seed, 6, 430.0, 2)
    private val temperature = GradientNoise(seed, 7, 720.0, 2)
    private val humidity = GradientNoise(seed, 8, 520.0, 2)
    private val variant = GradientNoise(seed, 9, 340.0, 2)

    private val tunnelA = GradientNoise(seed, 20, 62.0, scaleY = 40.0)
    private val tunnelB = GradientNoise(seed, 21, 62.0, scaleY = 40.0)
    private val caverns = GradientNoise(seed, 22, 75.0, 2, scaleY = 42.0)
    private val entrances = GradientNoise(seed, 23, 130.0)


    /** @return y of the highest solid block */
    fun getHeight(x: Int, z: Int): Int {
        val continent = continents[x, z]
        var height = when {
            continent < -0.3 -> lerp(smoothStep(-0.6, -0.3, continent), 38.0, 52.0)
            continent < -0.1 -> lerp((continent + 0.3) / 0.2, 52.0, 65.0)
            else -> lerp(smoothStep(-0.1, 0.5, continent), 65.0, 76.0)
        }
        height += hills[x, z] * lerp(smoothStep(-0.4, 0.5, roughness[x, z]), 5.0, 20.0)

        val inland = smoothStep(-0.12, 0.05, continent)
        val mountain = smoothStep(0.12, 0.5, mountains[x, z]) * inland
        if (mountain > 0.0) {
            val ridge = 1.0 - abs(ridges[x, z])
            height += mountain * (12.0 + ridge * ridge * 85.0)
        }

        val river = smoothStep(0.02, 0.11, abs(rivers[x, z]))
        if (river < 1.0 && height > RIVER_BED) {
            height = lerp(lerp(inland, 1.0, river), RIVER_BED, height)
        }

        return height.toInt().coerceIn(MIN_HEIGHT, MAX_HEIGHT)
    }

    fun getBiome(x: Int, z: Int, height: Int): LandscapeBiomes {
        val temperature = temperature[x, z]
        if (height < SEA_LEVEL) return if (continents[x, z] < -0.12) LandscapeBiomes.OCEAN else LandscapeBiomes.RIVER

        val variant = variant[x, z]
        if (height > PEAKS + variant * 12.0) return if (height > SNOW_LINE + variant * 12.0) LandscapeBiomes.SNOWY_SLOPES else LandscapeBiomes.STONY_PEAKS

        val humidity = humidity[x, z]
        if (temperature < -0.28) return if (humidity > -0.1) LandscapeBiomes.SNOWY_TAIGA else LandscapeBiomes.SNOWY_PLAINS
        if (height <= SEA_LEVEL + 1) return LandscapeBiomes.BEACH
        return when {
            temperature < -0.15 -> LandscapeBiomes.TAIGA
            temperature > 0.25 && humidity < 0.05 -> LandscapeBiomes.DESERT
            variant > 0.3 -> LandscapeBiomes.CHERRY_GROVE
            variant < -0.32 -> LandscapeBiomes.FLOWER_FOREST
            humidity > 0.2 -> LandscapeBiomes.BIRCH_FOREST
            humidity > -0.1 -> LandscapeBiomes.FOREST
            else -> LandscapeBiomes.PLAINS
        }
    }

    /** Water freezes here */
    fun isFrozen(x: Int, z: Int) = temperature[x, z] < -0.28

    /** Only a part of the caves can be entered from the surface, otherwise the ground would be full of holes */
    fun hasEntrance(x: Int, z: Int) = entrances[x, z] > 0.08

    /** @return more than 0 in caves. Expensive, see [CaveField] */
    fun getCave(x: Int, y: Int, z: Int): Double {
        val a = tunnelA[x, y, z]
        val b = tunnelB[x, y, z]
        val tunnel = TUNNEL_WIDTH - (a * a + b * b)
        if (y > CAVERN_TOP) return tunnel

        return maxOf(tunnel, (caverns[x, y, z] - 0.42) * 0.1)
    }

    companion object {
        const val SEA_LEVEL = 62
        const val MIN_HEIGHT = 30
        const val MAX_HEIGHT = 200

        private const val RIVER_BED = 56.0
        private const val PEAKS = 118
        private const val SNOW_LINE = 132

        private const val TUNNEL_WIDTH = 0.014
        private const val CAVERN_TOP = 48
    }
}
