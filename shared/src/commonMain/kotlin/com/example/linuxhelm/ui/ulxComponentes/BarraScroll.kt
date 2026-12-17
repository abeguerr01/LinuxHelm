package com.example.linuxhelm.ui.ulxComponentes

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.linuxhelm.ui.ulxLib.ulxColor

/**
 * `Column` con **scrollbar vertical** superpuesta en el borde derecho.
 *
 * Es un sustituto directo de `Column`: se le pasa el MISMO `modifier` de
 * siempre (con su `.verticalScroll(state)` dentro) y el mismo `content`, así
 * que el comportamiento del scroll no cambia en nada; solo se añade la barra.
 * Único requisito: el `state` de aquí es el mismo que el del modifier.
 *
 * La barra:
 * - **solo aparece si el contenido desborda** (`maxValue > 0`); si cabe en el
 *   contenedor no se pinta ni un píxel.
 * - su alto es proporcional a la fracción visible (con un mínimo de 32 dp
 *   para poder agarrarla) y su posición sigue a `state.value`.
 * - se puede **arrastrar** con el ratón; la rueda ya la mueve el propio
 *   `verticalScroll` y los dos leen el mismo [ScrollState].
 * - usa la paleta de [ulxColor], así que se adapta al tema sin más código.
 *
 * Sirve para todo lo que puede no caber en la ventana: pantalla completa,
 * paneles con `heightIn(max = …)` y cuerpos de diálogo. Implementación propia
 * en `commonMain` porque el `VerticalScrollbar` nativo de Compose Multiplatform
 * vive en `skikoMain` y no es visible desde aquí.
 *
 * @param state    el mismo estado que recibe el `.verticalScroll(state)` del
 *                 modifier (se declara junto a la pantalla, no dentro).
 * @param modifier cadena original del `Column` tal cual (incluido el
 *                 `verticalScroll`; la barra no lo toca).
 * @param horizontalAlignment igual que en `Column`.
 * @param content  el contenido de siempre.
 */
@Composable
fun ColumnConBarra(
    state: ScrollState,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit
) {
    // Alto real del contenedor (= viewport del scroll) en píxeles: de aquí
    // sale el tamaño y el recorrido de la barra.
    var altoViewportPx by remember { mutableStateOf(0) }

    Box(modifier = Modifier.onSizeChanged { altoViewportPx = it.height }) {
        Column(
            modifier = modifier,
            horizontalAlignment = horizontalAlignment,
            content = content
        )
        BarraVertical(
            state = state,
            altoViewportPx = altoViewportPx,
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }
}

/**
 * La barra en sí: un pulgar redondeado que aparece solo si hay desborde.
 * Privada de este fichero; las pantallas usan siempre [ColumnConBarra].
 */
@Composable
private fun BarraVertical(
    state: ScrollState,
    altoViewportPx: Int,
    modifier: Modifier = Modifier
) {
    val max = state.maxValue
    if (max <= 0 || altoViewportPx <= 0) return // el contenido cabe: sin barra

    val density = LocalDensity.current
    val minimoPx = with(density) { 32.dp.toPx() }

    // Regla de tres del scroll: fracción visible = viewport/(viewport+max)
    val viewport = altoViewportPx.toFloat()
    val altoPulgarPx = (viewport * viewport / (viewport + max))
        .coerceAtLeast(minimoPx)
        .coerceAtMost(viewport)
    val recorridoPx = (viewport - altoPulgarPx).coerceAtLeast(0f)
    val yPx = state.value.toFloat() / max * recorridoPx
    val factorArrastre = factorArrastreDesplazamiento(max, recorridoPx)

    Box(
        modifier = modifier
            .width(12.dp)
            .fillMaxHeight()
            .padding(end = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(with(density) { altoPulgarPx.toDp() })
                .graphicsLayer { translationY = yPx }
                .background(
                    color = ulxColor.primario.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(4.dp)
                )
                .pointerInput(state, factorArrastre) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        // El ratón recorre el track; el contenido tiene que
                        // recorrer TODO el desbordamiento. Sin amplificar el
                        // delta aquí, el pulgar se queda muy por detrás del
                        // puntero (se notaba muchísimo en Lanzadores, con la
                        // lista de cientos de accesos).
                        state.dispatchRawDelta(drag.y * factorArrastre)
                    }
                }
        )
    }
}

/**
 * Regla de tres del arrastre: el pulgar recorre `recorridoPx` mientras el
 * contenido recorre `maxValor` px, así que cada píxels de ratón tiene que
 * desplazar el contenido `maxValor / recorridoPx` veces más para que el
 * pulgar siga al puntero **1:1**.
 *
 * Separado en función pura para poder testearlo (la UI solo lo pinta).
 *
 * @param maxValor  `ScrollState.maxValue` (px de desborde del contenido).
 * @param recorridoPx px que puede recorrer el pulgar dentro del track.
 * @return factor ≥ 1; 1 cuando no hay recorrido (nada que amplificar).
 */
fun factorArrastreDesplazamiento(maxValor: Int, recorridoPx: Float): Float =
    if (maxValor > 0 && recorridoPx > 0f) maxValor / recorridoPx else 1f
