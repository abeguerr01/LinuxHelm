package com.example.linuxhelm.ui.compose

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linuxhelm.ui.ulxComponentes.TarjetaGrafica
import com.example.linuxhelm.ui.ulxLib.formatUptime
import com.example.linuxhelm.ui.ulxLib.gbDesdeMb
import com.example.linuxhelm.ui.ulxLib.ulxColor
import com.example.linuxhelm.ui.ulxLib.ulxLang
import com.example.linuxhelm.ui.ulxComponentes.ColumnConBarra
import com.example.linuxhelm.ui.ulxLib.ulxMetrics
import kotlin.math.roundToInt

/**
 * Pantalla principal: el DASHBOARD.
 *
 * Antes era un menú de tres botones (el portal hacia el resto de pantallas);
 * ahora es un panel con datos en vivo. La navegación vive en el rail lateral
 * ([RailNavegacion]), así que esta pantalla ya no ofrece accesos: ofrece
 * información.
 *
 * Todos los valores salen de [ulxMetrics], que se muestrea cada 2 s desde
 * `App()`. Por eso aquí NO hay `LaunchedEffect` ni lecturas de /proc: la
 * pantalla solo pinta estado. Los tests de los parsers están en
 * `UlxSysInfoTest`; los del cálculo de uso de CPU, en el mismo fichero.
 */
@Preview
@Composable
fun ScreenPrincipal() {
    val equipo = ulxMetrics.equipo
    val cpuPct = ulxMetrics.cpuPct
    val ramPct = ulxMetrics.ramPct
    val historial = ulxMetrics.historial

    val scrollState = rememberScrollState()

    ColumnConBarra(
        state = scrollState,
        modifier = Modifier
            .background(ulxColor.fondo)
            .safeContentPadding()
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // ===== Cabecera: la misma marca de siempre =====
        Image(
            painter = rememberLogoPainter(),
            contentDescription = "LINUX HELM",
            modifier = Modifier
                .size(96.dp)
                .clip(RoundedCornerShape(14.dp))
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "LINUX HELM",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 6.sp,
            color = ulxColor.primario,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // ===== Tarjetas en vivo =====
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val cores = equipo?.cpuNucleos ?: 0
            val modelo = equipo?.cpuModelo.orEmpty()
            TarjetaStat(
                etiqueta = ulxLang.Cpu,
                valor = "${cpuPct.roundToInt()} %",
                detalle = buildString {
                    if (cores > 0) append("$cores ${ulxLang.Nucleos}")
                    if (modelo.isNotBlank() && modelo != "—") {
                        if (isNotEmpty()) append("  ·  ")
                        append(modelo)
                    }
                }.ifBlank { null },
                color = colorDeUso(cpuPct),
                modifier = Modifier.weight(1f)
            )

            val eq = equipo
            TarjetaStat(
                etiqueta = ulxLang.Ram,
                valor = "${ramPct.roundToInt()} %",
                detalle = if (eq != null && eq.ramTotalMb > 0)
                    "${gbDesdeMb(eq.ramUsadaMb)} / ${gbDesdeMb(eq.ramTotalMb)}"
                else null,
                color = colorDeUso(ramPct),
                modifier = Modifier.weight(1f)
            )

            // Carga media: la primera cifra (1 min) como valor grande y las
            // otras dos (5 y 15 min) como detalle. Solo números, así que no
            // necesita traducción.
            val carga = equipo?.cargaMedia.orEmpty()
            TarjetaStat(
                etiqueta = ulxLang.Carga,
                valor = carga.substringBefore(' ').ifBlank { "—" },
                detalle = carga.substringAfter(' ', "").ifBlank { null },
                modifier = Modifier.weight(1f)
            )

            val temperaturas = equipo?.temperaturas.orEmpty()
            val gradosMax = temperaturas.maxOfOrNull { it.grados }
            TarjetaStat(
                etiqueta = ulxLang.Temperaturas,
                valor = gradosMax?.let { "$it °C" } ?: "—",
                // Etiquetas de sensor ("CPU", "NVMe"…): son universales por
                // decisión de etiquetaTemperatura(), no se traducen.
                detalle = temperaturas.takeIf { it.isNotEmpty() }
                    ?.joinToString(" · ") { it.etiqueta },
                color = colorDeTemperatura(gradosMax),
                modifier = Modifier.weight(1f)
            )

            val uptime = equipo?.uptimeSegundos ?: -1L
            TarjetaStat(
                etiqueta = ulxLang.TiempoEncendido,
                valor = formatUptime(uptime).ifBlank { "—" },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ===== Historial: CPU, RAM y temperatura =====
        Text(
            text = ulxLang.Actividad,
            style = MaterialTheme.typography.titleMedium,
            color = ulxColor.texto,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TarjetaGrafica(
                titulo = ulxLang.Cpu,
                valores = historial.map { it.cpuPct },
                maximo = 100f,
                color = colorDeUso(cpuPct),
                modifier = Modifier.weight(1f)
            )
            TarjetaGrafica(
                titulo = ulxLang.Ram,
                valores = historial.map { it.ramPct },
                maximo = 100f,
                color = colorDeUso(ramPct),
                modifier = Modifier.weight(1f)
            )

            // Solo si el equipo expone sensores: -1 significa "sin sensor" y
            // pintarlo sería una curva de mentira a 0 °C.
            val temperaturas = historial.filter { it.tempMax > 0 }
            if (temperaturas.isNotEmpty()) {
                TarjetaGrafica(
                    titulo = ulxLang.Temperaturas,
                    valores = temperaturas.map { it.tempMax.toFloat() },
                    // Eje fijo de 0 a 100 °C: si el eje se escalara con el
                    // máximo, la curva bailaría con cada muestra.
                    maximo = 100f,
                    color = colorDeTemperatura(temperaturas.last().tempMax),
                    unidad = "°C",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

/**
 * Tarjeta de una métrica puntual: etiqueta arriba, valor grande debajo y un
 * detalle opcional (modelo de CPU, GB usados, sensores…).
 *
 * Todo el texto va con `maxLines = 1` + elipsis: en una fila de cinco tarjetas
 * un valor largo (el modelo de la CPU) tiene que cortarse, no empujar a las
 * vecinas ni romper la fila.
 */
@Composable
private fun TarjetaStat(
    etiqueta: String,
    valor: String,
    detalle: String? = null,
    color: Color = ulxColor.texto,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ulxColor.div1)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelMedium,
            color = ulxColor.textoSuave,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = valor,
            style = MaterialTheme.typography.headlineSmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!detalle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = detalle,
                style = MaterialTheme.typography.bodySmall,
                color = ulxColor.textoSuave,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Color semántico para un porcentaje de uso: azul en valores normales, ámbar
 * a partir del 70 % y rojo a partir del 90 %. Es el mismo criterio de
 * "semáforo" que ya usan los discos en `ScreenInfo`.
 */
private fun colorDeUso(pct: Float): Color = when {
    pct >= 90f -> ulxColor.error
    pct >= 70f -> ulxColor.aviso
    else -> ulxColor.primario
}

/** Color semántico para una temperatura: fría en verde, caliente en rojo. */
private fun colorDeTemperatura(grados: Int?): Color = when {
    grados == null -> ulxColor.desconocido
    grados >= 80 -> ulxColor.error
    grados >= 60 -> ulxColor.aviso
    else -> ulxColor.exito
}
