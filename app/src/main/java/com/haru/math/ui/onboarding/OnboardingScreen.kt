package com.haru.math.ui.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.haru.math.state.OnboardingViewModel

/**
 * Onboarding infantil: nombre + edad. El perfil se guarda en
 * [com.haru.math.data.settings.ParentalSettingsStore] y se usa para personalizar
 * las frases de Haru durante los 50 niveles.
 */
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onComplete: () -> Unit,
) {
    var nombre by remember { mutableStateOf(viewModel.state.nombre) }
    var edadSeleccionada by remember { mutableStateOf<Int?>(viewModel.state.edad) }

    val edadOpciones = listOf(
        4 to "4 años",
        5 to "5 años",
        6 to "6 años",
        7 to "7 años",
        8 to "8+ años",
    )

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HaruMascot()
        Spacer(Modifier.height(24.dp))

        Card(
            shape = RoundedCornerShape(20.dp),
            elevation = 2.dp,
            backgroundColor = Color.White,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    "¡Hola! Soy Haru, tu compañera de aprendizaje.",
                    style = MaterialTheme.typography.h5,
                    color = Color(0xFF333333),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Tu nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Haru te recordará tu nombre en cada nivel.",
                    style = MaterialTheme.typography.body2,
                    color = Color(0xFF666666),
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Card(
            shape = RoundedCornerShape(20.dp),
            elevation = 2.dp,
            backgroundColor = Color.White,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    "¿Cuántos años tienes?",
                    style = MaterialTheme.typography.h5,
                    color = Color(0xFF333333),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for ((edad, label) in edadOpciones) {
                        EdadChip(
                            label = label,
                            selected = edadSeleccionada == edad,
                            onClick = {
                                edadSeleccionada = edad
                                viewModel.onEdadSeleccionada(edad)
                            },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Haru adaptará su tono y vocabulario para ti.",
                    style = MaterialTheme.typography.body2,
                    color = Color(0xFF666666),
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(Modifier.height(32.dp))

        Button(
            onClick = {
                val edad = edadSeleccionada ?: return@Button
                viewModel.onNombreYEdadGuardados(nombre, edad)
                onComplete()
            },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = edadSeleccionada != null,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFF4A90E2)),
        ) {
            Text(
                "Empezar a aprender",
                style = MaterialTheme.typography.h5,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Chip compacto de edad compatible con Material 2. */
@Composable
private fun EdadChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(50),
        elevation = 0.dp,
        backgroundColor = if (selected) Color(0xFF4A90E2) else Color(0xFFF0F0F0),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.body2,
            color = if (selected) Color.White else Color(0xFF333333),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

/** Tarjeta de la mascota Haru en el onboarding. */
@Composable
fun HaruMascot() {
    Canvas(Modifier.size(120.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(Color(0xFFFFC800), radius = 48.dp.toPx(), center = center)
        drawCircle(
            Color.White,
            radius = 10.dp.toPx(),
            center = Offset(center.x - 20.dp.toPx(), center.y - 10.dp.toPx()),
        )
        drawCircle(
            Color.White,
            radius = 10.dp.toPx(),
            center = Offset(center.x + 20.dp.toPx(), center.y - 10.dp.toPx()),
        )
        drawCircle(
            Color(0xFF2B70C9),
            radius = 6.dp.toPx(),
            center = Offset(center.x - 20.dp.toPx(), center.y - 10.dp.toPx()),
        )
        drawCircle(
            Color(0xFF2B70C9),
            radius = 6.dp.toPx(),
            center = Offset(center.x + 20.dp.toPx(), center.y - 10.dp.toPx()),
        )
    }
}
