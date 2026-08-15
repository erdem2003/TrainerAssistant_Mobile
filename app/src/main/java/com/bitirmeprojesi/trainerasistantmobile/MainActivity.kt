package com.bitirmeprojesi.trainerasistantmobile

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.camera.CameraPermissionGate
import com.bitirmeprojesi.trainerasistantmobile.camera.CameraPreview
import com.bitirmeprojesi.trainerasistantmobile.dataset.DatasetAutoRunner
import com.bitirmeprojesi.trainerasistantmobile.dataset.DatasetScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.TrainerAsistantMobileTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Gozetimsiz veri seti hazirlama (adb ile tetiklenir):
        //   adb shell am start -n <paket>/.MainActivity --ez auto_dataset true
        // 173 videonun islenmesi yarim saati bulabiliyor; dugmeye basacak biri
        // olmayabilir.
        if (intent?.getBooleanExtra("auto_dataset", false) == true) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val runner = DatasetAutoRunner(applicationContext)
            Thread { runner.run() }.start()
        }

        setContent {
            TrainerAsistantMobileTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AppRoot(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

/**
 * Iki mod: canli kamera ve veri seti hazirlama.
 *
 * Veri seti ekrani bir GELISTIRME ARACI — kalici bir urun ekrani degil. Ileride
 * gelistirici moduna tasinacak; simdilik kose dugmesiyle erisiliyor cunku 173 videoyu
 * islemek icin baska bir yol yok.
 */
@Composable
private fun AppRoot(modifier: Modifier = Modifier) {
    var showDataset by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        if (showDataset) {
            DatasetScreen()
        } else {
            CameraPermissionGate { CameraPreview() }
        }

        TextButton(
            onClick = { showDataset = !showDataset },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp),
        ) {
            Text(if (showDataset) "Kamera" else "Veri seti")
        }
    }
}
