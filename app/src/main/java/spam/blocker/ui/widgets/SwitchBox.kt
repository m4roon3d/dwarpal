package spam.blocker.ui.widgets

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import spam.blocker.G
import spam.blocker.ui.contrastColor
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color


private const val TrackW = 46
private const val TrackH = 26
private const val ThumbOn = 18
private const val ThumbOff = 14

// Dwarpal: Material 3 style switch (wide track, thumb inside, outlined when off).
@Composable
fun SwitchBox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val C = G.palette

    val travel = (TrackW - TrackH) / 2
    val thumbOffset by animateIntAsState(
        targetValue = if (checked) travel else -travel,
        label = "",
    )

    val trackColor = if (checked) C.teal200 else Color.Transparent
    val thumbColor = if (checked) C.teal200.contrastColor() else C.disabled
    val thumbSize = if (checked) ThumbOn else ThumbOff

    Box(
        modifier = Modifier
            .clickable { onCheckedChange(!checked) }
            .size(width = (TrackW + 8).dp, height = (TrackH + 8).dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(TrackW.dp, TrackH.dp)
                .clip(RoundedCornerShape((TrackH / 2).dp))
                .background(trackColor)
                .border(2.dp, if (checked) C.teal200 else C.disabled, RoundedCornerShape((TrackH / 2).dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset.dp)
                    .size(thumbSize.dp)
                    .clip(RoundedCornerShape((thumbSize / 2).dp))
                    .background(thumbColor)
            )
        }
    }
}
