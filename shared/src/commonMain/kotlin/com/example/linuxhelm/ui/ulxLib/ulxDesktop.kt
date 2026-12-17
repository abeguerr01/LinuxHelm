package com.example.linuxhelm.ui.ulxLib

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.Data
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.svg.SVGDOM
import org.jetbrains.skiko.Library
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Gestor de lanzadores `.desktop`: listar, editar y borrar los accesos del
 * menú de aplicaciones.
 *
 * Es la parte "dentro de la app" de la unificación con `ulxDotDesktopCreator`:
 * esa herramienta (de serie, GUI aparte) se encarga de **crear** accesos
 * nuevos (el botón "Crear" de la pantalla la lanza); aquí se gestiona lo que
 * ya existe:
 *
 * - Listado de `~/.local/share/applications` + `/usr/share/applications` y
 *   compañía (ver [directoriosLanzadores]), con precedencia del usuario.
 * - Edición de los campos de `[Desktop Entry]` ([aplicarEdicion], puro y con
 *   tests): el resto del fichero (secciones de acciones, líneas de escritorio)
 *   se toca **literalmente cero**.
 * - Borrado: el del usuario directo; el del sistema con `pkexec` (una
 *   petición de contraseña gráfica, igual que el chequeo profundo de discos).
 *
 * Todo lo bloqueante (ficheros, `pkexec`, `update-desktop-database`) va por
 * `Dispatchers.IO`: aquí solo vive la lógica.
 */

/**
 * Un acceso directo del menú leído de su fichero `.desktop`.
 *
 * Los valores [nombre], [comentario], [exec], [icono] y [categorias] son el
 * texto **tal cual está guardado** (sin re-escapar): así el ciclo
 * leer → editar → guardar es estable y nunca se corrompe un `Exec=` con
 * comillas o barras invertidas. Único cambio: los valores se presentan en una
 * sola línea (la spec prohíbe saltos de línea dentro de un valor).
 *
 * @param id           id XDG: ruta relativa al directorio con `/` (`foo.desktop`).
 * @param ruta         ruta absoluta del fichero (qué borrar/editar).
 * @param soloUsuario  está en el directorio del usuario (se puede borrar sin root).
 * @param comentario   `Comment=` (null si el fichero no lo trae).
 */
data class EntradaDesktop(
    val id: String,
    val ruta: String,
    val nombre: String,
    val comentario: String?,
    val exec: String?,
    val icono: String?,
    val categorias: String?,
    val soloUsuario: Boolean
)

/**
 * Cambios a aplicar en un `.desktop`.
 *
 * Convención de valores: `null` = **no tocar** esa clave; cadena vacía =
 * **quitar** la clave del fichero; cualquier otra cosa = establecerla.
 */
data class CamposEdicion(
    val nombre: String? = null,
    val comentario: String? = null,
    val exec: String? = null,
    val icono: String? = null,
    val categorias: String? = null
)

/** Resultado de una operación que puede necesitar contraseña. */
enum class ResultadoOperacion { Ok, Cancelado, Error }

/**
 * Lee un `.desktop` como lanzador, o null si no sirve.
 *
 * Solo `Type=Application` (una `Type=Link` o un `Type=Directory` de menú no
 * son accesos lanzables) y se descarta `Hidden=true` (el escritorio lo dio de
 * baja: listarlo solo confundiría). `NoDisplay=true` **sí** se lista: el
 * acceso existe y puede quererse editar o borrar.
 *
 * [nombre] es el `Name=` base (sin localizar): es el que se edita, y mostrar
 * el localizado mientras se edita el base confundiría más de lo que ayuda.
 *
 * Función pura: texto + metadatos → datos. Sin E/S.
 */
