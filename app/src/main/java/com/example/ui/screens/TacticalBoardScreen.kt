package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.export.ExportManager
import com.example.data.local.TacticalPlayEntity
import com.example.data.local.TeamEntity
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.PulseCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CourtAttackZone
import com.example.ui.theme.CourtLine
import com.example.ui.theme.CourtNet
import com.example.ui.theme.CourtWoodDark
import com.example.ui.theme.CourtWoodInner
import com.example.ui.theme.VolleyTheme
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import org.json.JSONArray
import org.json.JSONObject

private enum class BoardTool(val label: String) {
  MOVE("Mover"),
  ARROW("Flecha"),
  LINE("Línea"),
  BALL_PATH("Balón"),
  ZONE("Zona"),
  TEXT("Texto"),
  ADD_PLAYER("Jugador"),
}

private enum class BoardPlayCategory(val label: String) {
  ATAQUE("Ataque"),
  RECEPCION("Recepción"),
  DEFENSA("Defensa"),
  BLOQUEO("Bloqueo"),
  SAQUE("Saque"),
}

data class BoardToken(
  val id: String,
  val label: String,
  val x: Float,
  val y: Float,
  val isOpponent: Boolean = false,
)

data class BoardStroke(
  val tool: String, // ARROW, LINE, BALL_PATH, ZONE
  val points: List<Pair<Float, Float>>,
  val colorHex: Long,
)

data class BoardTextNote(
  val text: String,
  val x: Float,
  val y: Float,
)

data class PlayFrame(
  val tokens: List<BoardToken> = defaultTokens(),
  val strokes: List<BoardStroke> = emptyList(),
  val notes: List<BoardTextNote> = emptyList(),
)

private fun defaultTokens(): List<BoardToken> = listOf(
  BoardToken("p1", "S", 0.65f, 0.28f),
  BoardToken("p2", "OH", 0.22f, 0.30f),
  BoardToken("p3", "MB", 0.50f, 0.26f),
  BoardToken("p4", "OP", 0.80f, 0.32f),
  BoardToken("p5", "L", 0.25f, 0.72f),
  BoardToken("p6", "OH2", 0.68f, 0.72f),
)

