package com.mandopro.app

import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

data class InstalledGame(val packageName: String, val label: String)

class MainActivity : AppCompatActivity() {

    private lateinit var games: List<InstalledGame>
    private lateinit var spinnerGames: Spinner

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        spinnerGames = findViewById(R.id.spinnerGames)
        games = loadInstalledApps()
        spinnerGames.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, games.map { it.label }
        )

        findViewById<Button>(R.id.btnOverlayPermission).setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                ))
            }
        }

        findViewById<Button>(R.id.btnAccessibilityPermission).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Button>(R.id.btnEditProfile).setOnClickListener {
            val game = games.getOrNull(spinnerGames.selectedItemPosition) ?: return@setOnClickListener
            startActivity(Intent(this, ProfileEditorActivity::class.java).apply {
                putExtra(OverlayControllerService.EXTRA_PACKAGE_NAME, game.packageName)
                putExtra(OverlayControllerService.EXTRA_DISPLAY_NAME, game.label)
            })
        }

        findViewById<Button>(R.id.btnStart).setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                toast("Primero activá el permiso de superposición")
                return@setOnClickListener
            }
            if (!isAccessibilityServiceEnabled()) {
                AlertDialog.Builder(this)
                    .setTitle("Falta un paso")
                    .setMessage("Activá \"Mando Pro\" dentro de Accesibilidad para que el control pueda tocar el juego por vos.")
                    .setPositiveButton("Ir a ajustes") { _, _ -> startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                    .setNegativeButton("Cancelar", null)
                    .show()
                return@setOnClickListener
            }
            val game = games.getOrNull(spinnerGames.selectedItemPosition) ?: return@setOnClickListener
            startForegroundService(Intent(this, OverlayControllerService::class.java).apply {
                putExtra(OverlayControllerService.EXTRA_PACKAGE_NAME, game.packageName)
                putExtra(OverlayControllerService.EXTRA_DISPLAY_NAME, game.label)
                putExtra(OverlayControllerService.EXTRA_EDIT_MODE, false)
            })
            // Volvemos al launcher para que el usuario abra el juego;
            // el overlay queda flotando encima de lo que sea.
            val launchIntent = packageManager.getLaunchIntentForPackage(game.packageName)
            if (launchIntent != null) startActivity(launchIntent)
        }

        findViewById<Button>(R.id.btnStop).setOnClickListener {
            stopService(Intent(this, OverlayControllerService::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        findViewById<TextView>(R.id.stepOverlay).text =
            "1. Permiso de superposición: " + if (Settings.canDrawOverlays(this)) "activo" else "pendiente"
        findViewById<TextView>(R.id.stepAccessibility).text =
            "2. Servicio de accesibilidad: " + if (isAccessibilityServiceEnabled()) "activo" else "pendiente"
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expected = "$packageName/${InputInjectionAccessibilityService::class.java.name}"
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(":").any { TextUtils.equals(it, expected) }
    }

    /** Lista apps de usuario (no del sistema) como candidatos "juego". */
    private fun loadInstalledApps(): List<InstalledGame> {
        val pm = packageManager
        return pm.getInstalledApplications(0)
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 && it.packageName != packageName }
            .map { InstalledGame(it.packageName, pm.getApplicationLabel(it).toString()) }
            .sortedBy { it.label.lowercase() }
    }

    private fun toast(msg: String) =
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show()
}
