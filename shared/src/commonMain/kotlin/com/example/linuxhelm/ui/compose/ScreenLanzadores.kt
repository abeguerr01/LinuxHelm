package com.example.linuxhelm.ui.compose

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.linuxhelm.ui.ulxComponentes.ColumnConBarra
import com.example.linuxhelm.ui.ulxLib.CamposEdicion
import com.example.linuxhelm.ui.ulxLib.EntradaDesktop
import com.example.linuxhelm.ui.ulxLib.ResultadoOperacion
import com.example.linuxhelm.ui.ulxLib.borrarLanzador
import com.example.linuxhelm.ui.ulxLib.cargarLanzadores
import com.example.linuxhelm.ui.ulxLib.cargarIconoBitmap
import com.example.linuxhelm.ui.ulxLib.guardarEdicion
import com.example.linuxhelm.ui.ulxLib.herramientaEnTools
import com.example.linuxhelm.ui.ulxLib.limpiarCacheListadosIconos
import com.example.linuxhelm.ui.ulxLib.openScriptDirect
import com.example.linuxhelm.ui.ulxLib.ulxColor
import com.example.linuxhelm.ui.ulxLib.ulxLang
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Pantalla "Accesos directos del menú": listar, editar y borrar los
 * `.desktop` del sistema y del usuario.
 *
 * Es la parte gráfica de la unificación con `ulxDotDesktopCreator`: el botón
 * **Crear** lanza esa herramienta de serie (que ya sabe escribir accesos
 * nuevos con su icono); aquí se gestiona lo existente. Si la herramienta no
 * está desplegada (no está en el proyecto), **Crear** muestra un aviso en vez
 * de fallar en silencio. Toda la lógica vive en `ulxLib/ulxDesktop.kt`, la UI
 * solo pinta y lanza operaciones en IO.
 */
