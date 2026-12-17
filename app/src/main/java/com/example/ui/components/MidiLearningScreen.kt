package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.learning.CcBinding
import com.example.learning.CcTargetParam
import com.example.learning.ChordVerdict
import com.example.learning.MidiLearnSubTab
import com.example.learning.MidiLearningMissions
import com.example.learning.MidiLearningUiState
import com.example.learning.MidiMission
import com.example.learning.MissionDifficulty
import com.example.learning.TimingVerdict
import com.example.midi.MidiMessageParser
import com.example.midi.MidiStatus
import com.example.rhythm.DrumPadCatalog
import com.example.rhythm.PadVisualState
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCoral
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LedLime
import com.example.ui.theme.LedViolet
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun MidiLearningScreen(
    learnState: MidiLearningUiState,
    midiStatus: MidiStatus,
    padStates: Map<Int, PadVisualState>,
    learningPadIndex: Int?,
    onSelectSubTab: (MidiLearnSubTab) -> Unit,
    onOpenMidiSheet: () -> Unit,
    onPadDown: (Int) -> Unit,
    onStartCcLearn: (CcTargetParam?) -> Unit,
    onAdjustBindingCcNumber: (CcTargetParam, Int) -> Unit,
    onSetCcParamValue: (CcTargetParam, Int) -> Unit,
    onResetCcMappings: () -> Unit,
    onSelectDifficulty: (MissionDifficulty) -> Unit,
    onSelectMission: (MidiMission) -> Unit,
    onToggleMissionRunning: () -> Unit,
    onNextMission: () -> Unit,
    onAdjustMissionBpm: (Int) -> Unit,
    onToggleMissionMetronome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val missionGuidePadStates = remember(
        padStates,
        learnState.activeSubTab,
        learnState.evaluation.nextExpectedPads,
        learnState.evaluation.isCompleted
    ) {
        if (learnState.activeSubTab == MidiLearnSubTab.MISSIONS && !learnState.evaluation.isCompleted) {
            padStates.mapValues { (padIdx, state) ->
                state.copy(isUpcomingCue = padIdx in learnState.evaluation.nextExpectedPads)
            }
        } else {
            padStates
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Sub-tab switcher + MIDI settings pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioPanel)
                    .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MidiLearnSubTab.entries.forEach { tab ->
                    val selected = tab == learnState.activeSubTab
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) LedCyan else StudioElevated)
                            .clickable { onSelectSubTab(tab) }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag("midi_learn_subtab_${tab.name.lowercase()}"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) StudioObsidian else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val connected = midiStatus.devices.any { it.isConnected }
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (connected) LedCyan.copy(alpha = 0.14f) else StudioElevated)
                    .border(1.dp, if (connected) LedCyan else StudioBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenMidiSheet)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("midi_learn_open_midi_sheet"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Usb,
                    contentDescription = "USB MIDI 기기 연결 설정",
                    tint = if (connected) LedCyan else LedAmber,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "MIDI 연결",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        }

        if (learnState.activeSubTab == MidiLearnSubTab.EXPLORER) {
            Column(
                modifier = Modifier
                    .weight(0.62f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MidiNoteExplorerCard(learnState = learnState, midiStatus = midiStatus)
                CcKnobExplorerCard(
                    learnState = learnState,
                    onStartCcLearn = onStartCcLearn,
                    onAdjustBindingCcNumber = onAdjustBindingCcNumber,
                    onSetCcParamValue = onSetCcParamValue,
                    onTestDrumSound = { onPadDown(0); onPadDown(2) },
                    onResetCcMappings = onResetCcMappings
                )
            }

            DrumPadGrid(
                padStates = padStates,
                learningPadIndex = learningPadIndex,
                onPadDown = onPadDown,
                compact = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.38f)
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(0.60f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MissionSelectorSection(
                    selectedDifficulty = learnState.selectedDifficulty,
                    selectedMission = learnState.selectedMission,
                    completedMissionIds = learnState.completedMissionIds,
                    onSelectDifficulty = onSelectDifficulty,
                    onSelectMission = onSelectMission
                )

                MissionLiveJudgeCard(
                    learnState = learnState,
                    onToggleMissionRunning = onToggleMissionRunning,
                    onNextMission = onNextMission,
                    onAdjustMissionBpm = onAdjustMissionBpm,
                    onToggleMissionMetronome = onToggleMissionMetronome
                )
            }

            DrumPadGrid(
                padStates = missionGuidePadStates,
                learningPadIndex = learningPadIndex,
                onPadDown = onPadDown,
                compact = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.40f)
            )
        }
    }
}

