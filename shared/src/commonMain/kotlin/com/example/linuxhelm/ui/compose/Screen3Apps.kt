package com.example.linuxhelm.ui.compose

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.linuxhelm.ui.ulxComponentes.ColumnConBarra
import com.example.linuxhelm.ui.ulxComponentes.DialogoAviso
import com.example.linuxhelm.ui.ulxLib.AppCatalogo
import com.example.linuxhelm.ui.ulxLib.Estado3Apps
import com.example.linuxhelm.ui.ulxLib.Instalacion3Apps
import com.example.linuxhelm.ui.ulxLib.ReleaseGitHub
import com.example.linuxhelm.ui.ulxLib.catalogo3Apps
import com.example.linuxhelm.ui.ulxLib.consultarUltimaRelease
import com.example.linuxhelm.ui.ulxLib.descargarYInstalar
import com.example.linuxhelm.ui.ulxLib.desinstalarApp
import com.example.linuxhelm.ui.ulxLib.ejecutarApp
import com.example.linuxhelm.ui.ulxLib.estado3Apps
import com.example.linuxhelm.ui.ulxLib.leerInstalacion
import com.example.linuxhelm.ui.ulxLib.ulxColor
import com.example.linuxhelm.ui.ulxLib.ulxLang
import com.example.linuxhelm.ui.ulxLib.urlRepositorio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Pantalla "Apps de terceros": lista el catálogo ([catalogo3Apps], definido
 * a mano en `ulxCatalogo3Apps.kt`) y permite instalar/actualizar/ejecutar/
 * eliminar cada app descargando su última release de GitHub a `3apps/`.
 *
 * Lleva aviso de que son apps de terceros y un diálogo de aviso legal con la
 * licencia de cada programa del catálogo (campo `licencia`).
 *
 * Solo pinta: la consulta, la descarga y la ejecución son funciones de
 * `ulxLib/ulx3Apps.kt` lanzadas en `Dispatchers.IO` desde el scope de la
 * composición. Mientras una descarga va en curso, la fila muestra su
 * progreso y sus botones quedan inactivos.
 */
