package com.example.budstile

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import java.io.IOException
import java.util.UUID

/**
 * Отправка команды смены режима шумоподавления по Bluetooth RFCOMM (SPP).
 * Формат кадра и ID сообщения взяты из открытого описания протокола Galaxy Buds
 * (проект GalaxyBudsClient). Для Buds4 Pro НЕ проверено.
 */
object BudsController {

    enum class Mode(val code: Int, val label: String) {
        OFF(0, "Выкл"),
        ANC(1, "ANC"),
        AMBIENT(2, "Прозрачность"),
        ADAPTIVE(3, "Адаптивный")
    }

    // Если не подключается, поменяйте порядок или добавьте UUID
    private val UUIDS = listOf(
        "2e73a4ad-332d-41fc-90e2-16bef06523f2",
        "00001101-0000-1000-8000-00805f9b34fb"
    ).map(UUID::fromString)

    private const val MSG_NOISE_CONTROLS = 120

    private fun crc16(data: ByteArray): Int {
        var crc = 0
        for (b in data) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if (crc and 0x8000 != 0) (crc shl 1) xor 0x1021 else crc shl 1
                crc = crc and 0xFFFF
            }
        }
        return crc
    }

    private fun frame(id: Int, payload: ByteArray): ByteArray {
        val body = byteArrayOf(id.toByte()) + payload
        val crc = crc16(body)
        val size = body.size + 2
        return byteArrayOf(0xFD.toByte(), (size and 0xFF).toByte(), ((size shr 8) and 0x0F).toByte()) +
            body +
            byteArrayOf((crc and 0xFF).toByte(), ((crc shr 8) and 0xFF).toByte(), 0xDD.toByte())
    }

    /** Возвращает null при успехе, иначе короткое описание ошибки. */
    @SuppressLint("MissingPermission")
    fun setMode(ctx: Context, mode: Mode): String? {
        try {
            if (ctx.checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)
                != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) return "Нет разрешения BT"

            val adapter: BluetoothAdapter =
                (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
                    ?: return "Нет Bluetooth"
            if (!adapter.isEnabled) return "BT выключен"

            val device = adapter.bondedDevices
                .filter { it.name?.contains("Buds", ignoreCase = true) == true }
                .sortedByDescending { it.name?.contains("Buds4", ignoreCase = true) == true }
                .firstOrNull() ?: return "Buds не найдены"

            val packet = frame(MSG_NOISE_CONTROLS, byteArrayOf(mode.code.toByte()))
            var lastError = "Ошибка связи"
            for (uuid in UUIDS) {
                try {
                    device.createRfcommSocketToServiceRecord(uuid).use { socket ->
                        socket.connect()
                        socket.outputStream.write(packet)
                        socket.outputStream.flush()
                        Thread.sleep(400)
                    }
                    return null
                } catch (e: IOException) {
                    lastError = "Сокет: " + (e.message ?: "ошибка").take(25)
                }
            }
            return lastError
        } catch (t: Throwable) {
            return (t.javaClass.simpleName).take(30)
        }
    }
}
