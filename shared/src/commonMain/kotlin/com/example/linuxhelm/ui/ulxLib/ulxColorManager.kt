package com.example.linuxhelm.ui.ulxLib

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Aplica una paleta completa a [ulxColor] según el tema elegido.
 *
 * Los valores de aquí son la ÚNICA fuente de verdad de los temas: el objeto
 * `ulxColor` solo define los nombres. Añadir un color nuevo implica añadirlo
 * tanto en `ulxColor` como en las dos funciones de esta clase.
 */
object ulxColorManager {

    /** MODO CLARO: fondo gris muy claro, tarjetas blanco-roto, acento azul. */
    fun setLight() {
        ulxColor.oscuro = false

        // Fondos (los tres originales conservan su nombre)
        ulxColor.fondo = Color(0xFFF2F5FA)
        ulxColor.div1 = Color(0xFFE6EBF4)
        ulxColor.div2 = Color(0xFFD8E0ED)

        // Acentos y superficie elevada
        ulxColor.primario = Color(0xFF2F6FED)
        ulxColor.sobrePrimario = Color(0xFFFFFFFF)
        ulxColor.primarioSuave = Color(0xFFDCE7FD)
        ulxColor.superficie = Color(0xFFFFFFFF)

        // Texto y bordes
        ulxColor.texto = Color(0xFF1C2431)
        ulxColor.textoSuave = Color(0xFF5C6779)
        ulxColor.borde = Color(0xFFC9D2E0)

        // Estados
        ulxColor.exito = Color(0xFF2E9E44)
        ulxColor.aviso = Color(0xFFE8A317)
        ulxColor.error = Color(0xFFD64545)
        ulxColor.desconocido = Color(0xFF9BA6B7)
    }

    /**
     * MODO OSCURO.
     *
     * Criterio de la paleta (por qué cada valor es el que es):
     *
     * 1. **Escalera de elevación legible.** `fondo → div1 → div2 → superficie`
     *    son los cuatro planos apilables de la app (ventana, tarjeta, elemento
     *    anidado, diálogo). En la versión anterior `div1` y `div2` estaban a
     *    ~10 puntos de canal de distancia: las filas anidadas dentro de una
     *    tarjeta apenas se distinguían. Ahora cada peldaño separa ~8-10 % de
     *    luminancia, lo mínimo para que el ojo perciba el escalón sin que la
     *    interfaz se vea "a rayas".
     *
     * 2. **Fondo más profundo** (0x0F141B): cuanto más oscuro el plano de
     *    ventana, más "flotan" las tarjetas y menos compite con el texto.
     *
     * 3. **`superficie` es el plano MÁS claro** de los cuatro: los diálogos y
     *    menús se superponen a todo, así que tienen que verse por encima.
     *
     * 4. **Borde más claro** (0x3A4553): sobre fondos oscuros un borde oscuro
     *    es invisible; este se ve sin llegar a ser una línea dura.
     *
     * 5. **Acento un punto más claro** (0x7FA9FF): en oscuro, el azul del modo
     *    claro resultaba apagado tanto como texto sobre `div1` (≈8:1) como
     *    fondo de botón con `sobrePrimario` casi negro (≈8:1).
     *
     * 6. **Estados más luminosos**: `exito`/`aviso`/`error` se leen como texto
     *    y como punto de estado; en oscuro necesitan más luminosidad que en
     *    claro para mantener el contraste mínimo de 4.5:1.
     */
    fun setDark() {
        ulxColor.oscuro = true

        // Fondos: la escalera de elevación
        ulxColor.fondo = Color(0xFF0F141B)
        ulxColor.div1 = Color(0xFF18202A)
        ulxColor.div2 = Color(0xFF222B37)

        // Acentos y superficie elevada
        ulxColor.primario = Color(0xFF7FA9FF)
        ulxColor.sobrePrimario = Color(0xFF0B1220)
        ulxColor.primarioSuave = Color(0xFF1E3352)
        ulxColor.superficie = Color(0xFF273140)

        // Texto y bordes
        ulxColor.texto = Color(0xFFEAF0F8)
        ulxColor.textoSuave = Color(0xFFA7B2C2)
        ulxColor.borde = Color(0xFF3A4553)

        // Estados
        ulxColor.exito = Color(0xFF52C87F)
        ulxColor.aviso = Color(0xFFFFC44D)
        ulxColor.error = Color(0xFFFF6B6B)
        ulxColor.desconocido = Color(0xFF8B97A8)
    }

    /**
     * Aplica el tema guardado en la BD.
     *
     * Se guardan claves estables ("light"/"dark"), NO las etiquetas localizadas
     * ("Light"/"Claro"/…): si se guardara la etiqueta, cambiar de idioma dejaría
     * el valor guardado sin poder interpretar. Cualquier otro valor (o null)
     * deja el tema claro, el valor por defecto.
     */
    fun applySaved(theme: String?) {
        when (theme) {
            "dark" -> setDark()
            else -> setLight()
        }
    }

