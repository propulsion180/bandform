package xyz.wmmp.bandform_android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import xyz.wmmp.bandform_android.ui.AppRoot
import xyz.wmmp.bandform_android.ui.theme.BandformandroidTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BandformandroidTheme {
                AppRoot()
            }
        }
    }
}
