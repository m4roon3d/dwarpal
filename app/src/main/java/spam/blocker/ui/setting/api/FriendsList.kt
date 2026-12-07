package spam.blocker.ui.setting.api

// Dwarpal: "Friends' list" — a shared blocklist on your own Cloudflare Worker (see /server).
// One setup adds three things:
//   1. a Report API, so reporting a call sends the number to the shared list
//   2. an Instant Query API, so an incoming call is looked up on the list
//   3. a nightly bot that downloads the whole list into the spam database

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import spam.blocker.G
import spam.blocker.R
import spam.blocker.db.Bot
import spam.blocker.db.ImportDbReason
import spam.blocker.db.QueryApi
import spam.blocker.db.ReportApi
import spam.blocker.service.bot.CategoryConfig
import spam.blocker.service.bot.Daily
import spam.blocker.service.bot.FilterSpamResult
import spam.blocker.service.bot.HTTP_POST
import spam.blocker.service.bot.HttpRequest
import spam.blocker.service.bot.ImportToSpamDB
import spam.blocker.service.bot.InterceptCall
import spam.blocker.service.bot.ParseCSV
import spam.blocker.service.bot.ParseQueryResult
import spam.blocker.service.bot.Schedule
import spam.blocker.service.bot.Time
import spam.blocker.ui.history.tagFraud
import spam.blocker.ui.history.tagOther
import spam.blocker.ui.history.tagPromotional
import spam.blocker.ui.history.tagReminder
import spam.blocker.ui.history.tagSurvey
import spam.blocker.ui.history.tagValid
import spam.blocker.ui.setting.bot.addBotToDB
import spam.blocker.ui.widgets.GreyText
import spam.blocker.ui.widgets.PopupDialog
import spam.blocker.ui.widgets.Str
import spam.blocker.ui.widgets.StrInputBox
import spam.blocker.ui.widgets.StrokeButton
import spam.blocker.util.spf
import java.util.UUID

object FriendsList {
    private const val KEY_URL = "dw_friends_url"
    private const val KEY_GROUP = "dw_friends_group_key"
    private const val KEY_DEVICE = "dw_device_id"

    fun savedUrl(ctx: Context) = spf.SharedPref(ctx).prefs.getString(KEY_URL, "") ?: ""
    fun savedKey(ctx: Context) = spf.SharedPref(ctx).prefs.getString(KEY_GROUP, "") ?: ""

    private fun deviceId(ctx: Context): String {
        val prefs = spf.SharedPref(ctx).prefs
        prefs.getString(KEY_DEVICE, null)?.let { return it }
        val id = UUID.randomUUID().toString().replace("-", "")
        prefs.edit().putString(KEY_DEVICE, id).apply()
        return id
    }

    fun addAll(ctx: Context, rawUrl: String, groupKey: String) {
        val url = rawUrl.trim().trimEnd('/')
        val key = groupKey.trim()
        spf.SharedPref(ctx).prefs.edit()
            .putString(KEY_URL, url)
            .putString(KEY_GROUP, key)
            .apply()

        val header = "X-Group-Key: $key\nX-Device: ${deviceId(ctx)}"
        val name = ctx.getString(R.string.dw_friends_list)

        // 1. Report
        addApiToDB(
            ctx, G.apiReportVM, ReportApi(
                desc = name,
                enabled = true,
                actions = listOf(
                    InterceptCall(numberFilter = ".*"),
                    CategoryConfig(
                        map = mapOf(
                            tagValid to "valid",
                            tagOther to "spam",
                            tagSurvey to "survey",
                            tagPromotional to "promotional",
                            tagReminder to "reminder",
                            tagFraud to "fraud",
                        )
                    ),
                    HttpRequest(
                        url = "$url/report",
                        header = "$header\nContent-Type: application/json",
                        method = HTTP_POST,
                        body = """{"number": "{cc}{domestic}", "category": "{category}"}""",
                    ),
                )
            )
        )

        // 2. Instant lookup of incoming calls
        addApiToDB(
            ctx, G.apiQueryVM, QueryApi(
                desc = name,
                enabled = true,
                actions = listOf(
                    InterceptCall(numberFilter = ".*"),
                    HttpRequest(
                        url = "$url/check?number={cc}{domestic}",
                        header = header,
                    ),
                    ParseQueryResult(
                        negativeSig = "\"spam\":true",
                        categorySig = "\"category\":\"(.+?)\"",
                    ),
                    FilterSpamResult(),
                    ImportToSpamDB(importReason = ImportDbReason.ByAPI),
                )
            )
        )

        // 3. Nightly download of the whole list into the spam database
        addBotToDB(
            ctx, Bot(
                desc = name,
                trigger = Schedule(schedule = Daily(Time(hour = 3, min = 30))),
                actions = listOf(
                    HttpRequest(url = "$url/list.csv", header = header),
                    ParseCSV(),
                    ImportToSpamDB(importReason = ImportDbReason.ByAPI),
                )
            )
        )

        // Numbers from the list only block calls when the spam database is on.
        spf.SpamDB(ctx).isEnabled = true
    }
}

class FriendsListSetupDialog : ApiSetupDialog() {
    @Composable
    override fun Compose(trigger: MutableState<Boolean>) {
        val ctx = LocalContext.current
        var url by remember { mutableStateOf(FriendsList.savedUrl(ctx).ifEmpty { "https://" }) }
        var key by remember { mutableStateOf(FriendsList.savedKey(ctx)) }
        val valid = url.startsWith("https://") && url.length > 12 && key.length >= 8

        PopupDialog(
            trigger = trigger,
            buttons = {
                StrokeButton(
                    Str(R.string.save),
                    color = if (valid) G.palette.teal200 else G.palette.disabled,
                ) {
                    if (valid) {
                        FriendsList.addAll(ctx, url, key)
                        trigger.value = false
                    }
                }
            }
        ) {
            Column {
                GreyText(Str(R.string.dw_friends_setup_desc))
                StrInputBox(
                    text = url,
                    label = { Text(Str(R.string.dw_friends_url)) },
                    singleLine = true,
                    onValueChange = { url = it.trim() },
                )
                StrInputBox(
                    text = key,
                    label = { Text(Str(R.string.dw_friends_key)) },
                    singleLine = true,
                    onValueChange = { key = it.trim() },
                )
            }
        }
    }
}
