package spam.blocker.ui.setting

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.sp

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import spam.blocker.G
import spam.blocker.R
import spam.blocker.def.Def
import spam.blocker.ui.M
import spam.blocker.ui.widgets.AnimatedVisibleV
import spam.blocker.ui.widgets.Button
import spam.blocker.ui.widgets.ColumnSpaced
import spam.blocker.ui.widgets.GreenDot
import spam.blocker.ui.widgets.HtmlText
import spam.blocker.ui.widgets.PopupDialog
import spam.blocker.ui.widgets.ResIcon
import spam.blocker.ui.widgets.ResImage
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.ui.widgets.Section
import spam.blocker.ui.widgets.Str
import spam.blocker.ui.widgets.StrokeButton
import spam.blocker.ui.widgets.SwitchBox
import spam.blocker.util.Permission
import spam.blocker.util.PermissionWrapper
import spam.blocker.util.Util
import spam.blocker.util.Util.isDefaultSmsAppNotificationEnabled
import spam.blocker.util.spf

@Composable
fun GloballyEnabledSummaryIcons(
    mmsEnabled: Boolean
) {
    val C = G.palette
    ResImage(
        R.drawable.ic_call,
        if (G.callEnabled.value) C.teal200 else C.disabled,
        M.size(20.dp)
    )
    ResImage(
        R.drawable.ic_sms,
        if (G.smsEnabled.value) C.teal200 else C.disabled,
        M.size(20.dp)
    )
    if (G.smsEnabled.value) {
        ResImage(
            R.drawable.ic_mms,
            if (mmsEnabled) C.teal200 else C.disabled,
            M.size(20.dp)
        )
    }
}

