package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsVolleyball
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.local.PlayerEntity
import com.example.domain.logic.CourtActionResult
import com.example.domain.logic.CourtPositionsController
import com.example.domain.logic.CourtState
import com.example.domain.model.CourtZone
import com.example.domain.model.NormalizedPoint
import com.example.domain.model.PlayerPosition
import com.example.ui.theme.CourtAttackZone
import com.example.ui.theme.CourtLine
import com.example.ui.theme.CourtNet
import com.example.ui.theme.CourtWoodDark
import com.example.ui.theme.CourtWoodInner
import com.example.ui.theme.VolleyTheme
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Calculates normalized (x, y) coordinates on [VolleyballCourt] for all six zones (Z1–Z6)
 * given the current [CourtState], drag mode, and optional custom overrides.
 */
fun calculateCourtZoneCoordinates(
  courtState: CourtState,
  isTacticalDragMode: Boolean = false,
  customCoordinates: Map<CourtZone, NormalizedPoint>? = null,
): Map<CourtZone, NormalizedPoint> = CourtZone.entries.associateWith { zone ->
  customCoordinates?.get(zone)
    ?: if (isTacticalDragMode) {
      courtState.tacticalPositions[zone] ?: NormalizedPoint(zone.defaultNormX, zone.defaultNormY)
    } else {
      NormalizedPoint(zone.defaultNormX, zone.defaultNormY)
    }
}

/**
 * Calculates and updates the player positions on [VolleyballCourt] following the standard
 * 6-position counter-clockwise rotation rule (Z1 -> Z2 -> Z3 -> Z4 -> Z5 -> Z6 -> Z1),
 * including FIVB back-row libero eligibility checks.
 */
fun rotateVolleyballCourtCounterClockwise(currentState: CourtState): CourtActionResult =
  CourtPositionsController.rotateCounterClockwise(currentState)

/**
 * Drag-and-drop interaction mode for [VolleyballCourt].
 */
enum class CourtDragMode {
  /** Coaches can drag-and-drop player avatars anywhere on the court canvas. */
  FREE_POSITION,

  /** Coaches drag-and-drop player avatars between zones Z1–Z6 to swap regulatory positions. */
  SWAP_ZONES,

  /** Disables drag gestures on player avatars. */
  DISABLED,
}

private data class ActiveCourtDrag(
  val zone: CourtZone,
  val origin: NormalizedPoint,
  val current: NormalizedPoint,
)

/**
 * Reusable VolleyballCourt component built with Jetpack Compose and Canvas.
 *
 * Represents the six regulatory zones (Z1–Z6):
 *        NET
 *   Z4   Z3   Z2   (Front Row)
 *   Z5   Z6   Z1   (Back Row / Z1 = Server)
 *       BACK
 *
 * Supports drag-and-drop manual positioning anywhere on the court (`CourtDragMode.FREE_POSITION`),
 * drag-and-drop regulatory zone swapping (`CourtDragMode.SWAP_ZONES`), custom coordinates
 * (`customCoordinates`), and spatial coordinate tapping (`onSpatialTap`).
 */
