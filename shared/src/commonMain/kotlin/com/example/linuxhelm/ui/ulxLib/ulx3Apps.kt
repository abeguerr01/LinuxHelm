package com.example.linuxhelm.ui.ulxLib

import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * Lógica de las "apps de terceros": consultar la última release de GitHub,
 * descargarla a [appsDir] (`~/.config/ulx/LinuxHelm/3apps/<id>/`) y
 * ejecutarla. La pantalla (`Screen3Apps`) solo pinta el estado que aquí se
 * calcula y lanza estas funciones en `Dispatchers.IO`.
 *
 * Qué gestiona:
 *
 * - **Catálogo**: las entradas las define el usuario en [ulxCatalogo3Apps];
 *   este archivo no sabe qué apps existen.
 * - **Consulta GitHub**: `GET /repos/<owner>/<repo>/releases/latest` con
 *   User-Agent (la API lo exige). Respuesta cruda cacheada en
 *   `3apps/.cache/` durante [TTL_CACHE_MS] para no agotar el límite de 60
 *   peticiones/hora sin token; si la red falla se reutiliza la caché
 *   caducada (la pantalla puede seguir mostrando la última versión conocida).
 * - **Parseo** de la respuesta con parsers mínimos sin dependencias
 *   (coherente con `jsonStringField` de [ulxSystemTools]): [parseReleaseGitHub]
 *   es puro y está testeado en `commonTest`.
 * - **Descarga**: stream a `<asset>.part` → renombrar → `+x` → escribir
 *   `instalada.json` (tag + asset). Progreso por bytes vía callback.
 * - **Estado**: [estado3Apps] decide NoInstalada/Instalada/Actualizable
 *   comparando lo instalado con la última release (puro, testeado).
 * - **Ejecución**: [ejecutarApp] lanza el binario sin terminal y, si es una
 *   AppImage que muere al instante (distros sin `libfuse2`), reintenta con
 *   `APPIMAGE_EXTRACT_AND_RUN=1`, que la extrae y arranca sin FUSE.
 *
 * Por qué vive en un fichero aparte: [ulxDespliegue] define las rutas base
 * y el despliegue de arranque; este archivo es la feature "tienda" que
 * escribe dentro de `3apps/` bajo petición del usuario.
 */

/** Versión (tag) y assets descargables de la última release de un repo. */
data class ReleaseGitHub(
    /** Tag de la release (`"0.10.7"`). */
    val tag: String,
    /** Ficheros adjuntos de la release. */
    val assets: List<AssetGitHub>
)

/** Estado de una app del catálogo respecto a su última release. */
enum class Estado3Apps { NoInstalada, Instalada, Actualizable }

/** Lo que hay instalado en la carpeta de una app. */
data class Instalacion3Apps(
    /** Fichero ejecutable encontrado (null = no está instalada). */
    val ejecutable: File?,
    /** Tag anotado en `instalada.json` (null = instalada a mano o desconocida). */
    val version: String?
)

/** Nombre del fichero que anota la versión instalada. */
private const val ARCHIVO_INSTALADA = "instalada.json"

/** Caducidad de la caché de releases en disco (30 min). */
private const val TTL_CACHE_MS = 30L * 60L * 1000L

/** User-Agent de las peticiones: GitHub devuelve 403 si no se manda. */
private const val USER_AGENT = "LinuxHelm"

// ==================================================
// ===== Parseo de la respuesta de GitHub ==========
// ==================================================

/**
 * Extrae tag y assets del JSON de `GET /releases/latest` de GitHub.
 *
 * Parser mínimo y puro, sin dependencias (mismo criterio que
 * [jsonStringField]): recorta el array `assets` objeto a objeto —respetando
 * comillas y escapes— y de cada uno lee `name`, `browser_download_url` y
 * `size`. Devuelve null si el JSON no tiene `tag_name` o `assets` (respuesta
 * de error, rate limit…): el caller muestra el aviso de consulta fallida.
 *
 * Un asset sin URL se descarta; `size` ausente se queda en 0 (la UI pinta
 * progreso indeterminado).
 */
fun parseReleaseGitHub(json: String): ReleaseGitHub? {
    val tag = jsonStringField(json, "tag_name") ?: return null
    val objetos = jsonObjectsArray(json, "assets") ?: return null
    val assets = objetos.mapNotNull { obj ->
        val nombre = jsonStringField(obj, "name") ?: return@mapNotNull null
        val url = jsonStringField(obj, "browser_download_url") ?: return@mapNotNull null
        AssetGitHub(nombre, url, jsonLongField(obj, "size") ?: 0L)
    }
    return ReleaseGitHub(tag, assets)
}

