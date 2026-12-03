package com.aegis.baswip.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.baswip.ui.BasUiState
import com.aegis.baswip.ui.theme.BrandMaroon
import com.aegis.baswip.ui.theme.InkDark
import com.aegis.baswip.ui.theme.InkMuted

@Composable
fun SettingsScreen(
    state: BasUiState,
    onSaveAndSync: (String, String) -> Unit
) {
    var url by remember(state.scriptUrl) { mutableStateOf(state.scriptUrl) }
    var pin by remember(state.editPin) { mutableStateOf(state.editPin) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Google Sheet Connection (100% Free)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandMaroon
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Apps Script Web App URL") },
                        placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                        singleLine = false,
                        maxLines = 3
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Optional Edit PIN (if set in Code.gs)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    Button(
                        onClick = { onSaveAndSync(url, pin) },
                        enabled = !state.isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandMaroon),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (state.isLoading) "Syncing..." else "Save & Sync Now")
                    }
                    if (state.updatedAt.isNotBlank()) {
                        Text(
                            "Last synced: ${state.updatedAt} (${state.projects.size} projects)",
                            fontSize = 12.sp,
                            color = InkMuted
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "How to Connect",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandMaroon
                    )
                    val steps = listOf(
                        "1. Open your Google Sheet → Extensions → Apps Script.",
                        "2. Paste 'WIP Dashboard Code.gs' into Code.gs and 'WIP Dashboard Index.html' into Index.html.",
                        "3. Click Deploy → New deployment → Web app.",
                        "4. Set Execute as: Me, and Who has access: Anyone.",
                        "5. Copy the Web App URL (.../exec) and paste it above."
                    )
                    steps.forEach { s ->
                        Text(s, fontSize = 13.sp, color = InkDark)
                    }
                }
            }
        }
    }
}
