package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.preferences.UserPreferences
import com.example.data.remote.CloudBackupSummary
import com.example.data.remote.CloudSessionLog
import com.example.data.remote.CloudUiState
import com.example.data.remote.CloudUserProfile
import com.example.ui.components.PulseCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.VolleyTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CoachSessionAccountInfo(
  val uid: String,
  val displayName: String,
  val email: String,
  val photoUrl: String?,
  val providerLabel: String = "Google",
)

@Composable
fun ProfileScreen(
  prefs: UserPreferences,
  sessionAccount: CoachSessionAccountInfo? = null,
  cloudProfileState: CloudUiState<CloudUserProfile?> = CloudUiState.Success(null),
  cloudBackupsState: CloudUiState<List<CloudBackupSummary>> = CloudUiState.Success(emptyList()),
  sessionLogsState: CloudUiState<List<CloudSessionLog>> = CloudUiState.Success(emptyList()),
  isSyncingCloud: Boolean = false,
  isSigningOut: Boolean = false,
  onSaveProfile: (name: String, role: String, email: String, phone: String, bio: String, photoUri: String?) -> Unit,
  onBackupToCloud: () -> Unit = {},
  onRestoreCloudBackup: (String) -> Unit = {},
  onDeleteCloudBackup: (String) -> Unit = {},
  onSignOut: () -> Unit = {},
) {
  val cloudProfile = (cloudProfileState as? CloudUiState.Success)?.data
  val effectiveNameDefault = prefs.coachName.takeIf { it.isNotBlank() && it != "Entrenador Principal" }
    ?: cloudProfile?.displayName?.takeIf { it.isNotBlank() }
    ?: sessionAccount?.displayName?.takeIf { it.isNotBlank() }
    ?: prefs.coachName
  val effectiveEmailDefault = prefs.coachEmail.ifBlank {
    cloudProfile?.email.orEmpty().ifBlank { sessionAccount?.email.orEmpty() }
  }
  val effectivePhotoDefault = prefs.coachPhotoUri ?: cloudProfile?.photoUrl ?: sessionAccount?.photoUrl

  var name by remember(effectiveNameDefault) { mutableStateOf(effectiveNameDefault) }
  var role by remember(prefs.coachRole) { mutableStateOf(prefs.coachRole) }
  var email by remember(effectiveEmailDefault) { mutableStateOf(effectiveEmailDefault) }
  var phone by remember(prefs.coachPhone) { mutableStateOf(prefs.coachPhone) }
  var bio by remember(prefs.coachBio) { mutableStateOf(prefs.coachBio) }
  var photoUri by remember(effectivePhotoDefault) { mutableStateOf(effectivePhotoDefault) }

  var showSignOutConfirm by remember { mutableStateOf(false) }
  var pendingRestoreBackup by remember { mutableStateOf<CloudBackupSummary?>(null) }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri -> if (uri != null) photoUri = uri.toString() },
  )

  if (showSignOutConfirm) {
    AlertDialog(
      onDismissRequest = { showSignOutConfirm = false },
      title = { Text("¿Cerrar sesión?") },
      text = {
        Text("Saldrás de tu cuenta actual para poder cambiar de usuario o volver a iniciar sesión. Tus datos locales permanecerán seguros en este dispositivo.")
      },
      confirmButton = {
        Button(
          onClick = {
            showSignOutConfirm = false
            onSignOut()
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = VolleyTheme.colors.danger,
            contentColor = Color.White,
          ),
          modifier = Modifier.testTag("confirm_sign_out_button"),
        ) {
          Text("Cerrar sesión")
        }
      },
      dismissButton = {
        TextButton(onClick = { showSignOutConfirm = false }) {
          Text("Cancelar")
        }
      },
    )
  }

  pendingRestoreBackup?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingRestoreBackup = null },
      title = { Text("Restaurar respaldo en la nube") },
      text = {
        Text("Se restaurarán ${target.teamCount} equipos, ${target.playerCount} jugadores y ${target.matchCount} partidos desde '${target.title}'.")
      },
      confirmButton = {
        Button(
          onClick = {
            val id = target.id
            pendingRestoreBackup = null
            onRestoreCloudBackup(id)
          },
        ) {
          Text("Restaurar")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingRestoreBackup = null }) {
          Text("Cancelar")
        }
      },
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (sessionAccount != null) {
      item {
        SectionHeader(title = "Sesión Activa")
      }
      item {
        PulseCard(modifier = Modifier.testTag("active_session_card")) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              val accountPhoto = sessionAccount.photoUrl ?: photoUri
              if (!accountPhoto.isNullOrBlank()) {
                AsyncImage(
                  model = Uri.parse(accountPhoto),
                  contentDescription = "Avatar de cuenta",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize().clip(CircleShape),
                )
              } else {
                Icon(Icons.Default.Person, contentDescription = "Cuenta", tint = MaterialTheme.colorScheme.primary)
              }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = sessionAccount.displayName.ifBlank { name.ifBlank { "Entrenador" } },
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f, fill = false),
                )
                Icon(
                  imageVector = Icons.Default.VerifiedUser,
                  contentDescription = "Cuenta verificada",
                  tint = VolleyTheme.colors.success,
                  modifier = Modifier.size(16.dp),
                )
              }
              if (sessionAccount.email.isNotBlank()) {
                Text(
                  text = sessionAccount.email,
                  style = MaterialTheme.typography.bodySmall,
                  color = VolleyTheme.colors.textSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Spacer(Modifier.height(6.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPill(text = "Google Conectado", color = VolleyTheme.colors.success)
                StatusPill(text = "ID ${sessionAccount.uid.take(8)}", color = VolleyTheme.colors.info)
              }
            }
          }

          Spacer(Modifier.height(14.dp))
          OutlinedButton(
            onClick = { showSignOutConfirm = true },
            enabled = !isSigningOut,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("sign_out_button"),
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = VolleyTheme.colors.danger,
            ),
          ) {
            if (isSigningOut) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
              Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(if (isSigningOut) "Cerrando sesión..." else "Cerrar Sesión / Cambiar Cuenta")
          }
        }
      }

      item {
        SectionHeader(title = "Sincronización en la Nube")
      }
      item {
        PulseCard(modifier = Modifier.testTag("cloud_sync_card")) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Respaldo Cloud VolleyPulse", style = MaterialTheme.typography.titleMedium)
              Text(
                "Sube tus equipos, plantillas, partidos, tácticas y entrenamientos a tu cuenta privada.",
                style = MaterialTheme.typography.bodySmall,
                color = VolleyTheme.colors.textMuted,
              )
            }
            Icon(Icons.Default.CloudDone, contentDescription = null, tint = VolleyTheme.colors.info)
          }
          Spacer(Modifier.height(12.dp))
          Button(
            onClick = onBackupToCloud,
            enabled = !isSyncingCloud,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("cloud_backup_button"),
          ) {
            if (isSyncingCloud) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
              Spacer(Modifier.width(8.dp))
              Text("Sincronizando con la nube...")
            } else {
              Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Respaldar Todo en la Nube")
            }
          }

          Spacer(Modifier.height(12.dp))
          when (cloudBackupsState) {
            is CloudUiState.Loading -> {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Text("Consultando respaldos en la nube...", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textMuted)
              }
            }
            is CloudUiState.Error -> {
              Text(
                text = cloudBackupsState.message,
                style = MaterialTheme.typography.bodySmall,
                color = VolleyTheme.colors.warning,
              )
            }
            is CloudUiState.Success -> {
              val backups = cloudBackupsState.data
              if (backups.isEmpty()) {
                Text(
                  text = "Aún no tienes respaldos guardados en la nube. Toca el botón superior para crear el primero.",
                  style = MaterialTheme.typography.bodySmall,
                  color = VolleyTheme.colors.textMuted,
                )
              } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  backups.forEach { backup ->
                    Surface(
                      shape = MaterialTheme.shapes.medium,
                      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    ) {
                      Row(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(backup.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                          Text(
                            text = "${backup.teamCount} eq. • ${backup.playerCount} jug. • ${backup.matchCount} part.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VolleyTheme.colors.textSecondary,
                          )
                          val dateLabel = backup.syncedAt?.toDate()?.let { formatSessionDate(it) } ?: "Recién guardado"
                          Text(
                            text = "${backup.deviceLabel} • $dateLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = VolleyTheme.colors.textMuted,
                          )
                        }
                        IconButton(
                          onClick = { pendingRestoreBackup = backup },
                          enabled = !isSyncingCloud,
                        ) {
                          Icon(Icons.Default.CloudDownload, contentDescription = "Restaurar respaldo", tint = VolleyTheme.colors.success)
                        }
                        IconButton(
                          onClick = { onDeleteCloudBackup(backup.id) },
                          enabled = !isSyncingCloud,
                        ) {
                          Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar respaldo", tint = VolleyTheme.colors.danger)
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    item {
      SectionHeader(title = "Mi Perfil de Entrenador")
    }
    item {
      PulseCard {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .clickable {
              photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
        ) {
          Box(
            modifier = Modifier
              .size(68.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            if (!photoUri.isNullOrBlank()) {
              AsyncImage(
                model = Uri.parse(photoUri),
                contentDescription = "Foto de perfil",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
              )
            } else {
              Icon(Icons.Default.Person, contentDescription = "Perfil", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
            }
          }
          Spacer(Modifier.width(14.dp))
          Column {
            Text(name.ifBlank { "Entrenador" }, style = MaterialTheme.typography.titleMedium)
            Text("Tocar para cambiar fotografía", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
          }
        }

        Spacer(Modifier.height(14.dp))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre completo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Cargo / Licencia") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Correo electrónico") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Teléfono") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Experiencia / Notas") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(14.dp))
        Button(
          onClick = { onSaveProfile(name.trim(), role.trim(), email.trim(), phone.trim(), bio.trim(), photoUri) },
          modifier = Modifier.fillMaxWidth().testTag("save_profile_button"),
        ) {
          Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (sessionAccount != null) "Guardar y Sincronizar Perfil" else "Guardar Perfil")
        }
      }
    }

    if (sessionAccount != null) {
      item {
        SectionHeader(title = "Historial de Sesiones y Actividad")
      }
      item {
        PulseCard(modifier = Modifier.testTag("session_history_card")) {
          when (sessionLogsState) {
            is CloudUiState.Loading -> {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Text("Cargando historial de sesión...", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textMuted)
              }
            }
            is CloudUiState.Error -> {
              Text(sessionLogsState.message, style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.warning)
            }
            is CloudUiState.Success -> {
              val logs = sessionLogsState.data
              if (logs.isEmpty()) {
                Text(
                  "No hay eventos recientes registrados todavía.",
                  style = MaterialTheme.typography.bodySmall,
                  color = VolleyTheme.colors.textMuted,
                )
              } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  logs.forEachIndexed { idx, log ->
                    if (idx > 0) HorizontalDivider(color = VolleyTheme.colors.borderSubtle)
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = VolleyTheme.colors.info,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(Modifier.width(10.dp))
                      Column(modifier = Modifier.weight(1f)) {
                        Text(sessionEventTitle(log.eventType), style = MaterialTheme.typography.titleSmall)
                        Text(
                          "${log.deviceName} • v${log.appVersion}",
                          style = MaterialTheme.typography.bodySmall,
                          color = VolleyTheme.colors.textMuted,
                        )
                      }
                      Text(
                        text = log.createdAt?.toDate()?.let { formatSessionDate(it) } ?: "Ahora",
                        style = MaterialTheme.typography.labelSmall,
                        color = VolleyTheme.colors.textSecondary,
                      )
                    }
                  }
                }
              }
            }
          }
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}

private fun sessionEventTitle(eventType: String): String = when (eventType) {
  "SIGN_IN" -> "Inicio de sesión con Google"
  "CLOUD_SYNC" -> "Respaldo subido a la nube"
  "CLOUD_RESTORE" -> "Respaldo restaurado en dispositivo"
  "PROFILE_UPDATE" -> "Perfil de entrenador actualizado"
  else -> eventType
}

private fun formatSessionDate(date: Date): String =
  SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(date)

@Composable
fun SettingsScreen(
  prefs: UserPreferences,
  onSaveSettings: (
    isDarkTheme: Boolean,
    notificationsEnabled: Boolean,
    defaultSetsToWin: Int,
    defaultPointsPerSet: Int,
    defaultDecidingSetPoints: Int,
    defaultMaxSubsPerSet: Int,
    defaultMaxLiberos: Int,
    useMetricUnits: Boolean,
    statsDecimals: Int,
    showZoneLabelsOnCourt: Boolean,
  ) -> Unit,
  onExportBackup: () -> Unit,
  onRestoreBackup: (Uri) -> Unit,
) {
  var isDark by remember(prefs.isDarkTheme) { mutableStateOf(prefs.isDarkTheme) }
  var notifications by remember(prefs.notificationsEnabled) { mutableStateOf(prefs.notificationsEnabled) }
  var setsToWin by remember(prefs.defaultSetsToWin) { mutableStateOf(prefs.defaultSetsToWin.toString()) }
  var pointsPerSet by remember(prefs.defaultPointsPerSet) { mutableStateOf(prefs.defaultPointsPerSet.toString()) }
  var decidingPoints by remember(prefs.defaultDecidingSetPoints) { mutableStateOf(prefs.defaultDecidingSetPoints.toString()) }
  var maxSubs by remember(prefs.defaultMaxSubsPerSet) { mutableStateOf(prefs.defaultMaxSubsPerSet.toString()) }
  var maxLiberos by remember(prefs.defaultMaxLiberos) { mutableStateOf(prefs.defaultMaxLiberos.toString()) }
  var useMetric by remember(prefs.useMetricUnits) { mutableStateOf(prefs.useMetricUnits) }
  var decimals by remember(prefs.statsDecimals) { mutableIntStateOf(prefs.statsDecimals) }
  var showZoneLabels by remember(prefs.showZoneLabelsOnCourt) { mutableStateOf(prefs.showZoneLabelsOnCourt) }

  val restoreLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
    onResult = { uri -> if (uri != null) onRestoreBackup(uri) },
  )

  fun commit() {
    onSaveSettings(
      isDark,
      notifications,
      (setsToWin.toIntOrNull() ?: 3).coerceIn(1, 5),
      (pointsPerSet.toIntOrNull() ?: 25).coerceIn(10, 50),
      (decidingPoints.toIntOrNull() ?: 15).coerceIn(5, 30),
      (maxSubs.toIntOrNull() ?: 6).coerceIn(1, 18),
      (maxLiberos.toIntOrNull() ?: 1).coerceIn(1, 2),
      useMetric,
      decimals.coerceIn(0, 2),
      showZoneLabels,
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item { SectionHeader(title = "Configuración de VolleyPulse") }

    item {
      PulseCard {
        Text("Apariencia y Preferencias", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        SettingsToggleRow("Tema Oscuro (Arena)", isDark) { isDark = it }
        SettingsToggleRow("Mostrar etiquetas Z1–Z6 en cancha", showZoneLabels) { showZoneLabels = it }
        SettingsToggleRow("Alertas de partido y entrenamientos", notifications) { notifications = it }
        SettingsToggleRow("Unidades métricas (cm / kg)", useMetric) { useMetric = it }

        Spacer(Modifier.height(8.dp))
        Text("Decimales en porcentajes estadísticos", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
          listOf(0, 1, 2).forEach { d ->
            FilterChip(selected = decimals == d, onClick = { decimals = d }, label = { Text("$d dec.") })
          }
        }
      }
    }

    item {
      PulseCard {
        Text("Reglas de Competición por Defecto", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = setsToWin,
            onValueChange = { setsToWin = it.filter(Char::isDigit) },
            label = { Text("Sets a ganar") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = pointsPerSet,
            onValueChange = { pointsPerSet = it.filter(Char::isDigit) },
            label = { Text("Puntos / Set") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = decidingPoints,
            onValueChange = { decidingPoints = it.filter(Char::isDigit) },
            label = { Text("Set decisivo") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = maxSubs,
            onValueChange = { maxSubs = it.filter(Char::isDigit) },
            label = { Text("Cambios / Set") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = maxLiberos,
          onValueChange = { maxLiberos = it.filter(Char::isDigit) },
          label = { Text("Máx. Líberos simultáneos (1 o 2)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        Button(
          onClick = { commit() },
          modifier = Modifier.fillMaxWidth().testTag("save_settings_button"),
        ) {
          Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Guardar Configuración")
        }
      }
    }

    item {
      PulseCard {
        Text("Copia de Seguridad Local (Offline)", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
          "Exporta todos tus equipos, jugadores, partidos, eventos, jugadas y entrenamientos en un archivo JSON local o restaura desde un respaldo previo.",
          style = MaterialTheme.typography.bodySmall,
          color = VolleyTheme.colors.textMuted,
        )
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(onClick = onExportBackup, modifier = Modifier.weight(1f).testTag("export_backup_button")) {
            Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Exportar")
          }
          OutlinedButton(
            onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
            modifier = Modifier.weight(1f).testTag("restore_backup_button"),
          ) {
            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Restaurar")
          }
        }
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}

@Composable
private fun SettingsToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
