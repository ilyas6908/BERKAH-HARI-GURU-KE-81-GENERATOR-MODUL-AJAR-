package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig

data class AppReleaseEntry(
    val versionName: String,
    val buildNumber: Int,
    val date: String,
    val summary: String
)

object AppVersionTracker {
    private const val PREFS_NAME = "ajarmerdeka_version_prefs"
    private const val KEY_LAST_SEEN_CODE = "last_seen_version_code"

    val releaseHistory: List<AppReleaseEntry> = listOf(
        AppReleaseEntry(
            versionName = "1.2.0",
            buildNumber = 3,
            date = "2026-12-22",
            summary = "Mode Multi-Sekolah dinamis, editor identitas & logo sekolah, serta notifikasi update dengan seri versi."
        ),
        AppReleaseEntry(
            versionName = "1.1.0",
            buildNumber = 2,
            date = "2026-12-22",
            summary = "Linear Magic Border, WA Admin 08315882350 bisa dipindah, foto profil guru, footer dinamis, dan instalasi multi-device."
        ),
        AppReleaseEntry(
            versionName = "1.0.0",
            buildNumber = 1,
            date = "2026-12-22",
            summary = "Rilis awal AjarMerdeka Studio dengan generator RPP+, LKPD Pro+, ekspor PDF A4, dan kalender agenda."
        )
    )

    fun currentSeriesLabel(
        versionName: String = BuildConfig.VERSION_NAME,
        versionCode: Int = BuildConfig.VERSION_CODE
    ): String = "v$versionName • Build $versionCode"

    fun latestNotes(): String = releaseHistory.firstOrNull()?.summary
        ?: "Pembaruan performa dan fitur terbaru AjarMerdeka."

    /**
     * Returns an update toast message when the app opens on a newer versionCode
     * than the last seen one, and records the current versionCode so it only notifies once per update.
     */
    fun consumeUpdateToastMessage(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastSeen = prefs.getInt(KEY_LAST_SEEN_CODE, -1)
        val current = BuildConfig.VERSION_CODE
        if (lastSeen < current) {
            prefs.edit().putInt(KEY_LAST_SEEN_CODE, current).apply()
            return if (lastSeen == -1) {
                "Selamat datang di AjarMerdeka ${currentSeriesLabel()}."
            } else {
                "Aplikasi diperbarui ke ${currentSeriesLabel()}: ${latestNotes()}"
            }
        }
        return null
    }
}

@Composable
fun AppVersionInfoDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.NewReleases,
                contentDescription = "Informasi Versi Aplikasi",
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Seri Versi ${AppVersionTracker.currentSeriesLabel()}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Setiap pembaruan AjarMerdeka diberi seri versi agar sekolah dan guru mudah memantau fitur terbaru.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AppVersionTracker.releaseHistory.forEach { entry ->
                    val isCurrent = entry.buildNumber == BuildConfig.VERSION_CODE
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "v${entry.versionName} • Build ${entry.buildNumber}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isCurrent) "Terbaru" else entry.date,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = entry.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_version_dialog_button")
            ) {
                Text("Tutup")
            }
        }
    )
}
