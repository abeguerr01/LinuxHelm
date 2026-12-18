package com.example.linuxhelm.ui.ulxLib

import java.io.File
import java.sql.Connection
import java.sql.DriverManager

/**
 * Metadatos de un script registrado en la base de datos.
 *
 * [path] es la ruta absoluta del archivo tal y como lo eligió el usuario.
 * La app nunca mueve el archivo: solo guarda la referencia, así no hay
 * problemas de permisos ni se rompen rutas relativas del script.
 *
 * [deletable] controla si el usuario puede borrar el registro:
 * - true  → script añadido por el usuario (la papelera aparece)
 * - false → herramienta incluida de serie con la app (no se puede borrar)
 *
 * [terminal] controla cómo se lanza:
 * - true  → en una terminal del sistema (por defecto: prompts, sudo, stdin)
 * - false → directamente, sin terminal (apps GUI: no abre una ventana inútil)
 *
 * [fav] marca el script como favorito (la estrella de ScreenTools). Es un
 * booleano porque en la BD es una columna `INTEGER` 0/1 con DEFAULT 0: así
 * todas las filas existentes ya son "no favoritas" sin necesidad de migración
 * de datos. Se guarda en su propia columna (y no, p. ej., en un prefijo del
 * nombre) para que `upsertScript`/`upsertSystemTool` —que solo actualizan
 * nombre, web y modo de lanzamiento— no lo sobrescriban al re-añadir un script.
 */
data class ScriptMeta(
    val id: Long = 0,
    val name: String,
    val description: String? = null,
    val website: String? = null,
    val path: String,
    val deletable: Boolean = true,
    val terminal: Boolean = true,
    val fav: Boolean = false
)

/**
 * Almacén SQLite de la aplicación, en `~/.config/ulx/LinuxHelm/lh.db` (se crea al primer arranque).
 *
 * `~/.config` es la ubicación XDG estándar para configuración de apps en Linux.
 * Los scripts añadidos se guardan aquí, así que sobreviven a reinicios de la app.
 *
 * Se eligió SQLite en lugar de JSON por la escritura atómica (sin riesgo de dejar el
 * fichero corrupto a medias si la app se cierra en mal momento) y por poder hacer
 * consultas directas.
 *
 * Todas las operaciones son bloqueantes (JDBC puro): llámalas desde `Dispatchers.IO`,
 * nunca desde el hilo de la UI.
 */
object ulxDB {

    // La raíz `configDir` (`~/.config/ulx/LinuxHelm`) vive en `ulxDespliegue.kt`,
    // con todo lo que la app crea en disco: aquí solo se comparte para guardar
    // el lh.db dentro.
    private val dbFile: File by lazy {
        File(configDir, "lh.db").apply { parentFile?.mkdirs() }
    }

    private var connection: Connection? = null

    /** Abre la conexión (si no estaba abierta), crea las tablas y siembra las herramientas incluidas. */
    @Synchronized
    fun connect() {
        if (connection?.isClosed == false) return

        // El driver se registra vía ServiceLoader, pero forzar la carga es más
        // fiable con el proguard/reflection del binario empaquetado.
        Class.forName("org.sqlite.JDBC")
        connection = DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}")

