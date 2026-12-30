package app.scalebration.brew

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import app.scalebration.R
import app.scalebration.timer.TimerPhase

/** What the brew screen shows, each with its own colours and shape to tell them apart from a distance. */
enum class ShotStage {
    WAITING,
    RUNNING,
    SETTLING,
    FINISHED,
    ;

    companion object {
        fun of(shot: ShotState): ShotStage = when {
            shot.timer.phase == TimerPhase.LISTENING -> WAITING
            shot.timer.phase == TimerPhase.RUNNING -> RUNNING
            !shot.isFinished -> SETTLING
            else -> FINISHED
        }
    }
}

/** How a stage looks. The badge is the shape with the icon. */
private class StageLook(
    val background: Color,
    val content: Color,
    val badge: Color,
    val icon: Color,
    val badgeShape: RoundedPolygon,
    @param:DrawableRes val badgeIcon: Int,
    val corner: Dp,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun look(stage: ShotStage): StageLook {
    val colors = MaterialTheme.colorScheme
    return when (stage) {
        ShotStage.WAITING -> StageLook(
            colors.surfaceContainerHigh, colors.onSurface, colors.onSurfaceVariant, colors.surface,
            MaterialShapes.Circle, R.drawable.ic_waiting, 28.dp,
        )
        ShotStage.RUNNING -> StageLook(
            colors.primary, colors.onPrimary, colors.onPrimary, colors.primary,
            MaterialShapes.Cookie9Sided, R.drawable.ic_play, 48.dp,
        )
        ShotStage.SETTLING -> StageLook(
            colors.tertiaryContainer, colors.onTertiaryContainer, colors.tertiary, colors.onTertiary,
            MaterialShapes.Pentagon, R.drawable.ic_down, 48.dp,
        )
        ShotStage.FINISHED -> StageLook(
            colors.primaryContainer, colors.onPrimaryContainer, colors.primary, colors.onPrimary,
            MaterialShapes.Clover4Leaf, R.drawable.ic_check, 28.dp,
        )
    }
}

/** The stage of the shot with its time and weight, large enough to read from a distance. */
@Composable
fun ShotPanel(shot: ShotState, doseGrams: Double, seconds: Double, grams: Double?) {
    val stage = ShotStage.of(shot)
    val look = look(stage)
    val motion = MaterialTheme.motionScheme
    val background by animateColorAsState(look.background, motion.defaultEffectsSpec(), label = "background")
    val content by animateColorAsState(look.content, motion.defaultEffectsSpec(), label = "content")
    val corner by animateDpAsState(look.corner, motion.defaultSpatialSpec(), label = "corner")
    Surface(Modifier.fillMaxWidth(), RoundedCornerShape(corner), background, content) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp)) {
            Row(
                Modifier.padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Badge(look)
                Column {
                    val ratio = shot.finalGrams?.takeIf { shot.isFinished }?.let { " · ${formatRatio(it / doseGrams)}" }
                    Text(
                        stringResource(title(stage)) + ratio.orEmpty(),
                        style = MaterialTheme.typography.titleLargeEmphasized,
                    )
                    Text(stringResource(hint(shot, stage)), style = MaterialTheme.typography.bodyMedium, minLines = 2)
                }
            }
            BigValue(R.string.time, seconds, "s")
            BigValue(R.string.weight, grams, "g")
        }
    }
}

@StringRes
private fun title(stage: ShotStage): Int = when (stage) {
    ShotStage.WAITING -> R.string.shot_waiting
    ShotStage.RUNNING -> R.string.shot_running
    ShotStage.SETTLING -> R.string.shot_settling
    ShotStage.FINISHED -> R.string.shot_finished
}

@StringRes
private fun hint(shot: ShotState, stage: ShotStage): Int = when (stage) {
    ShotStage.WAITING -> R.string.shot_waiting_hint
    ShotStage.RUNNING ->
        if (shot.timer.stopsAutomatically) R.string.shot_running_hint else R.string.shot_running_manual_hint
    ShotStage.SETTLING -> R.string.shot_settling_hint
    ShotStage.FINISHED -> if (shot.timer.canResume) R.string.shot_resume_hint else R.string.shot_saved_hint
}

@Composable
private fun BigValue(@StringRes label: Int, value: Double?, unit: String) {
    // Already huge, so it doesn't grow with the font size of the phone, which would cut it off.
    val (size, unitSize) = with(LocalDensity.current) { 80.dp.toSp() to 28.dp.toSp() }
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(
            stringResource(label),
            Modifier.weight(1f).alignByBaseline(),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
        )
        Text(
            buildAnnotatedString {
                append(if (value != null) formatTenths(value) else stringResource(R.string.no_value))
                if (value != null) withStyle(SpanStyle(fontSize = unitSize)) { append(" $unit") }
            },
            Modifier.alignByBaseline(),
            style = MaterialTheme.typography.displayLargeEmphasized.copy(
                fontSize = size,
                lineHeight = size,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Morphs from the shape of one stage to that of the next. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Badge(look: StageLook) {
    val shape = look.badgeShape
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    var morph by remember { mutableStateOf(shape to shape) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(shape) {
        if (shape == morph.second) return@LaunchedEffect
        progress.snapTo(0f)
        morph = morph.second to shape
        progress.animateTo(1f, spec)
    }
    val shapes = remember(morph) { Morph(morph.first, morph.second) }
    Box(
        Modifier.size(56.dp).drawBehind {
            // The shapes are one pixel large.
            val path = shapes.toPath(progress.value)
            path.transform(Matrix().apply { scale(size.width, size.height) })
            drawPath(path, look.badge)
        },
        contentAlignment = Alignment.Center,
    ) { Icon(painterResource(look.badgeIcon), contentDescription = null, Modifier.size(26.dp), look.icon) }
}
