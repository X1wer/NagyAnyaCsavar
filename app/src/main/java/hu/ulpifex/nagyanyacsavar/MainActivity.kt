package hu.ulpifex.nagyanyacsavar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import hu.ulpifex.nagyanyacsavar.ui.NagyAnyaCsavarApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { NagyAnyaCsavarApp() }
    }
}
