package app.scalebration

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val OuterCorner = 20.dp
private val InnerCorner = 4.dp

/** Between the rows of a group. */
val GroupGap = 2.dp

/** Rows that belong together, each with [groupRow]: rounded outside, with thin gaps in between. */
@Composable
fun Group(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxWidth().clip(RoundedCornerShape(OuterCorner)),
    verticalArrangement = Arrangement.spacedBy(GroupGap),
    content = content,
)

/** The background of a row in a group. A lazy list has no [Group] and gives each row its [groupShape]. */
@Composable
fun Modifier.groupRow(
    shape: Shape = RoundedCornerShape(InnerCorner),
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
): Modifier = fillMaxWidth().clip(shape).background(color)

fun groupShape(index: Int, count: Int): Shape {
    val top = if (index == 0) OuterCorner else InnerCorner
    val bottom = if (index == count - 1) OuterCorner else InnerCorner
    return RoundedCornerShape(top, top, bottom, bottom)
}

/** The space around a lazy list of grouped rows, in addition to [padding]. */
fun groupPadding(padding: PaddingValues = PaddingValues()) = PaddingValues(
    start = padding.calculateStartPadding(LayoutDirection.Ltr) + 16.dp,
    end = padding.calculateEndPadding(LayoutDirection.Ltr) + 16.dp,
    top = padding.calculateTopPadding() + 4.dp,
    bottom = padding.calculateBottomPadding() + 16.dp,
)
