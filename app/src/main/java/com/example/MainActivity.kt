package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    
    // Gracefully handle or initialize Firebase fallback if autostart provider isn't triggered
    try {
        FirebaseApp.getInstance()
    } catch (e: Exception) {
        try {
            val options = FirebaseOptions.Builder()
                .setApplicationId("1:123456789:android:abcdef123456789")
                .setProjectId("dummy-project")
                .setApiKey("dummy_api_key")
                .build()
            FirebaseApp.initializeApp(this, options)
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }

    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        CircleMeetApp()
      }
    }
  }
}
