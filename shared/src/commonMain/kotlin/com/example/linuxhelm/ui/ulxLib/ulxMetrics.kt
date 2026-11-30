package com.example.linuxhelm.ui.ulxLib

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Una muestra del historial del dashboard, en porcentajes.
 *
 * [tempMax] es la temperatura más alta de los sensores, o -1 si el equipo no
 * expone ninguno (para no dibujar una gráfica de "0 °C" que es mentira).
 */
data class Muestra(val cpuPct: Float, val ramPct: Float, val tempMax: Int)

/**
 * Métricas EN VIVO del equipo para el dashboard de la pantalla principal.
 *
 * Por qué existe esta clase y no se lee todo desde `ScreenPrincipal`:
 *
 * - **Es estado compartido.** El dashboard y las gráficas necesitan los mismos
 *   valores; leerlos dos veces (o pasarlos por la jerarquía de composables)
 *   sería trabajo duplicado y muestras no sincronizadas entre tarjeta y gráfica.
 * - **El muestreo vive en un solo sitio.** `App()` lanza el bucle con
 *   [muestrear] + [INTERVALO_MS]; la pantalla solo pinta el estado. Así la
 *   muestra sigue tomando datos aunque el usuario navegue fuera del dashboard,
 *   y al volver el historial ya está lleno.
 * - **El historial no puede vivir en un `remember`** de la pantalla: se
 *   perdería en cada navegación y la gráfica empezaría de cero.
 *
 * Los valores se actualizan como `mutableStateOf`, así que leerlos dentro de
 * una composición los hace observable: cada 2 s la UI se repinta sola.
 */
object ulxMetrics {

    /**
     * Cadencia de muestreo. 2 s es suficiente para ver movimiento sin que la
     * CPU de la app pese: son media docena de ficheros de /proc en caché.
     */
    const val INTERVALO_MS = 2000L

    /** Muestras conservadas: 60 × 2 s = 2 minutos de historial. */
    const val MAX_MUESTRAS = 60

    /** Última lectura completa del equipo (ver [leerEquipo]). null = sin leer. */
    var equipo by mutableStateOf<EquipoInfo?>(null)

    /** Uso de CPU desde la muestra anterior, en % (0..100). */
    var cpuPct by mutableStateOf(0f)

    /** Uso de RAM, en % (0..100). */
    var ramPct by mutableStateOf(0f)

    /** Historial para las gráficas, de más antigua a más reciente. */
    var historial by mutableStateOf(emptyList<Muestra>())

    /** Contadores de CPU de la lectura anterior: base para el % de uso. */
    private var ticksAnteriores: CpuTicks? = null

    /**
     * Toma una muestra y actualiza el estado.
     *
     * Toda la lectura (ficheros de /proc, /sys y /etc) ocurre en
     * [Dispatchers.IO] y la asignación de estados ya se hace en el hilo que la
     * llama, es decir, el de la UI. Es `suspend` para que el bucle de `App()`
     * pueda esperar a que termine antes de dormir [INTERVALO_MS]: si no, dos
     * muestras se solaparían.
     */
    suspend fun muestrear() {
        val lectura = withContext(Dispatchers.IO) {
            val equipoNuevo = leerEquipo()
            val ticks = leerTicksCpu()
            val pct = usoCpuPct(ticks, ticksAnteriores)
            // Solo se reemplaza la base si se ha leído: si /proc/stat no
            // existe, no se propaga un null que rompería las muestras.
            if (ticks != null) ticksAnteriores = ticks
            Lectura(equipoNuevo, pct, sinSoporteCpu = ticks == null)
        }

        val eq = lectura.equipo
        cpuPct = lectura.cpuPct ?: cpuPct
        equipo = eq
        ramPct = if (eq.ramTotalMb > 0) {
            (eq.ramUsadaMb * 100f / eq.ramTotalMb).coerceIn(0f, 100f)
        } else ramPct

        // La primera muestra de CPU es siempre null (falta la lectura anterior
        // contra la que restar): se salta para que la gráfica no arranque con un
        // 0 % falso. En sistemas sin /proc/stat (no Linux) se registra igual,
        // porque nunca va a llegar una lectura válida.
        val saltarPorCpu = lectura.cpuPct == null && !lectura.sinSoporteCpu
        if (!saltarPorCpu) {
            val tempMax = eq.temperaturas.maxOfOrNull { it.grados } ?: -1
            historial = (historial + Muestra(cpuPct, ramPct, tempMax))
                .takeLast(MAX_MUESTRAS)
        }
    }

    /** Lo que se leyó en una pasada, antes de pasarlo a los estados. */
    private data class Lectura(
        val equipo: EquipoInfo,
        val cpuPct: Float?,
        val sinSoporteCpu: Boolean
    )

    /**
     * Contadores de CPU de la línea agregada (`cpu …`) de `/proc/stat`.
     *
     * Se lee línea a línea (no el fichero entero) y se para en la primera que
     * empiece por "cpu ": en Linux esa es siempre la primera línea, pero así no
     * se asume nada si cambiara el formato.
     */
    private fun leerTicksCpu(): CpuTicks? = try {
        File("/proc/stat").bufferedReader().use { lector ->
            generateSequence { lector.readLine() }
                .firstOrNull { it.startsWith("cpu ") }
                ?.let { parseCpuTicks(it) }
        }
    } catch (_: Exception) {
        null
    }
}