        connection!!.createStatement().use { st ->
            st.executeUpdate(
                """
                CREATE TABLE IF NOT EXISTS scripts (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    description TEXT,
                    website TEXT,
                    path TEXT NOT NULL UNIQUE,
                    deletable INTEGER NOT NULL DEFAULT 1,
                    fav INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )
            st.executeUpdate(
                """
                CREATE TABLE IF NOT EXISTS settings (
                    key TEXT PRIMARY KEY,
                    value TEXT NOT NULL
                )
                """.trimIndent()
            )
            migrateScriptsTable(st)
        }

        // Después de tener las tablas listas, despliega y registra las
        // herramientas del sistema (ulxTools). Es idempotente; la maquinaria
        // de ficheros vive en ulxDespliegue.kt.
        seedSystemTools(connection!!)
    }

    /**
     * Migración de BDs creadas antes de existir la columna `deletable` — o
     * antes de `terminal` (cómo se lanza: terminal del sistema o directo).
     *
     * `CREATE TABLE IF NOT EXISTS` no añade columnas a una tabla que ya existe,
     * así que se comprueba con `PRAGMA table_info` y se agrega si falta.
     * Los registros existentes quedan como `deletable = 1` (editables por el
     * usuario) y `terminal = 1` (se lanzan en terminal), que es el
     * comportamiento por defecto de siempre. Lo mismo con `fav = 0`: nadie
     * tenía favoritos antes de existir la columna, así que a todas las filas
     * antiguas les corresponde el valor por defecto.
     */
    private fun migrateScriptsTable(st: java.sql.Statement) {
        val columns = mutableSetOf<String>()
        st.executeQuery("PRAGMA table_info(scripts)").use { rs ->
            while (rs.next()) {
                columns.add(rs.getString("name").lowercase())
            }
        }
        if ("deletable" !in columns) {
            st.executeUpdate(
                "ALTER TABLE scripts ADD COLUMN deletable INTEGER NOT NULL DEFAULT 1"
            )
        }
        if ("terminal" !in columns) {
            st.executeUpdate(
                "ALTER TABLE scripts ADD COLUMN terminal INTEGER NOT NULL DEFAULT 1"
            )
        }
        if ("fav" !in columns) {
            st.executeUpdate(
                "ALTER TABLE scripts ADD COLUMN fav INTEGER NOT NULL DEFAULT 0"
            )
        }
    }

    // ==================================================
    // ===== Scripts (tabla scripts) ====================
    // ==================================================

    /**
     * Añade un script a la lista.
     *
     * `path` tiene UNIQUE: si el archivo ya estaba añadido, en vez de duplicar la
     * entrada se actualizan nombre, web y el modo de lanzamiento. Así
     * "re-añadir" el mismo archivo sirve para editarlo, sin necesidad de
     * pantalla de edición aparte.
     *
     * Por defecto `deletable = true` (script del usuario) y `terminal = true`
     * (se lanza en terminal, como siempre). Las herramientas incluidas de serie
     * se registran con `deletable = false` vía `seedSystemTools()`.
     */
    @Synchronized
    fun upsertScript(name: String, website: String?, path: String, terminal: Boolean = true) {
        connect()
        connection!!.prepareStatement(
            """
            INSERT INTO scripts (name, website, path, deletable, terminal)
            VALUES (?, ?, ?, 1, ?)
            ON CONFLICT(path) DO UPDATE SET
                name = excluded.name,
                website = excluded.website,
                terminal = excluded.terminal
            """.trimIndent()
        ).use { ps ->
            ps.setString(1, name)
            ps.setString(2, website)
            ps.setString(3, path)
            ps.setBoolean(4, terminal)
            ps.executeUpdate()
        }
    }

    /**
     * Borra el registro de un script. NO toca el archivo en disco.
     *
     * La condición `deletable = 1` protege las herramientas incluidas de serie
     * incluso si la UI fallara: no se pueden borrar por esta vía.
     */
    @Synchronized
    fun deleteScript(id: Long) {
        connect()
        connection!!.prepareStatement(
            "DELETE FROM scripts WHERE id = ? AND deletable = 1"
        ).use { ps ->
            ps.setLong(1, id)
            ps.executeUpdate()
        }
    }

    /**
     * Marca (o desmarca) un script como favorito.
     *
     * Es la única escritura de `fav`: ni `upsertScript` ni `upsertSystemTool`
     * incluyen la columna en su `ON CONFLICT`, así que re-añadir un archivo o
     * que `seedSystemTools()` vuelva a desplegar sus herramientas NO borra los
     * favoritos marcados por el usuario.
     */
    @Synchronized
    fun setFav(id: Long, fav: Boolean) {
        connect()
        connection!!.prepareStatement("UPDATE scripts SET fav = ? WHERE id = ?").use { ps ->
            ps.setBoolean(1, fav)
            ps.setLong(2, id)
            ps.executeUpdate()
        }
    }

    /**
     * Todos los scripts registrados, ordenados por nombre.
     *
     * El `ORDER BY` es solo el orden "base": la UI (ScreenTools) vuelve a
     * ordenar poniendo los favoritos primero cuando los hay.
     */
    @Synchronized
    fun getAllScripts(): List<ScriptMeta> {
        connect()
        connection!!.createStatement().use { st ->
            st.executeQuery(
                "SELECT id, name, description, website, path, deletable, terminal, fav" +
                    " FROM scripts ORDER BY name"
            ).use { rs ->
                val list = mutableListOf<ScriptMeta>()
                while (rs.next()) {
                    list += ScriptMeta(
                        id = rs.getLong(1),
                        name = rs.getString(2),
                        description = rs.getString(3),
                        website = rs.getString(4),
                        path = rs.getString(5),
                        deletable = rs.getBoolean(6),
                        terminal = rs.getBoolean(7),
                        fav = rs.getBoolean(8)
                    )
                }
                return list
            }
        }
    }

    // ==================================================
    // ========= Ajustes (tabla settings) ===============
    // ==================================================

    /**
     * Lee un ajuste persistido (idioma, tema…), o null si no existe todavía —
     * en ese caso la app usa su valor por defecto (inglés / tema claro).
     */
    @Synchronized
    fun getSetting(key: String): String? {
        connect()
        connection!!.prepareStatement("SELECT value FROM settings WHERE key = ?").use { ps ->
            ps.setString(1, key)
            ps.executeQuery().use { rs ->
                return if (rs.next()) rs.getString(1) else null
            }
        }
    }

    /** Guarda (o reemplaza) un ajuste. */
    @Synchronized
    fun setSetting(key: String, value: String) {
        connect()
        connection!!.prepareStatement(
            """
            INSERT INTO settings (key, value) VALUES (?, ?)
            ON CONFLICT(key) DO UPDATE SET value = excluded.value
            """.trimIndent()
        ).use { ps ->
            ps.setString(1, key)
            ps.setString(2, value)
            ps.executeUpdate()
        }
    }
}
