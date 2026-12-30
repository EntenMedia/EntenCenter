package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import de.entencenter.app.PhoneTabletWebActivity

/**
 * Starteinstieg für Handy, Tablet und Fernseher.
 *
 * Alle Geräte nutzen den EntenCenter2-WebView-Pfad (assets/www + Bridge): gleiche Anmeldung,
 * gleiche NAS-Protokolle und gleiche Funktionen. Die native TV-Oberfläche bleibt im Projekt,
 * wird aber nicht gestartet.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val webIntent = Intent(this, PhoneTabletWebActivity::class.java).apply {
            action = intent?.action
            data = intent?.data
            intent?.extras?.let { putExtras(it) }
        }
        startActivity(webIntent)
        finish()
    }
}
