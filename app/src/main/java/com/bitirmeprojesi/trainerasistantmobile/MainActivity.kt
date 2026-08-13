package com.bitirmeprojesi.trainerasistantmobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.bitirmeprojesi.trainerasistantmobile.camera.CameraPermissionGate
import com.bitirmeprojesi.trainerasistantmobile.camera.CameraPreview
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.TrainerAsistantMobileTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TrainerAsistantMobileTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    CameraPermissionGate(
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        CameraPreview()
                    }
                }
            }
        }
    }
}
