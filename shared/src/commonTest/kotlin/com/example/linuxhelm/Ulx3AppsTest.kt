package com.example.linuxhelm

import com.example.linuxhelm.ui.ulxLib.AppCatalogo
import com.example.linuxhelm.ui.ulxLib.AssetGitHub
import com.example.linuxhelm.ui.ulxLib.Estado3Apps
import com.example.linuxhelm.ui.ulxLib.ReleaseGitHub
import com.example.linuxhelm.ui.ulxLib.carpetaApp
import com.example.linuxhelm.ui.ulxLib.desinstalarApp
import com.example.linuxhelm.ui.ulxLib.elegirAsset
import com.example.linuxhelm.ui.ulxLib.elegirAssetPorPatron
import com.example.linuxhelm.ui.ulxLib.estado3Apps
import com.example.linuxhelm.ui.ulxLib.leerInstalacion
import com.example.linuxhelm.ui.ulxLib.limpiarVersionesAnteriores
import com.example.linuxhelm.ui.ulxLib.parseReleaseGitHub
import com.example.linuxhelm.ui.ulxLib.urlRepositorio
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests de la lógica de las apps de terceros (ulx3Apps.kt): parseo de la
 * respuesta de GitHub, selección del asset, estado de instalación y lectura
 * de la carpeta. Todo sin red y sobre disco temporal (nunca toca el
 * `~/.config` real).
 */
class Ulx3AppsTest {

    private val tmp: File = Files.createTempDirectory("ulx3apps").toFile()

    @AfterTest
    fun cleanup() {
        tmp.deleteRecursively()
    }

    private fun app(
        id: String = "demo",
        patron: String = """\.AppImage$""",
        selector: ((List<AssetGitHub>) -> AssetGitHub?)? = null
    ) = AppCatalogo(id = id, repo = "dueño/proyecto", patronAsset = patron, selectorAsset = selector)

    // ==================================================
    // ===== parseReleaseGitHub ========================
    // ==================================================

    /** JSON con la forma real de GET /releases/latest (campos de más incluidos). */
    private fun jsonRelease() = """
        {
          "url": "https://api.github.com/repos/dueño/proyecto/releases/1",
          "tag_name": "0.10.7",
          "name": "0.10.7",
          "assets_url": "https://api.github.com/repos/dueño/proyecto/releases/1/assets",
          "assets": [
            {
              "url": "https://api.github.com/repos/dueño/proyecto/releases/1/assets/1",
              "id": 1,
              "name": "demo-0.10.7-x86_64.AppImage",
              "label": null,
              "uploader": {"login": "dueño", "id": 7},
              "content_type": "application/octet-stream",
              "size": 82937024,
              "browser_download_url": "https://github.com/dueño/proyecto/releases/download/0.10.7/demo-0.10.7-x86_64.AppImage"
            },
            {
              "url": "https://api.github.com/repos/dueño/proyecto/releases/1/assets/2",
              "name": "demo-0.10.7-src.tar.gz",
              "size": 1024,
              "browser_download_url": "https://github.com/dueño/proyecto/releases/download/0.10.7/demo-0.10.7-src.tar.gz"
            }
          ],
          "body": "Cambios variados } y \"comillas\" sin romper el parser"
        }
    """.trimIndent()

    @Test
    fun `parsea tag y assets de una release real`() {
        val release = assertNotNull(parseReleaseGitHub(jsonRelease()))
        assertEquals("0.10.7", release.tag)
        assertEquals(2, release.assets.size)

        val primero = release.assets[0]
        assertEquals("demo-0.10.7-x86_64.AppImage", primero.nombre)
        assertEquals(82937024L, primero.tamano)
        assertTrue(primero.url.endsWith("/demo-0.10.7-x86_64.AppImage"))

        assertEquals("demo-0.10.7-src.tar.gz", release.assets[1].nombre)
        assertEquals(1024L, release.assets[1].tamano)
    }

    @Test
    fun `un body con llaves y comillas no rompe el recorte del array`() {
        // El "body" va DESPUÉS de assets con "} y \"comillas\": si el recorte
        // contara llaves sin mirar strings, el array saldría mal formado.
        val release = assertNotNull(parseReleaseGitHub(jsonRelease()))
        assertEquals(2, release.assets.size)
    }

    @Test
    fun `devuelve null en respuestas que no son una release válida`() {
        assertNull(parseReleaseGitHub(""))
        assertNull(parseReleaseGitHub("Rate limit exceeded"))
        assertNull(parseReleaseGitHub("""{"message":"Not Found"}"""))          // sin tag_name
        assertNull(parseReleaseGitHub("""{"tag_name":"1.0"}"""))               // sin assets
        assertNull(parseReleaseGitHub("""{"tag_name":"1.0","assets":{}}"""))   // assets no array
    }

