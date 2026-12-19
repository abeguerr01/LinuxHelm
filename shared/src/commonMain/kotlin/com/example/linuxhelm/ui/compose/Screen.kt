package com.example.linuxhelm.ui.compose

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.linuxhelm.ui.ulxComponentes.ColumnConBarra
import com.example.linuxhelm.ui.ulxLib.ulxColor
import com.example.linuxhelm.ui.ulxLib.ulxLang

/**
 * Todas las pantallas navegables de la aplicación.
 *
 * [Pantalla.Principal] es la raíz: el dashboard. El resto se alcanza desde el
 * rail lateral ([RailNavegacion]), que está siempre visible, así que no hace
 * falta un botón "volver" en cada pantalla.
 */
enum class Pantalla {
    Principal,
    Info,
    Lanzadores,
    Apps,
    Tools,
    Configuracion
}

/**
 * Barra de navegación lateral fija (Material 3 `NavigationRail`).
 *
 * Sustituye a la antigua pantalla-menú: antes, `Principal` era un portal con
 * tres botones y cada pantalla secundaria tenía su propio botón "Volver", de
 * modo que llegar a Configuración desde Herramientas obligaba a pasar por la
 * principal. Con el rail todas las pantallas son un clic y el estado actual se
 * ve siempre resaltado.
 *
 * Se pinta con [ulxColor] en vez de con los tokens por defecto de M3 (que son
 * morados) para que el rail pertenezca a la paleta también en el tema oscuro.
 *
 * @param actual   pantalla visible ahora mismo (la que queda seleccionada).
 * @param onNavigate avisa a `App()`, donde vive el estado de navegación.
 */
@Composable
fun RailNavegacion(actual: Pantalla, onNavigate: (Pantalla) -> Unit) {
    NavigationRail(
        containerColor = ulxColor.div1,
        header = {
            // Logo como ancla visual del rail: misma imagen que el icono de la
            // barra de tareas y que la cabecera del dashboard.
            Image(
                painter = rememberLogoPainter(),
                contentDescription = null,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        }
    ) {
        // Con la escala de interfaz al 200% los cinco accesos no caben en
        // ventanas bajas: el rail se desplaza y lleva su barra como el resto
        // (si cabe, la barra no se pinta).
        val scrollRail = rememberScrollState()
        ColumnConBarra(
            state = scrollRail,
            modifier = Modifier.verticalScroll(scrollRail)
        ) {
            // Una entrada por pantalla: para sumar una pantalla nueva basta
            // con una línea aquí (el otro sitio es el `when` de App()). Se
            // reconstruye en cada recomposición para que las etiquetas sigan
            // al idioma activo (ulxLang se reescribe al cambiar de idioma).
            listOf(
                EntradaRail(Pantalla.Principal, Icons.Default.Home, ulxLang.Inicio),
                EntradaRail(Pantalla.Info, Icons.Default.Info, ulxLang.Informacion),
                EntradaRail(
                    Pantalla.Lanzadores,
                    Icons.AutoMirrored.Filled.List,
                    ulxLang.LanzadoresCorto
                ),
                EntradaRail(
                    Pantalla.Apps,
                    Icons.Default.ShoppingCart,
                    ulxLang.AppsTercerosCorto
                ),
                EntradaRail(Pantalla.Tools, Icons.Default.Build, ulxLang.Herramientas),
                EntradaRail(
                    Pantalla.Configuracion,
                    Icons.Default.Settings,
                    ulxLang.Configuracion
                ),
            ).forEach { entrada ->
                ItemRail(
                    pantalla = entrada.pantalla,
                    icono = entrada.icono,
                    etiqueta = entrada.etiqueta,
                    actual = actual,
                    onNavigate = onNavigate
                )
            }
        }
    }
}

/** Entrada del rail: a qué pantalla lleva, con qué icono y qué etiqueta. */
private data class EntradaRail(
    val pantalla: Pantalla,
    val icono: ImageVector,
    val etiqueta: String
)

/**
 * Entrada del rail: icono + etiqueta siempre visible.
 *
 * Los colores se pasan a mano porque `NavigationRailItemDefaults.colors()`
 * por defecto lee de los tokens de M3 (morado en claro, rosa apagado en
 * oscuro), no del `colorScheme` que monta `ulxColorManager`.
 */
@Composable
private fun ItemRail(
    pantalla: Pantalla,
    icono: ImageVector,
    etiqueta: String,
    actual: Pantalla,
    onNavigate: (Pantalla) -> Unit
) {
    val seleccionada = actual == pantalla
    NavigationRailItem(
        selected = seleccionada,
        onClick = { onNavigate(pantalla) },
        icon = {
            Icon(imageVector = icono, contentDescription = null)
        },
        label = {
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
        },
        colors = NavigationRailItemDefaults.colors(
            selectedIconColor = ulxColor.primario,
            selectedTextColor = ulxColor.primario,
            indicatorColor = ulxColor.primarioSuave,
            unselectedIconColor = ulxColor.textoSuave,
            unselectedTextColor = ulxColor.textoSuave
        )
    )
}
