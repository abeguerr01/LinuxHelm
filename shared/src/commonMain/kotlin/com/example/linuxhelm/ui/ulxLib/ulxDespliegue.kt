package com.example.linuxhelm.ui.ulxLib

import java.io.File
import java.net.URI
import java.sql.Connection
import java.util.jar.JarFile

/**
 * Creación, copia y borrado de ficheros en disco: **el primer arranque** y los
 * ficheros que faltan. La UI (y el resto de `ulxLib`) solo lo consultan o lo
 * disparan; toda la maquinaria de escritura vive aquí.
 *
 * Qué gestiona:
 *
 * - **Rutas base de escritura**: `~/.config/ulx/LinuxHelm` ([configDir]),
 *   `tools/` ([toolsDir]) y el staging temporal. [ulxDB] comparte [configDir]
 *   para guardar ahí su `lh.db`.
 * - **Extracción** del árbol de recursos empaquetado `ULXTools/` — desde disco
 *   (protocolo `file:`, durante `./gradlew run` y tests) o desde dentro del JAR
 *   (protocolo `jar:`/`zip:`, app empaquetada) — creando directorios y marcando
 *   `+x` los ejecutables.
 * - **Despliegue de herramientas** ([seedSystemTools]): staging limpio →
 *   extraer → descubrir ([discoverTools]) → copiar SOLO el ejecutable a `tools/`
 *   (+x) → registrarlo en la BD → borrar staging → podar obsoletos. Es
 *   idempotente y arranca en cada sesión desde `ulxDB.connect()`.
 * - **[herramientaEnTools]**: consulta de una herramienta ya desplegada (la usa
 *   la pantalla de Lanzadores para lanzar `ulxDotDesktopCreator`).
 *
 * Por qué un archivo aparte de [ulxDB]: aquí viven las **rutas base** que
 * la app escribe ([configDir], [toolsDir], [appsDir]) y todo el despliegue
 * de arranque; [ulxDB] se ocupa del SQL y delega aquí al conectar. Los
 * `.desktop` y los iconos no pasan por aquí: esos los escribe/borra
 * `ulxDesktop.kt` bajo petición del usuario, y las apps de terceros se
 * descargan en [appsDir] desde `ulx3Apps.kt` (también bajo petición).
 */

// ==================================================
// ===== Rutas que la app escribe en disco =========
// ==================================================

/** `~/.config/ulx/LinuxHelm`: raíz XDG de todo lo que la app crea en disco. */
internal val configDir: File by lazy {
    val home = System.getProperty("user.home")
    File(home, ".config/ulx/LinuxHelm")
}

/** ÚNICA carpeta destino de las herramientas del sistema: SOLO ejecutables (+x). */
internal val toolsDir: File by lazy {
    File(configDir, "tools")
}

/**
 * Carpeta de las apps de terceros instaladas desde la sección "Apps de
 * terceros" (`3apps/<id>/`, ver [AppCatalogo]). Separada de [toolsDir] a
 * petición del usuario: `tools/` es solo de las herramientas de serie.
 * La descarga/lectura de esta carpeta la gestiona `ulx3Apps.kt`.
 */
internal val appsDir: File by lazy {
    File(configDir, "3apps")
}

/** Carpeta temporal de staging: se extrae el árbol ULXTools y se limpia al terminar. */
private val stagingDir: File by lazy {
    File(configDir, ".ulx-staging")
}

/**
 * Ruta del ejecutable de una herramienta ya desplegada en `tools/`
 * (p. ej. `"ulxDotDesktopCreator"`), o null si no está.
 *
 * Es la vía para que otra pantalla lance una herramienta de serie sin
 * conocer la ruta: el despliegue es responsabilidad de este archivo. Null
 * = la herramienta no está en el proyecto → la pantalla avisa al usuario.
 */
fun herramientaEnTools(nombre: String): File? =
    File(toolsDir, nombre).takeIf { it.isFile }

// ==================================================
// ===== Extracción del recurso empaquetado ========
// ==================================================

