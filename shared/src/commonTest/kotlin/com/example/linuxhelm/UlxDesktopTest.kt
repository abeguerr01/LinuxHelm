package com.example.linuxhelm

import com.example.linuxhelm.ui.ulxLib.CamposEdicion
import com.example.linuxhelm.ui.ulxLib.aplicarEdicion
import com.example.linuxhelm.ui.ulxLib.cargarIconoBitmap
import com.example.linuxhelm.ui.ulxLib.esDeUsuario
import com.example.linuxhelm.ui.ulxLib.parseLanzador
import com.example.linuxhelm.ui.ulxLib.resolverRutaIcono
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests de los parsers y de la reescritura de `.desktop`
 * ([ulxLib/ulxDesktop][com.example.linuxhelm.ui.ulxLib.ulxDesktop]): la
 * pantalla de Lanzadores solo pinta datos ya parseados por estas funciones
 * puras, y NUNCA reescribe un fichero sin pasar por [aplicarEdicion].
 */
class UlxDesktopTest {

    private val desktopMuestra = """
        # Comentario del escritorio
        [Desktop Entry]
        Type=Application
        Name=Mi Programa
        Comment=Herramienta de prueba
        Exec=/opt/miapp/miapp --flag %u
        Icon=miapp
        Categories=Utility;Development;
        NoDisplay=false

        [Desktop Action nueva]
        Name=Nueva ventana
        Exec=/opt/miapp/miapp --nueva
    """.trimIndent()

    // ===== parseLanzador =====

    @Test
    fun `parseLanzador lee todos los campos`() {
        val e = parseLanzador(desktopMuestra, "miapp.desktop", "/x/miapp.desktop", true)!!
        assertEquals("Mi Programa", e.nombre)
        assertEquals("Herramienta de prueba", e.comentario)
        assertEquals("/opt/miapp/miapp --flag %u", e.exec)
        assertEquals("miapp", e.icono)
        assertEquals("Utility;Development;", e.categorias)
        assertTrue(e.soloUsuario)
        assertEquals("/x/miapp.desktop", e.ruta)
        assertEquals("miapp.desktop", e.id)
    }

    @Test
    fun `parseLanzador descarta lo que no es un acceso lanzable`() {
        // Type=Link y Type=Directory no son aplicaciones
        assertNull(parseLanzador("[Desktop Entry]\nType=Link\nURL=http://x", "a", "/a", false))
        assertNull(parseLanzador("[Desktop Entry]\nType=Directory", "a", "/a", false))
        // Sin [Desktop Entry] no hay nada que leer
        assertNull(parseLanzador("[Desktop Action x]\nType=Application\nName=Y", "a", "/a", false))
        // Hidden=true: el escritorio lo dio de baja
        assertNull(
            parseLanzador("[Desktop Entry]\nType=Application\nName=Y\nHidden=true", "a", "/a", false)
        )
        // Basura
        assertNull(parseLanzador("", "a", "/a", false))
    }

    @Test
    fun `parseLanzador NoDisplay si se lista y sin Name usa el id`() {
        val conNoDisplay = """
            [Desktop Entry]
            Type=Application
            Name=Oculto del menu
            NoDisplay=true
        """.trimIndent()
        val e = parseLanzador(conNoDisplay, "oculto.desktop", "/a", false)!!
        assertEquals("Oculto del menu", e.nombre)

        val sinNombre = "[Desktop Entry]\nType=Application\nExec=x"
        assertEquals(
            "sin-nombre.desktop",
            parseLanzador(sinNombre, "sin-nombre.desktop", "/a", false)!!.nombre
        )
    }

    @Test
    fun `parseLanzador aplana retornos de carro y conserva los escapes tal cual`() {
        // Fichero con fin de línea CRLF: el \r sobrante no debe acabar en el valor
        val crlf = "[Desktop Entry]\r\nType=Application\r\nName=A\r\nComment=hola\r"
        assertEquals("hola", parseLanzador(crlf, "a.desktop", "/a", false)!!.comentario)

        // Un \n ESCAPADO (dos caracteres, la forma que permite la spec) se
        // conserva literal: este parser no re-escribe valores, solo los lee.
        val escapado = "[Desktop Entry]\nType=Application\nName=A\nComment=uno\\ndos"
        assertEquals("uno\\ndos", parseLanzador(escapado, "a.desktop", "/a", false)!!.comentario)
    }

