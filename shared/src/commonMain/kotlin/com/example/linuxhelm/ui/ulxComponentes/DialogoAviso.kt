package com.example.linuxhelm.ui.ulxComponentes

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.linuxhelm.ui.ulxLib.ulxLang

/**
 * Diálogo de aviso estándar: título, mensaje y botón **Cerrar**.
 *
 * El cuerpo va con scroll ([ColumnConBarra]) y tope de 300 dp, así los
 * mensajes largos —errores de ejecución con su detalle, respuestas de
 * comandos…— se leen enteros en ventanas bajas en lugar de salir cortados.
 *
 * Sustituye al bloque `aviso?.let { AlertDialog(…) }` que estaba repetido en
 * `ScreenLanzadores` y `Screen3Apps`. La decisión de **cuándo** mostrarlo
 * sigue siendo de la pantalla (su estado `aviso`): aquí solo se pinta.
 *
 * @param mensaje  texto a mostrar; null → no se pinta nada.
 * @param titulo   cabecera del diálogo (normalmente el nombre de la pantalla).
 * @param onCerrar se invoca al pulsar Cerrar o al descartar (clic fuera).
 */
@Composable
fun DialogoAviso(mensaje: String?, titulo: String, onCerrar: () -> Unit) {
    if (mensaje == null) return

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(titulo) },
        text = {
            val scroll = rememberScrollState()
            ColumnConBarra(
                state = scroll,
                modifier = Modifier
                    .heightIn(max = 300.dp)
                    .verticalScroll(scroll)
            ) {
                Text(mensaje)
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar) {
                Text(ulxLang.Cerrar)
            }
        }
    )
}
