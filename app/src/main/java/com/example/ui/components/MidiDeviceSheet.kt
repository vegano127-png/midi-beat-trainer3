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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.learning.KnobFunction
import com.example.learning.KnobMappingSlot
import com.example.midi.MidiControlChangeEvent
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
    knobMappings: List<KnobMappingSlot>,
    learningKnobIndex: Int?,
    lastCcEvent: MidiControlChangeEvent?,
    onSelectPreset: (MidiMapPreset) -> Unit,
    onStartMidiLearn: (Int) -> Unit,
    onToggleHardwareLed: () -> Unit,
    onSelectLedMode: (MidiLedMode) -> Unit,
    onAdjustLedChannel: (Int) -> Unit,
    onSelectTestLedPad: (Int) -> Unit,
    onSelectTestLedColor: (PadLedColor) -> Unit,
    onSendTestLed: () -> Unit,
    onTestAllPadColors: () -> Unit,
    onClearAllLeds: () -> Unit,
    onStartKnobLearn: (Int) -> Unit,
    onAdjustKnobCc: (Int, Int) -> Unit,
    onSelectKnobFunction: (Int, KnobFunction) -> Unit,
    onSetKnobValue: (Int, Int) -> Unit,
    onResetKnobMappings: () -> Unit,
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

                // 16-Pad 1:1 Color Sync Test ("패드 색상 테스트")
                var didTriggerAllColorTest by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioElevated)
                        .border(1.dp, LedCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.desc_test_all_pad_colors),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(LedCyan)
                            .clickable {
                                didTriggerAllColorTest = true
                                onTestAllPadColors()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("test_all_pad_colors_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = null,
                            tint = StudioObsidian,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "  ${stringResource(R.string.action_test_all_pad_colors)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = StudioObsidian
                        )
                    }
                    if (didTriggerAllColorTest) {
                        val hasOutput = midiStatus.devices.any { it.isConnected && it.isOutputReady }
                        Text(
                            text = if (hasOutput) {
                                "16개 패드 색상을 JP-1 LED와 화면에 1:1로 점등했습니다."
                            } else {
                                "화면 패드에 16색을 점등했습니다. JP-1을 연결하면 LED도 같은 색으로 켜집니다."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = LedLime
                        )
                    }
                }

                // Single Pad LED Color Test
                Text(
                    text = stringResource(R.string.midi_led_test_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )

                // Pick target pad (4x4 grid matching JP-1 layout: 4/3/2/1 bottom-to-top)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DrumPadCatalog.displayGridOrder.chunked(4).forEach { rowPads ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowPads.forEach { padSpec ->
                                val padIdx = padSpec.index
                                val selected = padIdx == testLedPadIndex
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (selected) padSpec.accentColor.copy(alpha = 0.24f) else StudioElevated)
                                        .border(1.dp, if (selected) padSpec.accentColor else StudioBorder, RoundedCornerShape(6.dp))
                                        .clickable { onSelectTestLedPad(padIdx) }
                                        .padding(horizontal = 6.dp, vertical = 5.dp)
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
                                        text = "${padSpec.padNumber}·${padSpec.shortName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        color = if (selected) padSpec.accentColor else TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // Pick LED Color (16 pad colors + OFF)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val orderedColors = listOf(PadLedColor.OFF) +
                        DrumPadCatalog.displayGridOrder.map { PadLedColor.forPad(it.index) }
                    orderedColors.forEach { color ->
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

            // 8-Knob CC Mapping Section (JP-1)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioObsidian)
                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = LedCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "노브 매핑 (JP-1 노브 8개)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = LedCyan
                            )
                            Text(
                                text = "각 노브의 CC 번호와 제어할 기능을 선택하고 실시간 수치를 확인하세요",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioElevated)
                            .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                            .clickable(onClick = onResetKnobMappings)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("midi_knob_reset_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "초기화",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }

                // Live detected CC monitor for knobs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioElevated)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "최근 노브(CC) 감지",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = if (lastCcEvent != null) {
                            "CC #${lastCcEvent.controller} · 값 ${lastCcEvent.value}/127"
                        } else {
                            "JP-1 노브를 돌리면 자동 인식됩니다"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (lastCcEvent != null) LedLime else TextMuted
                    )
                }

                knobMappings.forEach { slot ->
                    KnobMappingCard(
                        slot = slot,
                        isLearning = learningKnobIndex == slot.knobIndex,
                        onStartLearn = { onStartKnobLearn(slot.knobIndex) },
                        onAdjustCc = { delta -> onAdjustKnobCc(slot.knobIndex, delta) },
                        onSelectFunction = { fn -> onSelectKnobFunction(slot.knobIndex, fn) },
                        onValueChange = { value -> onSetKnobValue(slot.knobIndex, value) }
                    )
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
                                        text = "${pad.padNumber}·${pad.shortName}",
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

@Composable
private fun KnobMappingCard(
    slot: KnobMappingSlot,
    isLearning: Boolean,
    onStartLearn: () -> Unit,
    onAdjustCc: (Int) -> Unit,
    onSelectFunction: (KnobFunction) -> Unit,
    onValueChange: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val isActive = slot.function != KnobFunction.NONE
    val formattedValue = slot.function.formatValue(slot.lastValue)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StudioElevated)
            .border(
                1.dp,
                when {
                    isLearning -> LedAmber
                    isActive -> LedCyan.copy(alpha = 0.35f)
                    else -> StudioBorder
                },
                RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: Knob label + live value readout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = slot.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isLearning) LedAmber else TextPrimary
            )
            Text(
                text = "$formattedValue  (${slot.lastValue}/127)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isActive) LedLime else TextMuted
            )
        }

        // Row 2: Function selector dropdown + CC number stepper + CC Learn button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Function picker dropdown
            Box(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioObsidian)
                        .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                        .clickable { expanded = true }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("midi_knob_function_${slot.knobIndex}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = slot.function.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isActive) LedCyan else TextSecondary,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = "${slot.label} 기능 선택",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.background(StudioPanel)
                ) {
                    KnobFunction.entries.forEach { fn ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = fn.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (fn == slot.function) FontWeight.Bold else FontWeight.Normal,
                                        color = if (fn == slot.function) LedCyan else TextPrimary
                                    )
                                    Text(
                                        text = fn.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            },
                            onClick = {
                                expanded = false
                                onSelectFunction(fn)
                            }
                        )
                    }
                }
            }

            // CC Number stepper: [- ] CC #XX [ +]
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = { onAdjustCc(-1) },
                    modifier = Modifier.testTag("midi_knob_cc_dec_${slot.knobIndex}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(StudioObsidian)
                            .border(1.dp, StudioBorder, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "${slot.label} CC 번호 감소",
                            tint = TextPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Text(
                    text = "CC #${slot.ccNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                IconButton(
                    onClick = { onAdjustCc(1) },
                    modifier = Modifier.testTag("midi_knob_cc_inc_${slot.knobIndex}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(StudioObsidian)
                            .border(1.dp, StudioBorder, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "${slot.label} CC 번호 증가",
                            tint = TextPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // CC Learn button
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isLearning) LedAmber.copy(alpha = 0.22f) else StudioObsidian)
                    .border(
                        1.dp,
                        if (isLearning) LedAmber else StudioBorder,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable(onClick = onStartLearn)
                    .padding(horizontal = 9.dp, vertical = 8.dp)
                    .testTag("midi_knob_learn_${slot.knobIndex}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isLearning) "돌리는 중…" else "CC 학습",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isLearning) LedAmber else TextPrimary
                )
            }
        }

        // Row 3: Live value slider (both reflects physical knob rotation and allows manual touch control)
        Slider(
            value = slot.lastValue.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = 0f..127f,
            colors = SliderDefaults.colors(
                thumbColor = if (isActive) LedCyan else TextMuted,
                activeTrackColor = if (isActive) LedCyan else TextMuted,
                inactiveTrackColor = StudioObsidian
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("midi_knob_slider_${slot.knobIndex}")
        )
    }
}

