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

import de.bixilon.minosoft.data.registries.biomes.Biome
import de.bixilon.minosoft.data.registries.biomes.BiomePrecipitation
import de.bixilon.minosoft.data.registries.identified.Namespaces.minecraft
import de.bixilon.minosoft.data.text.formatting.color.RGBColor

/**
 * @param temperature and [downfall] decide which color grass and leaves have
 * @param trees how many of the possible trees grow
 * @param grass how much of the ground is covered with grass
 * @param flowers how dense flower patches are
 */
enum class LandscapeBiomes(
    val temperature: Float,
    val downfall: Float,
    val trees: Float = 0.0f,
    val grass: Float = 0.0f,
    val flowers: Float = 0.0f,
    val snow: Boolean = false,
    val water: Int = 0x3F76E4,
    val sky: Int = 0x78A7FF,
) {
    OCEAN(0.5f, 0.5f),
    RIVER(0.5f, 0.5f),
    BEACH(0.8f, 0.4f),
    DESERT(1.0f, 0.0f, sky = 0x6EB1FF),
    PLAINS(0.8f, 0.4f, trees = 0.02f, grass = 0.25f, flowers = 0.15f),
    FLOWER_FOREST(0.7f, 0.8f, trees = 0.1f, grass = 0.2f, flowers = 0.7f),
    FOREST(0.7f, 0.8f, trees = 0.55f, grass = 0.15f, flowers = 0.08f),
    BIRCH_FOREST(0.6f, 0.6f, trees = 0.45f, grass = 0.15f, flowers = 0.15f),
    CHERRY_GROVE(0.5f, 0.8f, trees = 0.25f, grass = 0.1f, flowers = 0.5f, water = 0x5DB7EF),
    TAIGA(0.25f, 0.8f, trees = 0.5f, grass = 0.25f, flowers = 0.02f, sky = 0x7DA3FF),
    SNOWY_TAIGA(0.0f, 0.4f, trees = 0.35f, snow = true, water = 0x3D57D6, sky = 0x7FA1FF),
    SNOWY_PLAINS(0.0f, 0.5f, trees = 0.02f, snow = true, water = 0x3D57D6, sky = 0x7FA1FF),
    STONY_PEAKS(0.5f, 0.3f),
    SNOWY_SLOPES(0.0f, 0.9f, snow = true, sky = 0x7FA1FF),
    ;

    val identifier = minecraft(name.lowercase())

    /**
     * Recent versions get their biomes from the server, so they have to be created in local worlds
     */
    fun create() = Biome(
        identifier = identifier,
        temperature = temperature,
        downfall = downfall,
        skyColor = RGBColor(sky),
        fogColor = RGBColor(0xC0D8FF),
        waterColor = RGBColor(water),
        waterFogColor = RGBColor(0x050533),
        precipitation = if (snow) BiomePrecipitation.SNOW else if (this == DESERT) null else BiomePrecipitation.RAIN,
    )
}
