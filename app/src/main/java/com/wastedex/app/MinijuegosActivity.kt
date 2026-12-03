package com.wastedex.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import com.wastedex.app.ui.MinijuegosScreen

/** Actividad 2: zona de minijuegos (MinijuegosHome.swift, que en iOS se abría como fullScreenCover). */
class MinijuegosActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = CategoriesStore.get(this)
        setContent {
            MaterialTheme {
                MinijuegosScreen(store, onBack = { finish() })
            }
        }
    }
}
