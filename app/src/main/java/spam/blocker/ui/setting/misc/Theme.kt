package spam.blocker.ui.setting.misc

import androidx.compose.runtime.Composable
import spam.blocker.util.spf
import spam.blocker.ui.contrastColor
import spam.blocker.ui.theme.ThemeMode
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import spam.blocker.G
import spam.blocker.R
import spam.blocker.ui.setting.LabeledRow
import spam.blocker.ui.widgets.ColorPickerButton
import spam.blocker.ui.widgets.FlowRowSpaced
import spam.blocker.ui.widgets.PopupDialog
import spam.blocker.ui.widgets.Str
import spam.blocker.ui.widgets.StrokeButton


@Composable
fun EditThemeDialog(trigger: MutableState<Boolean>) {
    PopupDialog(trigger, transparentBackground = true) {
        FlowRowSpaced(10, vSpace = 20) {
            G.palette.allColors.forEach { color ->

                ColorPickerButton(
                    color = color.state.value,
                    text = Str(color.labelId),
                    clearLabel = Str(R.string.reset),
                    clearColor = color.default
                ) { newColor ->
                    if (newColor == null)
                        color.reset()
                    else
                        color.update(newColor)
                }
            }
        }
    }
}

@Composable
fun Theme() {
    // Dwarpal: Auto / Light / Dark instead of the per-colour editor
    // (colours now come from the phone's Material You palette).
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val C = G.palette
    LabeledRow(R.string.theme) {
        androidx.compose.foundation.layout.Row(
            modifier = androidx.compose.ui.Modifier
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                .background(C.disabled.copy(alpha = 0.14f))
                .padding(3.dp),
        ) {
            listOf(
                0 to R.string.dw_theme_auto,
                1 to R.string.dw_theme_light,
                2 to R.string.dw_theme_dark,
            ).forEach { (mode, labelId) ->
                val selected = ThemeMode.value == mode || (ThemeMode.value < 0 && mode == 0)
                androidx.compose.material3.Text(
                    text = Str(labelId),
                    fontSize = 13.sp,
                    fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Normal,
                    color = if (selected) C.teal200.contrastColor() else C.textGrey,
                    modifier = androidx.compose.ui.Modifier
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                        .background(if (selected) C.teal200 else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable {
                            spf.Global(ctx).themeMode = mode
                            ThemeMode.value = mode
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}