/**
 * Extrae recursivamente los recursos bajo [resourcePrefix] (empaquetados en el
 * build) dentro de [targetDir], creando directorios y marcando `+x` los `.sh`.
 *
 * El recurso puede venir de dos sitios según se ejecute la app, y se detecta por
 * el protocolo de la URL:
 * - `file:`  → recursos en disco (durante `./gradlew run` o los tests): se copia
 *              el árbol de forma directa.
 * - `jar:`/`zip:` → recursos dentro del JAR empaquetado (`.deb`, AppImage…): se
 *              abren las entradas del JAR con el prefijo dado y se extraen una a una.
 *
 * Devuelve false si no encontró el recurso (p. ej. sin herramientas incluidas).
 */
fun extractResourceTree(resourcePrefix: String, targetDir: File): Boolean {
    val cl = DiscoveredTool::class.java.classLoader
    val dirUrl = cl.getResource(resourcePrefix)
        ?: cl.getResource("$resourcePrefix/")
        ?: return false
    return when (dirUrl.protocol) {
        "file" -> extractFromFileUrl(dirUrl, resourcePrefix, targetDir)
        "jar", "zip" -> extractFromJarUrl(dirUrl, resourcePrefix, targetDir)
        else -> false
    }
}

/** Copia el árbol de recursos cuando están en disco (protocolo `file:`). */
private fun extractFromFileUrl(dirUrl: java.net.URL, prefix: String, targetDir: File): Boolean {
    // La URL apunta a la carpeta del prefijo dentro de build/resources/main
    val srcDir = try {
        File(dirUrl.toURI())
    } catch (e: Exception) {
        return false
    }
    if (!srcDir.isDirectory) return false
    srcDir.walkTopDown().filter { it.isFile }.forEach { src ->
        val rel = src.relativeTo(srcDir).invariantSeparatorsPath
        val dst = File(targetDir, rel)
        dst.parentFile?.mkdirs()
        src.copyTo(dst, overwrite = true)
        if (shouldBeExecutable(dst)) dst.setExecutable(true, false)
    }
    return true
}

/** Extrae el árbol de recursos desde dentro de un JAR (protocolo `jar:`/`zip:`). */
private fun extractFromJarUrl(dirUrl: java.net.URL, prefix: String, targetDir: File): Boolean {
    // dirUrl.toString() -> jar:file:/ruta/app.jar!/ULXTools
    val inner = dirUrl.toString().removePrefix("jar:").substringBefore("!/") // file:/ruta/app.jar
    val jar = try {
        File(URI(inner))
    } catch (e: Exception) {
        return false
    }
    if (!jar.isFile) return false

    JarFile(jar).use { jf ->
        val entries = jf.entries()
        while (entries.hasMoreElements()) {
            val e = entries.nextElement()
            if (e.isDirectory) continue
            val name = e.name
            if (!name.startsWith("$prefix/")) continue
            val rel = name.removePrefix("$prefix/")
            if (rel.isEmpty()) continue
            val dst = File(targetDir, rel)
            dst.parentFile?.mkdirs()
            jf.getInputStream(e).use { ins ->
                dst.outputStream().use { out -> ins.copyTo(out) }
            }
            if (shouldBeExecutable(dst)) dst.setExecutable(true, false)
        }
    }
    return true
}

/** Marca +x, tras extraer, a lo que debe ser ejecutable (extensión conocida o binario). */
private fun shouldBeExecutable(f: File): Boolean =
    hasExecutableExtension(f.name) || isProbablyBinary(f)

// ==================================================
// ===== Despliegue de herramientas (ulxTools) =====
// ==================================================

/**
 * Sincroniza las herramientas del sistema empaquetadas en el JAR (fuente:
 * `ulxTools/` en el proyecto, recurso `ULXTools/`).
 *
 * Flujo:
 * 1. Extrae el árbol `ULXTools/` a una carpeta temporal de staging.
 * 2. Escanea el staging: cada subcarpeta con un ejecutable y su `metadata.json`
 *    es una herramienta (ver `discoverTools`).
 * 3. Copia SOLO el ejecutable a `tools/` (plano, +x) y la registra en la BD con
 *    `deletable = 0` (la UI no muestra papelera).
 * 4. Elimina el staging y poda los registros/ficheros obsoletos en `tools/`.
 *
 * Los README NO se despliegan: `tools/` queda SOLO con ejecutables. Las
 * herramientas del usuario (`deletable = 1`, en cualquier ruta) no se tocan.
 *
 * Llámala desde `ulxDB.connect()` con la [connection] ya abierta (ese camino ya
 * está sincronizado con `@Synchronized`).
 */