/**
 * Recorta todos los objetos `{…}` del array llamado [key] del JSON.
 *
 * Devuelve null si la clave no existe o el array está mal formado; una lista
 * vacía si existe pero no tiene elementos. El escaneo cuenta llaves solo
 * fuera de strings, así un `}` dentro de una URL no lo confunde.
 */
private fun jsonObjectsArray(json: String, key: String): List<String>? {
    val needle = "\"$key\""
    val keyIdx = json.indexOf(needle)
    if (keyIdx < 0) return null
    var i = json.indexOf(':', keyIdx + needle.length)
    if (i < 0) return null
    i++
    while (i < json.length && json[i].isWhitespace()) i++
    if (i >= json.length || json[i] != '[') return null
    i++

    val resultado = mutableListOf<String>()
    while (i < json.length) {
        // Separadores entre elementos: comas y espacios
        while (i < json.length && (json[i].isWhitespace() || json[i] == ',')) i++
        if (i >= json.length) return null          // array sin cerrar
        if (json[i] == ']') return resultado       // fin del array
        if (json[i] != '{') return null            // solo se esperan objetos

        // Recorta el objeto actual: {} equilibrados, ignorando llaves dentro
        // de strings y respetando escapes.
        val inicio = i
        var profundidad = 0
        var enString = false
        var escape = false
        while (i < json.length) {
            val c = json[i]
            when {
                escape -> escape = false
                enString && c == '\\' -> escape = true
                c == '"' -> enString = !enString
                !enString && c == '{' -> profundidad++
                !enString && c == '}' -> {
                    profundidad--
                    if (profundidad == 0) {
                        i++ // deja la '}' fuera del trozo
                        break
                    }
                }
            }
            i++
        }
        if (profundidad != 0) return null
        resultado += json.substring(inicio, i)
    }
    return null
}

/**
 * Extrae un valor numérico entero ("llave": 123) de un objeto JSON.
 *
 * Mismo planteamiento mínimo que [jsonStringField]/[jsonBoolField]: busca la
 * llave, salta los dos puntos y lee dígitos (con signo). Ausencia o
 * lectura inválida → null (el caller aplica su default).
 */
private fun jsonLongField(json: String, key: String): Long? {
    val needle = "\"$key\""
    val keyIdx = json.indexOf(needle)
    if (keyIdx < 0) return null
    var i = json.indexOf(':', keyIdx + needle.length)
    if (i < 0) return null
    i++
    while (i < json.length && json[i].isWhitespace()) i++
    val inicio = i
    while (i < json.length && (json[i].isDigit() || json[i] == '-' || json[i] == '+')) i++
    if (inicio == i) return null
    return json.substring(inicio, i).toLongOrNull()
}

// ==================================================
// ===== Selección del asset a descargar ===========
// ==================================================

/**
 * Elige el asset que se va a bajar: primero el selector a medida de la
 * entrada (si lo trae), si no, [elegirAssetPorPatron].
 */
fun elegirAsset(app: AppCatalogo, release: ReleaseGitHub): AssetGitHub? =
    app.selectorAsset?.invoke(release.assets)
        ?: elegirAssetPorPatron(release.assets, app.patronAsset)

/**
 * Compila [patron] del catálogo (búsqueda, mayúsculas indiferentes); patrón
 * vacío o inválido → null.
 *
 * Se usa tanto al elegir el asset como al escanear la carpeta, para no
 * repetir el mismo `try/catch` en los dos sitios.
 */
private fun compilarPatron(patron: String): Regex? {
    if (patron.isBlank()) return null
    return try {
        Regex(patron, RegexOption.IGNORE_CASE)
    } catch (e: Exception) {
        null
    }
}

/**
 * Primer asset cuyo nombre cumple [patron] (búsqueda, no anclaje;
 * mayúsculas indiferentes). Patrón vacío o inválido → null.
 *
 * Filtra también por `browser_download_url` no vacío: un asset sin URL
 * descargable no sirve.
 */
fun elegirAssetPorPatron(assets: List<AssetGitHub>, patron: String): AssetGitHub? {
    val regex = compilarPatron(patron) ?: return null
    return assets.firstOrNull { regex.containsMatchIn(it.nombre) && it.url.isNotBlank() }
}

