package com.wastedex.app.ui

import android.app.Application
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wastedex.app.Categorias
import com.wastedex.app.CategoriesStore
import com.wastedex.app.Compartir
import com.wastedex.app.data.WasteDexDb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.Normalizer

/** Estado de "Reto WasteDex". Las preguntas salen de la tabla `fotos` de SQLite. */
class Minijuego2VM(app: Application) : AndroidViewModel(app) {
    private val store = CategoriesStore.get(app)

    var isLoading by mutableStateOf(true); private set
    var preguntas by mutableStateOf(emptyList<WasteDexDb.Foto>()); private set
    var actual by mutableStateOf<WasteDexDb.Foto?>(null); private set
    var opciones by mutableStateOf(emptyList<String>()); private set
    var score by mutableIntStateOf(0); private set
    var respondidas by mutableIntStateOf(0); private set
    var seleccion by mutableStateOf<String?>(null); private set
    var fueCorrecta by mutableStateOf(false); private set
    var showFeedback by mutableStateOf(false); private set
    var isGameOver by mutableStateOf(false); private set
    var completoTodo by mutableStateOf(false); private set

    init {
        viewModelScope.launch {
            val cargadas = withContext(Dispatchers.IO) { WasteDexStorage.all(app) }
            isLoading = false
            iniciar(cargadas)
        }
    }

    private fun normalizar(s: String) =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").replace(" ", "").lowercase()

    private fun crearOpciones(p: WasteDexDb.Foto): List<String> {
        val correcta = normalizar(p.categoria)
        val pool = (preguntas.map { it.categoria } + Categorias.todas.map { it.nombre })
            .toSet()
            .filter { normalizar(it) != correcta }
        val incorrecta = pool.randomOrNull() ?: "Otra clasificación"
        return listOf(p.categoria, incorrecta).shuffled()
    }

    private fun terminar(completo: Boolean) {
        completoTodo = completo
        store.updateHighScore(2, score)
        isGameOver = true
    }

    private fun siguientePregunta() {
        seleccion = null
        showFeedback = false
        if (respondidas >= preguntas.size) {
            terminar(true)
            return
        }
        val p = preguntas[respondidas]
        actual = p
        opciones = crearOpciones(p)
    }

    fun iniciar(cargadas: List<WasteDexDb.Foto> = preguntas) {
        preguntas = cargadas.shuffled()
        score = 0
        respondidas = 0
        seleccion = null
        showFeedback = false
        isGameOver = false
        completoTodo = false
        actual = null
        if (preguntas.isNotEmpty()) siguientePregunta()
    }

    fun elegir(opcion: String) {
        val p = actual ?: return
        if (showFeedback || isGameOver) return
        seleccion = opcion
        fueCorrecta = opcion == p.categoria
        showFeedback = true
        viewModelScope.launch {
            if (fueCorrecta) {
                score++
                respondidas++
                delay(750)
                if (!isGameOver) siguientePregunta()
            } else {
                delay(900)
                terminar(false)
            }
        }
    }

    fun salir() {
        if (!isGameOver) store.updateHighScore(2, score)
    }
}

/**
 * Minijuego2.swift — "Reto WasteDex": adivina la clasificación de las fotos que guardaste.
 * 2 opciones por foto; un error termina el juego.
 */