@Composable
fun GloballyEnabled() {
    val ctx = LocalContext.current
    val C = G.palette
    val spfSections = spf.SettingSections(ctx)
    val spfGlobal = spf.Global(ctx)

    var collapsed by remember { mutableStateOf(spfGlobal.isCollapsed) }
    fun expand() {
        collapsed = false
        spfGlobal.isCollapsed = false
    }
    fun collapse() {
        collapsed = true
        spfGlobal.isCollapsed = true
    }
    fun toggleCollapse() {
        collapsed = !collapsed
        spfGlobal.isCollapsed = collapsed
    }
    fun checkMmsState(): Boolean {
        return G.smsEnabled.value
                && spfGlobal.isMmsEnabled
                && Permission.receiveMMS.isGranted
                && Permission.readSMS.isGranted
    }

    var mmsEnabled by remember { mutableStateOf(checkMmsState()) }

    val doubleSmsWarningTrigger = remember { mutableStateOf(false) }

    if (doubleSmsWarningTrigger.value) {
        PopupDialog(
            trigger = doubleSmsWarningTrigger,
            icon = { ResIcon(R.drawable.ic_warning, color = Color.Unspecified) },
            buttons = {
                StrokeButton(label = Str(R.string.dismiss), color = C.warning) {
                    spfGlobal.isDoubleSMSWarningDismissed = true
                    doubleSmsWarningTrigger.value = false
                }
                Spacer(modifier = M.width(10.dp))
                StrokeButton(label = Str(R.string.open_settings), color = C.teal200) {
                    doubleSmsWarningTrigger.value = false
                    Util.openDefaultSmsAppNotificationSetting(ctx)
                }
            },
        ) {
            HtmlText(Str(R.string.warning_double_sms))
        }
    }
    // Show warnings `onResume`
    // - double sms notification
    LifecycleResumeEffect(G.smsEnabled.value) {
        if (G.smsEnabled.value) {
            if (Build.VERSION.SDK_INT >= Def.ANDROID_13) {
                if (isDefaultSmsAppNotificationEnabled(ctx) && spfGlobal.isGloballyEnabled && spfGlobal.isSmsEnabled) {
                    if (!spfGlobal.isDoubleSMSWarningDismissed) {
                        doubleSmsWarningTrigger.value = true
                    }
                }
            }
        }
        onPauseOrDispose { }
    }

    Section(
        title = Str(R.string.dw_protection),
        horizontalPadding = 8,
        filled = true,
    ) {
        // Dwarpal: Protection card — one master switch, Calls / SMS as chips
        val setCall: (Boolean) -> Unit = { isTurningOn ->
            if (isTurningOn) {
                G.permissionChain.ask(
                    ctx,
                    listOf(PermissionWrapper(Permission.callScreening))
                ) { granted ->
                    if (granted) {
                        spfGlobal.isCallEnabled = true
                        G.callEnabled.value = true
                    }
                }
            } else {
                spfGlobal.isCallEnabled = false
                G.callEnabled.value = false
            }
        }
        val setSms: (Boolean) -> Unit = { isTurningOn ->
            if (isTurningOn) {
                G.permissionChain.ask(
                    ctx,
                    listOf(
                        PermissionWrapper(Permission.receiveSMS),
                        // isOptional because some might prefer "Optimized" than "Unrestricted"
                        PermissionWrapper(Permission.batteryUnRestricted, isOptional = true),
                    )
                ) { granted ->
                    if (granted) {
                        spfGlobal.isSmsEnabled = true
                        G.smsEnabled.value = true
                    }
                }
            } else {
                spfGlobal.isSmsEnabled = false
                G.smsEnabled.value = false
            }
        }
        val on = G.globallyEnabled.value
        Column {
            androidx.compose.foundation.layout.Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                modifier = M.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                androidx.compose.foundation.layout.Box(
                    contentAlignment = androidx.compose.ui.Alignment.Center,
                    modifier = M
                        .size(44.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background((if (on) C.success else C.disabled).copy(alpha = 0.16f))
                ) {
                    ResIcon(
                        iconId = R.drawable.ic_dwarpal_shield,
                        color = if (on) C.success else C.disabled,
                        modifier = M.size(24.dp),
                    )
                }
                Column(modifier = M.weight(1f).padding(start = 12.dp)) {
                    androidx.compose.material3.Text(
                        text = if (on) Str(R.string.dw_on) else Str(R.string.dw_paused),
                        fontSize = 17.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                    )
                    androidx.compose.material3.Text(
                        text = Str(R.string.help_screening_short),
                        fontSize = 13.sp,
                        color = C.textGrey,
                    )
                }
                SwitchBox(on) { enabled ->
                    spfGlobal.isGloballyEnabled = enabled
                    G.globallyEnabled.value = enabled
                }
            }
            AnimatedVisibleV(on) {
                Column {
                    RowVCenterSpaced(8, modifier = M.padding(top = 10.dp)) {
                        ProtectionChip(R.drawable.ic_call, Str(R.string.call), G.callEnabled.value) { setCall(!G.callEnabled.value) }
                        ProtectionChip(R.drawable.ic_sms, Str(R.string.sms), G.smsEnabled.value) { setSms(!G.smsEnabled.value) }
                    }
                    AnimatedVisibleV(G.smsEnabled.value) {
                        LabeledRow(
                            labelId = R.string.mms,
                            helpTooltip = Str(R.string.help_enable_for_mms),
                        ) {
                            SwitchBox(checked = mmsEnabled, onCheckedChange = { isTurningOn ->
                                if (isTurningOn) {
                                    G.permissionChain.ask(
                                        ctx,
                                        listOf(
                                            PermissionWrapper(Permission.receiveMMS),
                                            PermissionWrapper(Permission.readSMS),
                                            PermissionWrapper(Permission.batteryUnRestricted, isOptional = true),
                                        )
                                    ) { granted ->
                                        if (granted) {
                                            spfGlobal.isMmsEnabled = true
                                            mmsEnabled = checkMmsState()
                                        }
                                    }
                                } else {
                                    spfGlobal.isMmsEnabled = false
                                    mmsEnabled = checkMmsState()
                                }
                            })
                        }
                    }
                    if (G.smsEnabled.value) {
                        androidx.compose.material3.Text(
                            text = Str(R.string.dw_sms_notif_tip),
                            fontSize = 12.sp,
                            color = C.textGrey,
                            modifier = M.padding(top = 6.dp),
                        )
                    }
                }
            }
        }
    }

}

@Composable
fun GloballyEnabledSummary() {
    val ctx = LocalContext.current
    val C = G.palette
    val spf = spf.Global(ctx)
    G.globallyEnabled
    G.callEnabled
    G.smsEnabled

    val mmsEnabled = remember { spf.isMmsEnabled }
    if (G.globallyEnabled.value) {
        RowVCenterSpaced(4) {
            GreenDot()

            GloballyEnabledSummaryIcons(mmsEnabled)
        }
    } else {
        ResImage(
            R.drawable.ic_tile,
            C.disabled,
            M.size(20.dp)
        )
    }
}

// Dwarpal: pill-shaped toggle chip for Calls / SMS
@Composable
private fun ProtectionChip(iconId: Int, label: String, checked: Boolean, onClick: () -> Unit) {
    val C = G.palette
    val color = if (checked) C.teal200 else C.disabled
    RowVCenterSpaced(
        6,
        modifier = M
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
            .background(if (checked) color.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent)
            .border(1.dp, color.copy(alpha = if (checked) 0.0f else 0.6f), androidx.compose.foundation.shape.RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        ResIcon(iconId = iconId, color = color, modifier = M.size(18.dp))
        androidx.compose.material3.Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
            color = color,
        )
        if (checked) {
            ResIcon(iconId = R.drawable.ic_check_green, color = color, modifier = M.size(16.dp))
        }
    }
}