@Preview
@Composable
fun Screen3Apps() {
    val scope = rememberCoroutineScope()

    var cargando by remember { mutableStateOf(true) }
    var filas by remember { mutableStateOf(emptyList<FilaApps>()) }
    /** id → porcentaje de descarga (-1 = indeterminado); sin entrada = sin descarga. */
    var progresos by remember { mutableStateOf(emptyMap<String, Int>()) }
    var aviso by remember { mutableStateOf<String?>(null) }
    /** true → diálogo de aviso legal abierto. */
    var mostrarLegal by remember { mutableStateOf(false) }
    /** Fila cuya eliminación espera confirmación (null = ninguna). */
    var confirmarEliminar by remember { mutableStateOf<FilaApps?>(null) }

    val scrollState = rememberScrollState()

    /**
     * Consulta el catálogo y monta las filas (IO). Con [forzar] se salta la
     * caché de GitHub (botón "Recargar"); sin él, abrir la pantalla no hace
     * petición si la caché tiene menos de 30 min.
     *
     * Las apps se consultan **en paralelo**: con N repos solo se espera al
     * más lento, en vez de sumar N peticiones (y N timeouts) una detrás de
     * otra. Cada fila se monta sola, así que un repo caído no toca al resto.
     */
    fun recargar(forzar: Boolean = false) {
        cargando = true
        scope.launch {
            val resultado = withContext(Dispatchers.IO) {
                coroutineScope {
                    catalogo3Apps
                        .map { app -> async { montarFila(app, forzar) } }
                        .awaitAll()
                }
            }
            filas = resultado
            cargando = false
        }
    }

    LaunchedEffect(Unit) { recargar() }

    /** Descarga la última release de la app y actualiza su fila. */
    fun instalar(fila: FilaApps) {
        val release = fila.release ?: return
        if (progresos.containsKey(fila.app.id)) return   // ya hay una descarga en curso
        progresos = progresos + (fila.app.id to -1)
        scope.launch {
            val instalado = withContext(Dispatchers.IO) {
                var ultimoPct = -2
                descargarYInstalar(fila.app, release) { descargado, total ->
                    // Callback desde el hilo IO: solo se publica si cambió el
                    // porcentaje (100 avisos como máximo, ni uno por chunk).
                    val pct = if (total > 0) {
                        ((descargado * 100) / total).toInt().coerceIn(0, 100)
                    } else -1
                    if (pct != ultimoPct) {
                        ultimoPct = pct
                        progresos = progresos + (fila.app.id to pct)
                    }
                }
            }
            progresos = progresos - fila.app.id
            if (instalado == null) {
                aviso = ulxLang.ErrorDescarga
            } else {
                filas = filas.map {
                    if (it.app.id == fila.app.id) {
                        it.copy(instalado = true, version = release.tag, error = null)
                    } else it
                }
            }
        }
    }

    /** Lanza la app instalada; si no arranca, aviso en diálogo. */
    fun ejecutar(fila: FilaApps) {
        scope.launch {
            val ok = withContext(Dispatchers.IO) { ejecutarApp(fila.app) }
            if (!ok) aviso = "${ulxLang.ErrorAlEjecutar}\n\n${ulxLang.ErrorAlEjecutarDetalle}"
        }
    }

    /**
     * Borra `3apps/<id>/` (binario y manifiesto) y deja la fila como no
     * instalada. La caché de GitHub no se toca. Se le llama tras confirmar
     * en el diálogo: es un borrado definitivo de decenas de MB.
     */
    fun eliminar(fila: FilaApps) {
        scope.launch {
            val ok = withContext(Dispatchers.IO) { desinstalarApp(fila.app) }
            if (ok) {
                filas = filas.map {
                    if (it.app.id == fila.app.id) {
                        it.copy(instalado = false, version = null, error = null)
                    } else it
                }
                aviso = ulxLang.Eliminada
            } else {
                aviso = ulxLang.ErrorEliminar
            }
        }
    }

    ColumnConBarra(
        state = scrollState,
        modifier = Modifier
            .background(ulxColor.fondo)
            .safeContentPadding()
            .fillMaxSize()
            .padding(8.dp)
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = ulxLang.AppsTerceros,
            style = MaterialTheme.typography.headlineSmall,
            color = ulxColor.texto
        )

        Spacer(modifier = Modifier.height(12.dp))

        // ===== Aviso de que son apps de terceros =====
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(ulxColor.div1)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = ulxColor.aviso
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = ulxLang.AppsTercerosAviso,
                style = MaterialTheme.typography.bodySmall,
                color = ulxColor.textoSuave,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { mostrarLegal = true }) {
                Text(
                    text = ulxLang.AvisoLegal,
                    style = MaterialTheme.typography.labelMedium,
                    color = ulxColor.primario
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ===== Acciones =====
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = { recargar(forzar = true) }) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(ulxLang.Recargar)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ===== Lista =====
        when {
            cargando -> Text(
                text = ulxLang.Cargando,
                style = MaterialTheme.typography.bodyMedium,
                color = ulxColor.textoSuave,
                modifier = Modifier.padding(top = 24.dp)
            )

            filas.isEmpty() -> Text(
                // Catálogo vacío = falta editar ulxCatalogo3Apps.kt
                text = ulxLang.SinCatalogo3Apps,
                style = MaterialTheme.typography.bodyMedium,
                color = ulxColor.textoSuave,
                modifier = Modifier
                    .padding(top = 24.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ulxColor.div1)
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            )

            else -> filas.forEachIndexed { index, fila ->
                FilaAppTercero(
                    fila = fila,
                    progreso = progresos[fila.app.id],
                    onInstalar = { instalar(fila) },
                    onEjecutar = { ejecutar(fila) },
                    onEliminar = { confirmarEliminar = fila }
                )
                if (index < filas.lastIndex) {
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    // ===== Aviso (descarga fallida / fallo al ejecutar / borrado) =====
    DialogoAviso(
        mensaje = aviso,
        titulo = ulxLang.AppsTerceros,
        onCerrar = { aviso = null }
    )

    // ===== Confirmación de borrado (desinstalar) =====
    confirmarEliminar?.let { fila ->
        AlertDialog(
            onDismissRequest = { confirmarEliminar = null },
            title = { Text(ulxLang.Eliminar) },
            text = {
                Text("${fila.app.nombreVisible} — ${ulxLang.EliminarConfirmar}")
            },
            confirmButton = {
                TextButton(onClick = {
                    val porBorrar = fila
                    confirmarEliminar = null
                    eliminar(porBorrar)
                }) {
                    Text(ulxLang.Eliminar)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarEliminar = null }) {
                    Text(ulxLang.Cerrar)
                }
            }
        )
    }

    // ===== Aviso legal y licencias =====
    if (mostrarLegal) {
        AlertDialog(
            onDismissRequest = { mostrarLegal = false },
            title = { Text(ulxLang.AvisoLegal) },
            text = {
                Column {
                    Text(
                        text = ulxLang.AvisoLegalCuerpo,
                        style = MaterialTheme.typography.bodySmall,
                        color = ulxColor.texto
                    )
                    if (catalogo3Apps.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = ulxLang.Licencias,
                            style = MaterialTheme.typography.labelMedium,
                            color = ulxColor.texto
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        catalogo3Apps.forEach { app ->
                            Text(
                                text = "· ${app.nombreVisible}: " +
                                    (app.licencia ?: ulxLang.LicenciaNoInformada),
                                style = MaterialTheme.typography.bodySmall,
                                color = ulxColor.textoSuave
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarLegal = false }) {
                    Text(ulxLang.Cerrar)
                }
            }
        )
    }
}

/** Fila de la lista: qué app es, su estado y sus botones. */
private data class FilaApps(
    val app: AppCatalogo,
    /** Última release de GitHub (null = la consulta falló). */
    val release: ReleaseGitHub?,
    /** Ya hay ejecutable en `3apps/<id>/`. */
    val instalado: Boolean,
    /** Versión anotada en `instalada.json` (null = desconocida). */
    val version: String?,
    /** Mensaje de error de la consulta, si la hubo. */
    val error: String?
)

/**
 * Monta la fila de una app: su última release de GitHub (o el error) y lo
 * que hay instalado en su carpeta.
 *
 * Cualquier fallo se convierte en fila sin release en vez de propagarse, y
 * un fallo de una app no afecta a las demás. Llamar desde `Dispatchers.IO`.
 */
private fun montarFila(app: AppCatalogo, forzar: Boolean): FilaApps {
    val release = try {
        consultarUltimaRelease(app, forzar)
    } catch (e: Exception) {
        null
    }
    val instalacion = try {
        leerInstalacion(app)
    } catch (e: Exception) {
        Instalacion3Apps(null, null)
    }
    return FilaApps(
        app = app,
        release = release,
        instalado = instalacion.ejecutable != null,
        version = instalacion.version,
        // Solo es error de consulta si además no hay caché con la que
        // mostrar la última versión conocida.
        error = if (release == null) ulxLang.ErrorConsultaGitHub else null
    )
}

/**
 * Tarjeta de una app del catálogo: icono inicial, nombre + insignia de
 * estado, repo, descripción, licencia y, a la derecha, sus botones.
 *
 * - **Instalar/Actualizar** solo aparece si la consulta a GitHub funcionó;
 *   mientras descarga, se sustituye por la barra de progreso.
 * - **Ejecutar** y **Eliminar** solo aparecen con la app instalada
 *   (eliminar pide confirmación en el llamante).
 * - El repo es un **hipervínculo**: abre la página del proyecto en el
 *   navegador por defecto (`urlRepositorio`).
 * - La licencia es la del catálogo; si no está informada se marca en ámbar.
 * - La insignia usa la paleta: gris = no instalada, verde = instalada,
 *   ámbar = actualizable.
 */
@Composable
private fun FilaAppTercero(
    fila: FilaApps,
    /** Porcentaje 0-100, -1 = indeterminado, null = sin descarga. */
    progreso: Int?,
    onInstalar: () -> Unit,
    onEjecutar: () -> Unit,
    onEliminar: () -> Unit
) {
    val estado = estado3Apps(fila.instalado, fila.version, fila.release?.tag)
    val uriHandler = LocalUriHandler.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ulxColor.div1)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Icono provisional con la inicial (mismo placeholder que Lanzadores)
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ulxColor.primarioSuave),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = fila.app.nombreVisible.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = ulxColor.primario
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = fila.app.nombreVisible,
                    style = MaterialTheme.typography.titleSmall,
                    color = ulxColor.texto,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                InsigniaEstado(estado, fila.version, fila.release?.tag)
            }

            // Repo = hipervínculo a la página del proyecto en el navegador
            Text(
                text = fila.app.repo,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = ulxColor.primario,
                textDecoration = TextDecoration.Underline,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clickable { uriHandler.openUri(urlRepositorio(fila.app)) }
                    .pointerHoverIcon(PointerIcon.Hand)
            )

            if (!fila.app.descripcion.isNullOrBlank()) {
                Text(
                    text = fila.app.descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = ulxColor.textoSuave,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Licencia del proyecto (si el catálogo no la trae, se avisa)
            Text(
                text = "${ulxLang.Licencia}: " +
                    (fila.app.licencia ?: ulxLang.LicenciaNoInformada),
                style = MaterialTheme.typography.labelSmall,
                color = if (fila.app.licencia.isNullOrBlank()) ulxColor.aviso
                else ulxColor.textoSuave,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            fila.error?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = ulxColor.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Barra de progreso mientras dura la descarga
            if (progreso != null) {
                Spacer(modifier = Modifier.height(6.dp))
                // Mismo trazado y mismos colores en los dos modos: solo cambia
                // si se conoce el porcentaje (determinada) o no (indeterminada).
                val barra = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                if (progreso >= 0) {
                    LinearProgressIndicator(
                        progress = { progreso / 100f },
                        modifier = barra,
                        color = ulxColor.primario,
                        trackColor = ulxColor.div2
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = barra,
                        color = ulxColor.primario,
                        trackColor = ulxColor.div2
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (progreso >= 0) "${ulxLang.Descargando} $progreso%"
                    else ulxLang.Descargando,
                    style = MaterialTheme.typography.labelSmall,
                    color = ulxColor.textoSuave
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Botones a la derecha; mientras descarga, ninguno activo.
        // "Instalar" y "Actualizar" son el mismo botón con otra etiqueta, así
        // que se decide UNA sola vez si toca pintarlo: de ahí sale también la
        // separación con los de abajo (antes esta condición estaba calculada
        // dos veces, en el `when` y en el `Spacer`).
        Column(horizontalAlignment = Alignment.End) {
            val instalarVisible = progreso == null && fila.release != null &&
                estado != Estado3Apps.Instalada

            if (instalarVisible) {
                Button(onClick = onInstalar) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (estado == Estado3Apps.Actualizable) ulxLang.Actualizar
                        else ulxLang.Instalar
                    )
                }
            }

            if (fila.instalado) {
                if (instalarVisible) Spacer(modifier = Modifier.height(4.dp))

                OutlinedButton(onClick = onEjecutar, enabled = progreso == null) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(ulxLang.Ejecutar)
                }

                // Desinstalar: borra 3apps/<id>/ (el llamante pide confirmación).
                // En rojo (borde, fondo tenue y contenido) para que se lea como
                // acción destructiva, distinta de Ejecutar/Instalar.
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onEliminar,
                    enabled = progreso == null,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ulxColor.error.copy(alpha = 0.12f),
                        contentColor = ulxColor.error
                    ),
                    border = BorderStroke(1.dp, ulxColor.error)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(ulxLang.Eliminar)
                }
            }
        }
    }
}

/**
 * Insignia del estado: gris "No instalada · vX" (si se conoce la última
 * release), verde "Instalada vX", ámbar "Actualizable → vY" (los colores
 * salen de la paleta de [ulxColor]).
 */
@Composable
private fun InsigniaEstado(estado: Estado3Apps, version: String?, ultimaTag: String?) {
    val (texto, fondo, color) = when (estado) {
        // Aunque no esté instalada se muestra qué versión se obtendría.
        Estado3Apps.NoInstalada -> Triple(
            ultimaTag?.let { "${ulxLang.NoInstalada} · v$it" } ?: ulxLang.NoInstalada,
            ulxColor.div2,
            ulxColor.textoSuave
        )
        Estado3Apps.Instalada -> Triple(
            version?.let { "${ulxLang.Instalada} · v$it" } ?: ulxLang.Instalada,
            ulxColor.exito,
            ulxColor.sobrePrimario
        )
        Estado3Apps.Actualizable -> Triple(
            "${ulxLang.Actualizable} → v$ultimaTag",
            ulxColor.aviso,
            ulxColor.sobrePrimario
        )
    }
    Text(
        text = texto,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(fondo)
            .padding(horizontal = 6.dp, vertical = 1.dp)
    )
}
