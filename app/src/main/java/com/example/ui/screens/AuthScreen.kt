package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsVolleyball
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.PulseCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.VolleyTheme

@Composable
fun AuthScreen(
  isSigningIn: Boolean,
  authError: String?,
  onAttemptAutoSignIn: () -> Unit,
  onGoogleSignInClick: () -> Unit,
  onEmailSignInClick: (email: String, password: String) -> Unit = { _, _ -> },
  onEmailSignUpClick: (email: String, password: String) -> Unit = { _, _ -> },
  onPasswordResetClick: (email: String) -> Unit = {},
  onDismissError: () -> Unit,
) {
  val context = LocalContext.current

  var email by rememberSaveable { mutableStateOf("") }
  var password by rememberSaveable { mutableStateOf("") }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  var isSignUpMode by rememberSaveable { mutableStateOf(false) }
  var localValidationError by rememberSaveable { mutableStateOf<String?>(null) }

  LaunchedEffect(context) {
    onAttemptAutoSignIn()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 520.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Hero Volleyball Arena Header
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(24.dp)),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_court_banner_1795824739904),
          contentDescription = "Cancha VolleyPulse",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(176.dp),
        )
        Box(
          modifier = Modifier
            .matchParentSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  Color(0x990B1220),
                  Color(0xF20B1220),
                )
              )
            )
            .padding(20.dp),
        ) {
          Column(
            modifier = Modifier.align(Alignment.BottomStart),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.SportsVolleyball,
                  contentDescription = "VolleyPulse",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(26.dp),
                )
              }
              Spacer(Modifier.width(12.dp))
              StatusPill(text = "ACCESO ENTRENADOR", color = VolleyTheme.colors.success)
            }
            Text(
              text = "VolleyPulse",
              style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
              color = Color.White,
            )
            Text(
              text = "Inicia sesión para gestionar tus equipos, rotaciones, scouting y respaldos en la nube.",
              style = MaterialTheme.typography.bodyMedium,
              color = Color(0xFFCBD5E1),
            )
          }
        }
      }

      // What comes with coach session
      PulseCard {
        Text(
          text = "Tu sesión de entrenador incluye",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
        Spacer(Modifier.height(12.dp))
        SessionFeatureRow(
          icon = Icons.Default.Person,
          tint = VolleyTheme.colors.info,
          title = "Perfil profesional sincronizado",
          subtitle = "Tu nombre, fotografía, licencia y preferencias vinculadas a tu cuenta.",
        )
        Spacer(Modifier.height(10.dp))
        SessionFeatureRow(
          icon = Icons.Default.CloudDone,
          tint = VolleyTheme.colors.success,
          title = "Respaldo y restauración en la nube",
          subtitle = "Guarda plantillas, jugadas, partidos y entrenamientos de forma segura.",
        )
        Spacer(Modifier.height(10.dp))
        SessionFeatureRow(
          icon = Icons.Default.History,
          tint = VolleyTheme.colors.warning,
          title = "Historial de sesiones y cambio de cuenta",
          subtitle = "Controla tus accesos activos y cambia de cuenta en segundos sin perder datos.",
        )
      }

      // Email / Password Credentials Form Card
      PulseCard {
        TabRow(
          selectedTabIndex = if (isSignUpMode) 1 else 0,
          containerColor = Color.Transparent,
          contentColor = MaterialTheme.colorScheme.primary,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Tab(
            selected = !isSignUpMode,
            onClick = {
              isSignUpMode = false
              localValidationError = null
            },
            text = {
              Text(
                text = "Iniciar Sesión",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              )
            },
          )
          Tab(
            selected = isSignUpMode,
            onClick = {
              isSignUpMode = true
              localValidationError = null
            },
            text = {
              Text(
                text = "Crear Cuenta",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              )
            },
          )
        }

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
          value = email,
          onValueChange = {
            email = it
            localValidationError = null
          },
          label = { Text("Correo electrónico") },
          placeholder = { Text("entrenador@volleypulse.app") },
          leadingIcon = {
            Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("email_input_field"),
          shape = RoundedCornerShape(12.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
          ),
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
          value = password,
          onValueChange = {
            password = it
            localValidationError = null
          },
          label = { Text("Contraseña") },
          leadingIcon = {
            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          },
          trailingIcon = {
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
              Icon(
                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña",
              )
            }
          },
          singleLine = true,
          visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("password_input_field"),
          shape = RoundedCornerShape(12.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
          ),
        )

        AnimatedVisibility(visible = !localValidationError.isNullOrBlank()) {
          Column {
            Spacer(Modifier.height(8.dp))
            Text(
              text = localValidationError.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = VolleyTheme.colors.danger,
            )
          }
        }

        Spacer(Modifier.height(16.dp))

        Button(
          onClick = {
            val trimmedEmail = email.trim()
            if (trimmedEmail.isBlank()) {
              localValidationError = "Por favor ingresa tu correo electrónico."
              return@Button
            }
            if (!trimmedEmail.contains("@") || !trimmedEmail.contains(".")) {
              localValidationError = "Ingresa un correo electrónico válido."
              return@Button
            }
            if (password.isBlank()) {
              localValidationError = "Por favor ingresa tu contraseña."
              return@Button
            }
            if (isSignUpMode && password.length < 6) {
              localValidationError = "La contraseña debe tener al menos 6 caracteres."
              return@Button
            }

            localValidationError = null
            if (isSignUpMode) {
              onEmailSignUpClick(trimmedEmail, password)
            } else {
              onEmailSignInClick(trimmedEmail, password)
            }
          },
          enabled = !isSigningIn,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("email_auth_submit_button"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color(0xFF04130D),
          ),
        ) {
          if (isSigningIn) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.dp,
              color = Color(0xFF04130D),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (isSignUpMode) "Creando cuenta..." else "Iniciando sesión...",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
          } else {
            Text(
              text = if (isSignUpMode) "Crear cuenta con Correo" else "Iniciar Sesión con Correo",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
          }
        }

        if (!isSignUpMode) {
          Spacer(Modifier.height(6.dp))
          Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextButton(
              onClick = {
                val trimmedEmail = email.trim()
                if (trimmedEmail.isBlank()) {
                  localValidationError = "Ingresa tu correo electrónico arriba para enviarte el enlace de recuperación."
                  return@TextButton
                }
                if (!trimmedEmail.contains("@") || !trimmedEmail.contains(".")) {
                  localValidationError = "Ingresa un correo electrónico válido."
                  return@TextButton
                }
                localValidationError = null
                onPasswordResetClick(trimmedEmail)
              },
              enabled = !isSigningIn,
              modifier = Modifier.testTag("reset_password_button"),
            ) {
              Text(
                text = "¿Olvidaste tu contraseña? Restablecer",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }

      // Error feedback banner
      AnimatedVisibility(visible = !authError.isNullOrBlank()) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_error_banner"),
          shape = RoundedCornerShape(14.dp),
          color = VolleyTheme.colors.danger.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, VolleyTheme.colors.danger.copy(alpha = 0.55f)),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Default.ErrorOutline,
              contentDescription = "Error de autenticación",
              tint = VolleyTheme.colors.danger,
            )
            Spacer(Modifier.width(10.dp))
            Text(
              text = authError.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismissError) {
              Text("Cerrar")
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
        Text(
          text = "  O CONTINÚA CON  ",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = VolleyTheme.colors.textMuted,
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
      }

      // Google Sign-In CTA
      Button(
        onClick = onGoogleSignInClick,
        enabled = !isSigningIn,
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp)
          .testTag("google_sign_in_button"),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.surfaceVariant,
          contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
      ) {
        if (isSigningIn) {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            strokeWidth = 2.5.dp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.width(12.dp))
          Text(
            text = "Conectando sesión...",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          )
        } else {
          Surface(
            modifier = Modifier.size(26.dp),
            shape = CircleShape,
            color = Color.White,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = "G",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                color = Color(0xFF1A73E8),
              )
            }
          }
          Spacer(Modifier.width(12.dp))
          Text(
            text = "Iniciar sesión con Google",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Default.Shield,
          contentDescription = null,
          tint = VolleyTheme.colors.textMuted,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = "Tus datos permanecen privados por cuenta y disponibles offline en tu equipo.",
          style = MaterialTheme.typography.labelSmall,
          color = VolleyTheme.colors.textMuted,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun SessionFeatureRow(
  icon: ImageVector,
  tint: Color,
  title: String,
  subtitle: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Top,
  ) {
    Box(
      modifier = Modifier
        .size(36.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(tint.copy(alpha = 0.16f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textMuted)
    }
  }
}
