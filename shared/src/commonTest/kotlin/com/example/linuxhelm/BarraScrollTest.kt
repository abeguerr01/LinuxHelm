package com.example.linuxhelm

import com.example.linuxhelm.ui.ulxComponentes.factorArrastreDesplazamiento
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Tests de la matemática del arrastre de la scrollbar
 * ([factorArrastreDesplazamiento] en `ui/ulxComponentes/BarraScroll.kt`).
 *
 * El pulgar es proporcional al contenido: mientras el ratón recorre el track,
 * el contenido recorre todo el desbordamiento. Si el delta del ratón se
 * pasara tal cual al scroll, el pulgar se quedaría muy por detrás del
 * puntero (el fallo que se notaba en Lanzadores con la lista larga).
 */
class BarraScrollTest {

    @Test
    fun `factorArrastreDesplazamiento amplifica el delta para que el pulgar siga al raton`() {
        // 1000 px de desborde con un track de 100 px: 1 px de ratón = 10 px
        // de contenido, que es exactamente 1 px de pulgar (1:1 con el ratón)
        assertEquals(10f, factorArrastreDesplazamiento(1000, 100f))

        // Caso de Lanzadores con cientos de accesos: ~18000 px de desborde y
        // track casi de pantalla → factor grande (ahí salía el fallo)
        assertEquals(18_000f / 860f, factorArrastreDesplazamiento(18_000, 860f))
    }

    @Test
    fun `factorArrastreDesplazamiento sin recorrido o sin desborde devuelve 1`() {
        // El pulgar ocupa todo el track: no hay nada que amplificar
        assertEquals(1f, factorArrastreDesplazamiento(1000, 0f))
        // Sin desborde la barra ni se pinta, pero el factor no puede romper
        assertEquals(1f, factorArrastreDesplazamiento(0, 860f))
        assertEquals(1f, factorArrastreDesplazamiento(-5, 860f))
    }
}
