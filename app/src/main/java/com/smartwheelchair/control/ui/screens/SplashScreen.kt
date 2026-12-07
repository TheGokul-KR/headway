package com.smartwheelchair.control.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AccessibleForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartwheelchair.control.R
import com.smartwheelchair.control.ui.theme.AccentCyan
import com.smartwheelchair.control.ui.theme.AppBackground
import com.smartwheelchair.control.ui.theme.TextPrimary
import com.smartwheelchair.control.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(900)
        onFinished()
    }
    Box(
        Modifier.fillMaxSize()
            .background(AppBackground)
            .background(Brush.radialGradient(listOf(AccentCyan.copy(alpha = 0.12f), Color.Transparent)))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                Modifier.size(130.dp).border(1.dp, AccentCyan.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.size(108.dp).border(1.dp, AccentCyan.copy(alpha = 0.35f), CircleShape))
                Surface(color = AccentCyan, shape = RoundedCornerShape(21.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.AccessibleForward,
                        contentDescription = null,
                        modifier = Modifier.padding(18.dp).size(36.dp),
                        tint = AppBackground
                    )
                }
            }
            Text(
                stringResource(R.string.app_name),
                color = TextPrimary,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 5.sp)
            )
            Text(
                stringResource(R.string.app_tagline),
                modifier = Modifier.widthIn(max = 274.dp),
                color = TextSecondary,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}