@Composable
fun VolleyballCourt(
  courtState: CourtState,
  players: List<PlayerEntity>,
  modifier: Modifier = Modifier,
  selectedZone: CourtZone? = null,
  showZoneLabels: Boolean = true,
  isTacticalDragMode: Boolean = false,
  dragMode: CourtDragMode = CourtDragMode.FREE_POSITION,
  customCoordinates: Map<CourtZone, NormalizedPoint>? = null,
  onZoneClick: (CourtZone) -> Unit = {},
  onSwapZones: (CourtZone, CourtZone) -> Unit = { _, _ -> },
  onMoveTacticalPosition: (CourtZone, NormalizedPoint) -> Unit = { _, _ -> },
  onSpatialTap: ((CourtZone, NormalizedPoint) -> Unit)? = null,
) {
  val effectiveDragMode = if (isTacticalDragMode) CourtDragMode.FREE_POSITION else dragMode
  val playerMap = remember(players) { players.associateBy { it.id } }
  val textMeasurer = rememberTextMeasurer()
  var hoveredDropZone by remember { mutableStateOf<CourtZone?>(null) }
  var activeDrag by remember { mutableStateOf<ActiveCourtDrag?>(null) }
  var suppressNextAnimation by remember { mutableStateOf(false) }

  var localPositions by remember(
    courtState.rotation,
    courtState.zoneAssignments,
    courtState.tacticalPositions,
    isTacticalDragMode,
    customCoordinates,
  ) {
    mutableStateOf(calculateCourtZoneCoordinates(courtState, isTacticalDragMode, customCoordinates))
  }

  LaunchedEffect(localPositions) {
    suppressNextAnimation = false
  }

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 4.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "RED  •  DELANTEROS (Z4 - Z3 - Z2)",
        style = MaterialTheme.typography.labelSmall,
        color = CourtNet,
      )
    }

    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(1.02f)
        .clip(RoundedCornerShape(16.dp))
        .background(CourtWoodDark)
        .border(2.dp, VolleyTheme.colors.borderSubtle, RoundedCornerShape(16.dp))
        .testTag("volleyball_court_canvas"),
    ) {
      val density = LocalDensity.current
      val widthPx = with(density) { maxWidth.toPx() }
      val heightPx = with(density) { maxHeight.toPx() }

      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .then(
            if (onSpatialTap != null) {
              Modifier.pointerInput(Unit) {
                detectTapGestures { offset ->
                  val nx = (offset.x / size.width).coerceIn(0f, 1f)
                  val ny = (offset.y / size.height).coerceIn(0f, 1f)
                  onSpatialTap(zoneForNormalizedPoint(nx, ny), NormalizedPoint(nx, ny))
                }
              }
            } else {
              Modifier
            }
          ),
      ) {
        val padX = size.width * 0.06f
        val padTop = size.height * 0.06f
        val padBottom = size.height * 0.08f
        val courtW = size.width - padX * 2
        val courtH = size.height - padTop - padBottom
        val attackLineY = padTop + courtH * 0.36f
        val colW = courtW / 3f

        // Playing surface & 3m attack zone
        drawRect(CourtWoodInner, Offset(padX, padTop), Size(courtW, courtH))
        drawRect(CourtAttackZone, Offset(padX, padTop), Size(courtW, attackLineY - padTop))

        // Highlight hovered drop target during SWAP_ZONES drag-and-drop
        hoveredDropZone?.let { dropZone ->
          val colIndex = when (dropZone) {
            CourtZone.Z4, CourtZone.Z5 -> 0
            CourtZone.Z3, CourtZone.Z6 -> 1
            CourtZone.Z2, CourtZone.Z1 -> 2
          }
          val zTop = if (dropZone.isFrontRow) padTop else attackLineY
          val zHeight = if (dropZone.isFrontRow) (attackLineY - padTop) else (padTop + courtH - attackLineY)
          drawRect(
            color = Color(0xFF10B981).copy(alpha = 0.22f),
            topLeft = Offset(padX + colIndex * colW, zTop),
            size = Size(colW, zHeight),
          )
        }

        // Court outer boundary & 3-meter attack line
        drawRect(CourtLine, Offset(padX, padTop), Size(courtW, courtH), style = Stroke(width = 4f))
        drawLine(CourtLine, Offset(padX, attackLineY), Offset(padX + courtW, attackLineY), strokeWidth = 3.5f)

        // Dashed column dividers for Z1-Z6 clarity
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        listOf(1, 2).forEach { col ->
          val x = padX + colW * col
          drawLine(
            color = CourtLine.copy(alpha = 0.28f),
            start = Offset(x, padTop),
            end = Offset(x, padTop + courtH),
            strokeWidth = 2f,
            pathEffect = dash,
          )
        }

        // Net cable and posts
        drawLine(CourtNet, Offset(padX - 12f, padTop), Offset(padX + courtW + 12f, padTop), strokeWidth = 9f)
        drawCircle(CourtLine, radius = 6f, center = Offset(padX - 12f, padTop))
        drawCircle(CourtLine, radius = 6f, center = Offset(padX + courtW + 12f, padTop))

        // Draw Z1-Z6 zone labels directly on Canvas
        if (showZoneLabels) {
          CourtZone.entries.forEach { zone ->
            val colIdx = when (zone) {
              CourtZone.Z4, CourtZone.Z5 -> 0
              CourtZone.Z3, CourtZone.Z6 -> 1
              CourtZone.Z2, CourtZone.Z1 -> 2
            }
            val labelX = padX + colIdx * colW + 10f
            val labelY = if (zone.isFrontRow) padTop + 8f else padTop + courtH - 28f
            val layout = textMeasurer.measure(
              text = zone.code,
              style = TextStyle(
                color = Color.White.copy(alpha = 0.42f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
              ),
            )
            drawText(textLayoutResult = layout, topLeft = Offset(labelX, labelY))
          }
        }

        // Live Canvas drag-and-drop guides (origin anchor, alignment crosshairs, trajectory, drop halo)
        activeDrag?.let { drag ->
          val ox = drag.origin.x * size.width
          val oy = drag.origin.y * size.height
          val cx = drag.current.x * size.width
          val cy = drag.current.y * size.height
          val guideDash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
          val accent = Color(0xFF10B981)

          if (effectiveDragMode == CourtDragMode.FREE_POSITION) {
            // Alignment crosshairs for precise spacing on court
            drawLine(
              color = accent.copy(alpha = 0.30f),
              start = Offset(padX, cy),
              end = Offset(padX + courtW, cy),
              strokeWidth = 2f,
              pathEffect = guideDash,
            )
            drawLine(
              color = accent.copy(alpha = 0.30f),
              start = Offset(cx, padTop),
              end = Offset(cx, padTop + courtH),
              strokeWidth = 2f,
              pathEffect = guideDash,
            )
          }

          // Origin ring
          drawCircle(
            color = accent.copy(alpha = 0.55f),
            radius = 18f,
            center = Offset(ox, oy),
            style = Stroke(width = 2.5f, pathEffect = guideDash),
          )

          // Trajectory tether from origin to current drop location
          if (hypot((cx - ox).toDouble(), (cy - oy).toDouble()) > 12.0) {
            drawLine(
              color = accent.copy(alpha = 0.78f),
              start = Offset(ox, oy),
              end = Offset(cx, cy),
              strokeWidth = 3f,
              pathEffect = guideDash,
            )
          }

          // Glowing drop-target halo under dragged avatar
          drawCircle(
            color = accent.copy(alpha = 0.22f),
            radius = 38f,
            center = Offset(cx, cy),
          )
          drawCircle(
            color = accent,
            radius = 38f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.5f),
          )

          // Live coordinate badge on Canvas
          val coordLabel = "${drag.zone.code} • ${(drag.current.x * 100).roundToInt()}%, ${(drag.current.y * 100).roundToInt()}%"
          val coordLayout = textMeasurer.measure(
            text = coordLabel,
            style = TextStyle(color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold),
          )
          drawText(
            textLayoutResult = coordLayout,
            topLeft = Offset(padX + 8f, padTop + courtH - coordLayout.size.height - 6f),
          )
        }
      }

      // Render player avatars at their specific coordinates (drag-and-drop + rotation animation ready)
      val tokenSizeDp = 68.dp
      val tokenSizePx = with(density) { tokenSizeDp.toPx() }
      val effectiveIds = CourtZone.entries.map { courtState.effectivePlayerInZone(it) }
      val duplicateIds = effectiveIds.filterNotNull().groupingBy { it }.eachCount().filterValues { it > 1 }.keys

      CourtZone.entries.forEach { zone ->
        val normPos = localPositions[zone] ?: NormalizedPoint(zone.defaultNormX, zone.defaultNormY)
        val effectiveId = courtState.effectivePlayerInZone(zone)
        val tokenKey = if (effectiveId != null && effectiveId !in duplicateIds) {
          "player_$effectiveId"
        } else {
          "zone_${zone.code}"
        }

        key(tokenKey) {
          val player = effectiveId?.let { playerMap[it] }
          val isLiberoActive = courtState.isLiberoInZone(zone)
          val isServer = zone == CourtZone.Z1
          val isSetter = player != null && (courtState.setterId == player.id || player.primaryPosition == PlayerPosition.COLOCADOR.name)
          val isCaptain = player != null && (courtState.captainId == player.id || player.isCaptain)
          val isSelected = selectedZone == zone

          var dragOffset by remember(zone, effectiveDragMode, normPos) { mutableStateOf(Offset.Zero) }
          val isDragging = dragOffset != Offset.Zero

          val animSpec = if (suppressNextAnimation || isDragging) snap<Float>() else tween<Float>(durationMillis = 280)
          val animNormX by animateFloatAsState(targetValue = normPos.x, animationSpec = animSpec, label = "normX_$tokenKey")
          val animNormY by animateFloatAsState(targetValue = normPos.y, animationSpec = animSpec, label = "normY_$tokenKey")

          val baseX = (animNormX * widthPx - tokenSizePx / 2f).roundToInt()
          val baseY = (animNormY * heightPx - tokenSizePx / 2f).roundToInt()

          Box(
            modifier = Modifier
              .zIndex(if (isDragging) 10f else 1f)
              .offset {
                IntOffset(
                  x = (baseX + dragOffset.x).roundToInt(),
                  y = (baseY + dragOffset.y).roundToInt(),
                )
              }
              .size(tokenSizeDp)
              .testTag("court_zone_${zone.code}")
              .then(
                if (effectiveDragMode != CourtDragMode.DISABLED) {
                  Modifier.pointerInput(zone, effectiveDragMode, normPos, widthPx, heightPx) {
                    detectDragGestures(
                      onDragStart = {
                        activeDrag = ActiveCourtDrag(zone = zone, origin = normPos, current = normPos)
                      },
                      onDragEnd = {
                        val finalCenterX = normPos.x * widthPx + dragOffset.x
                        val finalCenterY = normPos.y * heightPx + dragOffset.y
                        when (effectiveDragMode) {
                          CourtDragMode.FREE_POSITION -> {
                            val nx = (finalCenterX / widthPx).coerceIn(0.06f, 0.94f)
                            val ny = (finalCenterY / heightPx).coerceIn(0.08f, 0.94f)
                            val droppedPoint = NormalizedPoint(nx, ny)
                            suppressNextAnimation = true
                            localPositions = localPositions + (zone to droppedPoint)
                            onMoveTacticalPosition(zone, droppedPoint)
                          }
                          CourtDragMode.SWAP_ZONES -> {
                            val nearest = findNearestZone(finalCenterX, finalCenterY, widthPx, heightPx)
                            if (nearest != null && nearest != zone) {
                              suppressNextAnimation = true
                              onSwapZones(zone, nearest)
                            }
                          }
                          CourtDragMode.DISABLED -> Unit
                        }
                        dragOffset = Offset.Zero
                        hoveredDropZone = null
                        activeDrag = null
                      },
                      onDragCancel = {
                        dragOffset = Offset.Zero
                        hoveredDropZone = null
                        activeDrag = null
                      },
                      onDrag = { change, dragAmount ->
                        change.consume()
                        dragOffset += dragAmount
                        val cx = normPos.x * widthPx + dragOffset.x
                        val cy = normPos.y * heightPx + dragOffset.y
                        val curNorm = NormalizedPoint(
                          x = (cx / widthPx).coerceIn(0.06f, 0.94f),
                          y = (cy / heightPx).coerceIn(0.08f, 0.94f),
                        )
                        activeDrag = ActiveCourtDrag(zone = zone, origin = normPos, current = curNorm)
                        if (effectiveDragMode == CourtDragMode.SWAP_ZONES) {
                          hoveredDropZone = findNearestZone(cx, cy, widthPx, heightPx)
                        }
                      },
                    )
                  }
                } else {
                  Modifier
                }
              )
              .clickable { onZoneClick(zone) },
            contentAlignment = Alignment.Center,
          ) {
            CourtAvatarToken(
              zone = zone,
              player = player,
              isSelected = isSelected || isDragging,
              isLibero = isLiberoActive,
              isServer = isServer,
              isSetter = isSetter,
              isCaptain = isCaptain,
              isOurServe = courtState.isOurServe,
            )
          }
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 4.dp),
      horizontalArrangement = Arrangement.Center,
    ) {
      Text(
        text = "FONDO  •  ZAGUEROS (Z5 - Z6 - Z1)",
        style = MaterialTheme.typography.labelSmall,
        color = VolleyTheme.colors.textMuted,
      )
    }
  }
}