/**
 * Estado de una app: instalada según [instalado] y su [version] conocida,
 * comparada con la última release de GitHub ([ultimaTag]).
 *
 * - Sin instalación → [Estado3Apps.NoInstalada].
 * - Instalada con versión distinta de la última → [Estado3Apps.Actualizable].
 * - En cualquier otro caso (misma versión, o instalada sin versión conocida:
 *   p. ej. colocada a mano) → [Estado3Apps.Instalada].
 */
fun estado3Apps(instalado: Boolean, version: String?, ultimaTag: String?): Estado3Apps = when {
    !instalado -> Estado3Apps.NoInstalada
    version != null && ultimaTag != null && version != ultimaTag -> Estado3Apps.Actualizable
    else -> Estado3Apps.Instalada
}

// ==================================================
// ===== Carpeta e instalación en disco =============
// ==================================================

/** Carpeta de una app dentro de `3apps/`: `~/.config/ulx/LinuxHelm/3apps/<id>`. */
fun carpetaApp(app: AppCatalogo): File = File(appsDir, app.id)

/** Lectura de la instalación de una app en su carpeta real de `3apps/`. */
fun leerInstalacion(app: AppCatalogo): Instalacion3Apps =
    leerInstalacion(app, carpetaApp(app))

/**
 * Qué hay instalado en [carpeta] para la app dada (versión + ejecutable).
 *
 * El ejecutable sale de `instalada.json` si apunta a un fichero existente;
 * si no (fichero colocado a mano, o `instalada.json` borrado) se busca el
 * primer fichero que cumpla el patrón del catálogo. Los `.part` de una
 * descarga a medias nunca se consideran instalados.
 *
 * [carpeta] es un parámetro para que los tests trabajen en un dir temporal
 * sin tocar el `~/.config` real.
 */
fun leerInstalacion(app: AppCatalogo, carpeta: File): Instalacion3Apps {
    // El manifiesto se abre y se lee UNA sola vez: de ese texto salen tanto
    // el asset como la versión (antes se leía dos veces, una por campo).
    val manifiesto = File(carpeta, ARCHIVO_INSTALADA).takeIf { it.isFile }?.let { f ->
        try {
            f.readText()
        } catch (e: Exception) {
            null
        }
    }
    val registrado = manifiesto?.let { jsonStringField(it, "asset") }
    val version = manifiesto?.let { jsonStringField(it, "tag") }

    // 1) El asset registrado en instalada.json
    val directo = registrado?.let { File(carpeta, it) }
    if (directo != null && directo.isFile && !directo.name.endsWith(".part")) {
        return Instalacion3Apps(directo, version)
    }

    // 2) Fallback: primer fichero que cumpla el patrón (colocado a mano)
    val regex = compilarPatron(app.patronAsset)
    val escaneado = carpeta.listFiles()?.firstOrNull { f ->
        f.isFile &&
            !f.name.endsWith(".part") &&
            f.name != ARCHIVO_INSTALADA &&
            regex != null &&
            regex.containsMatchIn(f.name)
    }
    return Instalacion3Apps(escaneado, version)
}

/**
 * Borra de [carpeta] los binarios de versiones anteriores (y los `.part` de
 * descargas a medias), dejando solo [destino] y `instalada.json`.
 *
 * El nombre del asset **cambia en cada release** (lleva la versión dentro:
 * `bauh-0.10.7-x86_64.AppImage` → `bauh-0.10.8-…`), así que sin esta limpieza
 * cada actualizar dejaría un AppImage de 80 MB enterrado en la carpeta, y el
 * fallback de `leerInstalacion()` (que escanea por patrón) podría elegir la
 * versión equivocada.
 *
 * Solo se tocan ficheros regulares: los subdirectorios se respetan. Devuelve
 * cuántos ficheros ha borrado. Best-effort: un fallo de borrado no rompe la
 * instalación.
 */
fun limpiarVersionesAnteriores(carpeta: File, destino: File): Int {
    val ficheros = carpeta.listFiles() ?: return 0
    var borrados = 0
    for (f in ficheros) {
        if (!f.isFile) continue
        if (f.name == destino.name || f.name == ARCHIVO_INSTALADA) continue
        try {
            if (f.delete()) borrados++
        } catch (e: Exception) {
            // Best-effort: un fichero bloqueado no invalida la instalación
        }
    }
    return borrados
}