fun parseLanzador(
    texto: String,
    id: String,
    ruta: String,
    soloUsuario: Boolean
): EntradaDesktop? {
    val campos = LinkedHashMap<String, String>()
    var enDesktopEntry = false

    for (linea in texto.lineSequence()) {
        val l = linea.trim()
        if (l.startsWith("[")) {
            enDesktopEntry = l == "[Desktop Entry]"
            continue
        }
        if (!enDesktopEntry || l.isEmpty() || l.startsWith("#")) continue
        val igual = l.indexOf('=')
        if (igual <= 0) continue
        // Clave repetida: gana la primera (la spec las declara inválidas)
        campos.putIfAbsent(l.substring(0, igual).trim(), l.substring(igual + 1))
    }

    if (!campos["Type"].equals("Application", ignoreCase = true)) return null
    if (campos["Hidden"].equals("true", ignoreCase = true)) return null

    // Valor de una sola línea: la spec no admite saltos dentro de un valor
    fun uno(valor: String?): String? =
        valor?.replace('\n', ' ')?.replace('\r', ' ')?.trim()?.ifBlank { null }

    return EntradaDesktop(
        id = id,
        ruta = ruta,
        nombre = uno(campos["Name"]) ?: id,
        comentario = uno(campos["Comment"]),
        exec = uno(campos["Exec"]),
        icono = uno(campos["Icon"]),
        categorias = uno(campos["Categories"]),
        soloUsuario = soloUsuario
    )
}

/**
 * Devuelve el texto del `.desktop` con aplicados los [campos] sobre la
 * sección `[Desktop Entry]`.
 *
 * Reglas (las que hacen el guardado seguro):
 *
 * - Solo se tocan las claves de [campos]: todo lo demás (comentarios, líneas
 *   raras, otras secciones como `[Desktop Action …]`) se copia **byte a byte**.
 * - Una clave repetida se reemplaza en la primera aparición y se eliminan las
 *   siguientes (así se arreglan ficheros inválidos sin duplicar valores).
 * - Una clave que no existía se añade **al final de la sección**.
 * - Valor vacío → se quita la línea de esa clave.
 * - Sin `[Desktop Entry]` no hay nada que editar: se devuelve el texto tal
 *   cual (nunca se inventa una sección en un fichero que no lo es).
 *
 * Función pura, con tests: la UI no debe reescribir `.desktop` a mano.
 */
fun aplicarEdicion(texto: String, campos: CamposEdicion): String {
    val cambios = LinkedHashMap<String, String?>()
    if (campos.nombre != null) cambios["Name"] = limpiaValor(campos.nombre)
    if (campos.comentario != null) cambios["Comment"] = limpiaValor(campos.comentario)
    if (campos.exec != null) cambios["Exec"] = limpiaValor(campos.exec)
    if (campos.icono != null) cambios["Icon"] = limpiaValor(campos.icono)
    if (campos.categorias != null) cambios["Categories"] = limpiaValor(campos.categorias)
    if (cambios.isEmpty()) return texto

    val lineas = texto.lines()

    // Límite de la sección [Desktop Entry]: la siguiente cabecera o el EOF
    val inicio = lineas.indexOfFirst { it.trim() == "[Desktop Entry]" }
    if (inicio < 0) return texto
    val fin = lineas
        .drop(inicio + 1)
        .indexOfFirst { it.trim().startsWith("[") }
        .let { if (it < 0) lineas.size else inicio + 1 + it }

    val salida = ArrayList<String>(lineas.size + cambios.size)
    salida += lineas.subList(0, inicio + 1)

    val vistas = mutableSetOf<String>()
    for (i in inicio + 1 until fin) {
        val linea = lineas[i]
        val clave = linea.trim().substringBefore('=').trim()
        if (clave in cambios && linea.contains('=')) {
            if (clave in vistas) continue          // duplicado: se elimina
            vistas += clave
            val nuevo = cambios[clave]!!
            if (nuevo.isEmpty()) continue          // valor vacío: quitar la clave
            salida += "$clave=$nuevo"
        } else {
            salida += linea
        }
    }

    // Claves nuevas: al final de la sección (antes de la siguiente cabecera)
    for ((clave, valor) in cambios) {
        if (clave !in vistas && !valor.isNullOrEmpty()) salida += "$clave=$valor"
    }

    salida += lineas.subList(fin, lineas.size)
    return salida.joinToString("\n")
}

