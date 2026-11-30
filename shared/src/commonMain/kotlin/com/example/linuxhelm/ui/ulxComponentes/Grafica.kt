package com.example.linuxhelm.ui.ulxComponentes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.linuxhelm.ui.ulxLib.ulxColor
import com.example.linuxhelm.ui.ulxLib.ulxLang
import kotlin.math.roundToInt

/**
 * Gráfica de línea con área rellena, dibujada a mano con `Canvas`.
 *
 * Sin librerías: son 60 puntos como mucho, y dibujarlos a mano evita meter una
 * dependencia de gráficas en una app que solo necesita tres curvas.
 *
 * Los colores se leen de [ulxColor] DIBUJANDO (fase de draw), no componiendo,
 * así que al cambiar de tema la curva se repinta sin ninguna llamada extra.
 *
 * @param valores muestras de más antigua a más reciente.
 * @param maximo  valor del eje Y superior (100 para porcentajes). Fijo a mano
 *                para que el eje no "respire" en cada muestra y la curva no
 *                salte: se prefiere ver la línea por debajo a verla bailar.
 * @param color   color de la línea y del relleno (el relleno se deriva con
 *                transparencia).
 */
@Composable
fun Grafica(
    valores: List<Float>,
    maximo: Float,
    color: Color = ulxColor.primario,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ulxColor.div2)
    ) {
        if (valores.isEmpty() || maximo <= 0f) return@Canvas

        // Margen interior para que la línea no se pegue al borde ni al corte
        // redondeado de la tarjeta.
        val margen = 6f
        val alto = size.height - margen * 2

        fun y(valor: Float): Float {
            val normalizado = (valor / maximo).coerceIn(0f, 1f)
            return margen + alto * (1f - normalizado)
        }

        // Rejilla: tres líneas de referencia al 25/50/75 % del eje
        for (i in 1..3) {
            val yy = margen + alto * i / 4f
            drawLine(
                color = ulxColor.borde.copy(alpha = 0.55f),
                start = Offset(0f, yy),
                end = Offset(size.width, yy),
                strokeWidth = 1f
            )
        }

        // Una sola muestra: no hay pendiente, se pinta una línea plana en su
        // altura. (Sin este caso, el "paso" entre puntos sería 0 y todo el
        // segmento colapsaría en el borde izquierdo.)
        if (valores.size == 1) {
            val yy = y(valores[0])
            drawLine(
                color = color,
                start = Offset(0f, yy),
                end = Offset(size.width, yy),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
            return@Canvas
        }

        val paso = size.width / (valores.size - 1)
        val linea = Path().apply {
            moveTo(0f, y(valores[0]))
            for (i in 1 until valores.size) lineTo(i * paso, y(valores[i]))
        }

        // Área bajo la curva: da cuerpo a la serie sin tapar la rejilla.
        val area = Path().apply {
            addPath(linea)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(area, color = color.copy(alpha = 0.22f))
        drawPath(linea, color = color, style = Stroke(width = 3f, cap = StrokeCap.Round))
    }
}

/**
 * Tarjeta con título, valor actual a la derecha y la [Grafica] debajo.
 *
 * Antes de tener dos muestras no hay línea que dibujar, así que en vez de un
 * lienzo vacío se muestra el aviso de "sin datos": la tarjeta nunca parece
 * rota ni sugiere un 0 % que aún no se ha medido.
 *
 * @param unidad sufijo del valor actual ("%", "°C").
 */
@Composable
fun TarjetaGrafica(
    titulo: String,
    valores: List<Float>,
    maximo: Float,
    color: Color = ulxColor.primario,
    unidad: String = "%",
    modifier: Modifier = Modifier
) {
    val actual = valores.lastOrNull()

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ulxColor.div1)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleSmall,
                color = ulxColor.texto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (actual == null) "—" else "${actual.roundToInt()} $unidad",
                style = MaterialTheme.typography.titleSmall,
                color = color
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (valores.size < 2) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ulxLang.SinDatos,
                    style = MaterialTheme.typography.bodySmall,
                    color = ulxColor.textoSuave
                )
            }
        } else {
            Grafica(
                valores = valores,
                maximo = maximo,
                color = color,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            )
        }
    }
}
