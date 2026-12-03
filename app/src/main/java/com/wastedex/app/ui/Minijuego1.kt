package com.wastedex.app.ui

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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
import com.wastedex.app.Categoria
import com.wastedex.app.Categorias
import com.wastedex.app.CategoriesStore
import com.wastedex.app.Compartir
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Estado de "Kahoot Reciclaje". Vive en un ViewModel para que no se pierda al rotar la pantalla. */
class Minijuego1VM(app: Application) : AndroidViewModel(app) {
    private val store = CategoriesStore.get(app)
    val totalTime = 30
    private val optionCount = 4

    var timeRemaining by mutableIntStateOf(totalTime); private set
    var score by mutableIntStateOf(0); private set
    var pregunta by mutableStateOf(Categorias.todas.random()); private set
    var opciones by mutableStateOf(emptyList<String>()); private set
    var seleccion by mutableStateOf<String?>(null); private set
    var fueCorrecta by mutableStateOf(false); private set
    var showFeedback by mutableStateOf(false); private set
    var isGameOver by mutableStateOf(false); private set
    private var siguienteJob: Job? = null

    init { iniciar() }

    fun iniciar() {
        siguienteJob?.cancel()
        timeRemaining = totalTime
        score = 0
        isGameOver = false
        siguientePregunta()
    }

    fun tick() {
        if (isGameOver) return
        if (timeRemaining > 0) timeRemaining--
        if (timeRemaining == 0) {
            store.updateHighScore(1, score)
            isGameOver = true
        }
    }

    private fun siguientePregunta() {
        seleccion = null
        showFeedback = false
        val nueva = Categorias.todas.random()
        pregunta = nueva
        val incorrectas = Categorias.todas.map { it.nombre }.filter { it != nueva.nombre }.shuffled().take(optionCount - 1)
        opciones = (incorrectas + nueva.nombre).shuffled()
    }

    fun elegir(opcion: String) {
        if (showFeedback || isGameOver) return
        seleccion = opcion
        fueCorrecta = opcion == pregunta.nombre
        if (fueCorrecta) score++
        showFeedback = true
        siguienteJob = viewModelScope.launch {
            delay(900)
            if (!isGameOver) siguientePregunta()
        }
    }

    fun salir() {
        if (!isGameOver) store.updateHighScore(1, score)
    }
}

/** Minijuego1.swift — "Kahoot Reciclaje": 30 s para identificar cuantos residuos puedas (4 opciones). */
@Composable
fun Minijuego1(vm: Minijuego1VM, onClose: () -> Unit) {
    val context = LocalContext.current
    val salir = { vm.salir(); onClose() }

    TemporizadorActivo(vm::tick)
    BackHandler(onBack = salir)

    MinijuegoScaffold(
        overlay = if (vm.isGameOver) {
            {
                GameOverOverlay(
                    titulo = "¡Tiempo terminado!",
                    score = vm.score,
                    textoReiniciar = "Jugar otra vez",
                    textoSalir = "Salir",
                    onReiniciar = vm::iniciar,
                    onSalir = onClose,
                    onCompartir = { Compartir.puntaje(context, "Kahoot Reciclaje", vm.score) }
                )
            }
        } else null
    ) {
        MinijuegoHeader(
            titulo = "Kahoot Reciclaje",
            score = vm.score,
            icono = Icons.Filled.Timer,
            etiqueta = "${vm.timeRemaining}s",
            progreso = vm.timeRemaining / vm.totalTime.toFloat(),
            colorBarra = if (vm.timeRemaining <= 10) Color.Red else Color(0xFF34C759),
            onCerrar = salir
        )

        val pregunta = @Composable { mod: Modifier, imagenMod: Modifier ->
            TarjetaBlanca(mod) {
                Text(
                    "¿Qué tipo de residuo es este?",
                    color = Color(0xFF2E9E4F),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                ImagenResiduo(vm.pregunta, imagenMod)
            }
        }
        val opciones = @Composable { mod: Modifier ->
            Column(mod, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                vm.opciones.chunked(2).forEachIndexed { fila, par ->
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        par.forEachIndexed { col, opcion ->
                            val esCorrecta = opcion == vm.pregunta.nombre
                            OpcionBoton(
                                texto = opcion,
                                colorIndex = fila * 2 + col,
                                mostrarCorrecta = vm.showFeedback && esCorrecta,
                                mostrarIncorrecta = vm.showFeedback && vm.seleccion == opcion && !esCorrecta,
                                habilitado = !vm.showFeedback && !vm.isGameOver,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            ) { vm.elegir(opcion) }
                        }
                    }
                }
                if (vm.showFeedback) FeedbackRespuesta(vm.fueCorrecta, vm.pregunta.nombre)
            }
        }

        if (esHorizontal()) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pregunta(Modifier.weight(1f).fillMaxHeight(), Modifier.weight(1f))
                opciones(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            pregunta(Modifier, Modifier.height(200.dp))
            opciones(Modifier.weight(1f))
        }
    }
}

@Composable
private fun ImagenResiduo(categoria: Categoria, modifier: Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Image(
        painterResource(categoria.imagen),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White, shape)
            .border(2.dp, Color(0xFF34C759).copy(alpha = 0.25f), shape)
            .padding(14.dp)
    )
}
