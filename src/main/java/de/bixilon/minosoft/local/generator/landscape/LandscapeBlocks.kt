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

import de.bixilon.minosoft.data.registries.blocks.state.BlockState
import de.bixilon.minosoft.data.registries.identified.Namespaces.minecraft
import de.bixilon.minosoft.data.registries.registries.Registries

/**
 * All blocks the landscape is made of. Older versions do not have all of them, they use something similar or leave it out (null).
 */
class LandscapeBlocks(private val registries: Registries) {
    val bedrock = find("bedrock")
    val stone = find("stone")
    val deepslate = find("deepslate") ?: stone
    val rocks = listOf("granite", "andesite", "diorite", "tuff").map { find(it) ?: stone }
    val dirt = find("dirt")
    val grass = find("grass_block", "snowy" to "false")
    val snowyGrass = find("grass_block", "snowy" to "true")
    val sand = find("sand")
    val sandstone = find("sandstone")
    val gravel = find("gravel")
    val clay = find("clay")
    val snowBlock = find("snow_block")
    val snow = find("snow", "layers" to "1")
    val ice = find("ice")
    val water = find("water", "level" to "0")
    val lava = find("lava", "level" to "0")

    val shortGrass = find("short_grass") ?: find("grass")
    val fern = find("fern")
    val tallGrass = Tall("tall_grass")
    val largeFern = Tall("large_fern")
    val flowers = listOf("dandelion", "poppy", "cornflower", "oxeye_daisy", "azure_bluet", "allium", "blue_orchid", "pink_tulip", "orange_tulip", "red_tulip", "lily_of_the_valley").mapNotNull { find(it) }
    val tallFlowers = listOf("sunflower", "lilac", "rose_bush", "peony").map { Tall(it) }
    val petals = (1..4).mapNotNull { find("pink_petals", "flower_amount" to it.toString()) }
    val pumpkin = find("pumpkin")
    val berryBush = find("sweet_berry_bush", "age" to "3")
    val deadBush = find("dead_bush")
    val cactus = find("cactus", "age" to "0")
    val sugarCane = find("sugar_cane", "age" to "0")
    val lilyPad = find("lily_pad")
    val seagrass = find("seagrass")
    val mushrooms = listOf("red_mushroom", "brown_mushroom").mapNotNull { find(it) }

    val oak = Tree("oak")
    val birch = Tree("birch")
    val spruce = Tree("spruce")
    val cherry = if (find("cherry_log") == null) oak else Tree("cherry")

    val moss = find("moss_block")
    val mossCarpet = find("moss_carpet")
    val lichen = find("glow_lichen", "down" to "side")
    val amethyst = find("amethyst_block")
    val crystal = find("amethyst_cluster", "facing" to "up")
    val caveLamp = find("shroomlight") ?: find("glowstone")
    val crystalLamp = find("pearlescent_froglight") ?: find("sea_lantern")
    val gardenLamp = find("verdant_froglight") ?: caveLamp
    val vinePlant = find("cave_vines_plant", "berries" to "false")
    val vineBerries = find("cave_vines_plant", "berries" to "true")
    val vineEnd = find("cave_vines", "berries" to "true")
    val stalactite = find("pointed_dripstone", "vertical_direction" to "down", "thickness" to "tip")
    val stalagmite = find("pointed_dripstone", "vertical_direction" to "up", "thickness" to "tip")

    val ores = listOf(
        Ore("coal_ore", 10, 12, 5..120),
        Ore("iron_ore", 8, 7, 5..90),
        Ore("copper_ore", 6, 8, 20..90),
        Ore("gold_ore", 3, 6, 5..32),
        Ore("redstone_ore", 4, 6, 3..20),
        Ore("lapis_ore", 2, 5, 5..35),
        Ore("diamond_ore", 2, 5, 3..18),
        Ore("emerald_ore", 2, 3, 70..180),
    )


    private fun find(name: String, vararg properties: Pair<String, String>): BlockState? {
        val block = registries.block[minecraft(name)] ?: return null
        if (properties.isEmpty()) return block.states.default

        var best = block.states.default
        var bestScore = -1
        for (state in block.states) {
            var score = 0
            for ((property, value) in state.properties) {
                val wanted = properties.find { it.first == property.name }?.second
                if (wanted == value.toString().lowercase()) score += 100
                if (wanted == null && best.block.states.default.properties[property] == value) score++
            }
            if (score <= bestScore) continue
            best = state
            bestScore = score
        }
        return best
    }

    inner class Tall(name: String) {
        val lower = find(name, "half" to "lower")
        val upper = find(name, "half" to "upper")
    }

    inner class Tree(name: String) {
        val log = find("${name}_log", "axis" to "y")
        val logX = find("${name}_log", "axis" to "x")
        val logZ = find("${name}_log", "axis" to "z")
        val leaves = find("${name}_leaves", "persistent" to "true")
    }

    /**
     * @param count veins per chunk
     */
    inner class Ore(name: String, val count: Int, val size: Int, val height: IntRange) {
        val stone = find(name)
        val deepslate = find("deepslate_$name") ?: stone
    }
}