/** Valor listo para escribir: una sola línea y sin bordes. */
private fun limpiaValor(valor: String): String =
    valor.replace('\n', ' ').replace('\r', ' ').trim()

// ==================================================================
// ===== E/S: directorios, lectura, escritura y pkexec (en IO) =====
// ==================================================================

/** Directorio de accesos del usuario (el único que se toca sin contraseña). */
fun dirUsuarioLanzadores(): File {
    val xdg = System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }
        ?: "${System.getProperty("user.home")}/.local/share"
    return File(xdg, "applications")
}

/**
 * Directorios de accesos en orden de precedencia (usuario primero, como hace
 * la escritoria): el usuario pisa al sistema con un id igual.
 *
 * Incluye `$XDG_DATA_DIRS` (por defecto `/usr/local/share:/usr/share`) y las
 * exportaciones de Flatpak, por si la distro no las mete en XDG_DATA_DIRS.
 */
fun directoriosLanzadores(): List<File> {
    val home = System.getProperty("user.home") ?: ""
    val dataDirs = System.getenv("XDG_DATA_DIRS")?.takeIf { it.isNotBlank() }
        ?: "/usr/local/share:/usr/share"

    val rutas = LinkedHashSet<String>()
    rutas += dirUsuarioLanzadores().absolutePath
    dataDirs.split(':').filter { it.isNotBlank() }.forEach { rutas += "$it/applications" }
    rutas += "$home/.local/share/flatpak/exports/share/applications"
    rutas += "/var/lib/flatpak/exports/share/applications"

    return rutas.map { File(it) }
}

/** ¿Este `.desktop` vive en el directorio del usuario? (borrado sin root) */
fun esDeUsuario(ruta: String): Boolean {
    val prefijo = dirUsuarioLanzadores().absolutePath.trimEnd('/') + "/"
    return ruta.startsWith(prefijo)
}

/**
 * Lee todos los `.desktop` de [directorios] como lanzadores. El primer
 * directorio gana con id repetido (el usuario manda sobre el sistema).
 *
 * Bloqueante: cientos de ficheros. `Dispatchers.IO`.
 */
fun cargarLanzadores(directorios: List<File> = directoriosLanzadores()): List<EntradaDesktop> {
    val porId = LinkedHashMap<String, EntradaDesktop>()

    for (dir in directorios) {
        if (!dir.isDirectory) continue
        val esUsuario = dir.absolutePath == dirUsuarioLanzadores().absolutePath
        dir.walkTopDown()
            .maxDepth(2)
            .filter { it.isFile && it.extension.equals("desktop", ignoreCase = true) }
            .forEach { fichero ->
                val id = fichero.relativeTo(dir).path
                if (id in porId) return@forEach
                val texto = try {
                    fichero.readText(Charsets.UTF_8)
                } catch (e: Exception) {
                    return@forEach  // ilegible: no tumbar toda la carga
                }
                parseLanzador(texto, id, fichero.absolutePath, esUsuario)
                    ?.let { porId[id] = it }
            }
    }
    return porId.values.sortedBy { it.nombre.lowercase() }
}

/**
 * Guarda los cambios en el `.desktop`.
 *
 * - Fichero del usuario → escritura directa (nunca pide contraseña).
 * - Fichero del sistema → se escribe una copia temporal y `pkexec install`
 *   la coloca: **un solo** diálogo de contraseña y sin interpolación de shell
 *   (las rutas van como argv, no dentro de un `sh -c`).
 *
 * `pkexec` 126/127 → autorización cancelada/denegada o herramienta ausente:
 * se traduce a [ResultadoOperacion.Cancelado] para que la UI no lo pinte como
 * un fallo raro. Bloqueante: `Dispatchers.IO`.
 */
