package com.wastedex.app.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material3.*
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Piezas visuales compartidas por Minijuego1/2/3 (equivalentes a los headerBar / gameOverOverlay de Swift). */

internal val FondoMinijuego = Brush.verticalGradient(listOf(Color(0xFFD9F5E0), Color(0xFFC4E6FA)))
private val GradienteHeader = Brush.linearGradient(listOf(Color(0xFF2BB873), Color(0xFF0F99CF)))
private val GradienteGameOver = Brush.linearGradient(listOf(Color(0xFF30A673), Color(0xFF1F7AC7)))

internal val PaletaOpciones = listOf(
    listOf(Color(0xFF42A6F5), Color(0xFF527AED)),
    listOf(Color(0xFF33C478), Color(0xFF1F9C5C)),
    listOf(Color(0xFFFAA338), Color(0xFFF26E45)),
    listOf(Color(0xFF8F75F7), Color(0xFF5794F2))
)

/** Contenedor de pantalla completa con el degradado de fondo y un overlay opcional encima. */
@Composable
internal fun MinijuegoScaffold(
    overlay: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(Modifier.fillMaxSize().background(FondoMinijuego)) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(if (esHorizontal()) 10.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (esHorizontal()) 10.dp else 14.dp),
            content = content
        )
        overlay?.invoke()
    }
}

/** true si el dispositivo está en horizontal: los juegos reacomodan su contenido lado a lado. */
@Composable
internal fun esHorizontal(): Boolean =
    LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

/** Encabezado con título, puntaje y barra de progreso. En horizontal se compacta en una sola fila. */
@Composable
internal fun MinijuegoHeader(
    titulo: String,
    score: Int,
    icono: ImageVector,
    etiqueta: String,
    progreso: Float,
    colorBarra: Color,
    onCerrar: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val horizontal = esHorizontal()
    val cerrar = @Composable {
        IconButton(onClick = onCerrar, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Filled.Cancel, "Cerrar", tint = Color.White, modifier = Modifier.size(32.dp))
        }
    }
    val puntaje = @Composable {
        Text("⭐ $score", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
    }
    val barra = @Composable { mod: Modifier ->
        Row(mod, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icono, null, tint = Color.White)
            Text(etiqueta, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Box(
                Modifier
                    .weight(1f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.3f))
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progreso.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(8.dp))
                        .background(colorBarra)
                )
            }
        }
    }
    val contenedor = Modifier
        .fillMaxWidth()
        .background(GradienteHeader, shape)
        .border(2.dp, Color.White.copy(alpha = 0.4f), shape)

    if (horizontal) {
        Row(
            contenedor.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            cerrar()
            Text(titulo, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            barra(Modifier.weight(1f))
            puntaje()
        }
    } else {
        Column(contenedor.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                cerrar()
                Text(
                    titulo,
                    Modifier.weight(1f),
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                puntaje()
            }
            barra(Modifier)
        }
    }
}

/** Botón de respuesta con colores de la paleta, verde si es correcta, rojo si se eligió mal. */
@Composable
internal fun OpcionBoton(
    texto: String,
    colorIndex: Int,
    mostrarCorrecta: Boolean,
    mostrarIncorrecta: Boolean,
    habilitado: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colores = when {
        mostrarCorrecta -> listOf(Color(0xFF34C759), Color(0xFF00C7BE))
        mostrarIncorrecta -> listOf(Color(0xFFFF3B30), Color(0xFFFF9500))
        else -> PaletaOpciones[colorIndex % PaletaOpciones.size]
    }
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .shadow(6.dp, shape)
            .clip(shape)
            .background(Brush.linearGradient(colores))
            .border(2.dp, Color.White.copy(alpha = 0.35f), shape)
            .clickable(enabled = habilitado, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            texto,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun FeedbackRespuesta(correcta: Boolean, respuestaCorrecta: String) {
    Text(
        if (correcta) "¡Correcto! +1 punto" else "Ups... la respuesta correcta era: $respuestaCorrecta",
        color = if (correcta) Color(0xFF2E9E4F) else Color(0xFFD32F2F),
        fontSize = 16.sp,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(14.dp))
            .padding(10.dp)
    )
}

@Composable
internal fun GameOverOverlay(
    titulo: String,
    score: Int,
    textoReiniciar: String,
    textoSalir: String,
    onReiniciar: () -> Unit,
    onSalir: () -> Unit,
    onCompartir: (() -> Unit)? = null
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            // Bloquea toques al juego que está detrás.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center
    ) {
        val shape = RoundedCornerShape(20.dp)
        Column(
            Modifier
                .padding(24.dp)
                .widthIn(max = 360.dp)
                .background(GradienteGameOver, shape)
                .border(2.dp, Color.White.copy(alpha = 0.35f), shape)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(titulo, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Text("Puntaje final: $score", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Button(
                onClick = onReiniciar,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF34C759))
            ) { Text(textoReiniciar, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White) }
            if (onCompartir != null) {
                Button(
                    onClick = onCompartir,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9500))
                ) {
                    Icon(Icons.Filled.Share, null, tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Compartir puntaje", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
            Button(
                onClick = onSalir,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF))
            ) { Text(textoSalir, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center) }
        }
    }
}

/** Tarjeta blanca semitransparente usada para preguntas e instrucciones. */
@Composable
internal fun TarjetaBlanca(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(20.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

/**
 * Llama a [onTick] cada segundo mientras la pantalla está visible (RESUMED).
 * Si el usuario cambia de app el cronómetro se pausa, y al rotar no se reinicia porque el tiempo vive en el ViewModel.
 */
@Composable
internal fun TemporizadorActivo(onTick: () -> Unit) {
    val owner = LocalLifecycleOwner.current
    val tick by rememberUpdatedState(onTick)
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(1000)
                tick()
            }
        }
    }
}
