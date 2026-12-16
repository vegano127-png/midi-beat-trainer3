package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.midi.MidiLedMode
import com.example.midi.MidiMessageParser
import com.example.midi.MidiStatus
import com.example.midi.PadLedColor
import com.example.rhythm.DrumPadCatalog
import com.example.rhythm.MidiMapPreset
import com.example.rhythm.PadVisualState
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCoral
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LedLime
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MidiDeviceSheet(
    midiStatus: MidiStatus,
    selectedPreset: MidiMapPreset,
    padStates: Map<Int, PadVisualState>,
    learningPadIndex: Int?,
    isHardwareLedEnabled: Boolean,
    ledMode: MidiLedMode,
    ledChannel: Int,
    testLedPadIndex: Int,
    testLedColor: PadLedColor,
    onSelectPreset: (MidiMapPreset) -> Unit,
    onStartMidiLearn: (Int) -> Unit,
    onToggleHardwareLed: () -> Unit,
    onSelectLedMode: (MidiLedMode) -> Unit,
    onAdjustLedChannel: (Int) -> Unit,
    onSelectTestLedPad: (Int) -> Unit,
    onSelectTestLedColor: (PadLedColor) -> Unit,
    onSendTestLed: () -> Unit,
    onClearAllLeds: () -> Unit,
    onRefreshDevices: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioPanel,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioElevated)
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("midi_sheet_back_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_to_trainer),
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.action_back),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.midi_sheet_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.midi_sheet_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onRefreshDevices,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioElevated)
                        .testTag("refresh_midi_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh_midi),
                        tint = LedCyan
                    )
                }
            }

            // Connected USB MIDI Devices (Input + Output Ports)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioObsidian)
                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.midi_devices_header),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )

                if (midiStatus.devices.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Usb,
                            contentDescription = null,
                            tint = TextMuted
                        )
                        Text(
                            text = stringResource(R.string.midi_no_devices_detail),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                } else {
                    midiStatus.devices.forEach { device ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(if (device.isConnected) LedLime else LedAmber)
                                )
                                Column {
                                    Text(
                                        text = device.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    val mfg = device.manufacturer.ifBlank { "USB MIDI 컨트롤러" }
                                    Text(
                                        text = "$mfg · 입력:${device.outputPortCount} 출력:${device.inputPortCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            Text(
                                text = when {
                                    device.isConnected && device.isOutputReady -> "입력 + LED"
                                    device.isConnected -> "입력 전용"
                                    else -> "감지됨"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (device.isOutputReady) LedCyan else LedLime
                            )
                        }
                    }
                }

                midiStatus.errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = LedCoral
                    )
                }

                // Live MIDI IN Monitor
                val last = midiStatus.lastNoteEvent
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioElevated)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "최근 MIDI 입력",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = if (last != null) {
                            "CH ${last.channel + 1} · 노트 ${last.note} (${MidiMessageParser.noteName(last.note)}) · 세기 ${last.velocity}"
                        } else {
                            "MIDI 노트 입력 대기 중…"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (last != null) LedCyan else TextMuted
                    )
                }

                // Live MIDI OUT LED Monitor
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioElevated)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "최근 LED 출력",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = midiStatus.lastLedSentSummary ?: "아직 전송된 LED 패킷이 없습니다",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (midiStatus.lastLedSentSummary != null) LedAmber else TextMuted
                    )
                }
            }

            // JP-1 RGB Pad LED Output Controls & Single-Pad Color Test
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioObsidian)
                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.midi_led_header),
                            style = MaterialTheme.typography.labelMedium,
                            color = LedAmber
                        )
                        Text(
                            text = stringResource(R.string.midi_led_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = isHardwareLedEnabled,
                        onCheckedChange = { onToggleHardwareLed() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StudioObsidian,
                            checkedTrackColor = LedAmber
                        ),
                        modifier = Modifier.testTag("hardware_led_switch")
                    )
                }

                // LED Protocol Mode
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MidiLedMode.entries.forEach { mode ->
                        val selected = mode == ledMode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) LedCyan.copy(alpha = 0.16f) else StudioElevated)
                                .border(
                                    1.dp,
                                    if (selected) LedCyan else StudioBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onSelectLedMode(mode) }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("led_mode_${mode.name}")
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) LedCyan else TextPrimary
                            )
                        }
                    }
                }

                // LED Channel Stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.label_led_channel),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { onAdjustLedChannel(-1) },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioElevated)
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "채널 감소", tint = TextPrimary)
                        }
                        Text(
                            text = "채널 ${ledChannel + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                        IconButton(
                            onClick = { onAdjustLedChannel(1) },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioElevated)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "채널 증가", tint = TextPrimary)
                        }
                    }
                }

                // Single Pad LED Color Test
                Text(
                    text = stringResource(R.string.midi_led_test_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )

                // Pick target pad (P1..P16 compact strip)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (padIdx in 0 until 16) {
                        val padSpec = DrumPadCatalog.pads[padIdx]
                        val selected = padIdx == testLedPadIndex
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) padSpec.accentColor.copy(alpha = 0.24f) else StudioElevated)
                                .border(1.dp, if (selected) padSpec.accentColor else StudioBorder, RoundedCornerShape(6.dp))
                                .clickable { onSelectTestLedPad(padIdx) }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                .testTag("test_led_pad_$padIdx"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(padSpec.accentColor)
                            )
                            Text(
                                text = padSpec.padCode,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) padSpec.accentColor else TextPrimary
                            )
                        }
                    }
                }

                // Pick LED Color (16 pad colors + OFF)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (listOf(PadLedColor.OFF) + PadLedColor.palette16).forEach { color ->
                        val selected = color == testLedColor
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) Color(color.previewHex).copy(alpha = 0.22f) else StudioElevated)
                                .border(
                                    1.dp,
                                    if (selected) Color(color.previewHex) else StudioBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onSelectTestLedColor(color) }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                .testTag("test_led_color_${color.name}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(Color(color.previewHex))
                            )
                            Text(
                                text = color.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(LedAmber)
                            .clickable(onClick = onSendTestLed)
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("send_test_led_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = null,
                            tint = StudioObsidian,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "  ${stringResource(R.string.action_send_test_led)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioObsidian
                        )
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioElevated)
                            .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                            .clickable(onClick = onClearAllLeds)
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("clear_all_leds_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.action_all_leds_off),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Preset Note Banks
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.midi_preset_header),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MidiMapPreset.entries.forEach { preset ->
                        val selected = preset == selectedPreset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) LedAmber.copy(alpha = 0.18f) else StudioElevated)
                                .border(
                                    1.dp,
                                    if (selected) LedAmber else StudioBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onSelectPreset(preset) }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("midi_preset_${preset.name}")
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) LedAmber else TextPrimary
                            )
                        }
                    }
                }
            }

            // Per-Pad MIDI Learn
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.midi_learn_header),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Text(
                    text = stringResource(R.string.midi_learn_instruction),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )

                val rows = DrumPadCatalog.displayGridOrder.chunked(4)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEach { rowPads ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowPads.forEach { pad ->
                                val state = padStates[pad.index]
                                val assigned = state?.assignedMidiNote ?: pad.defaultMidiNote
                                val isLearning = learningPadIndex == pad.index
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isLearning) LedAmber.copy(alpha = 0.2f) else pad.accentColor.copy(alpha = 0.12f))
                                        .border(
                                            1.dp,
                                            if (isLearning) LedAmber else pad.accentColor.copy(alpha = 0.65f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { onStartMidiLearn(pad.index) }
                                        .padding(vertical = 8.dp, horizontal = 6.dp)
                                        .testTag("midi_learn_pad_${pad.index}"),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "${pad.padCode}·${pad.shortName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isLearning) LedAmber else pad.accentColor
                                    )
                                    Text(
                                        text = if (isLearning) "입력 대기" else "노트 $assigned",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isLearning) LedAmber else TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Explicit Back to Main Screen button at bottom
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioElevated)
                    .border(1.dp, LedCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("midi_sheet_done_button"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = LedCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "  ${stringResource(R.string.action_back_to_main)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
            }
        }
    }
}