@Composable
private fun MidiNoteExplorerCard(
    learnState: MidiLearningUiState,
    midiStatus: MidiStatus
) {
    val event = learnState.lastNoteEvent
    val velocityFraction = ((event?.velocity ?: 0) / 127f).coerceIn(0f, 1f)
    val connectedDevice = midiStatus.devices.firstOrNull { it.isConnected }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioPanel)
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
            .padding(12.dp)
            .testTag("midi_explorer_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = "MIDI 탐험",
                    tint = LedCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "MIDI 탐험 (패드 신호 모니터)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
            Text(
                text = connectedDevice?.name ?: "터치 / USB 대기",
                style = MaterialTheme.typography.labelSmall,
                color = if (connectedDevice != null) LedLime else TextSecondary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExplorerStatBox(
                label = "노트 번호",
                value = if (event != null) "${event.note} (${MidiMessageParser.noteName(event.note)})" else "--",
                accent = LedAmber,
                modifier = Modifier.weight(1f)
            )
            ExplorerStatBox(
                label = "벨로시티 (세기)",
                value = if (event != null) "${event.velocity} / 127" else "--",
                accent = LedCyan,
                modifier = Modifier.weight(1f)
            )
            ExplorerStatBox(
                label = "채널",
                value = if (event != null) "CH ${event.channel + 1}" else "--",
                accent = LedLime,
                modifier = Modifier.weight(0.8f)
            )
        }

        LinearProgressIndicator(
            progress = { velocityFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = LedCyan,
            trackColor = StudioElevated
        )

        val lastPadSpec = learnState.lastPadIndex?.let { DrumPadCatalog.pads.getOrNull(it) }
        val padHint = lastPadSpec?.let {
            "마지막 입력 패드: ${it.column + 1}열 ${it.padNumber}번 (${it.shortName} · ${it.colorName})"
        } ?: "컨트롤러 패드 또는 아래 화면 패드를 눌러 신호와 소리를 확인하세요."
        Text(
            text = padHint,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (lastPadSpec != null) FontWeight.Bold else FontWeight.Normal,
            color = lastPadSpec?.accentColor ?: TextSecondary
        )
    }
}