/**
 * Elimina por completo la carpeta de la app (`3apps/<id>/`): binario,
 * `instalada.json` y cualquier resto de versiones anteriores. La caché de
 * consultas (`3apps/.cache/`) **no** se toca: sigue valiendo para consultar
 * sin red.
 *
 * Devuelve true si al terminar la carpeta ya no existe; si no existía,
 * false (no había nada que eliminar). Solo se borra dentro de `3apps/`.
 *
 * [carpeta] es un parámetro para que los tests trabajen en un dir temporal
 * sin tocar el `~/.config` real.
 *
 * Llamar desde `Dispatchers.IO`: borra en disco.
 */
fun desinstalarApp(app: AppCatalogo, carpeta: File = carpetaApp(app)): Boolean {
    if (!carpeta.exists()) return false
    return try {
        carpeta.deleteRecursively() && !carpeta.exists()
    } catch (e: Exception) {
        false
    }
}

// ==================================================
// ===== Consulta a GitHub (con caché) =============
// ==================================================

/**
 * URL de la página web del repositorio de [app], la que abre el
 * hipervínculo de la fila (`owner/nombre` → `https://github.com/owner/nombre`).
 *
 * Si el catálogo ya trae una URL absoluta (`http://…` o `https://…`) se usa
 * tal cual (quitando solo la barra final), por si se enlaza otro host. El
 * resto de la pantalla asume GitHub para la API de releases, así que en la
 * práctica siempre sale `https://github.com/…`.
 *
 * Función pura (sin red): solo arma la cadena.
 */
fun urlRepositorio(app: AppCatalogo): String {
    val repo = app.repo.trim().removeSuffix("/")
    return if (repo.startsWith("http://") || repo.startsWith("https://")) repo
    else "https://github.com/$repo"
}

/**
 * Última release de GitHub del repo de la app, o null si no se pudo
 * consultar (sin red, rate limit, repo inexistente…).
 *
 * Cachea la respuesta cruda en `3apps/.cache/` durante [TTL_CACHE_MS]: si
 * la caché está fresca no se hace petición; si la red falla se reutiliza la
 * caché caducada (mejor una versión algo vieja que ningún dato). Con
 * [forzar] se salta la lectura fresca (botón "Recargar"), pero la respuesta
 * nueva sigue cacheándose.
 *
 * Llamar desde `Dispatchers.IO`: hace red.
 */
fun consultarUltimaRelease(app: AppCatalogo, forzar: Boolean = false): ReleaseGitHub? {
    val caché = ficheroCache(app)
    val textoCache = try {
        caché.takeIf { it.isFile }?.readText()
    } catch (e: Exception) {
        null
    }
    val cacheFresca = textoCache != null &&
        System.currentTimeMillis() - caché.lastModified() < TTL_CACHE_MS

    if (cacheFresca && !forzar) {
        parseReleaseGitHub(textoCache)?.let { return it }
    }

    val nuevo = descargarReleaseJSON(app)
    if (nuevo != null) {
        try {
            caché.parentFile?.mkdirs()
            caché.writeText(nuevo)
        } catch (e: Exception) {
            // La caché es best-effort: fallar aquí no invalida la consulta
        }
        parseReleaseGitHub(nuevo)?.let { return it }
    }

    // Sin red: caché caducada como último recurso
    return textoCache?.let { parseReleaseGitHub(it) }
}

/** Fichero de caché de las releases de un repo (`3apps/.cache/owner_repo.json`). */
private fun ficheroCache(app: AppCatalogo): File =
    File(File(appsDir, ".cache"), app.repo.replace('/', '_') + ".json")

/** HTTP de la app: sigue redirects (la API redirige a `objects.githubusercontent`). */
private val http: HttpClient by lazy {
    HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.ALWAYS)
        .connectTimeout(Duration.ofSeconds(10))
        .build()
}

/**
 * `GET https://api.github.com/repos/<repo>/releases/latest` → cuerpo o null.
 *
 * User-Agent obligatorio (la API devuelve 403 sin él). Cualquier estado
 * distinto de 200 (404 sin releases, 403 rate limit…) → null.
 */
private fun descargarReleaseJSON(app: AppCatalogo): String? {
    val request = HttpRequest.newBuilder(URI.create("https://api.github.com/repos/${app.repo}/releases/latest"))
        .header("User-Agent", USER_AGENT)
        .header("Accept", "application/vnd.github+json")
        .timeout(Duration.ofSeconds(20))
        .GET()
        .build()
    val respuesta = try {
        http.send(request, HttpResponse.BodyHandlers.ofString())
    } catch (e: Exception) {
        return null
    }
    if (respuesta.statusCode() != 200) return null
    return respuesta.body()
}

