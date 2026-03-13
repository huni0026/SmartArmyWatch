package com.platformforge.tiger.service.monitoring

import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream

object CRC8 {
    const val INITIAL_REGISTER_VALUE: Byte = 0x00

    @Throws(IOException::class)
    fun simpleCRC(s: InputStream, regIn: Byte): Byte {
        var reg = regIn
        val bitMask: Byte = (1 shl 7).toByte()

        var value = s.read()
        while (value != -1) {
            val element = value.toByte()

            reg = (reg.toInt() xor element.toInt()).toByte()
            repeat(8) {
                reg = if ((reg.toInt() and bitMask.toInt()) != 0) {
                    ((reg.toInt() shl 1) xor 0x97).toByte()
                } else {
                    (reg.toInt() shl 1).toByte()
                }
            }
            value = s.read()
        }

        reg = (reg.toInt() xor 0x00).toByte()
        return reg
    }

    @Throws(IOException::class)
    fun simpleCRC(buffer: ByteArray, register: Byte): Byte {
        return simpleCRC(ByteArrayInputStream(buffer), register)
    }

    @Throws(IOException::class)
    fun simpleCRC(buffer: ByteArray): Byte {
        return simpleCRC(buffer, INITIAL_REGISTER_VALUE)
    }
}