    /**
     * Traduce la paleta de [ulxColor] a un `ColorScheme` de Material 3.
     *
     * De aquí salen los colores "gratis" de botones, campos de texto, diálogos y
     * menús: sin esto, M3 pone su morado por defecto y la app queda inconsistente.
     *
     * Se llama dentro de la composición (en `App()`), de modo que al cambiar las
     * variables de [ulxColor] el tema se reconstruye automáticamente.
     *
     * Además de los roles básicos se rellena la **escalera de superficies**
     * (`surfaceContainerLowest…Highest`, `surfaceDim`, `surfaceBright`), que es
     * la que Material 3 usa de verdad para pintar los contenedores: los
     * `AlertDialog` (token `SurfaceContainerHigh`), los menús desplegables y los
     * `TextField` leen de ahí. Si no se pasan, M3 rellena con sus propios tokens
     * y los diálogos salen con un gris/lavanda que no pertenece a la paleta.
     *
     * Igual con `secondary`/`tertiary`: por defecto M3 usa morado y rosa. Aquí
     * se derivan del acento, así cualquier componente que los use (chips, tabs,
     * snackbar…) sigue dentro de la paleta.
     */
    fun colorScheme(): ColorScheme {
        val c = ulxColor

        // Contenedor de error derivado (mezcla de `error` hacia `fondo`): en vez
        // de añadir un color nuevo a la paleta, se calcula aquí. El texto que va
        // encima es el propio `error`, con contraste suficiente en ambos temas.
        val errorContenedor = lerp(c.error, c.fondo, 0.88f)

        // Escalera de superficies: los peldaños salen de los roles que ya
        // existen, y Material 3 define la dirección del escalón — en claro,
        // "más elevado" = más oscuro; en oscuro, "más elevado" = más claro.
        // Por eso la misma paleta se reordena sola en cada rama.
        return if (c.oscuro) {
            darkColorScheme(
                // Acento
                primary = c.primario,
                onPrimary = c.sobrePrimario,
                primaryContainer = c.primarioSuave,
                onPrimaryContainer = c.texto,
                inversePrimary = c.primario,

                // Secundario/terciario derivados del acento (sin morado de M3)
                secondary = c.primario,
                onSecondary = c.sobrePrimario,
                secondaryContainer = c.primarioSuave,
                onSecondaryContainer = c.texto,
                tertiary = c.primario,
                onTertiary = c.sobrePrimario,
                tertiaryContainer = c.primarioSuave,
                onTertiaryContainer = c.texto,

                // Planos
                background = c.fondo,
                onBackground = c.texto,
                surface = c.superficie,
                onSurface = c.texto,
                surfaceVariant = c.div1,
                onSurfaceVariant = c.textoSuave,
                surfaceTint = c.primario,

                // Escalera de superficies (en oscuro sube de luminancia)
                surfaceDim = c.fondo,
                surfaceBright = c.superficie,
                surfaceContainerLowest = c.fondo,
                surfaceContainerLow = c.div1,
                surfaceContainer = c.div1,
                surfaceContainerHigh = c.div2,
                surfaceContainerHighest = c.superficie,

                // Snackbars y tooltips "a la inversa"
                inverseSurface = c.texto,
                inverseOnSurface = c.fondo,

                // Estados
                error = c.error,
                onError = c.sobrePrimario,
                errorContainer = errorContenedor,
                onErrorContainer = c.error,

                // Bordes
                outline = c.borde,
                outlineVariant = c.borde,
                scrim = Color.Black,
            )
        } else {
            lightColorScheme(
                primary = c.primario,
                onPrimary = c.sobrePrimario,
                primaryContainer = c.primarioSuave,
                onPrimaryContainer = c.texto,
                inversePrimary = c.primario,

                secondary = c.primario,
                onSecondary = c.sobrePrimario,
                secondaryContainer = c.primarioSuave,
                onSecondaryContainer = c.texto,
                tertiary = c.primario,
                onTertiary = c.sobrePrimario,
                tertiaryContainer = c.primarioSuave,
                onTertiaryContainer = c.texto,

                background = c.fondo,
                onBackground = c.texto,
                surface = c.superficie,
                onSurface = c.texto,
                surfaceVariant = c.div1,
                onSurfaceVariant = c.textoSuave,
                surfaceTint = c.primario,

                // Escalera de superficies (en claro baja de luminancia)
                surfaceDim = c.div2,
                surfaceBright = c.superficie,
                surfaceContainerLowest = c.superficie,
                surfaceContainerLow = c.superficie,
                surfaceContainer = c.fondo,
                surfaceContainerHigh = c.div1,
                surfaceContainerHighest = c.div2,

                inverseSurface = c.texto,
                inverseOnSurface = c.fondo,

                error = c.error,
                onError = c.sobrePrimario,
                errorContainer = errorContenedor,
                onErrorContainer = c.error,

                outline = c.borde,
                outlineVariant = c.borde,
                scrim = Color.Black,
            )
        }
    }
}
