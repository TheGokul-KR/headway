package com.smartwheelchair.control

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.smartwheelchair.control.ui.navigation.AppNavGraph
import com.smartwheelchair.control.ui.theme.HeadwayTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HeadwayTheme { AppNavGraph() }
        }
    }
}
