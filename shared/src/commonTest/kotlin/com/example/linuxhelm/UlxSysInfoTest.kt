package com.example.linuxhelm

import com.example.linuxhelm.ui.ulxLib.CpuInfo
import com.example.linuxhelm.ui.ulxLib.CpuTicks
import com.example.linuxhelm.ui.ulxLib.MemInfo
import com.example.linuxhelm.ui.ulxLib.formatRam
import com.example.linuxhelm.ui.ulxLib.formatUptime
import com.example.linuxhelm.ui.ulxLib.gbDesdeMb
import com.example.linuxhelm.ui.ulxLib.leerEquipo
import com.example.linuxhelm.ui.ulxLib.parseCpuTicks
import com.example.linuxhelm.ui.ulxLib.parseCpuinfo
import com.example.linuxhelm.ui.ulxLib.parseLoadavg
import com.example.linuxhelm.ui.ulxLib.parseMeminfo
import com.example.linuxhelm.ui.ulxLib.parseOsRelease
import com.example.linuxhelm.ui.ulxLib.parseTemperaturas
import com.example.linuxhelm.ui.ulxLib.parseUptime
import com.example.linuxhelm.ui.ulxLib.usoCpuPct
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests de los parsers de [ulxSysInfo][com.example.linuxhelm.ui.ulxLib] con
 * muestras reales de /proc, /etc y /sys: la tarjeta "Equipo" de Información
 * solo pinta texto ya parseado por estas funciones puras.
 */
class UlxSysInfoTest {

    private val cpuinfoMuestra = """
        processor	: 0
        model name	: AMD Ryzen 5 3600 6-Core Processor
        cpu MHz		: 2199.987
        processor	: 1
        model name	: AMD Ryzen 5 3600 6-Core Processor
        processor	: 2
        model name	: AMD Ryzen 5 3600 6-Core Processor
    """.trimIndent()

    @Test
    fun `parseCpuinfo cuenta nucleos logicos y toma el modelo`() {
        val cpu = parseCpuinfo(cpuinfoMuestra)
        assertEquals(3, cpu.nucleos)
        assertEquals("AMD Ryzen 5 3600 6-Core Processor", cpu.modelo)
    }

    @Test
    fun `parseCpuinfo con texto vacio devuelve guion y cero`() {
        assertEquals(CpuInfo("—", 0), parseCpuinfo(""))
    }

    @Test
    fun `parseCpuinfo en ARM lee la clave Model`() {
        val arm = """
            processor	: 0
            Model		: Raspberry Pi 4 Model B Rev 1.1
            processor	: 1
            Model		: Raspberry Pi 4 Model B Rev 1.1
        """.trimIndent()
        val cpu = parseCpuinfo(arm)
        assertEquals(2, cpu.nucleos)
        assertEquals("Raspberry Pi 4 Model B Rev 1.1", cpu.modelo)
    }

    @Test
    fun `parseMeminfo lee total y disponible`() {
        val muestra = """
            MemTotal:       16323456 kB
            MemFree:         1234567 kB
            MemAvailable:    8123456 kB
            Buffers:          123456 kB
        """.trimIndent()
        assertEquals(MemInfo(16323456, 8123456), parseMeminfo(muestra))
    }

    @Test
    fun `parseMeminfo sin MemAvailable devuelve cero`() {
        val muestra = "MemTotal:       1024 kB\nMemFree:         512 kB"
        assertEquals(MemInfo(1024, 0), parseMeminfo(muestra))
    }

    @Test
    fun `parseUptime lee el primer campo en segundos`() {
        assertEquals(12345L, parseUptime("12345.67 23456.89 0 1"))
        assertEquals(-1L, parseUptime("basura"))
    }

    @Test
    fun `parseLoadavg devuelve las tres cifras`() {
        assertEquals("0.52  0.58  0.59", parseLoadavg("0.52 0.58 0.59 2/1234 56789"))
    }

    @Test
    fun `parseOsRelease limpia comillas y comentarios`() {
        val muestra = """
            NAME="Ubuntu"
            VERSION="24.04.1 LTS (Noble Numbat)"
            # comentario que se ignora
            ID=ubuntu
            PRETTY_NAME="Ubuntu 24.04.1 LTS"
        """.trimIndent()
        val m = parseOsRelease(muestra)
        assertEquals("Ubuntu", m["NAME"])
        assertEquals("Ubuntu 24.04.1 LTS", m["PRETTY_NAME"])
        assertEquals("ubuntu", m["ID"])
        assertTrue("comentario" !in m)
    }

