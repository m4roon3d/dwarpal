package spam.blocker.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import spam.blocker.G
import spam.blocker.R
import spam.blocker.ui.M
import spam.blocker.ui.widgets.FabWrapper
import spam.blocker.ui.widgets.GreyText
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.ui.widgets.SearchBox
import spam.blocker.ui.widgets.Str
import spam.blocker.util.LockedDebouncer
import spam.blocker.util.TimeUtils.FreshnessColor
import spam.blocker.util.spf

object HistoryOptions {
    val showHistoryIndicator : MutableState<Boolean> = mutableStateOf(false)
    val showHistoryGeoLocation : MutableState<Boolean> = mutableStateOf(false)
    val showHistoryCarrier : MutableState<Boolean> = mutableStateOf(false)
    val forceShowSIM : MutableState<Boolean> = mutableStateOf(false)
    val showHistoryPassed : MutableState<Boolean> = mutableStateOf(false)
    val showHistoryBlocked : MutableState<Boolean> = mutableStateOf(false)
    val showHistoryTimeColor : MutableState<Boolean> = mutableStateOf(false)
    val historyTimeColors : SnapshotStateList<FreshnessColor> = mutableStateListOf()
}

@Composable
fun HistoryScreen(
    vm: HistoryViewModel,
) {
    val ctx = LocalContext.current

    BackHandler(enabled = vm.multiSelect.value) {
        vm.clearSelection()
    }

    // Load history options
    LaunchedEffect(true) {
        val spf = spf.HistoryOptions(ctx)
        HistoryOptions.apply {
            showHistoryIndicator.value = spf.showIndicator
            showHistoryGeoLocation.value = spf.showGeoLocation
            showHistoryCarrier.value = spf.showCarrier
            forceShowSIM.value = spf.forceShowSim
            // these two are loaded at startup for calculating the unread count on bottom bar
//            showHistoryPassed.value = spf.showPassed
//            showHistoryBlocked.value = spf.showBlocked
            showHistoryTimeColor.value = spf.showTimeColor
            historyTimeColors.apply {
                clear()
                addAll(spf.loadTimeColors())
            }
        }
    }

    // Hide FAB on scrolling to the last item
    val listState = rememberLazyListState()
    val fabVisible by remember {
        derivedStateOf {
            val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val lastItemIndex = listState.layoutInfo.totalItemsCount - 1
            lastVisibleIndex < lastItemIndex || listState.firstVisibleItemIndex == 0
        }
    }

    FabWrapper(
        fabRow = { positionModifier ->
            // Dwarpal: FABs only for multi-select actions; normal actions live in the header
            if (vm.multiSelect.value) {
                HistoryFabs(
                    visible = fabVisible,
                    vm = vm,
                    modifier = positionModifier,
                )
            }
        }
    ) {
        Column(modifier = M.padding(8.dp, 8.dp, 8.dp, 2.dp)) {
            if (!vm.multiSelect.value) {
                DwarpalHeader {
                    HistoryFabs(visible = true, vm = vm, modifier = M, inHeader = true)
                }
            }
            if (vm.multiSelect.value) {
                GreyText(
                    text = Str(R.string.history_selected_count).format(vm.selectedIds.size),
                    modifier = M.padding(8.dp)
                )
            } else {
                // Use a Debouncer here as there could be LOTS of history records.
                val debouncer = remember { LockedDebouncer() }
                SearchBox(vm.searchEnabled, vm.filter) {
                    debouncer.debounce {
                        vm.reload(ctx)
                    }
                }
            }
            if (vm.records.isEmpty() && vm.filter.value.isEmpty()) {
                HistoryEmptyState(isCall = vm.forType == spam.blocker.def.Def.ForNumber)
            } else {
                HistoryList(
                    lazyState = listState,
                    vm = vm,
                )
            }
        }
    }
}


// ---- Dwarpal additions ----

@Composable
private fun DwarpalHeader(actions: @Composable () -> Unit) {
    val C = G.palette
    val on = G.globallyEnabled.value
    val call = on && G.callEnabled.value
    val sms = on && G.smsEnabled.value
    val status = when {
        !on -> Str(R.string.dw_paused)
        call && sms -> Str(R.string.dw_protecting).format(Str(R.string.dw_calls_and_sms))
        call -> Str(R.string.dw_protecting).format(Str(R.string.dw_calls))
        sms -> Str(R.string.dw_protecting).format(Str(R.string.dw_sms))
        else -> Str(R.string.dw_nothing_on)
    }
    val ok = call || sms
    androidx.compose.foundation.layout.Row(
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        modifier = M.fillMaxWidth().padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 12.dp)
    ) {
        Column(modifier = M.weight(1f)) {
            Text(
                text = Str(R.string.app_name),
                fontSize = 26.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
            )
            RowVCenterSpaced(6, modifier = M.padding(top = 2.dp)) {
                androidx.compose.foundation.layout.Box(
                    modifier = M
                        .size(8.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(if (ok) C.success else C.warning)
                )
                Text(text = status, fontSize = 14.sp, color = C.textGrey)
            }
        }
        RowVCenterSpaced(8) { actions() }
    }
}

@Composable
private fun HistoryEmptyState(isCall: Boolean) {
    val C = G.palette
    Column(
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        modifier = M.fillMaxSize().padding(horizontal = 40.dp).padding(bottom = 80.dp)
    ) {
        androidx.compose.foundation.layout.Box(
            contentAlignment = androidx.compose.ui.Alignment.Center,
            modifier = M
                .size(96.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(C.infoBlue.copy(alpha = 0.12f))
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_dwarpal_shield),
                contentDescription = null,
                tint = C.infoBlue,
                modifier = M.size(48.dp),
            )
        }
        Text(
            text = Str(if (isCall) R.string.dw_empty_calls_title else R.string.dw_empty_sms_title),
            fontSize = 19.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
            modifier = M.padding(top = 20.dp),
        )
        Text(
            text = Str(R.string.dw_empty_body),
            fontSize = 14.sp,
            color = C.textGrey,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = M.padding(top = 8.dp),
        )
    }
}
