package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsVolleyball
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.PlayerPosition
import com.example.ui.theme.VolleyTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PulseCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  containerColor: Color = VolleyTheme.colors.cardBackground,
  borderColor: Color = VolleyTheme.colors.borderSubtle,
  content: @Composable ColumnScope.() -> Unit,
) {
  Surface(
    modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    shape = RoundedCornerShape(18.dp),
    color = containerColor,
    border = BorderStroke(1.dp, borderColor),
    tonalElevation = 2.dp,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      content = content,
    )
  }
}

@Composable
fun KpiMetricTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  icon: ImageVector? = null,
  accentColor: Color = MaterialTheme.colorScheme.primary,
) {
  PulseCard(modifier = modifier) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = VolleyTheme.colors.textMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = accentColor,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    if (!subtitle.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = accentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun SectionHeader(
  title: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onBackground,
    )
    if (actionLabel != null && onAction != null) {
      TextButton(onClick = onAction) {
        Text(
          text = actionLabel,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
fun EmptyStateBanner(
  title: String,
  message: String,
  modifier: Modifier = Modifier,
  icon: ImageVector = Icons.Default.SportsVolleyball,
  actionLabel: String? = null,
  actionTestTag: String? = null,
  onAction: (() -> Unit)? = null,
) {
  PulseCard(modifier = modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier
          .size(52.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(28.dp),
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = VolleyTheme.colors.textMuted,
        textAlign = TextAlign.Center,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(modifier = Modifier.height(14.dp))
        Button(
          onClick = onAction,
          modifier = if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier,
        ) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
fun PlayerAvatar(
  jerseyNumber: Int,
  photoUri: String?,
  positionCode: String,
  size: Dp = 48.dp,
  isLibero: Boolean = positionCode == PlayerPosition.LIBERO.name,
  isCaptain: Boolean = false,
) {
  val ringColor = when {
    isLibero -> VolleyTheme.colors.warning
    isCaptain -> VolleyTheme.colors.info
    else -> MaterialTheme.colorScheme.primary
  }
  Box(
    modifier = Modifier
      .size(size)
      .clip(CircleShape)
      .background(ringColor.copy(alpha = 0.18f))
      .border(2.dp, ringColor, CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    if (!photoUri.isNullOrBlank()) {
      AsyncImage(
        model = Uri.parse(photoUri),
        contentDescription = "Jugador #$jerseyNumber",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(size)
          .clip(CircleShape),
      )
    } else {
      Text(
        text = "#$jerseyNumber",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = ringColor,
      )
    }
  }
}

@Composable
fun StatusPill(
  text: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = color.copy(alpha = 0.16f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = color,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      maxLines = 1,
    )
  }
}

data class BarChartEntry(
  val label: String,
  val value: Float,
  val displayValue: String,
  val color: Color,
)

@Composable
fun HorizontalBarChart(
  entries: List<BarChartEntry>,
  maxValue: Float,
  modifier: Modifier = Modifier,
) {
  val safeMax = maxValue.coerceAtLeast(1f)
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    entries.forEach { entry ->
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = entry.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = entry.displayValue,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = entry.color,
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        val trackColor = VolleyTheme.colors.borderSubtle.copy(alpha = 0.45f)
        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(10.dp),
        ) {
          drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(8f, 8f),
          )
          val ratio = (entry.value.coerceAtLeast(0f) / safeMax).coerceIn(0f, 1f)
          if (ratio > 0f) {
            drawRoundRect(
              color = entry.color,
              topLeft = Offset.Zero,
              size = Size(size.width * ratio, size.height),
              cornerRadius = CornerRadius(8f, 8f),
            )
          }
        }
      }
    }
  }
}

data class LineChartPoint(
  val label: String,
  val value: Float,
)

@Composable
fun TrendLineChart(
  points: List<LineChartPoint>,
  lineColor: Color,
  modifier: Modifier = Modifier,
) {
  if (points.isEmpty()) return
  val gridColor = VolleyTheme.colors.borderSubtle.copy(alpha = 0.4f)
  Column(modifier = modifier.fillMaxWidth()) {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(130.dp)
        .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
      val maxVal = (points.maxOfOrNull { it.value } ?: 100f).coerceAtLeast(10f)
      val minVal = (points.minOfOrNull { it.value } ?: 0f).coerceAtMost(0f)
      val span = (maxVal - minVal).coerceAtLeast(1f)

      // Horizontal reference lines
      listOf(0f, 0.5f, 1f).forEach { frac ->
        val y = size.height * frac
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
      }

      if (points.size == 1) {
        val y = size.height - ((points[0].value - minVal) / span) * size.height
        drawCircle(lineColor, radius = 8f, center = Offset(size.width / 2f, y))
      } else {
        val path = Path()
        val coords = points.mapIndexed { idx, pt ->
          val x = idx.toFloat() / (points.size - 1) * size.width
          val y = size.height - ((pt.value - minVal) / span) * size.height
          Offset(x, y)
        }
        coords.forEachIndexed { idx, offset ->
          if (idx == 0) path.moveTo(offset.x, offset.y) else path.lineTo(offset.x, offset.y)
        }
        drawPath(
          path = path,
          color = lineColor,
          style = Stroke(width = 5f, cap = StrokeCap.Round),
        )
        coords.forEach { offset ->
          drawCircle(lineColor, radius = 7f, center = offset)
          drawCircle(Color.White, radius = 3f, center = offset)
        }
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      points.take(6).forEach { pt ->
        Text(
          text = pt.label,
          style = MaterialTheme.typography.labelSmall,
          color = VolleyTheme.colors.textMuted,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
fun ConfirmDeleteDialog(
  title: String,
  message: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = { Text(message) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.testTag("confirm_delete_button"),
      ) {
        Text("Eliminar")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancelar")
      }
    },
  )
}

fun formatMatchDate(millis: Long): String {
  return SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(millis))
}

fun formatElapsedTime(seconds: Long): String {
  val mins = seconds / 60
  val secs = seconds % 60
  return String.format(Locale.US, "%02d:%02d", mins, secs)
}