    @Test
    fun `parseLanzador sin campos opcionales deja null`() {
        val e = parseLanzador("[Desktop Entry]\nType=Application\nName=A", "a.desktop", "/a", true)!!
        assertNull(e.comentario)
        assertNull(e.exec)
        assertNull(e.icono)
        assertNull(e.categorias)
    }

    // ===== aplicarEdicion =====

    @Test
    fun `aplicarEdicion reemplaza los valores existentes`() {
        val nuevo = aplicarEdicion(
            desktopMuestra,
            CamposEdicion(nombre = "Otro Nombre", exec = "/usr/bin/otro %f")
        )
        assertTrue("Name=Otro Nombre" in nuevo)
        assertTrue("Exec=/usr/bin/otro %f" in nuevo)
        // Lo no pedido queda intacto
        assertTrue("Comment=Herramienta de prueba" in nuevo)
        assertTrue("Icon=miapp" in nuevo)
        assertTrue("# Comentario del escritorio" in nuevo)
        // La sección de acciones no se toca
        assertTrue("[Desktop Action nueva]" in nuevo)
        assertTrue("Exec=/opt/miapp/miapp --nueva" in nuevo)
    }

    @Test
    fun `aplicarEdicion anade la clave que faltaba al final de la seccion`() {
        val sinComment = "[Desktop Entry]\nType=Application\nName=A\nExec=a\n"
        val nuevo = aplicarEdicion(sinComment, CamposEdicion(comentario = "Nuevo comentario"))
        assertTrue("Comment=Nuevo comentario" in nuevo)
        // Dentro de [Desktop Entry], antes de cualquier otra cabecera
        val seccion = nuevo.substringAfter("[Desktop Entry]").substringBefore("[")
        assertTrue("Comment=Nuevo comentario" in seccion)
        assertTrue(seccion.trimEnd().endsWith("Comment=Nuevo comentario"))
    }

    @Test
    fun `aplicarEdicion vacio quita la clave`() {
        val nuevo = aplicarEdicion(desktopMuestra, CamposEdicion(comentario = ""))
        assertFalse("Comment=" in nuevo)
        assertFalse("Herramienta de prueba" in nuevo)
        // El resto sigue ahí
        assertTrue("Name=Mi Programa" in nuevo)
    }

    @Test
    fun `aplicarEdicion sin campos devuelve el texto identico`() {
        assertEquals(desktopMuestra, aplicarEdicion(desktopMuestra, CamposEdicion()))
    }

    @Test
    fun `aplicarEdicion sin seccion Desktop Entry no inventa nada`() {
        val otroFichero = "[Desktop Action x]\nType=Application\nName=Y"
        assertEquals(
            otroFichero,
            aplicarEdicion(otroFichero, CamposEdicion(nombre = "Z"))
        )
    }

    @Test
    fun `aplicarEdicion la clave repetida se reemplaza una sola vez`() {
        val duplicado =
            "[Desktop Entry]\nType=Application\nName=Primera\nName=Segunda\nExec=x"
        val nuevo = aplicarEdicion(duplicado, CamposEdicion(nombre = "Arreglada"))
        assertEquals(1, Regex("^Name=", RegexOption.MULTILINE).findAll(nuevo).count())
        assertTrue("Name=Arreglada" in nuevo)
        assertFalse("Primera" in nuevo)
        assertFalse("Segunda" in nuevo)
    }

    @Test
    fun `aplicarEdicion respeta los valores con espacios y signos`() {
        val nuevo = aplicarEdicion(
            desktopMuestra,
            CamposEdicion(exec = "/opt/Mi App/miapp --x=\"a b\" %u")
        )
        assertTrue("""Exec=/opt/Mi App/miapp --x="a b" %u""" in nuevo)
    }

    // ===== esDeUsuario =====

    @Test
    fun `esDeUsuario distingue el directorio del usuario del del sistema`() {
        val usuario = com.example.linuxhelm.ui.ulxLib.dirUsuarioLanzadores().absolutePath
        assertTrue(esDeUsuario("$usuario/mi-acceso.desktop"))
        // Ojo con el prefijo parecido: /home/userX no es /home/user
        assertFalse(esDeUsuario("/usr/share/applications/firefox.desktop"))
        assertFalse(esDeUsuario("/etc/xdg/applications/x.desktop"))
        assertFalse(esDeUsuario("usr/share/applications/x.desktop"))  // relativa
    }

    // ===== resolverRutaIcono =====

    /** Directorio temporal de prueba (se borra al terminar el test). */
    private fun dirTemporal(): File =
        File.createTempFile("lh-iconos", "").apply { delete(); mkdirs() }

