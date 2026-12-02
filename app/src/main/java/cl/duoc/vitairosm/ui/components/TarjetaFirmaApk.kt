package cl.duoc.vitairosm.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.vitairosm.util.Formato
import cl.duoc.vitairosm.util.InfoFirmaApk

/** Muestra si el APK instalado es el release firmado con la .jks o una compilación de prueba (debug). */
@Composable
fun TarjetaFirmaApk(info: InfoFirmaApk, modifier: Modifier = Modifier) {
    var expandido by rememberSaveable { mutableStateOf(false) }
    val colores = if (info.esRelease) {
        CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    } else {
        CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        )
    }

    Card(modifier = modifier.fillMaxWidth().animateContentSize(), colors = colores) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    if (info.esRelease) Icons.Default.Lock else Icons.Default.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        if (info.esRelease) "APK firmado (release)" else "Compilación de prueba (debug)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "v${info.versionName} (code ${info.versionCode}) · ${info.paquete}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                TextButton(onClick = { expandido = !expandido }) {
                    Text(if (expandido) "Ocultar" else "Ver firma")
                }
            }

            AnimatedVisibility(
                visible = expandido,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Dato("Titular del certificado", info.titular)
                    Dato("Algoritmo", info.algoritmo)
                    info.validoHasta?.let { Dato("Válido hasta", Formato.fechaHora(it)) }
                    Text("Huella SHA-256 del certificado", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(info.sha256Certificado, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                    if (!info.esRelease) {
                        Text(
                            "Instala el APK firmado con vitairos-academico.jks para ver el certificado del proyecto.",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Dato(etiqueta: String, valor: String) {
    Column {
        Text(etiqueta, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Text(valor, style = MaterialTheme.typography.bodySmall)
    }
}