// ==================================================
// ===== Descarga e instalación ====================
// ==================================================

/**
 * Descarga el asset elegido de [release] a la carpeta de la app y lo deja
 * listo para ejecutar: `.part` → renombrar → `+x` → `instalada.json` →
 * [limpiarVersionesAnteriores] (el asset lleva la versión en el nombre).
 *
 * - [onProgreso] se invoca con (bytes leídos, total); `total = 0` cuando la
 *   release no informa del tamaño (la UI pinta progreso indeterminado).
 *   Se le llama desde el hilo IO: el caller debe ser thread-safe.
 * - Devuelve el fichero instalado, o null en cualquier fallo (red, permisos,
 *   asset inexistente…) y deja la carpeta limpia (borra el `.part`).
 *
 * Llamar desde `Dispatchers.IO`.
 */
fun descargarYInstalar(
    app: AppCatalogo,
    release: ReleaseGitHub,
    onProgreso: (descargado: Long, total: Long) -> Unit = { _, _ -> }
): File? {
    val asset = elegirAsset(app, release) ?: return null
    if (asset.url.isBlank()) return null

    val carpeta = carpetaApp(app)
    if (!carpeta.mkdirs() && !carpeta.isDirectory) return null
    val destino = File(carpeta, asset.nombre)
    val temporal = File(carpeta, asset.nombre + ".part")

    val request = HttpRequest.newBuilder(URI.create(asset.url))
        .header("User-Agent", USER_AGENT)
        .GET()
        .build()
    val respuesta = try {
        http.send(request, HttpResponse.BodyHandlers.ofInputStream())
    } catch (e: Exception) {
        return null
    }
    if (respuesta.statusCode() !in 200..299) return null

    try {
        respuesta.body().use { entrada ->
            temporal.outputStream().use { salida ->
                val buffer = ByteArray(64 * 1024)
                var leido = 0L
                onProgreso(0L, asset.tamano)
                while (true) {
                    val n = entrada.read(buffer)
                    if (n <= 0) break
                    salida.write(buffer, 0, n)
                    leido += n
                    onProgreso(leido, asset.tamano)
                }
            }
        }
        // renameTo es atómico en el mismo filesystem y sobrescribe en POSIX;
        // si por lo que sea falla, se copia y se borra el temporal.
        if (!temporal.renameTo(destino)) {
            temporal.copyTo(destino, overwrite = true)
            temporal.delete()
        }
        destino.setExecutable(true, false)
        escribirInstalada(app, release.tag, asset.nombre)
        // El nombre del asset cambia con la versión: se borra la anterior (y
        // cualquier .part suelto) para que no se acumulen AppImages de 80 MB.
        limpiarVersionesAnteriores(carpeta, destino)
        return destino
    } catch (e: Exception) {
        try { temporal.delete() } catch (ignorado: Exception) {}
        return null
    }
}

/** Anota en `instalada.json` qué versión/asset queda instalado. */
private fun escribirInstalada(app: AppCatalogo, tag: String, asset: String) {
    val f = File(carpetaApp(app), ARCHIVO_INSTALADA)
    // JSON plano a mano (mismo estilo mínimo que el resto de parsers)
    f.writeText("""{"tag":${jsonCadena(tag)},"asset":${jsonCadena(asset)}}""")
}

/** Escapa un string para incrustarlo en un JSON de una línea. */
private fun jsonCadena(valor: String): String =
    "\"" + valor.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

// ==================================================
// ===== Ejecución =================================
// ==================================================

/**
 * Lanza la app instalada **sin terminal** (son apps gráficas).
 *
 * Si el arranque directo muere al instante (devuelve false), y el tipo es
 * [TipoPaquete.APPIMAGE], reintenta con `APPIMAGE_EXTRACT_AND_RUN=1`: así
 * arrancan en distros que no traen `libfuse2` (Ubuntu/Fedora recientes),
 * que es el fallo clásico de las AppImage modernas.
 *
 * Devuelve false si no está instalada o si ningún intento arrancó.
 * Llamar desde `Dispatchers.IO`.
 */
fun ejecutarApp(app: AppCatalogo): Boolean {
    val ejecutable = leerInstalacion(app).ejecutable ?: return false
    val ruta = ejecutable.absolutePath
    if (openScriptDirect(ruta)) return true
    return app.tipo == TipoPaquete.APPIMAGE &&
        openScriptDirect(ruta, extraEnv = mapOf("APPIMAGE_EXTRACT_AND_RUN" to "1"))
}