@Composable
fun TacticalBoardScreen(
  activeTeam: TeamEntity?,
  savedPlays: List<TacticalPlayEntity>,
  onSavePlay: (TacticalPlayEntity) -> Unit,
  onDuplicatePlay: (TacticalPlayEntity) -> Unit,
  onDeletePlay: (Long) -> Unit,
) {
  val context = LocalContext.current
  val textMeasurer = rememberTextMeasurer()

  var currentPlayId by remember { mutableStateOf(0L) }
  var playTitle by remember { mutableStateOf("Jugada Táctica 1") }
  var playCategory by remember { mutableStateOf(BoardPlayCategory.ATAQUE) }
  var playDescription by remember { mutableStateOf("") }

  var frames by remember { mutableStateOf(listOf(PlayFrame())) }
  var activeFrameIndex by remember { mutableIntStateOf(0) }
  var undoStack by remember { mutableStateOf<List<List<PlayFrame>>>(emptyList()) }
  var redoStack by remember { mutableStateOf<List<List<PlayFrame>>>(emptyList()) }

  var selectedTool by remember { mutableStateOf(BoardTool.ARROW) }
  var selectedColor by remember { mutableStateOf(0xFF10B981L) }
  var isOpponentTokenMode by remember { mutableStateOf(false) }

  var liveStrokePoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
  var draggingTokenId by remember { mutableStateOf<String?>(null) }

  var showTextDialogAt by remember { mutableStateOf<Pair<Float, Float>?>(null) }
  var showSaveDialog by remember { mutableStateOf(false) }

  val currentFrame = frames.getOrElse(activeFrameIndex) { PlayFrame() }

  fun pushHistory(nextFrames: List<PlayFrame>) {
    undoStack = (undoStack + listOf(frames)).takeLast(20)
    redoStack = emptyList()
    frames = nextFrames
  }

  fun updateCurrentFrame(transform: (PlayFrame) -> PlayFrame) {
    val updated = frames.toMutableList()
    updated[activeFrameIndex] = transform(currentFrame)
    pushHistory(updated)
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(playTitle, style = MaterialTheme.typography.titleMedium)
          Text(
            "${playCategory.label} • Paso ${activeFrameIndex + 1}/${frames.size}",
            style = MaterialTheme.typography.bodySmall,
            color = VolleyTheme.colors.textMuted,
          )
        }
        Row {
          IconButton(
            onClick = {
              if (undoStack.isNotEmpty()) {
                redoStack = redoStack + listOf(frames)
                frames = undoStack.last()
                undoStack = undoStack.dropLast(1)
                activeFrameIndex = activeFrameIndex.coerceIn(0, frames.lastIndex)
              }
            },
            enabled = undoStack.isNotEmpty(),
          ) {
            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Deshacer")
          }
          IconButton(
            onClick = {
              if (redoStack.isNotEmpty()) {
                undoStack = undoStack + listOf(frames)
                frames = redoStack.last()
                redoStack = redoStack.dropLast(1)
                activeFrameIndex = activeFrameIndex.coerceIn(0, frames.lastIndex)
              }
            },
            enabled = redoStack.isNotEmpty(),
          ) {
            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Rehacer")
          }
          IconButton(
            onClick = {
              val bmp = renderTacticalFrameToBitmap(playTitle, currentFrame)
              val file = ExportManager.exportBitmapPng(context, "jugada_${System.currentTimeMillis()}", bmp)
              bmp.recycle()
              ExportManager.shareFile(context, file, "image/png", "Compartir Pizarra PNG")
            },
          ) {
            Icon(Icons.Default.Share, contentDescription = "Exportar PNG")
          }
        }
      }
    }

    // Tool Palette
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(BoardTool.entries) { tool ->
          FilterChip(
            selected = selectedTool == tool,
            onClick = { selectedTool = tool },
            label = { Text(tool.label) },
          )
        }
      }
      Spacer(Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val palette = listOf(
          0xFF10B981L to "Verde",
          0xFF3B82F6L to "Azul",
          0xFFF59E0BL to "Ámbar",
          0xFFEF4444L to "Rojo",
        )
        palette.forEach { (hex, name) ->
          FilterChip(
            selected = selectedColor == hex,
            onClick = { selectedColor = hex },
            label = { Text(name) },
          )
        }
      }
    }

    // Interactive Tactical Canvas
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(0.92f)
          .clip(RoundedCornerShape(16.dp))
          .background(CourtWoodDark)
          .border(1.5.dp, VolleyTheme.colors.borderSubtle, RoundedCornerShape(16.dp)),
      ) {
        Canvas(
          modifier = Modifier
            .fillMaxSize()
            .pointerInput(selectedTool, selectedColor, activeFrameIndex, frames) {
              detectTapGestures { tap ->
                val nx = (tap.x / size.width).coerceIn(0.05f, 0.95f)
                val ny = (tap.y / size.height).coerceIn(0.05f, 0.95f)
                when (selectedTool) {
                  BoardTool.ADD_PLAYER -> {
                    val count = currentFrame.tokens.size + 1
                    val label = if (isOpponentTokenMode) "R$count" else "J$count"
                    updateCurrentFrame { f ->
                      f.copy(tokens = f.tokens + BoardToken("t_${System.currentTimeMillis()}", label, nx, ny, isOpponentTokenMode))
                    }
                  }
                  BoardTool.TEXT -> {
                    showTextDialogAt = nx to ny
                  }
                  else -> Unit
                }
              }
            }
            .pointerInput(selectedTool, selectedColor, activeFrameIndex, frames) {
              detectDragGestures(
                onDragStart = { start ->
                  val nx = (start.x / size.width).coerceIn(0f, 1f)
                  val ny = (start.y / size.height).coerceIn(0f, 1f)
                  if (selectedTool == BoardTool.MOVE) {
                    val nearest = currentFrame.tokens.minByOrNull { t ->
                      hypot((t.x - nx).toDouble(), (t.y - ny).toDouble())
                    }
                    if (nearest != null && hypot((nearest.x - nx).toDouble(), (nearest.y - ny).toDouble()) < 0.10) {
                      draggingTokenId = nearest.id
                    }
                  } else if (selectedTool in listOf(BoardTool.ARROW, BoardTool.LINE, BoardTool.BALL_PATH, BoardTool.ZONE)) {
                    liveStrokePoints = listOf(nx to ny)
                  }
                },
                onDrag = { change, _ ->
                  change.consume()
                  val nx = (change.position.x / size.width).coerceIn(0.04f, 0.96f)
                  val ny = (change.position.y / size.height).coerceIn(0.04f, 0.96f)
                  if (selectedTool == BoardTool.MOVE && draggingTokenId != null) {
                    val updatedFrames = frames.toMutableList()
                    updatedFrames[activeFrameIndex] = currentFrame.copy(
                      tokens = currentFrame.tokens.map { t ->
                        if (t.id == draggingTokenId) t.copy(x = nx, y = ny) else t
                      }
                    )
                    frames = updatedFrames
                  } else if (liveStrokePoints.isNotEmpty()) {
                    liveStrokePoints = liveStrokePoints + (nx to ny)
                  }
                },
                onDragEnd = {
                  if (selectedTool == BoardTool.MOVE && draggingTokenId != null) {
                    pushHistory(frames)
                    draggingTokenId = null
                  } else if (liveStrokePoints.size >= 2) {
                    val stroke = BoardStroke(selectedTool.name, liveStrokePoints, selectedColor)
                    liveStrokePoints = emptyList()
                    updateCurrentFrame { f -> f.copy(strokes = f.strokes + stroke) }
                  } else {
                    liveStrokePoints = emptyList()
                  }
                },
                onDragCancel = {
                  draggingTokenId = null
                  liveStrokePoints = emptyList()
                },
              )
            },
        ) {
          val padX = size.width * 0.08f
          val padY = size.height * 0.08f
          val courtW = size.width - padX * 2
          val courtH = size.height - padY * 2

          drawRect(CourtWoodInner, Offset(padX, padY), Size(courtW, courtH))
          val attackY = padY + courtH * 0.36f
          drawRect(CourtAttackZone, Offset(padX, padY), Size(courtW, attackY - padY))
          drawRect(CourtLine, Offset(padX, padY), Size(courtW, courtH), style = Stroke(width = 3.5f))
          drawLine(CourtLine, Offset(padX, attackY), Offset(padX + courtW, attackY), strokeWidth = 3f)
          drawLine(CourtNet, Offset(padX - 10f, padY), Offset(padX + courtW + 10f, padY), strokeWidth = 8f)

          // Saved strokes + live stroke
          val allStrokes = currentFrame.strokes + if (liveStrokePoints.size >= 2) {
            listOf(BoardStroke(selectedTool.name, liveStrokePoints, selectedColor))
          } else emptyList()

          allStrokes.forEach { st ->
            drawBoardStroke(st, size.width, size.height)
          }

          // Player tokens
          currentFrame.tokens.forEach { token ->
            val cx = token.x * size.width
            val cy = token.y * size.height
            val tokenColor = if (token.isOpponent) Color(0xFFEF4444) else Color(0xFF10B981)
            drawCircle(color = tokenColor, radius = 26f, center = Offset(cx, cy))
            drawCircle(color = Color.White, radius = 26f, center = Offset(cx, cy), style = Stroke(width = 3f))
            drawCenteredLabel(textMeasurer, token.label, cx, cy, Color.Black)
          }

          // Text annotations
          currentFrame.notes.forEach { note ->
            val cx = note.x * size.width
            val cy = note.y * size.height
            drawCenteredLabel(textMeasurer, note.text, cx, cy, Color.White)
          }
        }
      }
    }

    // Frame Sequence & Controls
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(frames.indices.toList()) { idx ->
            FilterChip(
              selected = activeFrameIndex == idx,
              onClick = { activeFrameIndex = idx },
              label = { Text("Paso ${idx + 1}") },
            )
          }
        }
        OutlinedButton(onClick = {
          val cloned = currentFrame.copy()
          val nextList = frames + cloned
          pushHistory(nextList)
          activeFrameIndex = nextList.lastIndex
        }) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Paso")
        }
      }
      Spacer(Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = {
            isOpponentTokenMode = !isOpponentTokenMode
            selectedTool = BoardTool.ADD_PLAYER
          },
          modifier = Modifier.weight(1f),
        ) {
          Text(if (isOpponentTokenMode) "Ficha: Rival" else "Ficha: Nuestro")
        }
        OutlinedButton(
          onClick = {
            updateCurrentFrame { f -> f.copy(strokes = emptyList(), notes = emptyList()) }
          },
          modifier = Modifier.weight(1f),
        ) { Text("Limpiar Trazos") }
        Button(
          onClick = { showSaveDialog = true },
          enabled = activeTeam != null,
          modifier = Modifier.weight(1f).testTag("save_tactical_play_button"),
        ) {
          Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Guardar")
        }
      }
    }

    // Saved Tactical Plays
    item {
      SectionHeader(title = "Jugadas Guardadas (${savedPlays.size})")
    }

    if (savedPlays.isEmpty()) {
      item {
        EmptyStateBanner(
          title = "Sin jugadas guardadas",
          message = "Dibuja movimientos de ataque, recepción, defensa o bloqueo y guarda la secuencia paso a paso.",
        )
      }
    } else {
      items(savedPlays, key = { it.id }) { play ->
        PulseCard(
          onClick = {
            currentPlayId = play.id
            playTitle = play.title
            playCategory = runCatching { BoardPlayCategory.valueOf(play.category) }.getOrDefault(BoardPlayCategory.ATAQUE)
            playDescription = play.description
            frames = decodeFrames(play.framesJson)
            activeFrameIndex = 0
            undoStack = emptyList()
            redoStack = emptyList()
          },
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(play.title, style = MaterialTheme.typography.titleSmall)
              Text(
                "${play.category} • ${decodeFrames(play.framesJson).size} pasos",
                style = MaterialTheme.typography.bodySmall,
                color = VolleyTheme.colors.textMuted,
              )
            }
            IconButton(onClick = { onDuplicatePlay(play) }) {
              Icon(Icons.Default.ContentCopy, contentDescription = "Duplicar jugada")
            }
            IconButton(onClick = { onDeletePlay(play.id) }) {
              Icon(Icons.Default.Delete, contentDescription = "Eliminar jugada", tint = VolleyTheme.colors.danger)
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(24.dp)) }
  }

  // Add Text Note Dialog
  showTextDialogAt?.let { (nx, ny) ->
    var label by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showTextDialogAt = null },
      title = { Text("Agregar Texto Táctico") },
      text = {
        OutlinedTextField(
          value = label,
          onValueChange = { label = it },
          label = { Text("Etiqueta (ej. Pipe, Coja, Doble Bloqueo)") },
          singleLine = true,
        )
      },
      confirmButton = {
        Button(onClick = {
          if (label.isNotBlank()) {
            updateCurrentFrame { f -> f.copy(notes = f.notes + BoardTextNote(label.trim(), nx, ny)) }
          }
          showTextDialogAt = null
        }) { Text("Agregar") }
      },
      dismissButton = { TextButton(onClick = { showTextDialogAt = null }) { Text("Cancelar") } },
    )
  }

  // Save Play Dialog
  if (showSaveDialog && activeTeam != null) {
    AlertDialog(
      onDismissRequest = { showSaveDialog = false },
      title = { Text("Guardar Jugada Táctica") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = playTitle,
            onValueChange = { playTitle = it },
            label = { Text("Nombre de la jugada") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(BoardPlayCategory.entries) { c ->
              FilterChip(selected = playCategory == c, onClick = { playCategory = c }, label = { Text(c.label) })
            }
          }
          OutlinedTextField(
            value = playDescription,
            onValueChange = { playDescription = it },
            label = { Text("Descripción") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          if (playTitle.isNotBlank()) {
            onSavePlay(
              TacticalPlayEntity(
                id = currentPlayId,
                teamId = activeTeam.id,
                title = playTitle.trim(),
                category = playCategory.name,
                description = playDescription.trim(),
                framesJson = encodeFrames(frames),
              )
            )
            showSaveDialog = false
          }
        }) { Text("Guardar") }
      },
      dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancelar") } },
    )
  }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBoardStroke(
  st: BoardStroke,
  w: Float,
  h: Float,
) {
  if (st.points.size < 2) return
  val color = Color(st.colorHex)
  if (st.tool == BoardTool.ZONE.name) {
    val start = st.points.first()
    val end = st.points.last()
    val left = minOf(start.first, end.first) * w
    val top = minOf(start.second, end.second) * h
    val rw = kotlin.math.abs(end.first - start.first) * w
    val rh = kotlin.math.abs(end.second - start.second) * h
    drawRect(color.copy(alpha = 0.25f), Offset(left, top), Size(rw, rh))
    drawRect(color, Offset(left, top), Size(rw, rh), style = Stroke(width = 3f))
    return
  }

  val path = Path().apply {
    moveTo(st.points.first().first * w, st.points.first().second * h)
    st.points.drop(1).forEach { pt ->
      lineTo(pt.first * w, pt.second * h)
    }
  }
  val dash = if (st.tool == BoardTool.BALL_PATH.name) {
    PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
  } else null

  drawPath(
    path = path,
    color = color,
    style = Stroke(width = 5f, cap = StrokeCap.Round, pathEffect = dash),
  )

  if (st.tool == BoardTool.ARROW.name || st.tool == BoardTool.BALL_PATH.name) {
    val p1 = st.points[st.points.size - 2]
    val p2 = st.points.last()
    val x1 = p1.first * w
    val y1 = p1.second * h
    val x2 = p2.first * w
    val y2 = p2.second * h
    val angle = atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
    val headLen = 22f
    val a1 = angle - Math.PI / 6
    val a2 = angle + Math.PI / 6
    drawLine(color, Offset(x2, y2), Offset((x2 - headLen * cos(a1)).toFloat(), (y2 - headLen * sin(a1)).toFloat()), strokeWidth = 5f)
    drawLine(color, Offset(x2, y2), Offset((x2 - headLen * cos(a2)).toFloat(), (y2 - headLen * sin(a2)).toFloat()), strokeWidth = 5f)
  }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCenteredLabel(
  measurer: TextMeasurer,
  text: String,
  cx: Float,
  cy: Float,
  color: Color,
) {
  val layout = measurer.measure(
    text = text,
    style = TextStyle(color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold),
  )
  drawText(
    textLayoutResult = layout,
    topLeft = Offset(cx - layout.size.width / 2f, cy - layout.size.height / 2f),
  )
}

private fun renderTacticalFrameToBitmap(title: String, frame: PlayFrame): Bitmap {
  val w = 900
  val h = 1000
  val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
  val canvas = android.graphics.Canvas(bmp)
  canvas.drawColor(android.graphics.Color.parseColor("#0B1220"))

  val titlePaint = Paint().apply {
    color = android.graphics.Color.WHITE
    textSize = 32f
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    isAntiAlias = true
  }
  canvas.drawText(title, 48f, 64f, titlePaint)

  val padX = w * 0.08f
  val padY = 110f
  val courtW = w - padX * 2
  val courtH = h - padY - 50f

  val courtPaint = Paint().apply { color = android.graphics.Color.parseColor("#1D3152") }
  val linePaint = Paint().apply {
    color = android.graphics.Color.WHITE
    style = Paint.Style.STROKE
    strokeWidth = 4f
  }
  val netPaint = Paint().apply {
    color = android.graphics.Color.parseColor("#38BDF8")
    strokeWidth = 8f
  }
  canvas.drawRect(padX, padY, padX + courtW, padY + courtH, courtPaint)
  canvas.drawRect(padX, padY, padX + courtW, padY + courtH, linePaint)
  canvas.drawLine(padX, padY + courtH * 0.36f, padX + courtW, padY + courtH * 0.36f, linePaint)
  canvas.drawLine(padX - 10f, padY, padX + courtW + 10f, padY, netPaint)

  frame.strokes.forEach { st ->
    if (st.points.size >= 2) {
      val p = Paint().apply {
        color = st.colorHex.toInt()
        strokeWidth = 6f
        style = Paint.Style.STROKE
        isAntiAlias = true
      }
      val path = android.graphics.Path().apply {
        moveTo(st.points.first().first * w, padY + st.points.first().second * courtH)
        st.points.drop(1).forEach { pt ->
          lineTo(pt.first * w, padY + pt.second * courtH)
        }
      }
      canvas.drawPath(path, p)
    }
  }

  frame.tokens.forEach { t ->
    val cx = t.x * w
    val cy = padY + t.y * courtH
    val p = Paint().apply {
      color = if (t.isOpponent) android.graphics.Color.parseColor("#EF4444") else android.graphics.Color.parseColor("#10B981")
      isAntiAlias = true
    }
    canvas.drawCircle(cx, cy, 24f, p)
    val tp = Paint().apply {
      color = android.graphics.Color.BLACK
      textSize = 18f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      isAntiAlias = true
    }
    canvas.drawText(t.label, cx, cy + 6f, tp)
  }

  return bmp
}

private fun encodeFrames(frames: List<PlayFrame>): String {
  val arr = JSONArray()
  frames.forEach { f ->
    val fObj = JSONObject()
    val tArr = JSONArray()
    f.tokens.forEach { t ->
      tArr.put(JSONObject().apply {
        put("id", t.id)
        put("label", t.label)
        put("x", t.x.toDouble())
        put("y", t.y.toDouble())
        put("opp", t.isOpponent)
      })
    }
    fObj.put("tokens", tArr)

    val sArr = JSONArray()
    f.strokes.forEach { st ->
      val ptsArr = JSONArray()
      st.points.forEach { pt ->
        ptsArr.put(JSONArray().apply {
          put(pt.first.toDouble())
          put(pt.second.toDouble())
        })
      }
      sArr.put(JSONObject().apply {
        put("tool", st.tool)
        put("color", st.colorHex)
        put("pts", ptsArr)
      })
    }
    fObj.put("strokes", sArr)

    val nArr = JSONArray()
    f.notes.forEach { n ->
      nArr.put(JSONObject().apply {
        put("text", n.text)
        put("x", n.x.toDouble())
        put("y", n.y.toDouble())
      })
    }
    fObj.put("notes", nArr)
    arr.put(fObj)
  }
  return arr.toString()
}

private fun decodeFrames(json: String): List<PlayFrame> {
  return try {
    val arr = JSONArray(json)
    if (arr.length() == 0) return listOf(PlayFrame())
    buildList {
      for (i in 0 until arr.length()) {
        val fObj = arr.getJSONObject(i)
        val tArr = fObj.optJSONArray("tokens") ?: JSONArray()
        val tokens = buildList {
          for (j in 0 until tArr.length()) {
            val t = tArr.getJSONObject(j)
            add(BoardToken(t.optString("id"), t.optString("label"), t.optDouble("x").toFloat(), t.optDouble("y").toFloat(), t.optBoolean("opp")))
          }
        }
        val sArr = fObj.optJSONArray("strokes") ?: JSONArray()
        val strokes = buildList {
          for (j in 0 until sArr.length()) {
            val s = sArr.getJSONObject(j)
            val ptsArr = s.optJSONArray("pts") ?: JSONArray()
            val pts = buildList {
              for (k in 0 until ptsArr.length()) {
                val pair = ptsArr.getJSONArray(k)
                add(pair.getDouble(0).toFloat() to pair.getDouble(1).toFloat())
              }
            }
            add(BoardStroke(s.optString("tool"), pts, s.optLong("color", 0xFF10B981L)))
          }
        }
        val nArr = fObj.optJSONArray("notes") ?: JSONArray()
        val notes = buildList {
          for (j in 0 until nArr.length()) {
            val n = nArr.getJSONObject(j)
            add(BoardTextNote(n.optString("text"), n.optDouble("x").toFloat(), n.optDouble("y").toFloat()))
          }
        }
        add(PlayFrame(tokens, strokes, notes))
      }
    }
  } catch (_: Exception) {
    listOf(PlayFrame())
  }
}