fun guardarEdicion(entrada: EntradaDesktop, campos: CamposEdicion): ResultadoOperacion {
    val destino = File(entrada.ruta)
    val original = try {
        destino.readText(Charsets.UTF_8)
    } catch (e: Exception) {
        return ResultadoOperacion.Error
    }
    val nuevo = aplicarEdicion(original, campos)
    if (nuevo == original) return ResultadoOperacion.Ok  // nada que guardar

    if (destino.canWrite()) {
        return try {
            destino.writeText(nuevo, Charsets.UTF_8)
            refrescarMenu(destino.parentFile)
            ResultadoOperacion.Ok
        } catch (e: Exception) {
            ResultadoOperacion.Error
        }
    }

    val temporal = try {
        File.createTempFile("lh-desktop", ".desktop").apply {
            writeText(nuevo, Charsets.UTF_8)
            deleteOnExit()
        }
    } catch (e: Exception) {
        return ResultadoOperacion.Error
    }
    return cuandoPkexec(listOf("install", "-m", "644", temporal.absolutePath, destino.absolutePath))
}

/**
 * Borra el `.desktop`: directo si es del usuario, con `pkexec rm -f` si es
 * del sistema. Solo se borra el acceso directo, **nunca** la aplicación a la
 * que apunta (eso es desinstalar, y es otra función — ver TODO).
 *
 * Bloqueante: `Dispatchers.IO`.
 */
fun borrarLanzador(entrada: EntradaDesktop): ResultadoOperacion {
    val destino = File(entrada.ruta)

    if (esDeUsuario(entrada.ruta)) {
        return try {
            if (destino.delete()) {
                refrescarMenu(destino.parentFile)
                ResultadoOperacion.Ok
            } else {
                ResultadoOperacion.Error
            }
        } catch (e: Exception) {
            ResultadoOperacion.Error
        }
    }

    return cuandoPkexec(listOf("rm", "-f", entrada.ruta))
}

/**
 * Lanza `pkexec <cmd…>` y traduce su código de salida.
 *
 * El patrón es el mismo que `deepCheck()` en ScreenInfo: argv puro (sin
 * `sh -c`), la salida se consume para no llenar el buffer y 126/127 significa
 * "no hubo permisos" (cancelado o denegado), no un error del programa.
 */
private fun cuandoPkexec(cmd: List<String>): ResultadoOperacion {
    val codigo = try {
        val proceso = ProcessBuilder(listOf("pkexec") + cmd)
            .redirectErrorStream(true)
            .start()
        proceso.inputStream.bufferedReader().readText()  // consumir salida
        proceso.waitFor()
    } catch (e: Exception) {
        return ResultadoOperacion.Error  // pkexec no instalado (sin polkit)
    }
    return when (codigo) {
        0 -> ResultadoOperacion.Ok
        126, 127 -> ResultadoOperacion.Cancelado
        else -> ResultadoOperacion.Error
    }
}

/**
 * Refresca la caché del menú (`update-desktop-database`) para que el cambio
 * se vea al momento. **Opcional**: si el comando no está (viene de
 * `desktop-file-utils`) o falla, no pasa nada — el menú se entera solo en el
 * siguiente inicio de sesión.
 */
private fun refrescarMenu(dir: File?) {
    if (dir == null) return
    try {
        val proceso = ProcessBuilder("update-desktop-database", dir.absolutePath)
            .redirectErrorStream(true)
            .start()
        proceso.inputStream.bufferedReader().readText()
        proceso.waitFor()
    } catch (e: Exception) {
        // Opcional: silencio
    }
}

// ==================================================================
// ===== Iconos de los lanzadores ================================
// ==================================================================