internal fun seedSystemTools(connection: Connection) {
    // 1) Staging limpio de cero
    try { stagingDir.deleteRecursively() } catch (e: Exception) {}

    // 2) Extraer el árbol empaquetado. Si no hay recurso (app sin herramientas
    //    incluidas), NO hacemos nada ni tocamos lo que ya existiera.
    val extracted = try {
        extractResourceTree("ULXTools", stagingDir)
    } catch (e: Exception) {
        System.err.println("ULX: no se pudo extraer ulxTools: $e")
        false
    }
    if (!extracted) return

    // 3) Descubrir herramientas (ejecutable + metadata.json por subcarpeta)
    val tools = try {
        discoverTools(stagingDir)
    } catch (e: Exception) {
        System.err.println("ULX: no se pudo escanear ulxTools: $e")
        emptyList()
    }

    // 4) Desplegar SOLO el ejecutable a tools/ (plano, +x) y registrar en BD
    toolsDir.mkdirs()
    val current = mutableSetOf<String>()
    for (t in tools) {
        val dest = File(toolsDir, File(t.scriptPath).name)
        try {
            File(t.scriptPath).copyTo(dest, overwrite = true)
            dest.setExecutable(true, false)
            current += dest.absolutePath
            upsertSystemTool(connection, t.copy(scriptPath = dest.absolutePath))
        } catch (e: Exception) {
            System.err.println("ULX: no se pudo desplegar ${t.name}: $e")
        }
    }

    // 5) Quitar staging
    try { stagingDir.deleteRecursively() } catch (e: Exception) {}

    // 6) Poda de obsoletos (registros BD + ficheros) y limpieza del legacy
    pruneSystemTools(connection, current)
    cleanOrphanExecutables(current)
    try { File(configDir, "ULX Tools").deleteRecursively() } catch (e: Exception) {}
}

/** Registra (o actualiza) una herramienta del sistema como NO borrable. */
private fun upsertSystemTool(connection: Connection, tool: DiscoveredTool) {
    connection.prepareStatement(
        """
        INSERT INTO scripts (name, description, website, path, deletable, terminal)
        VALUES (?, ?, ?, ?, 0, ?)
        ON CONFLICT(path) DO UPDATE SET
            name = excluded.name,
            description = excluded.description,
            website = excluded.website,
            deletable = 0,
            terminal = excluded.terminal
        """.trimIndent()
    ).use { ps ->
        ps.setString(1, tool.name)
        ps.setString(2, tool.description)
        ps.setString(3, tool.website)
        ps.setString(4, tool.scriptPath)
        ps.setBoolean(5, tool.terminal)
        ps.executeUpdate()
    }
}

/**
 * Borra los registros (`deletable = 0`) cuya ruta está bajo `tools/` — o bajo
 * la carpeta legacy `ULX Tools/` de una versión anterior — y que ya no
 * corresponden a ninguna herramienta actual. No toca herramientas del usuario.
 */
private fun pruneSystemTools(connection: Connection, current: Set<String>) {
    val prefixes = listOf(
        toolsDir.absolutePath + File.separator,
        File(configDir, "ULX Tools").absolutePath + File.separator // legacy
    )
    val staleIds = mutableListOf<Long>()
    connection.createStatement().use { st ->
        st.executeQuery("SELECT id, path FROM scripts WHERE deletable = 0").use { rs ->
            while (rs.next()) {
                val id = rs.getLong(1)
                val path = rs.getString(2)
                if (prefixes.any { path.startsWith(it) } && path !in current) staleIds += id
            }
        }
        for (id in staleIds) st.executeUpdate("DELETE FROM scripts WHERE id = $id")
    }
}

/** Elimina de `tools/` los ficheros que ya no son el ejecutable de ninguna herramienta actual. */
private fun cleanOrphanExecutables(current: Set<String>) {
    toolsDir.listFiles { f -> f.isFile }?.forEach { f ->
        if (f.absolutePath !in current) {
            try { f.delete() } catch (e: Exception) {}
        }
    }
}
