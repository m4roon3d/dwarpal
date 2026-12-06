package spam.blocker.ui.setting.regex

import spam.blocker.ui.widgets.Str

import androidx.compose.foundation.background

import androidx.compose.ui.draw.alpha

import androidx.compose.ui.draw.clip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import spam.blocker.G
import spam.blocker.R
import spam.blocker.db.RegexRule
import spam.blocker.def.Def
import spam.blocker.def.Def.ForNumber
import spam.blocker.def.Def.ForSms
import spam.blocker.ui.M
import spam.blocker.ui.setting.quick.ChannelIcons
import spam.blocker.ui.setting.regex.RegexMode.ModeType
import spam.blocker.ui.setting.regex.RegexMode.regexModeInlineMap
import spam.blocker.ui.slightDiff
import spam.blocker.ui.widgets.GreyIcon16
import spam.blocker.ui.widgets.GreyIcon20
import spam.blocker.ui.widgets.OutlineCard
import spam.blocker.ui.widgets.ResIcon
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.ui.widgets.SimCardIcon
import spam.blocker.util.hasFlag
import spam.blocker.util.spf

@Composable
fun RegexCard(
    rule: RegexRule,
    forType: Int,
    modifier: Modifier = Modifier,
    containerBg: Color = G.palette.background,
    borderColor: Color = containerBg.slightDiff(),
) {
    val C = G.palette
    val ctx = LocalContext.current
    val spf = spf.RegexOptions(ctx)

    OutlineCard(containerBg = containerBg, borderColor = borderColor) {
        Row(
            modifier = modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // Regex and Description
            Column(
                M.weight(1f).padding(end = 4.dp),
                verticalArrangement = Arrangement.Center
            ) {
                // Dwarpal: name first, regex as a small secondary line, Allow/Block chip
                val hasDesc = rule.description.isNotEmpty()
                RowVCenterSpaced(6) {
                    if (rule.simSlot != null) {
                        SimCardIcon(rule.simSlot!!)
                    }
                    if (forType != Def.ForQuickCopy) {
                        val chipColor = if (rule.isBlacklist) C.error else C.success
                        Text(
                            text = Str(if (rule.isBlacklist) R.string.dw_block else R.string.dw_allow),
                            color = chipColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = M
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                                .background(chipColor.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (hasDesc) {
                        Text(
                            text = rule.description,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                            maxLines = spf.maxDescRows,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    text = rule.colorfulRegexStr(
                        ctx = LocalContext.current,
                        forType = forType,
                    ),
                    inlineContent = regexModeInlineMap(),
                    fontWeight = if (hasDesc) FontWeight.Normal else FontWeight.SemiBold,
                    fontSize = if (hasDesc) 12.sp else 16.sp,
                    fontFamily = if (hasDesc) androidx.compose.ui.text.font.FontFamily.Monospace else null,
                    modifier = M.padding(top = 4.dp).alpha(if (hasDesc) 0.75f else 1f),
                    maxLines = if (hasDesc) 1 else spf.maxRegexRows,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Icons
            Column(horizontalAlignment = Alignment.End) {
                // [Number, Message]  [BlockType]  [Call, SMS]
                RowVCenterSpaced(space = 6, modifier = M.padding(top = 6.dp)) {
                    if (forType == Def.ForQuickCopy) {
                        // [Number, Message]
                        RowVCenterSpaced(space = 4) {
                            if (rule.flags.hasFlag(Def.FLAG_FOR_NUMBER))
                                GreyIcon16( iconId = R.drawable.ic_number_sign )
                            if (rule.flags.hasFlag(Def.FLAG_FOR_CONTENT))
                                GreyIcon16(iconId = R.drawable.ic_open_msg)
                        }
                    }
                    if (forType == Def.ForNumber && rule.isBlacklist && rule.isForCall()) {
                        // [BlockType]
                        when (rule.blockType) {
                            0 -> GreyIcon20( iconId = R.drawable.ic_call_blocked )
                            1 -> GreyIcon20( iconId = R.drawable.ic_call_miss )
                            2 -> GreyIcon20(iconId = R.drawable.ic_hang)
                        }
                    }
                    // [Call, SMS]
                    RowVCenterSpaced(space = 2, M.padding(start = 4.dp)) {
                        if (forType != Def.ForSms)
                            ResIcon(
                                iconId = R.drawable.ic_call,
                                modifier = M.size(20.dp),
                                color = if (rule.isForCall()) C.teal200 else C.disabled
                            )
                        ResIcon(
                            iconId = R.drawable.ic_sms,
                            modifier = M.size(20.dp),
                            color = if (rule.isForSms()) C.teal200 else C.disabled
                        )
                    }
                }

                // [NotifyType]  [Priority]
                RowVCenterSpaced(space = 8) {

                    // [NotifyType]
                    val forCNAP = forType == ForNumber && rule.patternModeType == ModeType.CallerName
                    val applyToSms = rule.isForSms()

                    val visible = when (forType) {
                        ForNumber -> rule.isBlacklist || (!forCNAP && applyToSms)
                        ForSms   -> true
                        else     -> false
                    }

                    if (visible) {
                        val ch = G.notificationChannels.find { it.channelId == rule.channel }
                        ChannelIcons(ch?.importance, ch?.mute)
                    }

                    // [Priority]
                    ResIcon(R.drawable.ic_priority, color = C.priority, modifier = M.size(18.dp).offset(6.dp))
                    Text(
                        text = "${rule.priority}",
                        color = C.priority,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                }
            }
        }
    }
}