    @Test
    fun `un asset sin url se descarta y sin size queda en 0`() {
        val json = """
            {
              "tag_name": "2.0",
              "assets": [
                {"name": "sin-url.AppImage", "size": 5},
                {"name": "ok.AppImage", "browser_download_url": "https://x/ok.AppImage"}
              ]
            }
        """.trimIndent()
        val release = assertNotNull(parseReleaseGitHub(json))
        assertEquals(1, release.assets.size)
        assertEquals("ok.AppImage", release.assets[0].nombre)
        assertEquals(0L, release.assets[0].tamano)   // size ausente → 0 (progreso indeterminado)
    }

    // ==================================================
    // ===== Selección del asset =======================
    // ==================================================

    private val assets = listOf(
        AssetGitHub("demo-1.0-x86_64.AppImage", "https://x/a", 10),
        AssetGitHub("demo-1.0-arm64.AppImage", "https://x/b", 20),
        AssetGitHub("demo-1.0-src.tar.gz", "https://x/c", 30),
    )

    @Test
    fun `el patrón elige el asset correcto sin importar mayúsculas`() {
        assertEquals(
            "demo-1.0-x86_64.AppImage",
            elegirAssetPorPatron(assets, """x86_64\.AppImage""")?.nombre
        )
        assertEquals(
            "demo-1.0-x86_64.AppImage",
            elegirAssetPorPatron(assets, """X86_64\.APPIMAGE""")?.nombre
        )
        assertEquals(
            "demo-1.0-src.tar.gz",
            elegirAssetPorPatron(assets, """src\.tar\.gz$""")?.nombre
        )
    }

    @Test
    fun `patrón sin coincidencias, vacío o inválido devuelve null`() {
        assertNull(elegirAssetPorPatron(assets, "no-existe"))
        assertNull(elegirAssetPorPatron(assets, ""))
        assertNull(elegirAssetPorPatron(assets, "["))   // regex rota → null, no excepción
    }

    @Test
    fun `si la entrada trae selector propio, se ignora el patrón`() {
        val conSelector = app(patron = "no-match", selector = { lista -> lista.lastOrNull() })
        val release = ReleaseGitHub("1.0", assets)
        assertEquals("demo-1.0-src.tar.gz", elegirAsset(conSelector, release)?.nombre)

        val sinSelector = app(patron = """arm64""")
        assertEquals("demo-1.0-arm64.AppImage", elegirAsset(sinSelector, release)?.nombre)
    }

    // ==================================================
    // ===== Estado ====================================
    // ==================================================

    @Test
    fun `estado sin instalar, igual, actualizable y casos desconocidos`() {
        assertEquals(Estado3Apps.NoInstalada, estado3Apps(instalado = false, version = null, ultimaTag = "1.0"))
        assertEquals(Estado3Apps.NoInstalada, estado3Apps(instalado = false, version = "1.0", ultimaTag = "1.0"))
        assertEquals(Estado3Apps.Instalada, estado3Apps(instalado = true, version = "1.0", ultimaTag = "1.0"))
        assertEquals(Estado3Apps.Actualizable, estado3Apps(instalado = true, version = "1.0", ultimaTag = "2.0"))
        // Instalada a mano (sin versión conocida) o sin consulta → Instalada
        assertEquals(Estado3Apps.Instalada, estado3Apps(instalado = true, version = null, ultimaTag = "2.0"))
        assertEquals(Estado3Apps.Instalada, estado3Apps(instalado = true, version = "1.0", ultimaTag = null))
    }

    // ==================================================
    // ===== Lectura de la carpeta instalada ============
    // ==================================================

    private fun carpeta(): File = File(tmp, "demo").apply { mkdirs() }

    @Test
    fun `lee instalación completa desde instalada json`() {
        val dir = carpeta()
        File(dir, "demo-1.0-x86_64.AppImage").writeText("binario")
        File(dir, "instalada.json").writeText(
            """{"tag":"1.0","asset":"demo-1.0-x86_64.AppImage"}"""
        )

        val inst = leerInstalacion(app(), dir)
        assertEquals("1.0", inst.version)
        assertEquals("demo-1.0-x86_64.AppImage", inst.ejecutable?.name)
    }

    @Test
    fun `sin instalada json pero con fichero que cumple patrón, está instalada sin versión`() {
        val dir = carpeta()
        File(dir, "demo-2.0-x86_64.AppImage").writeText("binario")

        val inst = leerInstalacion(app(), dir)
        assertEquals("demo-2.0-x86_64.AppImage", inst.ejecutable?.name)
        assertNull(inst.version)
    }

    @Test
    fun `un download a medias part no cuenta como instalado`() {
        val dir = carpeta()
        File(dir, "demo-3.0-x86_64.AppImage.part").writeText("a medias")

        val inst = leerInstalacion(app(), dir)
        assertNull(inst.ejecutable)
        assertNull(inst.version)
    }