/**
 * Extensiones de imagen que se aceptan, **en orden de preferencia**: si un
 * tema trae el mismo icono en PNG y en SVG se usa el PNG (decodificarlo es
 * más barato y más compatible).
 */
private val EXTENSIONES_ICONO =
    listOf("png", "svg", "xpm", "ico", "jpg", "jpeg", "webp", "bmp", "gif")

/** Contextos estándar de un tema de iconos: `<tema>/<tam>/<contexto>/<fichero>`. */
private val CONTEXTOS_TEMA = listOf(
    "apps", "categories", "places", "devices", "mimetypes",
    "status", "actions", "emblems", "stock"
)

/**
 * Directorios de iconos en orden de búsqueda (XDG + legado `~/.icons` + las
 * exportaciones de Flatpak), igual que [directoriosLanzadores] pero para
 * imágenes.
 */
fun directoriosIconos(): List<File> {
    val home = System.getProperty("user.home") ?: ""
    val xdgDataHome = System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }
        ?: "$home/.local/share"
    val xdgDataDirs = System.getenv("XDG_DATA_DIRS")?.takeIf { it.isNotBlank() }
        ?: "/usr/local/share:/usr/share"

    val rutas = LinkedHashSet<String>()
    rutas += "$home/.icons"
    rutas += "$xdgDataHome/icons"
    rutas += "$xdgDataHome/pixmaps"
    xdgDataDirs.split(':').filter { it.isNotBlank() }.forEach {
        rutas += "$it/icons"
        rutas += "$it/pixmaps"
    }
    rutas += "$home/.local/share/flatpak/exports/share/icons"
    rutas += "/var/lib/flatpak/exports/share/icons"

    return rutas.map { File(it) }
}

/**
 * Resuelve el valor de `Icon=` a un fichero de imagen que exista, o null.
 *
 * Busca en este orden:
 *
 * 1. Ruta absoluta (`/opt/app/icono.png`), con o sin extensión explícita.
 * 2. Fichero directo en cada directorio (estilo pixmaps:
 *    `/usr/share/pixmaps/firefox.png`).
 * 3. Árbol de temas: `<dir>/<tema>/<tamaño>/<contexto>/<nombre>.<ext>`
 *    (`hicolor/48x48/apps/...`, `.../scalable/apps/...`).
 *
 * La comparación de nombres ignora mayúsculas (algún `.desktop` escribe
 * `Icon=Firefox` y el fichero es `firefox.png`).
 *
 * Recibe [directorios] para poder testear sin tocar el sistema real.
 */
fun resolverRutaIcono(icono: String, directorios: List<File> = directoriosIconos()): File? {
    val valor = icono.trim()
    if (valor.isEmpty()) return null

    // 1) Ruta absoluta
    if (valor.startsWith("/")) {
        val directo = File(valor)
        if (directo.isFile) return directo
        return EXTENSIONES_ICONO.firstNotNullOfOrNull { ext ->
            File("$valor.$ext").takeIf { it.isFile }
        }
    }

    for (dir in directorios) {
        if (!dir.isDirectory) continue

        // 2) Fichero directo en la raíz del directorio (pixmaps)
        buscarFichero(dir, valor)?.let { return it }

        // 3) Tema: <dir>/<tema>/<tamaño>/<contexto>/<valor>.<ext>
        val temas = dir.listFiles() ?: continue
        for (tema in temas) {
            if (!tema.isDirectory) continue
            val tamanos = tema.listFiles() ?: continue
            for (tam in tamanos) {
                if (!tam.isDirectory) continue
                for (contexto in CONTEXTOS_TEMA) {
                    buscarFichero(File(tam, contexto), valor)?.let { return it }
                }
            }
        }
    }
    return null
}

