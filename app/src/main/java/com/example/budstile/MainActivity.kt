package com.example.budstile

import android.Manifest
import android.os.Bundle
import android.widget.TextView
import android.app.Activity

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 1)
        setContentView(TextView(this).apply {
            setPadding(48, 96, 48, 48)
            textSize = 16f
            text = "1. Разрешите доступ к Bluetooth.\n" +
                "2. Откройте шторку, нажмите карандаш и добавьте плитку «Шумоподавление».\n" +
                "3. Нажатие переключает: Выкл → ANC → Прозрачность."
        })
    }
}
