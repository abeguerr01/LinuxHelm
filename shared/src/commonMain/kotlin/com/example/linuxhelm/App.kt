package com.example.linuxhelm

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import com.example.linuxhelm.ui.compose.Pantalla
import com.example.linuxhelm.ui.compose.RailNavegacion
import com.example.linuxhelm.ui.compose.Screen3Apps
import com.example.linuxhelm.ui.compose.ScreenConfiguracion
import com.example.linuxhelm.ui.compose.ScreenInfo
import com.example.linuxhelm.ui.compose.ScreenLanzadores
import com.example.linuxhelm.ui.compose.ScreenPrincipal
import com.example.linuxhelm.ui.compose.ScreenTools
import com.example.linuxhelm.ui.ulxLib.ulxColor
import com.example.linuxhelm.ui.ulxLib.ulxColorManager
import com.example.linuxhelm.ui.ulxLib.ulxMetrics
import com.example.linuxhelm.ui.ulxLib.ulxSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
@Preview
fun App() {
    // Estado de navegación: la pantalla que se está mostrando ahora mismo.
    // Vive aquí (en la raíz) para que todas las pantallas puedan usarlo.
    var pantalla by remember { mutableStateOf(Pantalla.Principal) }

    // Muestreo en vivo del equipo. Va AQUÍ y no en ScreenPrincipal para que los
    // datos sigan tomando muestra aunque el usuario navegue a otra pantalla:
    // al volver al dashboard, el historial de las gráficas ya está lleno. Se
    // cancela solo al salir de la composición (cierre de la ventana).
    LaunchedEffect(Unit) {
        while (isActive) {
            ulxMetrics.muestrear()
            delay(ulxMetrics.INTERVALO_MS)
        }
    }

    // Escala de interfaz (Configuración): se multiplica la densidad de TODO el
    // contenido (dp, sp e iconos usan `density`); `fontScale` va tal cual para
    // no doblar el texto. El "por qué" está documentado en ulxSettings.escala.
    val density = LocalDensity.current
    val escala = ulxSettings.escala
    CompositionLocalProvider(
        LocalDensity provides Density(
            density = density.density * escala,
            fontScale = density.fontScale
        )
    ) {
        MaterialTheme(
            // El esquema sale de la paleta de ulxColor: así los botones, campos y
            // diálogos dejan de usar el morado por defecto de Material 3.
            colorScheme = ulxColorManager.colorScheme()
        ) {
            // Surface es lo que en Material 3 define el color de CONTENIDO por
            // defecto (LocalContentColor): los Text sin color explícito cogen de
            // aquí, no el negro fijo que trae la librería. Al pasarle
            // onBackground (= ulxColor.texto), el texto sale blanco en oscuro y
            // oscuro en claro automáticamente, en TODAS las pantallas.
            Surface(
                color = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground
            ) {
                // Rail fijo a la izquierda + pantalla activa a la derecha. El
                // contenido pesa (weight) para que ocupe todo lo que no deja
                // el rail, sin tener que calcular su ancho a mano.
                Row(modifier = Modifier.fillMaxSize()) {
                    RailNavegacion(
                        actual = pantalla,
                        onNavigate = { destino -> pantalla = destino }
                    )
                    VerticalDivider(color = ulxColor.borde)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        // AnimatedContent transiciona entre pantallas: la nueva
                        // entra desde la derecha con fade, la vieja sale hacia la
                        // izquierda con fade.
                        AnimatedContent(
                            targetState = pantalla,
                            modifier = Modifier.fillMaxSize(),
                            transitionSpec = {
                                (fadeIn() + slideInHorizontally { it / 4 }) togetherWith
                                        (fadeOut() + slideOutHorizontally { -it / 4 })
                            }
                        ) { target ->
                            when (target) {
                                // El dashboard es la raíz y no navega por sí
                                // solo: lo hace el rail.
                                Pantalla.Principal -> ScreenPrincipal()
                                Pantalla.Info -> ScreenInfo()
                                Pantalla.Lanzadores -> ScreenLanzadores()
                                Pantalla.Apps -> Screen3Apps()
                                Pantalla.Tools -> ScreenTools()
                                Pantalla.Configuracion -> ScreenConfiguracion()
                            }
                        }
                    }
                }
            }
        }
    }
}
