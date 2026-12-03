package com.wastedex.app.ui

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wastedex.app.Categorias
import com.wastedex.app.CategoriesStore
import com.wastedex.app.Compartir
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class CartaMemorama(
    val id: Int,
    val imagen: Int,
    val parId: String,
    val revelada: Boolean = false,
    val emparejada: Boolean = false
)

/** Estado de "Memorama Reciclaje" (sobrevive a la rotación). */
class Minijuego3VM(app: Application) : AndroidViewModel(app) {
    private val store = CategoriesStore.get(app)
    val totalTime = 45

    var timeRemaining by mutableIntStateOf(totalTime); private set
    var score by mutableIntStateOf(0); private set
    val cartas = mutableStateListOf<CartaMemorama>()
    private val seleccionadas = mutableListOf<Int>()
    private var bloqueado = false
    var isGameOver by mutableStateOf(false); private set
    private var volteoJob: Job? = null

    init { iniciar() }

    fun iniciar() {
        volteoJob?.cancel()
        timeRemaining = totalTime
        score = 0
        isGameOver = false
        seleccionadas.clear()
        bloqueado = false
        cartas.clear()
        val elegidas = Categorias.todas.shuffled().take(6)
        cartas.addAll(
            elegidas.flatMap { c -> listOf(c, c) }
                .shuffled()
                .mapIndexed { i, c -> CartaMemorama(i, c.imagen, c.nombre) }
        )
    }

    private fun terminar() {
        if (isGameOver) return
        store.updateHighScore(3, score)
        isGameOver = true
    }

    fun tick() {
        if (isGameOver) return
        if (timeRemaining > 0) timeRemaining--
        if (timeRemaining == 0) terminar()
    }

    fun tocar(index: Int) {
        if (isGameOver || bloqueado) return
        val carta = cartas.getOrNull(index) ?: return
        if (carta.emparejada || carta.revelada) return

        cartas[index] = carta.copy(revelada = true)
        seleccionadas.add(index)

        if (seleccionadas.size == 2) {
            bloqueado = true
            val (a, b) = seleccionadas[0] to seleccionadas[1]
            if (cartas[a].parId == cartas[b].parId) {
                cartas[a] = cartas[a].copy(emparejada = true)
                cartas[b] = cartas[b].copy(emparejada = true)
                score += 2
                seleccionadas.clear()
                bloqueado = false
                if (cartas.all { it.emparejada }) terminar()
            } else {
                volteoJob = viewModelScope.launch {
                    delay(750)
                    cartas[a] = cartas[a].copy(revelada = false)
                    cartas[b] = cartas[b].copy(revelada = false)
                    seleccionadas.clear()
                    bloqueado = false
                }
            }
        }
    }

    fun salir() {
        if (!isGameOver) store.updateHighScore(3, score)
    }
}

/** Minijuego3.swift — "Memorama Reciclaje": 6 pares en 45 s, +2 puntos por par. */
@Composable
fun Minijuego3(vm: Minijuego3VM, onClose: () -> Unit) {
    val context = LocalContext.current
    val salir = { vm.salir(); onClose() }

    TemporizadorActivo(vm::tick)
    BackHandler(onBack = salir)

    MinijuegoScaffold(
        overlay = if (vm.isGameOver) {
            {
                GameOverOverlay(
                    titulo = if (vm.timeRemaining > 0) "¡Completaste el memorama!" else "¡Tiempo terminado!",
                    score = vm.score,
                    textoReiniciar = "Jugar otra vez",
                    textoSalir = "Salir",
                    onReiniciar = vm::iniciar,
                    onSalir = onClose,
                    onCompartir = { Compartir.puntaje(context, "Memorama Reciclaje", vm.score) }
                )
            }
        } else null
    ) {
        MinijuegoHeader(
            titulo = "Memorama Reciclaje",
            score = vm.score,
            icono = Icons.Filled.Timer,
            etiqueta = "${vm.timeRemaining}s",
            progreso = vm.timeRemaining / vm.totalTime.toFloat(),
            colorBarra = if (vm.timeRemaining <= 10) Color.Red else Color(0xFF34C759),
            onCerrar = salir
        )

        val horizontal = esHorizontal()
        if (!horizontal) TarjetaBlanca {
            Text(
                "Encuentra los pares iguales",
                color = Color(0xFF2E9E4F), fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center
            )
            Text(
                "Haz pares de residuos antes de que se acabe el tiempo.",
                color = Color.Gray, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
            )
        }

        // Tablero que se reparte el espacio: 3x4 en vertical, 6x2 en horizontal.
        val columnas = if (horizontal) 6 else 3
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            vm.cartas.chunked(columnas).forEachIndexed { fila, grupo ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    grupo.forEachIndexed { col, carta ->
                        CartaView(carta, Modifier.weight(1f).fillMaxHeight()) { vm.tocar(fila * columnas + col) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartaView(carta: CartaMemorama, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val visible = carta.revelada || carta.emparejada
    Box(
        modifier
            .alpha(if (carta.emparejada) 0.88f else 1f)
            .shadow(6.dp, shape)
            .clip(shape)
            .background(
                if (visible) Brush.linearGradient(listOf(Color.White, Color.White.copy(alpha = 0.88f)))
                else Brush.linearGradient(listOf(Color(0xFF4A99F2), Color(0xFF456EEB)))
            )
            .border(2.dp, if (carta.emparejada) Color(0xFF34C759).copy(alpha = 0.8f) else Color.White.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(visible, animationSpec = tween(200), label = "carta") { mostrar ->
            if (mostrar) {
                Image(
                    painterResource(carta.imagen), null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(10.dp)
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.QuestionMark, null, tint = Color.White, modifier = Modifier.size(32.dp))
                }
            }
        }
    }
}
