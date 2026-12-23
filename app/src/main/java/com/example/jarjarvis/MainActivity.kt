package com.example.jarvis

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Jar crash guard: stores the last uncaught crash so Diagnostics can show it later.
 * Never stores secrets, keys, audio or the lock sentence.
 */
object JarCrashGuard {
    private const val PREFS = "jar_crash"
    private const val KEY_LAST = "last_crash"

    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val text = buildString {
                    append(stamp)
                    append('\n')
                    append(throwable.javaClass.name)
                    append(": ")
                    append(throwable.message ?: "")
                    append('\n')
                    append(throwable.stackTraceToString().take(6000))
                }
                app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LAST, text)
                    .apply()
            } catch (_: Throwable) {
                // Never let crash logging break the crash handler itself.
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun lastCrash(context: Context): String =
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LAST, null) ?: "No crash recorded"

    fun clear(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_LAST)
            .apply()
    }
}

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* optional */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        JarCrashGuard.install(this)
        enableEdgeToEdge()
        setContent {
            JarTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF030507))
                ) {
                    JarNavigation()
                    FirstBootIntro(
                        onAllow = { requestNotificationPermission() }
                    )
                }
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

/**
 * First-launch explanation dialog. Permissions are asked only when they are actually needed,
 * this just tells the owner what Jar will use and why.
 */
@Composable
private fun FirstBootIntro(onAllow: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("jar_prefs", Context.MODE_PRIVATE)
    }
    var visible by remember { mutableStateOf(!prefs.getBoolean("intro_shown", false)) }

    if (!visible) return

    fun close(allow: Boolean) {
        prefs.edit().putBoolean("intro_shown", true).apply()
        visible = false
        if (allow) onAllow()
    }

    AlertDialog(
        onDismissRequest = { close(false) },
        containerColor = Color(0xFF070B10),
        titleContentColor = Color(0xFF00E5FF),
        textContentColor = Color(0xFFBFE9F2),
        title = {
            Text(
                text = "JAR // FIRST BOOT",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
        },
        text = {
            Text(
                text = "Jar asks for permissions only when you use them:\n\n" +
                    "• Microphone — voice commands and listening\n" +
                    "• Notifications — background listener and alerts\n" +
                    "• Camera / photos — hologram, notes and app building\n" +
                    "• Contacts / calls — calling by voice\n" +
                    "• Accessibility — phone control, unlock and ad-skip\n" +
                    "• Overlay — hiding the lock screen during unlock\n\n" +
                    "Nothing leaves your phone unless you connect an AI provider.",
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        },
        confirmButton = {
            TextButton(onClick = { close(true) }) {
                Text(
                    text = "ALLOW",
                    color = Color(0xFF00E5FF),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = { close(false) }) {
                Text(
                    text = "NOT NOW",
                    color = Color(0xFFFFB300),
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    )
}
