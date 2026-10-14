package com.drafteye.mlbb.core.hashing

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream

object HeroHashCodec {

    private const val MAGIC = "DEYE"
    private const val VERSION: Byte = 1

    fun write(out: OutputStream, entries: List<HeroHashEntry>) {
        val dos = DataOutputStream(out)
        dos.writeBytes(MAGIC)
        dos.writeByte(VERSION.toInt())
        dos.writeShort(entries.size)
        for (entry in entries) {
            dos.writeInt(entry.heroId)
            val nameBytes = entry.name.toByteArray(Charsets.UTF_8)
            dos.writeByte(nameBytes.size)
            dos.write(nameBytes)
            dos.writeLong(entry.hash)
        }
        dos.flush()
    }

    fun read(input: InputStream): List<HeroHashEntry> {
        val dis = DataInputStream(input)
        val magic = ByteArray(4)
        dis.readFully(magic)
        val magicStr = String(magic, Charsets.US_ASCII)
        require(magicStr == MAGIC) { "Bad magic: $magicStr" }

        val version = dis.readByte()
        require(version == VERSION) { "Unsupported version: $version" }

        val count = dis.readUnsignedShort()
        return List(count) {
            val heroId = dis.readInt()
            val nameLen = dis.readUnsignedByte()
            val nameBytes = ByteArray(nameLen)
            dis.readFully(nameBytes)
            val name = String(nameBytes, Charsets.UTF_8)
            val hash = dis.readLong()
            HeroHashEntry(heroId, name, hash)
        }
    }
}
