package app.scalebration.brew

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.scalebration.MainButton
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
                    ShotButton(
                        stage = ShotStage.of(shot),
                        canContinue = shot.savedId != null && isTypedWeightValid,
                        onStart = viewModel::start,
                        onStop = viewModel::stop,
                        onTakeWeight = viewModel::takeWeight,
                        onNext = { shot.savedId?.let(onNext) },
                    )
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
            ShotPanel(
                shot,
                brew.doseGrams,
                seconds = elapsedSeconds(shot),
                grams = if (shot.isFinished) shot.finalGrams else scale.weightGrams,
            )
            if (!isWeightMissing) {
                BrewChart(
                    points = shot.curve,
                    stopMs = if (phase == TimerPhase.STOPPED) shot.timer.elapsedNs(0) / 1_000_000 else null,
                    targetGrams = brew.targetGrams,
                    alertGrams = viewModel.alertGrams(brew),
                    height = 200.dp,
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

/** One button for all stages, so that it changes its shape and colour instead of being replaced. */
@Composable
private fun ShotButton(
    stage: ShotStage,
    canContinue: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onTakeWeight: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    MainButton(
        label = when (stage) {
            ShotStage.WAITING -> R.string.timer_start
            ShotStage.RUNNING -> R.string.timer_stop
            ShotStage.SETTLING -> R.string.take_weight
            ShotStage.FINISHED -> R.string.next
        },
        onClick = when (stage) {
            ShotStage.WAITING -> onStart
            ShotStage.RUNNING -> onStop
            ShotStage.SETTLING -> onTakeWeight
            ShotStage.FINISHED -> onNext
        },
        isEnabled = stage != ShotStage.FINISHED || canContinue,
        height = if (stage == ShotStage.WAITING || stage == ShotStage.RUNNING) 88.dp else 64.dp,
        corner = when (stage) {
            ShotStage.WAITING -> 44.dp
            ShotStage.RUNNING -> 28.dp
            else -> 32.dp
        },
        color = when (stage) {
            ShotStage.RUNNING -> colors.tertiary
            // Less prominent, because the app usually does this by itself.
            ShotStage.SETTLING -> colors.primaryContainer
            else -> colors.primary
        },
        icon = when (stage) {
            ShotStage.WAITING -> R.drawable.ic_play
            ShotStage.RUNNING -> R.drawable.ic_stop
            else -> null
        },
    )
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