/** Busca `valor.<ext>` (o `valor` tal cual) en [dir], sin distinguir mayúsculas. */
private fun buscarFichero(dir: File, valor: String): File? {
    val ficheros = dir.listFiles() ?: return null
    for (ext in EXTENSIONES_ICONO) {
        ficheros.firstOrNull {
            it.isFile && it.name.equals("$valor.$ext", ignoreCase = true)
        }?.let { return it }
    }
    // El valor ya traía la extensión (p. ej. `Icon=logo.png`)
    return ficheros.firstOrNull { it.isFile && it.name.equals(valor, ignoreCase = true) }
}

/**
 * Caché de resolución `Icon=` → ruta: la misma ruta se consulta muchas veces
 * (filas que se recompusuen) y escanear `/usr/share/icons` no es gratis.
 *
 * Valor `""` = resuelto y **no encontrado** (también se cachea, para no
 * repetir el escaneo de un icono que no existe).
 */
private val cacheIconos = ConcurrentHashMap<String, String>()

/** [resolverRutaIcono] con caché en memoria. */
fun rutaIconoCacheada(icono: String): String? {
    val cacheada = cacheIconos[icono]
    if (cacheada != null) return cacheada.ifBlank { null }
    val ruta = resolverRutaIcono(icono)?.absolutePath ?: ""
    cacheIconos[icono] = ruta
    return ruta.ifBlank { null }
}

/**
 * Carga la librería nativa de skia **una sola vez**.
 *
 * En la app la carga Compose al arrancar, pero en los tests (y en cualquier
 * otro contexto) nadie la carga antes: sin este paso skia revienta con
 * `UnsatisfiedLinkError` al decodificar. Si falla, se devuelve false y la UI
 * usa el placeholder (nunca se tira la pantalla por un icono).
 */
private val skiaListo: Boolean by lazy {
    try {
        Library.load()
        true
    } catch (e: Throwable) {
        false
    }
}

/**
 * Carga el icono de un lanzador como [ImageBitmap] listo para pintar, o null
 * si no existe / no se puede decodificar (la UI dibuja entonces su
 * placeholder con la inicial).
 *
 * - Raster (PNG, JPEG, WEBP, GIF, BMP, ICO…) → `decodeToImageBitmap()`.
 * - **SVG** → se rasteriza a tamaño real con skia (`SVGDOM` sobre un canvas
 *   de bitmap): los temas modernos (Breeze, Adwaita…) traen muchos iconos
 *   solo en `scalable/`.
 * - XPM y demás formatos que skia no lee → null (placeholder).
 *
 * Bloqueante (lee y decodifica): `Dispatchers.IO`.
 */
fun cargarIconoBitmap(icono: String): ImageBitmap? {
    if (!skiaListo) return null
    val ruta = rutaIconoCacheada(icono) ?: return null
    val bytes = try {
        File(ruta).readBytes()
    } catch (e: Exception) {
        return null
    }
    return try {
        if (ruta.endsWith(".svg", ignoreCase = true)) rasterizarSvg(bytes)
        else bytes.decodeToImageBitmap()
    } catch (e: Exception) {
        null
    }
}

/** Rasteriza un SVG a un [ImageBitmap] (tamaño del viewBox o 128×128). */
private fun rasterizarSvg(bytes: ByteArray): ImageBitmap? = try {
    val svg = SVGDOM(Data.makeFromBytes(bytes))
    val viewBox = svg.root?.viewBox
    var w = viewBox?.width ?: 0f
    var h = viewBox?.height ?: 0f
    if (w <= 0f || h <= 0f) {
        val tam = svg.containerSize
        w = tam.x
        h = tam.y
    }
    if (w <= 0f || h <= 0f) {
        w = 128f
        h = 128f
    }
    svg.setContainerSize(w, h)

    val bitmap = Bitmap().apply {
        allocPixels(ImageInfo.makeN32Premul(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)))
    }
    Canvas(bitmap).use { canvas -> svg.render(canvas) }
    Image.makeFromBitmap(bitmap).toComposeImageBitmap()
} catch (e: Exception) {
    null
}
