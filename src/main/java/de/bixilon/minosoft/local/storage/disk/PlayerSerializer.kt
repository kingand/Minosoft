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

package de.bixilon.minosoft.local.storage.disk

import de.bixilon.kmath.vec.vec3.d.Vec3d
import de.bixilon.kutil.concurrent.lock.LockUtil.acquired
import de.bixilon.kutil.json.JsonObject
import de.bixilon.kutil.primitive.DoubleUtil.toDouble
import de.bixilon.kutil.primitive.FloatUtil.toFloat
import de.bixilon.kutil.primitive.IntUtil.toInt
import de.bixilon.minosoft.data.container.ItemStackUtil
import de.bixilon.minosoft.data.container.stack.ItemStack
import de.bixilon.minosoft.data.container.types.PlayerInventory
import de.bixilon.minosoft.data.entities.EntityRotation
import de.bixilon.minosoft.data.entities.entities.player.local.LocalPlayerEntity
import de.bixilon.minosoft.data.registries.identified.ResourceLocation
import de.bixilon.minosoft.protocol.network.session.play.PlaySession

/**
 * Stores where the player is and what it carries
 */
class PlayerSerializer(private val session: PlaySession) {

    fun serialize(player: LocalPlayerEntity): JsonObject {
        val position = player.physics.position
        val rotation = player.physics.rotation
        val items = player.items

        return mapOf(
            "x" to position.x, "y" to position.y, "z" to position.z,
            "yaw" to rotation.yaw, "pitch" to rotation.pitch,
            "flying" to (if (player.abilities.flying) 1 else 0),
            "hotbar" to items.hotbar,
            "items" to items.inventory.lock.acquired { items.inventory.items.slots.map { (slot, stack) -> serialize(slot, stack) } },
        )
    }

    private fun serialize(slot: Int, stack: ItemStack): JsonObject = mapOf(
        "slot" to slot,
        "item" to stack.item.identifier.toString(),
        "count" to stack.count,
        "nbt" to stack.toNbt(session.version, session.registries),
    )

    fun deserialize(nbt: JsonObject, player: LocalPlayerEntity) {
        val position = Vec3d(nbt["x"].toDouble(), nbt["y"].toDouble(), nbt["z"].toDouble())
        val rotation = EntityRotation(nbt["yaw"].toFloat(), nbt["pitch"].toFloat())
        val flying = nbt["flying"].toInt() == 1
        val hotbar = nbt["hotbar"].toInt().coerceIn(0, PlayerInventory.HOTBAR_SLOTS - 1)

        @Suppress("UNCHECKED_CAST")
        val items = (nbt["items"] as List<JsonObject>).mapNotNull { item -> deserialize(item)?.let { item["slot"].toInt() to it } }


        for ((slot, stack) in items) {
            player.items.inventory.items[slot] = stack
        }
        player.items.hotbar = hotbar
        player.abilities = player.abilities.copy(flying = flying)
        player.physics.forceTeleport(position)
        player.physics.forceSetRotation(rotation)
    }

    private fun deserialize(nbt: JsonObject): ItemStack? {
        val item = session.registries.item[ResourceLocation.of(nbt["item"].toString())] ?: return null

        @Suppress("UNCHECKED_CAST")
        val data = nbt["nbt"] as? Map<String, Any>

        return ItemStackUtil.of(item, nbt["count"].toInt(), session, nbt = data?.toMutableMap())
    }
}