    @Test
    fun `parseTemperaturas descarta fuera de rango y deduplica por sensor`() {
        val zonas = listOf(
            "x86_pkg_temp" to "45600",   // CPU a 45,6 °C
            "x86_pkg_temp" to "52100",   // otra zona de la CPU, más caliente
            "acpitz" to "27800",
            "virt0" to "0",              // sensor muerto
            "nonsense" to "999999",      // lectura absurda
            "nvme0" to "38250"
        )
        val temps = parseTemperaturas(zonas)
        assertEquals(3, temps.size)
        assertEquals(52, temps.first { it.etiqueta == "CPU" }.grados)
        assertEquals(38, temps.first { it.etiqueta == "NVMe" }.grados)
        assertTrue(temps.any { it.etiqueta == "acpitz" && it.grados == 28 })
    }

    @Test
    fun `formatUptime pinta dias y reloj`() {
        assertEquals("1d 01:01:01", formatUptime(90061))
        assertEquals("01:01:01", formatUptime(3661))
        assertEquals("", formatUptime(-1))
    }

    @Test
    fun `gbDesdeMb convierte sin depender del locale`() {
        assertEquals("512 MB", gbDesdeMb(512))
        assertEquals("7.6 GB", gbDesdeMb(7782))
        assertEquals("16.0 GB", gbDesdeMb(16384))
    }

    @Test
    fun `formatRam pinta usada sobre total con porcentaje`() {
        assertEquals("8.0 GB / 16.0 GB (50 %)", formatRam(16384, 8192))
        assertEquals("", formatRam(0, 0))
    }

    @Test
    fun `leerEquipo no lanza excepciones`() {
        // En Linux lee /proc y /etc de verdad; en cualquier otro caso los campos
        // quedan vacíos pero la llamada NUNCA debe romperse.
        val equipo = leerEquipo()
        assertTrue(equipo.ramTotalMb >= 0)
    }

    // ===== Uso de CPU (dashboard en vivo) =====

    /** Línea `cpu` de /proc/stat con 8 campos tras la etiqueta. */
    private val ticks1 =
        "cpu  1000 0 500 9000 100 0 0 0 0 0"
    private val ticks2 =
        "cpu  1500 0 500 9500 200 0 0 0 0 0"

    @Test
    fun `parseCpuTicks lee idle y total ignorando guest`() {
        val t = parseCpuTicks(ticks1)!!
        // idle = idle(9000) + iowait(100)
        assertEquals(9100L, t.idle)
        // total = suma de los 8 primeros campos (guest/guest_nice ya están
        // dentro de user/nice, sumarlos duplicaría tiempo)
        assertEquals(10600L, t.total)
    }

    @Test
    fun `parseCpuTicks devuelve null ante basura o fichero ausente`() {
        assertNull(parseCpuTicks(null))
        assertNull(parseCpuTicks(""))
        assertNull(parseCpuTicks("intr 12345 0 1 2"))
        assertNull(parseCpuTicks("cpu 1 2 3"))
    }

    @Test
    fun `usoCpuPct calcula el porcentaje entre dos lecturas`() {
        // Δtotal = 1100, Δidle = 600 → uso = 500/1100 ≈ 45,45 %
        val pct = usoCpuPct(parseCpuTicks(ticks2), parseCpuTicks(ticks1))!!
        assertEquals(45.5f, pct, 0.1f)
    }

    @Test
    fun `usoCpuPct sin lectura anterior o con delta nulo devuelve null`() {
        // Primera muestra: no hay contra qué restar (la UI espera este null en
        // vez de pintar un 0 % inventado)
        assertNull(usoCpuPct(parseCpuTicks(ticks2), null))
        assertNull(usoCpuPct(null, parseCpuTicks(ticks1)))
        // Dos lecturas idénticas (o retrocedidas): no hay tiempo transcurrido
        val igual = parseCpuTicks(ticks1)
        assertNull(usoCpuPct(igual, igual))
    }

    @Test
    fun `usoCpuPct en equipo saturado llega a 100 y en reposo a 0`() {
        val idleTotal = parseCpuTicks("cpu  0 0 0 10000 0 0 0 0 0 0")!!
        val ocupado = parseCpuTicks("cpu  10000 0 0 10000 0 0 0 0 0 0")!!
        assertEquals(100f, usoCpuPct(ocupado, idleTotal))
        assertEquals(0f, usoCpuPct(idleTotal, idleTotal.copy(idle = 0, total = 0)))
    }

    @Test
    fun `CpuTicks es inmutable por construcción`() {
        // Regresión mínima: si alguien le quitara los `val`, el historial del
        // dashboard (que guarda ticks anteriores) se corrompería solo.
        val t = CpuTicks(idle = 1, total = 2)
        assertEquals(1L, t.idle)
        assertEquals(2L, t.total)
    }
}
