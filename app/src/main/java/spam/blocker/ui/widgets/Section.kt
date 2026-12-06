package spam.blocker.ui.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import spam.blocker.ui.theme.CardColor
import spam.blocker.G
import spam.blocker.ui.M
import spam.blocker.ui.slightDiff

@Composable
fun Section(
    title: String?,
    titleColor: Color = G.palette.textGrey,
    horizontalPadding : Int = 0,
    bgColor: Color = G.palette.background,
    isCollapsed: MutableState<Boolean>? = null, // null == non-foldable, e.g. sections in api dialogs
    onToggle: ((Boolean) -> Unit)? = null,
    contentCollapsed: (@Composable () -> Unit)? = null,
    filled: Boolean = false, // Dwarpal: rounded filled card with the title inside
    content: @Composable () -> Unit,
) {
    if (filled) {
        FilledSection(title, horizontalPadding, isCollapsed, onToggle, contentCollapsed, content)
        return
    }
    Box(
        modifier = M
            .padding(top = 8.dp, bottom = 8.dp)
    ) {
        // the rectangle section border
        Box(
            modifier = M
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding.dp)
                .border(0.5.dp, bgColor.slightDiff(), shape = RoundedCornerShape(4.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .wrapContentHeight()
        ) {
            // Show expanded content
            AnimatedVisibleV(isCollapsed?.value != true) {
                content()
            }
            // Show folded summary
            AnimatedVisibleV(isCollapsed?.value == true) {
                Column(
                    modifier = M.fillMaxWidth().padding(4.dp).clickable {
                        isCollapsed!!.value = !isCollapsed.value
                        onToggle?.invoke(isCollapsed.value)
                    }
                ) {
                    contentCollapsed?.let { it() }
                }
            }
        }

        // the section title
        if (title != null) {
            Box(
                modifier = M
                    .fillMaxWidth()
                    .offset(y = (-8).dp)
                    .let {
                        if (isCollapsed != null) { // is foldable
                            it.clickable {
                                isCollapsed.value = !isCollapsed.value
                                onToggle?.invoke(isCollapsed.value)
                            }
                        } else it
                    }
            ) {
                Box(
                    modifier = M
                        .wrapContentWidth()
                        .offset(x = 20.dp)
                        .background(bgColor)
                ) {
                    RowVCenterSpaced(4, modifier = Modifier.padding(horizontal = 10.dp)) {
                        Text(
                            text = title,
                            fontSize = 13.sp,
                            color = titleColor,
                            lineHeight = 13.sp,
                        )
//                        if (isCollapsed?.value == true) {
//                            GreyIcon16(
//                                iconId = R.drawable.ic_dropdown_arrow,
//                            )
//                        }
                    }
                }
            }
        }
    }
}

// Dwarpal: Material-style card section — filled, rounded, title on top inside the card.
@Composable
private fun FilledSection(
    title: String?,
    horizontalPadding: Int,
    isCollapsed: MutableState<Boolean>?,
    onToggle: ((Boolean) -> Unit)?,
    contentCollapsed: (@Composable () -> Unit)?,
    content: @Composable () -> Unit,
) {
    val toggle = {
        if (isCollapsed != null) {
            isCollapsed.value = !isCollapsed.value
            onToggle?.invoke(isCollapsed.value)
        }
    }
    Column(
        modifier = M
            .padding(horizontal = horizontalPadding.dp, vertical = 6.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardColor.value)
    ) {
        if (title != null) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = G.palette.infoBlue,
                modifier = M
                    .fillMaxWidth()
                    .let { if (isCollapsed != null) it.clickable { toggle() } else it }
                    .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 4.dp),
            )
        }
        Box(modifier = M.padding(start = 14.dp, end = 14.dp, bottom = 12.dp, top = if (title == null) 12.dp else 0.dp)) {
            Column {
                AnimatedVisibleV(isCollapsed?.value != true) {
                    content()
                }
                AnimatedVisibleV(isCollapsed?.value == true) {
                    Column(
                        modifier = M.fillMaxWidth().padding(4.dp).clickable { toggle() }
                    ) {
                        contentCollapsed?.let { it() }
                    }
                }
            }
        }
    }
}
