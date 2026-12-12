package com.ys.clock.ui.alarm

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ys.clock.data.Alarm
import com.ys.clock.data.Formats
import com.ys.clock.data.Settings
import com.ys.clock.ui.DayChip
import com.ys.clock.ui.OneUiCard
import com.ys.clock.ui.OneUiSwitch
import com.ys.clock.ui.SectionTitle
import com.ys.clock.ui.SoftPill
import com.ys.clock.ui.common.NumericKeypad
import com.ys.clock.ui.common.TimeSegment
import com.ys.clock.ui.common.isLandscape
import com.ys.clock.ui.theme.LocalYsTokens
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

/**
 * Full-screen alarm editor, modelled on Samsung's alarm sheet: time on top,
 * keypad below, repeat chips and switches underneath.
 *
 * In landscape the sheet splits into two columns - time plus keypad on the
 * left, options on the right - because stacking them would push the keypad off
 * the bottom of a 360dp tall window.
 */
@Composable
fun AlarmEditor(
    initial: Alarm?,
    settings: Settings,
    onDismiss: () -> Unit,
    onSave: (Alarm) -> Unit,
    onDelete: (Alarm) -> Unit,
    embedded: Boolean = false,
) {
    val context = LocalContext.current
    val tokens = LocalYsTokens.current
    val is24 = remember(settings.timeFormat) {
        when (settings.timeFormat) {
            1 -> false
            2 -> true
            else -> android.text.format.DateFormat.is24HourFormat(context)
        }
    }
    // A fresh alarm starts at the current wall-clock time, like the stock editor.
    val now = remember { LocalTime.now() }
    val start = initial ?: Alarm(id = 0, hour = now.hour, minute = now.minute)

    // Every field is saveable so rotating the phone mid-edit keeps the draft.
    var hour by rememberSaveable { mutableIntStateOf(start.hour) }
    var minute by rememberSaveable { mutableIntStateOf(start.minute) }
    var hourBuf by rememberSaveable { mutableStateOf("%02d".format(start.hour)) }
    var minuteBuf by rememberSaveable { mutableStateOf("%02d".format(start.minute)) }
    var field by rememberSaveable { mutableIntStateOf(0) }
    var days by rememberSaveable { mutableIntStateOf(start.days) }
    var label by rememberSaveable { mutableStateOf(start.label) }
    var vibrate by rememberSaveable { mutableStateOf(start.vibrate) }
    var snooze by rememberSaveable { mutableStateOf(start.snooze) }
    var ramp by rememberSaveable { mutableStateOf(start.ramp) }
    var ringtone by rememberSaveable { mutableStateOf(start.ringtone) }
    var deleteAfterUse by rememberSaveable { mutableStateOf(start.deleteAfterUse) }
    var showSnoozePicker by rememberSaveable { mutableStateOf(false) }
    var snoozeMinutes by rememberSaveable {
        mutableIntStateOf(if (initial != null && initial.id != 0L) initial.snoozeMinutes else settings.snoozeMinutes)
    }

    val ringtoneLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            ringtone = uri?.toString()
        }
    }

    fun pickRingtone() {
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Alarm sound")
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(
                RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI,
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            )
            ringtone?.let { putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(it)) }
        }
        runCatching { ringtoneLauncher.launch(intent) }
    }

    val soundName = remember(ringtone) {
        val uri = ringtone?.let { Uri.parse(it) } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        runCatching { RingtoneManager.getRingtone(context, uri)?.getTitle(context) }.getOrNull() ?: "Default"
    }

    val landscape = isLandscape()
    val deleteAction: (() -> Unit)? = initial?.takeIf { it.id != 0L }?.let { alarm ->
        { onDelete(alarm) }
    }

    val onDigit: (Int) -> Unit = { d ->
        if (field == 0) {
            var next = (hourBuf.trimStart('0').ifEmpty { "" }) + d
            if (next.length > 2 || next.toIntOrNull()?.let { it > 23 } == true) next = d.toString()
            hourBuf = next
            hour = next.toInt()
            if (next.length == 2) field = 1
        } else {
            var next = (minuteBuf.trimStart('0').ifEmpty { "" }) + d
            if (next.length > 2 || next.toIntOrNull()?.let { it > 59 } == true) next = d.toString()
            minuteBuf = next
            minute = next.toInt()
        }
    }

    val onBackspace: () -> Unit = {
        if (field == 0) {
            hourBuf = hourBuf.dropLast(1).ifEmpty { "0" }
            hour = hourBuf.toInt()
        } else {
            minuteBuf = minuteBuf.dropLast(1).ifEmpty { "0" }
            minute = minuteBuf.toInt()
        }
    }

    val save: () -> Unit = {
        onSave(
            (initial ?: Alarm(id = 0, hour = hour, minute = minute)).copy(
                hour = hour,
                minute = minute,
                days = days,
                label = label.trim(),
                vibrate = vibrate,
                snooze = snooze,
                snoozeMinutes = snoozeMinutes,
                ramp = ramp,
                ringtone = ringtone,
                deleteAfterUse = deleteAfterUse,
                enabled = true,
            ),
        )
    }

    val body: @Composable () -> Unit = {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).clickable { onDismiss() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, "Cancel", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        "Save",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { save() }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }

                if (landscape) {
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp),
                        ) {
                            AlarmTimeBlock(
                                is24 = is24,
                                hour = hour,
                                minute = minute,
                                hourText = if (is24) hourBuf.padStart(2, '0') else Formats.hourLabel(hour, false).padStart(2, '0'),
                                minuteText = minuteBuf.padStart(2, '0'),
                                field = field,
                                compact = true,
                                onSelectField = { field = it },
                                onTogglePeriod = {
                                    if (hour < 12) hour += 12 else hour -= 12
                                    hourBuf = "%02d".format(hour)
                                },
                                onDigit = onDigit,
                                onBackspace = onBackspace,
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp),
                        ) {
                            AlarmOptionsBlock(
                                days = days,
                                onDays = { days = it },
                                label = label,
                                onLabel = { if (it.length <= 40) label = it },
                                soundName = soundName,
                                onPickSound = { pickRingtone() },
                                vibrate = vibrate,
                                onVibrate = { vibrate = it },
                                snooze = snooze,
                                onSnooze = { snooze = it },
                                snoozeMinutes = snoozeMinutes,
                                onPickSnooze = { showSnoozePicker = true },
                                ramp = ramp,
                                onRamp = { ramp = it },
                                deleteAfterUse = deleteAfterUse,
                                onDeleteAfterUse = { deleteAfterUse = it },
                                onDelete = deleteAction,
                            )
                            Spacer(Modifier.height(20.dp))
                        }
                    }
                } else {
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                    ) {
                        Spacer(Modifier.height(6.dp))
                        AlarmTimeBlock(
                            is24 = is24,
                            hour = hour,
                            minute = minute,
                            hourText = if (is24) hourBuf.padStart(2, '0') else Formats.hourLabel(hour, false).padStart(2, '0'),
                            minuteText = minuteBuf.padStart(2, '0'),
                            field = field,
                            compact = false,
                            onSelectField = { field = it },
                            onTogglePeriod = {
                                if (hour < 12) hour += 12 else hour -= 12
                                hourBuf = "%02d".format(hour)
                            },
                            onDigit = onDigit,
                            onBackspace = onBackspace,
                        )
                        Spacer(Modifier.height(22.dp))
                        AlarmOptionsBlock(
                            days = days,
                            onDays = { days = it },
                            label = label,
                            onLabel = { if (it.length <= 40) label = it },
                            soundName = soundName,
                            onPickSound = { pickRingtone() },
                            vibrate = vibrate,
                            onVibrate = { vibrate = it },
                            snooze = snooze,
                            onSnooze = { snooze = it },
                            snoozeMinutes = snoozeMinutes,
                            onPickSnooze = { showSnoozePicker = true },
                            ramp = ramp,
                            onRamp = { ramp = it },
                            deleteAfterUse = deleteAfterUse,
                            onDeleteAfterUse = { deleteAfterUse = it },
                            onDelete = deleteAction,
                        )
                        Spacer(Modifier.height(28.dp))
                    }
                }
            }
        }
    }
    if (embedded) body() else Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) { body() }

    if (showSnoozePicker) {
        val options = listOf(5, 10, 15, 20, 30)
        Dialog(onDismissRequest = { showSnoozePicker = false }) {
            OneUiCard {
                SectionTitle("Snooze length")
                options.forEach { minutes ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { snoozeMinutes = minutes; showSnoozePicker = false }
                            .padding(vertical = 12.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${Formats.snoozeLabel(minutes)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (minutes == snoozeMinutes) tokens.accent else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/** The big editable time plus the numeric keypad. */
@Composable
private fun AlarmTimeBlock(
    is24: Boolean,
    hour: Int,
    minute: Int,
    hourText: String,
    minuteText: String,
    field: Int,
    compact: Boolean,
    onSelectField: (Int) -> Unit,
    onTogglePeriod: () -> Unit,
    onDigit: (Int) -> Unit,
    onBackspace: () -> Unit,
) {
    val tokens = LocalYsTokens.current
    val digitSize = if (compact) 40 else 62

    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!is24) {
                Column(
                    Modifier.padding(end = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    listOf("AM", "PM").forEachIndexed { index, text ->
                        val active = (hour < 12) == (index == 0)
                        Text(
                            text,
                            fontSize = 15.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) tokens.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    val pm = index == 1
                                    if (pm != (hour >= 12)) onTogglePeriod()
                                }
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            TimeSegment(text = hourText, selected = field == 0, onClick = { onSelectField(0) }, fontSize = digitSize)
            Text(
                ":",
                fontSize = (digitSize * 0.87f).sp,
                fontWeight = FontWeight.Light,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            TimeSegment(text = minuteText, selected = field == 1, onClick = { onSelectField(1) }, fontSize = digitSize)
        }

        Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
        NumericKeypad(
            onDigit = onDigit,
            onBackspace = onBackspace,
            keyHeight = if (compact) 44.dp else 56.dp,
            keyFontSize = if (compact) 21 else 24,
            extraLabel = if (is24) null else if (hour < 12) "AM" else "PM",
            extraSelected = true,
            onExtra = onTogglePeriod,
        )
    }
}

/** Repeat, label, sound and the switches. */
@Composable
private fun AlarmOptionsBlock(
    days: Int,
    onDays: (Int) -> Unit,
    label: String,
    onLabel: (String) -> Unit,
    soundName: String,
    onPickSound: () -> Unit,
    vibrate: Boolean,
    onVibrate: (Boolean) -> Unit,
    snooze: Boolean,
    onSnooze: (Boolean) -> Unit,
    snoozeMinutes: Int,
    onPickSnooze: () -> Unit,
    ramp: Boolean,
    onRamp: (Boolean) -> Unit,
    deleteAfterUse: Boolean,
    onDeleteAfterUse: (Boolean) -> Unit,
    onDelete: (() -> Unit)?,
) {
    Column(Modifier.fillMaxWidth()) {
        OneUiCard(contentPadding = PaddingValues(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf(
                    DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                    DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY,
                ).forEach { day ->
                    val bit = 1 shl (day.value - 1)
                    DayChip(
                        letter = day.getDisplayName(TextStyle.NARROW, Locale.ENGLISH),
                        selected = (days and bit) != 0,
                        onClick = { onDays(if ((days and bit) != 0) days and bit.inv() else days or bit) },
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoftPill("Once", { onDays(0) })
                SoftPill("Weekdays", { onDays(0b0011111) })
                SoftPill("Every day", { onDays(0b1111111) })
            }
        }

        Spacer(Modifier.height(14.dp))

        OneUiCard(contentPadding = PaddingValues(0.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Label",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(96.dp),
                )
                BasicTextField(
                    value = label,
                    onValueChange = onLabel,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterEnd) {
                            if (label.isEmpty()) {
                                Text(
                                    "Alarm",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                )
                            }
                            inner()
                        }
                    },
                )
            }
            com.ys.clock.ui.HairlineDivider(startPadding = 16)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onPickSound() }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Sound",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(96.dp),
                )
                Text(
                    soundName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End,
                    maxLines = 1,
                )
            }
            com.ys.clock.ui.HairlineDivider(startPadding = 16)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Vibration",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                OneUiSwitch(vibrate, onVibrate)
            }
            com.ys.clock.ui.HairlineDivider(startPadding = 16)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Snooze",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (snooze) {
                        Text(
                            "Snooze for ${Formats.snoozeLabel(snoozeMinutes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable { onPickSnooze() },
                        )
                    }
                }
                OneUiSwitch(snooze, onSnooze)
            }
            com.ys.clock.ui.HairlineDivider(startPadding = 16)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Gradually increase volume",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "Starts quietly, gets louder",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OneUiSwitch(ramp, onRamp)
            }
            com.ys.clock.ui.HairlineDivider(startPadding = 16)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Delete after ringing",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                OneUiSwitch(deleteAfterUse, onDeleteAfterUse)
            }
        }

        if (onDelete != null) {
            Spacer(Modifier.height(18.dp))
            Text(
                "Delete alarm",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.10f))
                    .clickable { onDelete() }
                    .padding(vertical = 15.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}
