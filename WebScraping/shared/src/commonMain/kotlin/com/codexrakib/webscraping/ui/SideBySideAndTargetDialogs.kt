package com.codexrakib.webscraping.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.codexrakib.webscraping.model.formatBdt
import kotlin.math.roundToInt

@Composable
fun TargetPriceDialog(
    productName: String,
    currentLowestBdt: Int?,
    existingTargetBdt: Int?,
    onSaveTarget: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    var inputText by remember(existingTargetBdt, currentLowestBdt) {
        val seed = existingTargetBdt
            ?: currentLowestBdt?.let { ((it * 0.95f).roundToInt() / 100) * 100 }
        mutableStateOf(seed?.toString().orEmpty())
    }
    val parsedTarget = inputText.trim().toIntOrNull()
    val isValid = parsedTarget != null && parsedTarget > 0

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(20.dp),
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Set Target Price Alert",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                )
                Text(
                    text = productName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.TextSecondary,
                )
                if (currentLowestBdt != null) {
                    Text(
                        text = "Current lowest: ${formatBdt(currentLowestBdt)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.EmeraldDark,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15).forEach { pct ->
                            val discounted = ((currentLowestBdt * (100 - pct) / 100f).roundToInt() / 100) * 100
                            FilterChip(
                                selected = parsedTarget == discounted,
                                onClick = { inputText = discounted.toString() },
                                label = { Text("-$pct%") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AppColors.EmeraldSoft,
                                    selectedLabelColor = AppColors.EmeraldDark,
                                    containerColor = AppColors.Background,
                                ),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { value ->
                        if (value.all { it.isDigit() } && value.length <= 8) {
                            inputText = value
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Target price in BDT (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (existingTargetBdt != null) {
                        TextButton(onClick = {
                            onSaveTarget(null)
                            onDismiss()
                        }) {
                            Text("Remove", color = AppColors.Crimson)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (isValid) {
                                    onSaveTarget(parsedTarget)
                                    onDismiss()
                                }
                            },
                            enabled = isValid,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppColors.Emerald,
                                contentColor = Color.White,
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text("Save Alert", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
