package com.example.linuxhelm.ui.ulxLib

/**
 * ═══════════════════════════════════════════════════════════════
 *  CATÁLOGO DE "APPS DE TERCEROS" — FICHERO PARA EDITAR A MANO
 * ═══════════════════════════════════════════════════════════════
 *
 * Este es el ÚNICO fichero que hay que tocar para que aparezca una app
 * nueva en la pantalla **Apps de terceros**. Añade una entrada a
 * [catalogo3Apps] y, al compilar, la app aparece en la pantalla con su
 * botón de instalar/actualizar/ejecutar/eliminar. No hay nada más que
 * configurar.
 *
 * ## Cómo se instala una app
 *
 * 1. Se consulta la **última release** de GitHub del repo indicado.
 * 2. Se elige el *asset* que cumpla [AppCatalogo.patronAsset] (o el que
 *    devuelva [AppCatalogo.selectorAsset] si lo definiste).
 * 3. Se descarga a `~/.config/ulx/LinuxHelm/3apps/<id>/` con permisos
 *    `+x` y se anota la versión en `instalada.json`.
 * 4. El botón **Ejecutar** la lanza (sin terminal: son apps gráficas).
 *
 * ## Campos de cada entrada
 *
 * | Campo | Qué es |
 * |---|---|
 * | `id` | Identificador único y nombre de la carpeta dentro de `3apps/`. Sin espacios (p. ej. `"bauh"`). |
 * | `repo` | Repositorio de GitHub como `"proyecto/owner"` (p. ej. `"vinifmor/bauh"`). Debe ser el repo **oficial** del proyecto: es de donde se descarga el binario. |
 * | `patronAsset` | Expresión regular que debe cumplir el **nombre del fichero** de la release (p. ej. `"""^bauh-.*-x86_64\.AppImage$"""`). Fija siempre la **arquitectura** (`x86_64`) para no bajarte un binario de otra máquina. Es búsqueda (`containsMatchIn`), no hace falta anclar con `^…$` si no quieres. |
 * | `tipo` | Formato del paquete. Hoy solo existe [TipoPaquete.APPIMAGE]; en el futuro se añadirán más (`.tar.gz`, binarios sueltos…). |
 * | `nombre` | Nombre visible en la pantalla (opcional; si se omite se usa `id`). |
 * | `descripcion` | Texto corto que se muestra bajo el nombre (opcional). Escrito a mano, no se traduce. |
 * | `licencia` | Licencia del proyecto como identificador **SPDX** (p. ej. `"Zlib"`, `"GPL-3.0"`, `"AGPL-3.0"`). Es **obligatorio en la práctica**: se muestra en la ficha y en el aviso legal. Si se omite, la pantalla avisa de que no está informada. |
 * | `selectorAsset` | Función **opcional** para repos con nombres raros: recibe la lista de assets de la release y devuelve cuál bajar (o null). Si se define, `patronAsset` se ignora. |
 *
 * ## Ejemplo listo para copiar (descoméntalo y ajústalo)
 *
 * ```kotlin
 * AppCatalogo(
 *     id = "bauh",
 *     repo = "vinifmor/bauh",
 *     patronAsset = """^bauh-.*-x86_64\.AppImage$""",
 *     nombre = "bauh",
 *     descripcion = "Gestor gráfico de paquetes (AppImage, AUR, Flatpak, Snap…)",
 *     licencia = "Zlib",
 * ),
 * ```
 *
 * Para repos cuyo asset no encaje con una regex:
 *
 * ```kotlin
 * AppCatalogo(
 *     id = "otra",
 *     repo = "dueño/proyecto",
 *     patronAsset = ".*",   // se ignora porque hay selectorAsset
 *     selectorAsset = { assets -> assets.firstOrNull { it.nombre.endsWith(".AppImage") } },
 * ),
 * ```
 *
 * La lógica de consulta/descarga vive en [ulx3Apps]; esta pantalla solo
 * pinta (ver `Screen3Apps`). La caché de consultas a GitHub se guarda en
 * `3apps/.cache/` (30 min) para no agotar el límite de la API (60
 * peticiones/hora sin token).
 */

/** Formato del paquete que se descarga de la release. */
enum class TipoPaquete {
    /** Fichero único `.AppImage`: se descarga, se marca `+x` y se ejecuta. */
    APPIMAGE
    // Futuro: TAR_GZ, BIN… (añadir aquí y en la lógica de ulx3Apps).
}

/**
 * Un fichero descargable de una release de GitHub.
 *
 * @param nombre nombre del fichero (`bauh-0.10.7-x86_64.AppImage`)
 * @param url    URL directa de descarga (`browser_download_url`)
 * @param tamano tamaño en bytes (0 = desconocido → progreso indeterminado)
 */
data class AssetGitHub(
    val nombre: String,
    val url: String,
    val tamano: Long
)

/**
 * Una app del catálogo: lo que hay que rellenar en [catalogo3Apps].
 *
 * Ver la documentación del fichero para el significado de cada campo.
 */
data class AppCatalogo(
    /** Carpeta dentro de `3apps/` e identificador único. */
    val id: String,
    /** Repositorio GitHub `"owner/nombre"`. */
    val repo: String,
    /** Expresión regular contra el nombre del asset (fija la arquitectura). */
    val patronAsset: String,
    /** Formato del paquete (hoy solo [TipoPaquete.APPIMAGE]). */
    val tipo: TipoPaquete = TipoPaquete.APPIMAGE,
    /** Nombre visible; si es null se usa [id]. */
    val nombre: String? = null,
    /** Descripción corta visible (texto a mano, no traducido). */
    val descripcion: String? = null,
    /** Licencia SPDX del proyecto (p. ej. `"Zlib"`); visible en la ficha y en el aviso legal. */
    val licencia: String? = null,
    /** Selector a medida para repos raros; si no es null se ignora [patronAsset]. */
    val selectorAsset: ((List<AssetGitHub>) -> AssetGitHub?)? = null,
) {
    /** Nombre que se muestra en la pantalla. */
    val nombreVisible: String get() = nombre ?: id
}

/**
 * **El catálogo**: lista de apps que aparecen en la pantalla
 * "Apps de terceros". Vacío hasta que añadas entradas.
 *
 * Cada entrada se consulta/descarga de forma independiente: un repo caído
 * solo pone su tarjeta en error, no afecta al resto.
 */
val catalogo3Apps: List<AppCatalogo> = listOf(
    // ── Ejemplo (descomenta para probar con bauh) ──────────────
    AppCatalogo(
         id = "bauh",
         repo = "vinifmor/bauh",
         patronAsset = """^bauh-.*-x86_64\.AppImage$""",
         nombre = "bauh",
         descripcion = "Gestor gráfico de paquetes (AppImage, AUR, Flatpak, Snap…)",
         licencia = "Zlib",
        ),
)