@Composable
private fun ExplorerStatBox(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(StudioElevated)
            .border(1.dp, StudioBorder, RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CcKnobExplorerCard(
    learnState: MidiLearningUiState,
    onStartCcLearn: (CcTargetParam?) -> Unit,
    onAdjustBindingCcNumber: (CcTargetParam, Int) -> Unit,
    onSetCcParamValue: (CcTargetParam, Int) -> Unit,
    onTestDrumSound: () -> Unit,
    onResetCcMappings: () -> Unit
) {
    val lastCc = learnState.lastCcEvent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioPanel)
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
            .padding(12.dp)
            .testTag("cc_knob_explorer_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = "노브 CC 탐험",
                    tint = LedAmber,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "노브(CC) 탐험 및 사운드 실시간 매핑",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioElevated)
                    .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                    .clickable(onClick = onResetCcMappings)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("cc_reset_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "CC 매핑 초기화",
                    tint = TextSecondary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "초기화",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        // Live CC Telemetry Box
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(StudioElevated)
                .border(
                    1.dp,
                    if (lastCc != null) LedLime.copy(alpha = 0.7f) else StudioBorder,
                    RoundedCornerShape(9.dp)
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (lastCc != null) {
                        "감지된 노브: CC #${lastCc.controller} · 값 ${lastCc.value} (CH ${lastCc.channel + 1})"
                    } else {
                        "MIDI 노브를 돌리면 CC 번호와 값(0~127)이 표시됩니다"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (lastCc != null) LedLime else TextSecondary
                )
                if (learnState.detectedCcValues.isNotEmpty()) {
                    val summary = learnState.detectedCcValues.entries
                        .sortedBy { it.key }
                        .joinToString("  ") { "CC${it.key}=${it.value}" }
                    Text(
                        text = "최근 노브 CC 목록: $summary",
                        style = MaterialTheme.typography.labelSmall,
                        color = LedCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Mapped Audio Parameters
        CcTargetParam.entries.forEach { param ->
            val binding = learnState.ccBindings[param] ?: CcBinding(param)
            CcParamMappingRow(
                binding = binding,
                isLearning = learnState.learningCcParam == param,
                onToggleLearn = { onStartCcLearn(param) },
                onAdjustCc = { delta -> onAdjustBindingCcNumber(param, delta) },
                onValueChange = { value -> onSetCcParamValue(param, value) }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(9.dp))
                .background(LedAmber.copy(alpha = 0.16f))
                .border(1.dp, LedAmber, RoundedCornerShape(9.dp))
                .clickable(onClick = onTestDrumSound)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("cc_test_sound_button"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.VolumeUp,
                contentDescription = "드럼 소리 테스트",
                tint = LedAmber,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "드럼 소리 테스트 (볼륨·피치·필터 변화 들어보기)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = LedAmber
            )
        }
    }
}

@Composable
private fun CcParamMappingRow(
    binding: CcBinding,
    isLearning: Boolean,
    onToggleLearn: () -> Unit,
    onAdjustCc: (Int) -> Unit,
    onValueChange: (Int) -> Unit
) {
    val param = binding.param
    val formattedValue = when (param) {
        CcTargetParam.MASTER_VOLUME -> "${(binding.value / 127f * 100f).roundToInt()}%"
        CcTargetParam.DRUM_PITCH -> {
            val st = ((binding.value - 64) / 63.0) * 12.0
            val sign = if (st >= 0) "+" else ""
            "$sign${"%.1f".format(st)} 반음"
        }
        CcTargetParam.FILTER_BRIGHTNESS -> "${(binding.value / 127f * 100f).roundToInt()}%"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(StudioElevated)
            .border(
                1.dp,
                if (isLearning) LedAmber else StudioBorder,
                RoundedCornerShape(9.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${param.label} ($formattedValue)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = param.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { onAdjustCc(-1) },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(StudioPanel)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "${param.label} CC 번호 감소",
                        tint = TextPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Text(
                    text = "CC #${binding.ccNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = LedCyan
                )

                IconButton(
                    onClick = { onAdjustCc(1) },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(StudioPanel)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "${param.label} CC 번호 증가",
                        tint = TextPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isLearning) LedAmber else StudioPanel)
                        .border(1.dp, if (isLearning) LedAmber else LedCyan.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleLearn)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("cc_learn_${param.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isLearning) "돌리는 중…" else "노브 학습",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isLearning) StudioObsidian else LedCyan
                    )
                }
            }
        }

        Slider(
            value = binding.value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = 0f..127f,
            colors = SliderDefaults.colors(
                thumbColor = LedAmber,
                activeTrackColor = LedAmber,
                inactiveTrackColor = StudioPanel
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .testTag("cc_slider_${param.name.lowercase()}")
        )
    }
}

@Composable
private fun MissionSelectorSection(
    selectedDifficulty: MissionDifficulty,
    selectedMission: MidiMission,
    completedMissionIds: Set<String>,
    onSelectDifficulty: (MissionDifficulty) -> Unit,
    onSelectMission: (MidiMission) -> Unit
) {
    val tierMissions = MidiLearningMissions.byDifficulty(selectedDifficulty)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Difficulty tier tabs (초급 10 / 중급 10 / 고급 10)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MissionDifficulty.entries.forEach { tier ->
                val list = MidiLearningMissions.byDifficulty(tier)
                val doneCount = list.count { it.id in completedMissionIds }
                val selected = tier == selectedDifficulty
                val accent = when (tier) {
                    MissionDifficulty.BEGINNER -> LedLime
                    MissionDifficulty.INTERMEDIATE -> LedCyan
                    MissionDifficulty.ADVANCED -> LedViolet
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) accent.copy(alpha = 0.18f) else StudioPanel)
                        .border(1.dp, if (selected) accent else StudioBorder, RoundedCornerShape(9.dp))
                        .clickable { onSelectDifficulty(tier) }
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                        .testTag("mission_tier_${tier.name.lowercase()}"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${tier.label} ($doneCount/${list.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) accent else TextSecondary
                    )
                }
            }
        }

        // Scrollable 10 missions in tier
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tierMissions.forEach { mission ->
                val isSelected = mission.id == selectedMission.id
                val isDone = mission.id in completedMissionIds
                Column(
                    modifier = Modifier
                        .width(155.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) LedCyan.copy(alpha = 0.16f) else StudioPanel)
                        .border(
                            1.dp,
                            when {
                                isSelected -> LedCyan
                                isDone -> LedLime.copy(alpha = 0.6f)
                                else -> StudioBorder
                            },
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectMission(mission) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("mission_card_${mission.id}"),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${mission.difficulty.label} #${mission.numberInTier}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) LedCyan else LedAmber
                        )
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "완료된 미션",
                                tint = LedLime,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = mission.title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun MissionLiveJudgeCard(
    learnState: MidiLearningUiState,
    onToggleMissionRunning: () -> Unit,
    onNextMission: () -> Unit,
    onAdjustMissionBpm: (Int) -> Unit,
    onToggleMissionMetronome: () -> Unit
) {
    val mission = learnState.selectedMission
    val eval = learnState.evaluation
    val progress = (eval.completedSteps.toFloat() / eval.targetRepetitions.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioPanel)
            .border(
                1.dp,
                when {
                    eval.isCompleted -> LedLime
                    eval.isRunning -> LedCyan
                    else -> StudioBorder
                },
                RoundedCornerShape(12.dp)
            )
            .padding(12.dp)
            .testTag("mission_live_judge_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Title & description
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${mission.difficulty.label} 미션 ${mission.numberInTier} · ${mission.title}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = mission.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = LedAmber
                )
            }
            Text(
                text = "${eval.completedSteps} / ${eval.targetRepetitions}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (eval.isCompleted) LedLime else LedCyan
            )
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = if (eval.isCompleted) LedLime else LedAmber,
            trackColor = StudioElevated
        )

        // Timing verdict & Simultaneous chord status chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val timingColor = when (eval.timingVerdict) {
                TimingVerdict.ACCURATE -> LedLime
                TimingVerdict.SLIGHTLY_FAST -> LedCyan
                TimingVerdict.SLIGHTLY_SLOW -> LedAmber
                null -> TextMuted
            }
            val timingText = if (eval.timingVerdict != null) {
                val delta = eval.lastDeltaMs?.let { if (it >= 0) "+${it}ms" else "${it}ms" } ?: ""
                "박자: ${eval.timingVerdict.label} $delta"
            } else {
                "박자: 대기 중"
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioElevated)
                    .border(1.dp, timingColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    text = timingText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = timingColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (eval.chordVerdict != ChordVerdict.NONE) {
                val chordColor = when (eval.chordVerdict) {
                    ChordVerdict.SUCCESS -> LedLime
                    ChordVerdict.TOO_SLOW -> LedCoral
                    ChordVerdict.INCOMPLETE -> LedAmber
                    ChordVerdict.NONE -> TextMuted
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioElevated)
                        .border(1.dp, chordColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = eval.chordVerdict.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = chordColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Text(
            text = eval.statusDetail,
            style = MaterialTheme.typography.bodySmall,
            color = if (eval.isCompleted) LedLime else TextSecondary
        )

        // Controls: Start/Stop + Metronome BPM + Next Mission
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (eval.isRunning) LedCoral else LedAmber)
                    .clickable(onClick = onToggleMissionRunning)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("mission_start_stop_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (eval.isRunning) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = if (eval.isRunning) "미션 정지" else "미션 시작",
                    tint = StudioObsidian,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (eval.isRunning) "정지" else if (eval.isCompleted) "다시 도전" else "시작",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = StudioObsidian
                )
            }

            // Metronome BPM & Beat LEDs
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { onAdjustMissionBpm(-5) },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(StudioElevated)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "미션 BPM 감소",
                        tint = TextPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${learnState.missionBpm} BPM",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (b in 0..3) {
                            val active = eval.isRunning && learnState.currentBeatInBar == b
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            active && b == 0 -> LedAmber
                                            active -> LedCyan
                                            else -> StudioBorder
                                        }
                                    )
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { onAdjustMissionBpm(5) },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(StudioElevated)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "미션 BPM 증가",
                        tint = TextPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }

                IconButton(
                    onClick = onToggleMissionMetronome,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            if (learnState.isMetronomeEnabled) LedCyan.copy(alpha = 0.16f) else StudioElevated
                        )
                ) {
                    Icon(
                        imageVector = if (learnState.isMetronomeEnabled) {
                            Icons.Filled.NotificationsActive
                        } else {
                            Icons.Filled.NotificationsOff
                        },
                        contentDescription = "메트로놈 클릭 켜기/끄기",
                        tint = if (learnState.isMetronomeEnabled) LedCyan else TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(9.dp))
                    .background(StudioElevated)
                    .border(1.dp, StudioBorder, RoundedCornerShape(9.dp))
                    .clickable(onClick = onNextMission)
                    .padding(horizontal = 9.dp, vertical = 8.dp)
                    .testTag("mission_next_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "다음",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "다음 미션",
                    tint = LedCyan,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
