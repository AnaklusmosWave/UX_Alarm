package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.LocalAlarmPalette
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.TextPrimary

/**
 * One UI–inspired floating pill toast with the app's squircle clock icon on the left.
 */
@Composable
fun AlarmToastSnackbar(
    snackbarData: SnackbarData,
    modifier: Modifier = Modifier
) {
    val isLight = LocalAlarmPalette.current.isLight
    val containerColor = if (isLight) {
        Color.White.copy(alpha = 0.97f)
    } else {
        Color(0xFF34343D).copy(alpha = 0.96f)
    }
    val borderColor = if (isLight) {
        ObsidianOutline
    } else {
        Color.White.copy(alpha = 0.08f)
    }
    val hasAction = snackbarData.visuals.actionLabel != null

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = containerColor,
        shadowElevation = if (isLight) 6.dp else 2.dp,
        modifier = modifier
            .widthIn(max = 328.dp)
            .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(28.dp))
            .testTag("alarm_toast_snackbar")
    ) {
        Row(
            modifier = Modifier.padding(
                start = 16.dp,
                end = if (hasAction) 8.dp else 20.dp,
                top = 12.dp,
                bottom = 12.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Squircle app launcher icon (vector layers avoid AdaptiveIconDrawable crash in Compose)
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFCBD0D6)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.5f
                            scaleY = 1.5f
                        }
                )
            }

            Text(
                text = snackbarData.visuals.message,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Normal,
                    fontFeatureSettings = "tnum"
                ),
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

            snackbarData.visuals.actionLabel?.let { actionLabel ->
                TextButton(
                    onClick = { snackbarData.performAction() },
                    modifier = Modifier.testTag("alarm_toast_action_btn")
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = IndigoLight
                    )
                }
            }
        }
    }
}