@Composable
private fun CourtAvatarToken(
  zone: CourtZone,
  player: PlayerEntity?,
  isSelected: Boolean,
  isLibero: Boolean,
  isServer: Boolean,
  isSetter: Boolean,
  isCaptain: Boolean,
  isOurServe: Boolean,
) {
  val targetBorderColor = when {
    isSelected -> Color.White
    isLibero -> VolleyTheme.colors.warning
    isSetter -> VolleyTheme.colors.info
    player != null -> VolleyTheme.colors.success
    else -> VolleyTheme.colors.borderSubtle
  }
  val borderColor by animateColorAsState(targetValue = targetBorderColor, label = "tokenBorder")

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(modifier = Modifier.size(46.dp), contentAlignment = Alignment.Center) {
      if (player != null) {
        PlayerAvatar(
          jerseyNumber = player.jerseyNumber,
          photoUri = player.photoUri,
          positionCode = if (isLibero) PlayerPosition.LIBERO.name else player.primaryPosition,
          size = 42.dp,
          isLibero = isLibero,
          isCaptain = isCaptain,
        )
      } else {
        Surface(
          modifier = Modifier
            .size(40.dp)
            .border(1.5.dp, borderColor, CircleShape),
          shape = CircleShape,
          color = Color(0xFF0F172A).copy(alpha = 0.65f),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = zone.code,
              style = MaterialTheme.typography.labelMedium,
              color = VolleyTheme.colors.textMuted,
            )
          }
        }
      }

      if (isSetter || isLibero) {
        Box(
          modifier = Modifier
            .align(Alignment.TopStart)
            .size(16.dp)
            .clip(CircleShape)
            .background(if (isLibero) VolleyTheme.colors.warning else VolleyTheme.colors.info),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (isLibero) "L" else "S",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
            color = Color.Black,
          )
        }
      }

      if (isCaptain) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .size(16.dp)
            .clip(CircleShape)
            .background(VolleyTheme.colors.success),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "C",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
            color = Color.Black,
          )
        }
      }

      if (isServer) {
        Box(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .size(16.dp)
            .clip(CircleShape)
            .background(if (isOurServe) VolleyTheme.colors.success else VolleyTheme.colors.cardElevated)
            .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.SportsVolleyball,
            contentDescription = "Saque en Z1",
            tint = if (isOurServe) Color.Black else Color.White,
            modifier = Modifier.size(10.dp),
          )
        }
      }
    }

    if (player != null) {
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color(0xCC0B1220),
        modifier = Modifier.shadow(if (isSelected) 4.dp else 0.dp),
      ) {
        Text(
          text = "#${player.jerseyNumber} ${player.fullName.substringBefore(" ").take(6)}",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
      }
    }
  }
}

private fun findNearestZone(xPx: Float, yPx: Float, widthPx: Float, heightPx: Float): CourtZone? {
  return CourtZone.entries.minByOrNull { target ->
    val tx = target.defaultNormX * widthPx
    val ty = target.defaultNormY * heightPx
    hypot((tx - xPx).toDouble(), (ty - yPx).toDouble())
  }
}

private fun zoneForNormalizedPoint(x: Float, y: Float): CourtZone {
  val isFront = y < 0.45f
  return when {
    isFront && x < 0.36f -> CourtZone.Z4
    isFront && x < 0.64f -> CourtZone.Z3
    isFront -> CourtZone.Z2
    !isFront && x < 0.36f -> CourtZone.Z5
    !isFront && x < 0.64f -> CourtZone.Z6
    else -> CourtZone.Z1
  }
}