@Preview
@Composable
fun ScreenLanzadores() {
    val scope = rememberCoroutineScope()

    var lanzadores by remember { mutableStateOf(emptyList<EntradaDesktop>()) }
    var cargando by remember { mutableStateOf(true) }
    var busqueda by remember { mutableStateOf("") }

    // Diálogos
    var editando by remember { mutableStateOf<EntradaDesktop?>(null) }
    var borrando by remember { mutableStateOf<EntradaDesktop?>(null) }
    var sinHerramienta by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }

    val scrollState = rememberScrollState()

    /** Recarga el listado desde disco (IO). */
    fun recargar() {
        // Pueden haberse creado iconos nuevos en esta recarga (p. ej. con
        // ulxDotDesktopCreator): la caché de listados de directorios, si no,
        // no vería los ficheros recién escritos hasta reiniciar.
        limpiarCacheListadosIconos()
        cargando = true
        scope.launch {
            val lista = withContext(Dispatchers.IO) { cargarLanzadores() }
            lanzadores = lista
            cargando = false
        }
    }

    LaunchedEffect(Unit) { recargar() }

    // Filtro: nombre, comentario, comando o id (sin distinguir mayúsculas)
    val q = busqueda.trim().lowercase()
    val visibles = if (q.isEmpty()) lanzadores else lanzadores.filter { e ->
        e.nombre.lowercase().contains(q) ||
            (e.comentario?.lowercase()?.contains(q) == true) ||
            (e.exec?.lowercase()?.contains(q) == true) ||
            e.id.lowercase().contains(q)
    }

    /**
     * Traduce el resultado de guardar/borrar al mensaje de la UI. Los tres
     * casos salen del mismo sitio (`ResultadoOperacion`) para que el texto
     * nunca diga "guardado" si el comando falló.
     */
    fun mensajeDe(resultado: ResultadoOperacion, ok: String, cancelado: String, error: String): String =
        when (resultado) {
            ResultadoOperacion.Ok -> ok
            ResultadoOperacion.Cancelado -> cancelado
            ResultadoOperacion.Error -> error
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
            text = ulxLang.Lanzadores,
            style = MaterialTheme.typography.headlineSmall,
            color = ulxColor.texto
        )

        Spacer(modifier = Modifier.height(12.dp))

        // ===== Buscador =====
        OutlinedTextField(
            value = busqueda,
            onValueChange = { busqueda = it },
            label = { Text(ulxLang.Buscar) },
            singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = ulxColor.textoSuave
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ulxColor.primario,
                unfocusedBorderColor = ulxColor.borde,
                focusedLabelColor = ulxColor.primario,
                unfocusedLabelColor = ulxColor.textoSuave,
                focusedTextColor = ulxColor.texto,
                unfocusedTextColor = ulxColor.texto,
                cursorColor = ulxColor.primario,
                focusedLeadingIconColor = ulxColor.primario,
                unfocusedLeadingIconColor = ulxColor.textoSuave
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // ===== Acciones =====
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Crear → lanza la herramienta de serie ulxDotDesktopCreator
            // (GUI, sin terminal: su metadata.json declara terminal=false).
            // Si no está desplegada, aviso en vez de fallar en silencio.
            Button(onClick = {
                val herramienta = herramientaEnTools("ulxDotDesktopCreator")
                if (herramienta == null) {
                    sinHerramienta = true
                    return@Button
                }
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        openScriptDirect(herramienta.absolutePath)
                    }
                    if (!ok) aviso = ulxLang.ErrorAlEjecutar
                }
            }) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(ulxLang.Crear)
            }

            Spacer(modifier = Modifier.width(8.dp))

            OutlinedButton(onClick = { recargar() }) {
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

            lanzadores.isEmpty() -> Text(
                text = ulxLang.SinLanzadores,
                style = MaterialTheme.typography.bodyMedium,
                color = ulxColor.textoSuave,
                modifier = Modifier
                    .padding(top = 24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ulxColor.div1)
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            )

            visibles.isEmpty() -> Text(
                text = ulxLang.SinResultados,
                style = MaterialTheme.typography.bodyMedium,
                color = ulxColor.textoSuave,
                modifier = Modifier
                    .padding(top = 24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ulxColor.div1)
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            )

            else -> visibles.forEachIndexed { index, entrada ->
                FilaLanzador(
                    entrada = entrada,
                    onEditar = { editando = entrada },
                    onBorrar = { borrando = entrada }
                )
                if (index < visibles.lastIndex) {
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    // ===== Diálogo: editar los campos del .desktop =====
    editando?.let { entrada ->
        var nombre by remember(entrada) { mutableStateOf(entrada.nombre) }
        var comentario by remember(entrada) { mutableStateOf(entrada.comentario.orEmpty()) }
        var exec by remember(entrada) { mutableStateOf(entrada.exec.orEmpty()) }
        var icono by remember(entrada) { mutableStateOf(entrada.icono.orEmpty()) }
        var categorias by remember(entrada) { mutableStateOf(entrada.categorias.orEmpty()) }

        AlertDialog(
            onDismissRequest = { editando = null },
            title = { Text("${ulxLang.Editar} · ${entrada.nombre}") },
            text = {
                val cuerpoScroll = rememberScrollState()
                ColumnConBarra(
                    state = cuerpoScroll,
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(cuerpoScroll)
                ) {
                    Text(
                        text = entrada.ruta,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = ulxColor.textoSuave
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    CampoEdicion(ulxLang.Nombre, nombre) { nombre = it }
                    Spacer(modifier = Modifier.height(10.dp))
                    CampoEdicion(ulxLang.Comentario, comentario) { comentario = it }
                    Spacer(modifier = Modifier.height(10.dp))
                    CampoEdicion(ulxLang.EtiquetaExec, exec, monoespaciado = true) { exec = it }
                    Spacer(modifier = Modifier.height(10.dp))
                    CampoEdicion(ulxLang.EtiquetaIcono, icono) { icono = it }
                    Spacer(modifier = Modifier.height(10.dp))
                    CampoEdicion(ulxLang.EtiquetaCategorias, categorias, monoespaciado = true) {
                        categorias = it
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (nombre.isBlank()) {
                        aviso = ulxLang.EdicionInvalida
                        return@TextButton
                    }
                    editando = null
                    scope.launch {
                        val resultado = withContext(Dispatchers.IO) {
                            guardarEdicion(
                                entrada,
                                CamposEdicion(
                                    nombre = nombre,
                                    // Vacío = quitar la clave; se pasa siempre
                                    // para que el campo refleje el fichero
                                    comentario = comentario,
                                    exec = exec,
                                    icono = icono,
                                    categorias = categorias
                                )
                            )
                        }
                        aviso = mensajeDe(
                            resultado,
                            ok = ulxLang.EditadoOk,
                            cancelado = ulxLang.EditadoCancelado,
                            error = ulxLang.EditadoError
                        )
                        recargar()
                    }
                }) {
                    Text(ulxLang.Guardar)
                }
            },
            dismissButton = {
                TextButton(onClick = { editando = null }) {
                    Text(ulxLang.Cerrar)
                }
            }
        )
    }

    // ===== Diálogo: confirmar borrado =====
    borrando?.let { entrada ->
        val esSistema = !entrada.soloUsuario
        AlertDialog(
            onDismissRequest = { borrando = null },
            title = { Text(ulxLang.Borrar) },
            text = {
                val borradoScroll = rememberScrollState()
                ColumnConBarra(
                    state = borradoScroll,
                    modifier = Modifier
                        .heightIn(max = 300.dp)
                        .verticalScroll(borradoScroll)
                ) {
                    Text(ulxLang.BorradoConfirmar)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = entrada.ruta,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = ulxColor.texto
                    )
                    if (esSistema) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = ulxLang.PediraContrasena,
                            style = MaterialTheme.typography.bodySmall,
                            color = ulxColor.aviso
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    borrando = null
                    scope.launch {
                        val resultado = withContext(Dispatchers.IO) {
                            borrarLanzador(entrada)
                        }
                        aviso = mensajeDe(
                            resultado,
                            ok = ulxLang.BorradoOk,
                            cancelado = ulxLang.BorradoCancelado,
                            error = ulxLang.BorradoError
                        )
                        recargar()
                    }
                }) {
                    Text(
                        text = ulxLang.Borrar,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { borrando = null }) {
                    Text(ulxLang.Cerrar)
                }
            }
        )
    }

    // ===== Diálogo: falta la herramienta de creación =====
    if (sinHerramienta) {
        AlertDialog(
            onDismissRequest = { sinHerramienta = false },
            title = { Text(ulxLang.SinHerramientaCrear) },
            text = {
                val detalleScroll = rememberScrollState()
                ColumnConBarra(
                    state = detalleScroll,
                    modifier = Modifier
                        .heightIn(max = 300.dp)
                        .verticalScroll(detalleScroll)
                ) {
                    Text(ulxLang.SinHerramientaCrearDetalle)
                }
            },
            confirmButton = {
                TextButton(onClick = { sinHerramienta = false }) {
                    Text(ulxLang.Cerrar)
                }
            }
        )
    }


    // ===== Aviso (resultado de crear/guardar/borrar) =====
    aviso?.let { mensaje ->
        AlertDialog(
            onDismissRequest = { aviso = null },
            title = { Text(ulxLang.Lanzadores) },
            text = {
                val avisoScroll = rememberScrollState()
                ColumnConBarra(
                    state = avisoScroll,
                    modifier = Modifier
                        .heightIn(max = 300.dp)
                        .verticalScroll(avisoScroll)
                ) {
                    Text(mensaje)
                }
            },
            confirmButton = {
                TextButton(onClick = { aviso = null }) {
                    Text(ulxLang.Cerrar)
                }
            }
        )
    }
}

/** Colores de los campos de texto de los diálogos (paleta de la app). */
@Composable
private fun campoEdicion() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ulxColor.primario,
    unfocusedBorderColor = ulxColor.borde,
    focusedLabelColor = ulxColor.primario,
    unfocusedLabelColor = ulxColor.textoSuave,
    focusedTextColor = ulxColor.texto,
    unfocusedTextColor = ulxColor.texto,
    cursorColor = ulxColor.primario
)

/** Campo de texto del diálogo de edición (una sola línea). */
@Composable
private fun CampoEdicion(
    etiqueta: String,
    valor: String,
    monoespaciado: Boolean = false,
    onCambio: (String) -> Unit
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        textStyle = if (monoespaciado)
            MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
        else MaterialTheme.typography.bodySmall,
        colors = campoEdicion(),
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * Imagen del acceso directo: el icono al que apunta su `Icon=`.
 *
 * - Si se cargó → la imagen (proporción original, sin recortar).
 * - Si no hay `Icon=`, el fichero no existe o el formato no se puede leer
 *   (p. ej. XPM) → placeholder con la **inicial** del nombre, con la paleta
 *   de la app: la fila nunca se queda sin marca visual.
 *
 * La decodificación ocurre fuera (ver `cargarIconoBitmap` en ulxLib); aquí
 * solo se pinta lo que llega.
 */
@Composable
private fun IconoFila(icono: ImageBitmap?, nombre: String) {
    val caja = Modifier
        .size(36.dp)
        .clip(RoundedCornerShape(8.dp))

    if (icono != null) {
        Box(modifier = caja, contentAlignment = Alignment.Center) {
            Image(
                bitmap = icono,
                contentDescription = nombre,
                contentScale = ContentScale.Fit,
                // Margen interior: los iconos de tema van casi a sangre y
                // pegados al marco "no caben" en el cuadro.
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
            )
        }
    } else {
        Box(
            modifier = caja.background(ulxColor.primarioSuave),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = nombre.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = ulxColor.primario
            )
        }
    }
}

/**
 * Fila de un acceso directo: nombre + insignia de origen, id, comentario y
 * comando; a la derecha, Editar y Borrar.
 *
 * - La insignia **Usuario/Sistema** es la que decide si borrar pedirá
 *   contraseña: el usuario nunca la pide (su directorio es suyo).
 * - `maxLines = 1` con elipsis en todo: un `Exec=` largo no debe romper la
 *   fila ni empujar a los botones.
 */
@Composable
private fun FilaLanzador(
    entrada: EntradaDesktop,
    onEditar: () -> Unit,
    onBorrar: () -> Unit
) {
    // Icono del .desktop: X-Icon-Path (ruta literal) manda; si no lo trae,
    // se resuelve y decodifica en IO el Icon=. Mientras tanto (o si no hay/
    // cifra mal) se pinta el placeholder con la inicial.
    var icono by remember(entrada.icono, entrada.iconoDirecto) {
        mutableStateOf<ImageBitmap?>(null)
    }
    LaunchedEffect(entrada.icono, entrada.iconoDirecto) {
        val nombre = entrada.icono
        val directa = entrada.iconoDirecto
        icono = if (nombre.isNullOrBlank() && directa.isNullOrBlank()) null
        else withContext(Dispatchers.IO) { cargarIconoBitmap(nombre, directa) }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ulxColor.div1)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconoFila(icono = icono, nombre = entrada.nombre)

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entrada.nombre,
                    style = MaterialTheme.typography.titleSmall,
                    color = ulxColor.texto,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (entrada.soloUsuario) ulxLang.OrigenUsuario
                    else ulxLang.OrigenSistema,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (entrada.soloUsuario) ulxColor.primario
                    else ulxColor.textoSuave,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ulxColor.primarioSuave)
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }

            Text(
                text = entrada.id,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = ulxColor.textoSuave,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!entrada.comentario.isNullOrBlank()) {
                Text(
                    text = entrada.comentario,
                    style = MaterialTheme.typography.bodySmall,
                    color = ulxColor.textoSuave,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!entrada.exec.isNullOrBlank()) {
                Text(
                    text = entrada.exec,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = ulxColor.textoSuave,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Button(onClick = onEditar) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(ulxLang.Editar)
        }

        Spacer(modifier = Modifier.width(4.dp))

        IconButton(onClick = onBorrar) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = ulxLang.Borrar,
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}