    @Test
    fun `si instalada json apunta a un fichero borrado, busca por patrón`() {
        val dir = carpeta()
        File(dir, "demo-1.0-x86_64.AppImage").writeText("binario")
        File(dir, "instalada.json").writeText(
            """{"tag":"1.0","asset":"fichero-viejo-que-no-existe.AppImage"}"""
        )

        val inst = leerInstalacion(app(), dir)
        assertEquals("demo-1.0-x86_64.AppImage", inst.ejecutable?.name)
        assertEquals("1.0", inst.version)
    }

    @Test
    fun `carpeta de la app vive bajo 3apps con su id`() {
        val ruta = carpetaApp(app(id = "bauh")).absolutePath
        assertTrue(ruta.endsWith("3apps${File.separator}bauh"), "ruta real: $ruta")
        assertFalse(ruta.contains("tools${File.separator}bauh"), "no debe mezclarlo con tools/")
    }

    @Test
    fun `carpeta vacía = no instalada`() {
        val inst = leerInstalacion(app(), carpeta())
        assertNull(inst.ejecutable)
        assertNull(inst.version)
    }

    // ==================================================
    // ===== limpiarVersionesAnteriores ===============
    // ==================================================

    @Test
    fun `la limpieza deja solo el asset nuevo, el manifiesto y las subcarpetas`() {
        val carpeta = carpeta()
        val viejo = File(carpeta, "demo-1.0-x86_64.AppImage").apply { writeText("viejo") }
        val aMedias = File(carpeta, "demo-2.0-x86_64.AppImage.part").apply { writeText("part") }
        val nuevo = File(carpeta, "demo-2.0-x86_64.AppImage").apply { writeText("nuevo") }
        val manifiesto = File(carpeta, "instalada.json")
            .apply { writeText("""{"tag":"2.0","asset":"demo-2.0-x86_64.AppImage"}""") }
        val sub = File(carpeta, "sub").apply { mkdirs() }
        File(sub, "no-toques.txt").writeText("hola")

        val borrados = limpiarVersionesAnteriores(carpeta, nuevo)

        assertEquals(2, borrados, "el binario viejo y el .part")
        assertFalse(viejo.exists(), "la versión anterior debe desaparecer")
        assertFalse(aMedias.exists(), "los .part también")
        assertTrue(nuevo.exists())
        assertTrue(manifiesto.exists(), "instalada.json no se toca")
        assertTrue(File(sub, "no-toques.txt").exists(), "los subdirectorios se respetan")
        assertEquals(nuevo.name, leerInstalacion(app(), carpeta).ejecutable?.name)
    }

    @Test
    fun `limpiar lo que no existe ni está vacío devuelve cero sin romper nada`() {
        val carpeta = carpeta()
        val destino = File(carpeta, "unico.AppImage").apply { writeText("x") }

        assertEquals(0, limpiarVersionesAnteriores(carpeta, destino), "solo está el destino")
        assertTrue(destino.exists())
        assertEquals(0, limpiarVersionesAnteriores(File(tmp, "no-existe"), destino))
    }

    // ==================================================
    // ===== desinstalarApp ===========================
    // ==================================================

    @Test
    fun `desinstalar borra la carpeta entera de la app`() {
        val carpeta = carpeta()
        File(carpeta, "demo-1.0-x86_64.AppImage").writeText("binario")
        File(carpeta, "instalada.json").writeText("""{"tag":"1.0"}""")
        val sub = File(carpeta, "sub").apply { mkdirs() }
        File(sub, "interno.txt").writeText("x")

        assertTrue(desinstalarApp(app(), carpeta))
        assertFalse(carpeta.exists(), "la carpeta debe desaparecer")
        assertFalse(desinstalarApp(app(), carpeta), "si ya no existe, no hay nada que borrar")
    }

    @Test
    fun `desinstalar no toca la caché de consultas`() {
        val cache = File(tmp, "cache").apply { mkdirs() }
        File(cache, "dueño_proyecto.json").writeText("{}")
        val carpeta = carpeta()
        File(carpeta, "demo.AppImage").writeText("binario")

        assertTrue(desinstalarApp(app(), carpeta))
        assertTrue(File(cache, "dueño_proyecto.json").exists(), "la caché se conserva")
    }

    // ==================================================
    // ===== urlRepositorio ============================
    // ==================================================

    @Test
    fun `la url del repo se arma con github owner y nombre`() {
        assertEquals("https://github.com/dueño/proyecto", urlRepositorio(app()))
        assertEquals(
            "https://github.com/vinifmor/bauh",
            urlRepositorio(app().copy(repo = "vinifmor/bauh"))
        )
    }

    @Test
    fun `una url absoluta del catálogo se respeta y se quita la barra final`() {
        assertEquals(
            "https://gitlab.com/alguien/proyecto",
            urlRepositorio(app().copy(repo = "https://gitlab.com/alguien/proyecto/"))
        )
        assertEquals(
            "http://localhost:8080/repo",
            urlRepositorio(app().copy(repo = "  http://localhost:8080/repo  "))
        )
    }
}
