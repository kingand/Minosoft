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

import de.bixilon.kutil.json.JsonObject
import de.bixilon.minosoft.protocol.protocol.buffers.InByteBuffer
import de.bixilon.minosoft.protocol.protocol.buffers.OutByteBuffer
import java.io.ByteArrayOutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

object NbtFile {

    fun read(path: Path): JsonObject {
        val data = GZIPInputStream(Files.newInputStream(path)).use { it.readBytes() }
        val nbt = InByteBuffer(data).readNBTTag(compressed = false, named = true)

        @Suppress("UNCHECKED_CAST")
        return nbt as? JsonObject ?: throw IllegalArgumentException("Not a nbt compound: $path")
    }

    /**
     * Writes to a temporary file first, so a crash never leaves a half written file behind
     */
    fun write(path: Path, nbt: JsonObject) {
        val buffer = OutByteBuffer()
        buffer.writeNBT(nbt, compressed = false, named = true)

        val compressed = ByteArrayOutputStream()
        GZIPOutputStream(compressed).use { it.write(buffer.toArray()) }

        Files.createDirectories(path.parent)
        val temp = path.resolveSibling("${path.fileName}.tmp")
        Files.write(temp, compressed.toByteArray())
        try {
            Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING)
        }
    }
}
