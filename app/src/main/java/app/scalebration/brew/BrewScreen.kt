package app.scalebration.brew

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.scalebration.R
import app.scalebration.ScaleBar
import app.scalebration.SubScreen
import app.scalebration.data.Brew
import app.scalebration.entries.NumberField
import app.scalebration.entries.parseNumber
import app.scalebration.message
import app.scalebration.timer.TimerPhase

/** The second step of a brew: the timer and the weight. */
@Composable
fun BrewScreen(
    viewModel: BrewViewModel,
    brew: Brew,
    title: String,
    onClose: () -> Unit,
    onDiscarded: () -> Unit,
    onNext: (Long) -> Unit,
) {
    val shot by viewModel.shot.collectAsStateWithLifecycle()
    val recording by viewModel.recording.collectAsStateWithLifecycle()
    val scale by viewModel.scale.state.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val phase = shot.timer.phase

    var question by rememberSaveable { mutableStateOf<Question?>(null) }
    val leave = { if (phase == TimerPhase.RUNNING) question = Question.LEAVE else onClose() }
    // Before the shot, back returns to the preparation, which is right below this screen.
    BackHandler(enabled = phase != TimerPhase.LISTENING, onBack = leave)
    question?.let {
        QuestionDialog(it, onDismiss = { question = null }) {
            question = null
            if (it == Question.LEAVE) {
                onClose()
            } else {
                viewModel.discard()
                onDiscarded()
            }
        }
    }

    // Kept apart from the shot, so that typing "3" and "36" doesn't lose the comma in between.
    var typedWeight by rememberSaveable(shot.timer.startNs) { mutableStateOf("") }
    val isWeightMissing = shot.isFinished && (shot.curve.isEmpty() || typedWeight.isNotEmpty())
    val isTypedWeightValid = typedWeight.isBlank() || (parseNumber(typedWeight) ?: 0.0) > 0

    SubScreen(
        title = title,
        onBack = leave,
        icon = R.drawable.ic_close,
        iconLabel = R.string.close,
        actions = {
            if (phase != TimerPhase.LISTENING) {
                TextButton(
                    onClick = { question = Question.DISCARD },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.discard)) }
            }
        },
        bottomBar = {
            Column {
                Column(
                    Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when {
                        phase == TimerPhase.LISTENING -> BigButton(R.string.timer_start, viewModel::start)
                        phase == TimerPhase.RUNNING -> BigButton(R.string.timer_stop, viewModel::stop)
                        !shot.isFinished -> FilledTonalButton(
                            viewModel::takeWeight,
                            Modifier.fillMaxWidth().heightIn(min = 72.dp),
                        ) { ButtonText(R.string.take_weight) }
                        else -> BigButton(
                            R.string.next,
                            onClick = { shot.savedId?.let(onNext) },
                            isEnabled = shot.savedId != null && isTypedWeightValid,
                        )
                    }
                    if (shot.timer.canResume) {
                        OutlinedButton(viewModel::resume, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                            Text(stringResource(R.string.timer_resume), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                ScaleBar(scale, settings.usesScale, showWeight = false, viewModel::connectScale, viewModel.scale::tare)
            }
        },
    ) { insets ->
        Column(
            Modifier
                .padding(insets)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth()) {
                BigValue(R.string.time, elapsedSeconds(shot), "s", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                BigValue(
                    R.string.weight,
                    if (shot.isFinished) shot.finalGrams else scale.weightGrams,
                    "g",
                    MaterialTheme.colorScheme.tertiary,
                    Modifier.weight(1f),
                )
            }
            Status(shot, brew)
            if (!isWeightMissing) {
                BrewChart(
                    points = shot.curve,
                    stopMs = if (phase == TimerPhase.STOPPED) shot.timer.elapsedNs(0) / 1_000_000 else null,
                    targetGrams = brew.targetGrams,
                    alertGrams = viewModel.alertGrams(brew),
                )
            }
            if (isWeightMissing) {
                NumberField(
                    R.string.enter_weight,
                    "g",
                    typedWeight,
                    isTypedWeightValid,
                    R.string.target_error,
                ) {
                    typedWeight = it
                    viewModel.enterWeight(parseNumber(it))
                }
            }
            recording.error?.let { Text(stringResource(it.message), color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun elapsedSeconds(shot: ShotState): Double {
    val nowNs by produceState(SystemClock.elapsedRealtimeNanos(), shot.timer.phase) {
        while (shot.timer.phase == TimerPhase.RUNNING) {
            withFrameNanos { }
            value = SystemClock.elapsedRealtimeNanos()
        }
    }
    return shot.timer.elapsedNs(nowNs) / 1e9
}

@Composable
private fun BigValue(@StringRes label: Int, value: Double?, unit: String, color: Color, modifier: Modifier) {
    Column(modifier) {
        Text(stringResource(label), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            buildAnnotatedString {
                append(if (value != null) formatTenths(value) else stringResource(R.string.no_value))
                if (value != null) withStyle(SpanStyle(fontSize = 22.sp)) { append(" $unit") }
            },
            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
            fontSize = 54.sp,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun Status(shot: ShotState, brew: Brew) {
    val colors = MaterialTheme.colorScheme
    val timer = shot.timer
    val (title, hint, color) = when {
        timer.phase == TimerPhase.LISTENING -> Triple(R.string.shot_waiting, R.string.shot_waiting_hint, colors.outline)
        timer.phase == TimerPhase.RUNNING -> Triple(
            R.string.shot_running,
            if (timer.stopsAutomatically) R.string.shot_running_hint else R.string.shot_running_manual_hint,
            colors.tertiary,
        )
        !shot.isFinished -> Triple(R.string.shot_settling, R.string.shot_settling_hint, colors.tertiary)
        else -> Triple(
            R.string.shot_finished,
            if (timer.canResume) R.string.shot_resume_hint else R.string.shot_saved_hint,
            colors.primary,
        )
    }
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).background(color, CircleShape))
            val ratio = shot.finalGrams?.takeIf { shot.isFinished }?.let { " · ${formatRatio(it / brew.doseGrams)}" }
            Text(stringResource(title) + ratio.orEmpty(), style = MaterialTheme.typography.titleMedium)
        }
        Text(stringResource(hint), minLines = 2, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun BigButton(@StringRes label: Int, onClick: () -> Unit, isEnabled: Boolean = true) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 72.dp), isEnabled) { ButtonText(label) }
}

@Composable
private fun ButtonText(@StringRes label: Int) {
    Text(stringResource(label), style = MaterialTheme.typography.headlineSmall)
}

private enum class Question(@param:StringRes val title: Int, @param:StringRes val text: Int, @param:StringRes val yes: Int) {
    LEAVE(R.string.leave_title, R.string.leave_text, R.string.leave_confirm),
    DISCARD(R.string.discard_title, R.string.delete_text, R.string.discard),
}

@Composable
private fun QuestionDialog(question: Question, onDismiss: () -> Unit, onYes: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(question.title)) },
        text = { Text(stringResource(question.text)) },
        confirmButton = { TextButton(onYes) { Text(stringResource(question.yes)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
