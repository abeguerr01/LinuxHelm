package com.example.linuxhelm.ui.compose

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import linuxhelm.shared.generated.resources.Res
import linuxhelm.shared.generated.resources.logo
import org.jetbrains.compose.resources.painterResource

/**
 * Painter del logo de la aplicación (composeResources/drawable/logo.png).
 *
 * Está en una función PÚBLICA porque `Res` y `Res.drawable.logo` se generan
 * como `internal` dentro del módulo `shared`, y `desktopApp` (otro módulo) no
 * puede nombrarlos: aquí se le entrega el recurso ya convertido en un Painter.
 *
 * Se usa como `icon` de la ventana en `desktopApp`/main.kt. Ese parámetro acaba
 * llamando a `Frame.setIconImage(...)`, que es lo que el escritorio pinta en la
 * barra de tareas, en el conmutador de ventanas (alt+tab) y en el menú del
 * panel. Nota: es distinto de `iconFile` en build.gradle.kts, que solo vale
 * para el icono del menú de aplicaciones (.desktop de los paquetes .deb/.rpm).
 *
 * `painterResource` carga el PNG de forma asíncrona (primer frame con un bitmap
 * vacío); al terminar, Compose recompone la ventana y vuelve a aplicar el icono
 * ya real, sin parpadeo visible.
 */
@Composable
fun rememberLogoPainter(): Painter = painterResource(Res.drawable.logo)