    @Test
    fun `resolverRutaIcono devuelve la ruta absoluta existente`() {
        val tmp = File.createTempFile("lh-icono", ".png")
        try {
            tmp.writeBytes(byteArrayOf(1))
            assertEquals(tmp.absolutePath, resolverRutaIcono(tmp.absolutePath)?.absolutePath)
            // Sin extensión explícita: se añade la que haya en disco
            val sinExtension = tmp.absolutePath.removeSuffix(".png")
            assertEquals(tmp.absolutePath, resolverRutaIcono(sinExtension)?.absolutePath)
            // Ruta absoluta que no existe → null (nunca inventa)
            assertNull(resolverRutaIcono("/no/existe/nada-por-aqui.png"))
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun `resolverRutaIcono busca en la raiz estilo pixmaps sin distinguir mayusculas`() {
        val dir = dirTemporal()
        try {
            File(dir, "FireFox.png").writeBytes(byteArrayOf(1))
            // Icon=firefox → FireFox.png
            assertEquals(
                "FireFox.png",
                resolverRutaIcono("firefox", listOf(dir))?.name
            )
            // Icon=FireFox.png (ya con extensión)
            assertEquals(
                "FireFox.png",
                resolverRutaIcono("FireFox.png", listOf(dir))?.name
            )
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `resolverRutaIcono recorre el arbol de temas y prefiere PNG a SVG`() {
        val raiz = dirTemporal()
        try {
            // <tema>/<tamaño>/<contexto>/<nombre>.<ext>
            val apps48 = File(raiz, "tema/48x48/apps").apply { mkdirs() }
            File(apps48, "miapp.png").writeBytes(byteArrayOf(1))
            File(apps48, "compartido.png").writeBytes(byteArrayOf(1))
            File(apps48, "compartido.svg").writeBytes(byteArrayOf(1))  // gana el PNG

            val escalable = File(raiz, "tema/scalable/apps").apply { mkdirs() }
            File(escalable, "otro.svg").writeBytes(byteArrayOf(1))

            val places = File(raiz, "tema/48x48/places").apply { mkdirs() }
            File(places, "carpeta.png").writeBytes(byteArrayOf(1))

            assertEquals("miapp.png", resolverRutaIcono("miapp", listOf(raiz))?.name)
            assertEquals("otro.svg", resolverRutaIcono("otro", listOf(raiz))?.name)
            assertEquals("carpeta.png", resolverRutaIcono("carpeta", listOf(raiz))?.name)
            assertEquals(
                "compartido.png",
                resolverRutaIcono("compartido", listOf(raiz))?.name
            )
            // Desconocido → null
            assertNull(resolverRutaIcono("no-existe", listOf(raiz)))
        } finally {
            raiz.deleteRecursively()
        }
    }

    @Test
    fun `resolverRutaIcono con nada que buscar devuelve null`() {
        assertNull(resolverRutaIcono(""))
        assertNull(resolverRutaIcono("   "))
        assertNull(resolverRutaIcono("x", listOf(File("/no/existe/por-aqui"))))
    }

    // ===== cargarIconoBitmap (decodificación real) =====

    @Test
    fun `cargarIconoBitmap decodifica un PNG real`() {
        val tmp = File.createTempFile("lh-decode", ".png")
        try {
            val imagen = BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB)
            ImageIO.write(imagen, "png", tmp)
            val bitmap = cargarIconoBitmap(tmp.absolutePath)
            assertNotNull(bitmap, "el PNG debería decodificarse")
            assertEquals(4, bitmap!!.width)
            assertEquals(4, bitmap.height)
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun `cargarIconoBitmap rasteriza un SVG real`() {
        val tmp = File.createTempFile("lh-decode", ".svg")
        try {
            tmp.writeText(
                """<svg xmlns="http://www.w3.org/2000/svg" width="16" height="16">""" +
                    """<rect width="16" height="16" fill="#ff0000"/></svg>"""
            )
            val bitmap = cargarIconoBitmap(tmp.absolutePath)
            assertNotNull(bitmap, "el SVG debería rasterizarse")
            assertEquals(16, bitmap!!.width)
            assertEquals(16, bitmap.height)
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun `cargarIconoBitmap inexistente o ilegible devuelve null`() {
        assertNull(cargarIconoBitmap("/no/existe/nada-por-aqui.png"))
        val basura = File.createTempFile("lh-basura", ".png")
        try {
            basura.writeText("esto no es una imagen")
            assertNull(cargarIconoBitmap(basura.absolutePath))
        } finally {
            basura.delete()
        }
    }
}