@Composable
fun Minijuego2(vm: Minijuego2VM, onClose: () -> Unit) {
    val context = LocalContext.current
    val salir = { vm.salir(); onClose() }

    BackHandler(onBack = salir)

    MinijuegoScaffold(
        overlay = if (vm.isGameOver) {
            {
                GameOverOverlay(
                    titulo = if (vm.completoTodo) "¡Completaste la WasteDex!" else "Juego terminado",
                    score = vm.score,
                    textoReiniciar = "Reiniciar minijuego",
                    textoSalir = "Volver a la pestaña de minijuegos",
                    onReiniciar = { vm.iniciar() },
                    onSalir = onClose,
                    onCompartir = { Compartir.puntaje(context, "Reto WasteDex", vm.score) }
                )
            }
        } else null
    ) {
        MinijuegoHeader(
            titulo = "Reto WasteDex",
            score = vm.score,
            icono = Icons.Filled.Collections,
            etiqueta = "${vm.respondidas}/${vm.preguntas.size}",
            progreso = vm.respondidas / vm.preguntas.size.coerceAtLeast(1).toFloat(),
            colorBarra = Color(0xFF34C759),
            onCerrar = salir
        )

        when {
            vm.isLoading -> TarjetaBlanca {
                CircularProgressIndicator(color = Color(0xFF34C759))
                Text("Preparando tu WasteDex...", color = Color(0xFF2E9E4F), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }

            vm.preguntas.isEmpty() -> Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                TarjetaBlanca {
                    Icon(Icons.Filled.BrokenImage, null, tint = Color(0xFF2E9E4F), modifier = Modifier.size(48.dp))
                    Text("Tu WasteDex está vacía", color = Color(0xFF2E9E4F), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Guarda fotos clasificadas para jugar este reto.",
                        color = Color.Gray, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onClose,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF))
                    ) { Text("Volver a la pestaña de minijuegos", fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center) }
                }
            }

            else -> {
                val pregunta = @Composable { mod: Modifier, fotoMod: Modifier ->
                    vm.actual?.let { p ->
                        TarjetaBlanca(mod) {
                            Text(
                                "¿Cuál es su clasificación?",
                                color = Color(0xFF2E9E4F), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center
                            )
                            FotoWasteDex(p.file, fotoMod)
                        }
                    }
                }
                val opciones = @Composable { mod: Modifier, vertical: Boolean ->
                    Column(mod, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val botones = @Composable { botonMod: Modifier ->
                            vm.opciones.forEachIndexed { i, opcion ->
                                val esCorrecta = opcion == vm.actual?.categoria
                                OpcionBoton(
                                    texto = opcion,
                                    colorIndex = i,
                                    mostrarCorrecta = vm.showFeedback && esCorrecta,
                                    mostrarIncorrecta = vm.showFeedback && vm.seleccion == opcion && !esCorrecta,
                                    habilitado = !vm.showFeedback && !vm.isGameOver,
                                    modifier = botonMod
                                ) { vm.elegir(opcion) }
                            }
                        }
                        if (vertical) {
                            // Horizontal: botones apilados a la derecha de la foto.
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                botones(Modifier.weight(1f).fillMaxWidth())
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                botones(Modifier.weight(1f).height(92.dp))
                            }
                        }
                        if (vm.showFeedback) FeedbackRespuesta(vm.fueCorrecta, vm.actual?.categoria.orEmpty())
                    }
                }

                if (esHorizontal()) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pregunta(Modifier.weight(1f).fillMaxHeight(), Modifier.weight(1f))
                        opciones(Modifier.weight(1f).fillMaxHeight(), true)
                    }
                } else {
                    pregunta(Modifier, Modifier.height(240.dp))
                    opciones(Modifier.weight(1f), false)
                }
            }
        }
    }
}

@Composable
private fun FotoWasteDex(file: File, modifier: Modifier) {
    val bitmap by produceState<android.graphics.Bitmap?>(null, file) {
        value = withContext(Dispatchers.IO) {
            // Reduce la imagen para no cargar la foto completa en memoria.
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, opts)
            var sample = 1
            while (opts.outWidth / (sample * 2) >= 800 && opts.outHeight / (sample * 2) >= 800) sample *= 2
            BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
        }
    }
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(2.dp, Color(0xFF34C759).copy(alpha = 0.25f), shape),
        contentAlignment = Alignment.Center
    ) {
        val b = bitmap
        if (b != null) {
            Image(b.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Filled.Photo, null, tint = Color(0xFF34C759).copy(alpha = 0.8f), modifier = Modifier.size(56.dp))
        }
    }
}
