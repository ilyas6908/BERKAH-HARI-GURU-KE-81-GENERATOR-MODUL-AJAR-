package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Tactile modern PIN pad dialog supporting both PIN verification and
 * first-time / reset PIN creation (4-6 digits).
 */
@Composable
fun PortalPinPadDialog(
    title: String,
    subtitle: String,
    isSetupMode: Boolean = false,
    expectedLength: Int = 6,
    errorText: String? = null,
    onSubmitPin: (String) -> Unit,
    onForgotPin: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var pin by remember(title, isSetupMode) { mutableStateOf("") }
    var firstStepPin by remember(title, isSetupMode) { mutableStateOf<String?>(null) }
    var localError by remember(errorText) { mutableStateOf(errorText) }

    val activeTitle = when {
        isSetupMode && firstStepPin != null -> "Konfirmasi PIN Baru"
        isSetupMode -> title
        else -> title
    }
    val activeSubtitle = when {
        isSetupMode && firstStepPin != null -> "Masukkan kembali 4–6 digit PIN untuk memastikan cocok."
        else -> subtitle
    }

    fun handleDigit(d: String) {
        if (pin.length >= expectedLength) return
        localError = null
        val next = pin + d
        pin = next
        if (!isSetupMode && next.length == expectedLength) {
            onSubmitPin(next)
        }
    }

    fun handleConfirm() {
        if (pin.length < 4) {
            localError = "PIN minimal 4 digit angka."
            return
        }
        if (isSetupMode) {
            if (firstStepPin == null) {
                firstStepPin = pin
                pin = ""
                localError = null
            } else if (firstStepPin != pin) {
                localError = "Konfirmasi PIN tidak cocok. Ulangi lagi."
                firstStepPin = null
                pin = ""
            } else {
                onSubmitPin(pin)
            }
        } else {
            onSubmitPin(pin)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isSetupMode) Icons.Filled.VerifiedUser else Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Text(
                    activeTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center
                )
                Text(
                    activeSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Animated PIN indicator dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    repeat(expectedLength) { idx ->
                        val filled = idx < pin.length
                        val dotColor by animateColorAsState(
                            targetValue = when {
                                localError != null -> MaterialTheme.colorScheme.error
                                filled -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outlineVariant
                            },
                            label = "pin_dot_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .size(if (filled) 16.dp else 12.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }

                if (localError != null) {
                    Text(
                        text = localError.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Spacer(Modifier.height(4.dp))
                }

                // 3x4 tactile keypad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("C", "0", "⌫")
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowKeys ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rowKeys.forEach { key ->
                                Surface(
                                    onClick = {
                                        when (key) {
                                            "C" -> { pin = ""; localError = null }
                                            "⌫" -> { if (pin.isNotEmpty()) pin = pin.dropLast(1); localError = null }
                                            else -> handleDigit(key)
                                        }
                                    },
                                    shape = CircleShape,
                                    color = when (key) {
                                        "C", "⌫" -> MaterialTheme.colorScheme.surfaceVariant
                                        else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                    },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .size(62.dp)
                                        .testTag("pin_key_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (key == "⌫") {
                                            Icon(
                                                Icons.AutoMirrored.Filled.Backspace,
                                                contentDescription = "Hapus digit",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            Text(
                                                text = key,
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (key == "C") MaterialTheme.colorScheme.onSurfaceVariant
                                                else MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (!isSetupMode && onForgotPin != null) {
                    TextButton(
                        onClick = onForgotPin,
                        modifier = Modifier.testTag("pin_forgot_btn")
                    ) {
                        Text(
                            "Lupa PIN? Pakai Kode Pemulihan",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { handleConfirm() },
                enabled = pin.length >= 4,
                modifier = Modifier.testTag("pin_confirm_btn")
            ) {
                Text(
                    when {
                        isSetupMode && firstStepPin == null -> "Lanjut"
                        isSetupMode -> "Simpan PIN"
                        else -> "Masuk"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
