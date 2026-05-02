package com.divyanshupatel.intentos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.divyanshupatel.intentos.navigation.IntentOSNavGraph
import com.divyanshupatel.intentos.ui.theme.IntentOSTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { IntentOSTheme { IntentOSNavGraph() } }
    }
}
