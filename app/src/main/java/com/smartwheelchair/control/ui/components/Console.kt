package com.smartwheelchair.control.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AccessibleForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartwheelchair.control.R
import com.smartwheelchair.control.transport.PiLinkPhase
import com.smartwheelchair.control.ui.theme.*

@Composable
fun ConsolePage(
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier.fillMaxSize().background(AppBackground), contentAlignment = Alignment.TopCenter) {
        CompositionLocalProvider(LocalContentColor provides TextPrimary) {
            Column(
                Modifier.widthIn(max = 720.dp).fillMaxWidth()
                    .verticalScroll(scrollState).padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content
            )
        }
    }
}

@Composable
fun Brand() {
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(color = AccentCyan, shape = MaterialTheme.shapes.small) {
            Icon(Icons.AutoMirrored.Rounded.AccessibleForward, null,
                Modifier.padding(7.dp).size(20.dp), tint = AppBackground)
        }
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        )
    }
}

@Composable
fun ConsoleCard(
    modifier: Modifier = Modifier,
    color: Color = AppSurface,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = color,
        border = BorderStroke(1.dp, AppDivider)
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun SupportText(text: String, modifier: Modifier = Modifier, color: Color = TextSecondary) {
    Text(text, modifier, color = color, style = MaterialTheme.typography.bodyMedium)
}

@Composable
fun StatusLine(label: String, value: String, color: Color = TextSecondary) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value, color = color, style = MaterialTheme.typography.labelLarge)
    }
}

val PiLinkPhase.label: String
    get() = when (this) {
        PiLinkPhase.DISCONNECTED -> "Disconnected"
        PiLinkPhase.CONNECTING -> "Connecting"
        PiLinkPhase.WAITING_FOR_DATA -> "Waiting for telemetry"
        PiLinkPhase.RECEIVING -> "Receiving telemetry"
        PiLinkPhase.RETRYING -> "Reconnecting"
    }

val PiLinkPhase.tint: Color
    get() = when (this) {
        PiLinkPhase.RECEIVING -> AccentCyan
        PiLinkPhase.DISCONNECTED -> TextSecondary
        else -> StatusAmber
    }
