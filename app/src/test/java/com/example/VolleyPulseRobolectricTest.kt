package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.BackupManager
import com.example.data.export.ExportManager
import com.example.data.export.ReportDocumentData
import com.example.data.export.ReportTable
import com.example.data.local.AppDatabase
import com.example.data.local.MatchEntity
import com.example.data.local.MatchEventEntity
import com.example.data.local.PlayerEntity
import com.example.data.local.TeamEntity
import com.example.data.repository.VolleyPulseRepository
import com.example.domain.logic.CourtActionResult
import com.example.domain.logic.CourtState
import com.example.domain.model.ActionCategory
import com.example.domain.model.ActionOutcome
import com.example.domain.model.CourtZone
import com.example.domain.model.DominantHand
import com.example.domain.model.MatchStatus
import com.example.domain.model.NormalizedPoint
import com.example.domain.model.PlayerPosition
import com.example.domain.model.PlayerStatus
import com.example.data.preferences.UserPreferences
import com.example.data.remote.CloudBackupSummary
import com.example.data.remote.CloudSessionLog
import com.example.data.remote.CloudUiState
import com.example.domain.model.RotationNumber
import com.example.ui.components.VolleyballCourt
import com.example.ui.components.rotateVolleyballCourtCounterClockwise
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CoachSessionAccountInfo
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.VolleyPulseTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VolleyPulseRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var db: AppDatabase
  private lateinit var repository: VolleyPulseRepository

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repository = VolleyPulseRepository(db.volleyPulseDao())
  }

  @After
  fun teardown() {
    db.close()
  }

  @Test
  fun `room persistence and backup export roundtrip`() = runTest {
    val teamId = repository.createTeam(
      TeamEntity(
        name = "Pulse Club",
        category = "Mayor",
        branch = "Femenino",
        season = "2026",
        coachName = "Coach A",
      )
    )
    val playerId = repository.savePlayer(
      PlayerEntity(
        teamId = teamId,
        fullName = "Ana Gómez",
        jerseyNumber = 7,
        age = 21,
        heightCm = 179,
        weightKg = 68,
        primaryPosition = PlayerPosition.COLOCADOR.name,
        dominantHand = DominantHand.DERECHA.name,
        status = PlayerStatus.TITULAR.name,
        isCaptain = true,
      )
    )
    val matchId = repository.createMatch(
      MatchEntity(
        teamId = teamId,
        opponentName = "Tigres",
        status = MatchStatus.EN_VIVO.name,
      )
    )
    repository.insertMatchEvent(
      MatchEventEntity(
        matchId = matchId,
        setNumber = 1,
        teamId = teamId,
        playerId = playerId,
        rotationNumber = "R1",
        zone = "Z2",
        actionCategory = ActionCategory.ATAQUE.name,
        actionOutcome = ActionOutcome.ATAQUE_PUNTO.name,
        coordX = 0.8f,
        coordY = 0.25f,
        ourScoreAfter = 1,
        opponentScoreAfter = 0,
        isOurServeBefore = true,
      )
    )

    val teams = repository.allTeams.first()
    val players = repository.playersForTeam(teamId).first()
    val events = repository.eventsForMatch(matchId).first()
    assertEquals(1, teams.size)
    assertEquals("Pulse Club", teams.first().name)
    assertEquals(1, players.size)
    assertEquals(1, events.size)

    val backupJson = BackupManager.createFullBackupJson(db.volleyPulseDao())
    assertTrue(backupJson.contains("Pulse Club"))
    assertTrue(backupJson.contains("Ana Gómez"))
  }

  @Test
  fun `court state json encode decode preserves rotation and assignments`() {
    val state = CourtState(
      zoneAssignments = mapOf(CourtZone.Z1 to 10L, CourtZone.Z4 to 20L),
      rotation = RotationNumber.R3,
      setterId = 10L,
      captainId = 20L,
      subsUsedThisSet = 2,
    )
    val json = VolleyPulseRepository.encodeCourtState(state)
    val decoded = VolleyPulseRepository.decodeCourtState(json)
    assertEquals(RotationNumber.R3, decoded.rotation)
    assertEquals(10L, decoded.zoneAssignments[CourtZone.Z1])
    assertEquals(20L, decoded.zoneAssignments[CourtZone.Z4])
    assertEquals(10L, decoded.setterId)
    assertEquals(20L, decoded.captainId)
    assertEquals(2, decoded.subsUsedThisSet)
  }

  @Test
  fun `export manager generates valid pdf csv json and png files`() {
    val doc = ReportDocumentData(
      title = "Reporte de Prueba",
      subtitle = "Test",
      teamName = "Pulse Club",
      kpis = listOf("Puntos" to "25"),
      tables = listOf(ReportTable("Tabla", listOf("Col1", "Col2"), listOf(listOf("A", "1")))),
    )
    val pdf = ExportManager.exportPdf(context, "test_rep", doc)
    val csv = ExportManager.exportCsv(context, "test_rep", doc)
    val json = ExportManager.exportJson(context, "test_rep", "{\"ok\":true}")
    val png = ExportManager.exportHeatmapPng(
      context,
      "test_map",
      "Mapa",
      listOf(
        MatchEventEntity(1, 1, 1, 1, 1L, "R1", "Z4", ActionCategory.ATAQUE.name, ActionOutcome.ATAQUE_PUNTO.name, 0.3f, 0.3f, 1, 0, true)
      ),
    )

    assertTrue(pdf.exists() && pdf.length() > 100)
    assertTrue(csv.exists() && csv.readText().contains("Reporte de Prueba"))
    assertTrue(json.exists() && json.readText().contains("ok"))
    assertTrue(png.exists() && png.length() > 100)
  }

  @Test
  fun `volleyball court renders all six zones and player avatars`() {
    val player1 = PlayerEntity(
      id = 1L,
      teamId = 1L,
      fullName = "Lucía Vega",
      jerseyNumber = 12,
      age = 20,
      heightCm = 178,
      weightKg = 66,
      primaryPosition = PlayerPosition.COLOCADOR.name,
      dominantHand = DominantHand.DERECHA.name,
      status = PlayerStatus.TITULAR.name,
    )
    val state = CourtState(
      zoneAssignments = mapOf(CourtZone.Z1 to 1L),
      setterId = 1L,
    )
    composeTestRule.setContent {
      VolleyPulseTheme {
        VolleyballCourt(
          courtState = state,
          players = listOf(player1),
          customCoordinates = mapOf(CourtZone.Z1 to NormalizedPoint(0.75f, 0.70f)),
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("volleyball_court_canvas").assertIsDisplayed()
    CourtZone.entries.forEach { z ->
      composeTestRule.onNodeWithTag("court_zone_${z.code}").assertIsDisplayed()
    }
    composeTestRule.onNodeWithText("#12 Lucía", substring = true).assertIsDisplayed()
  }

  @Test
  fun `volleyball court updates player zones on counter-clockwise rotation`() {
    val players = (1..6).map { idx ->
      PlayerEntity(
        id = idx.toLong(),
        teamId = 1L,
        fullName = "Jugadora$idx",
        jerseyNumber = idx * 10,
        age = 20,
        heightCm = 175,
        weightKg = 65,
        primaryPosition = PlayerPosition.PUNTA_RECEPTOR.name,
        dominantHand = DominantHand.DERECHA.name,
        status = PlayerStatus.TITULAR.name,
      )
    }
    var state by mutableStateOf(
      CourtState(
        zoneAssignments = mapOf(
          CourtZone.Z1 to 1L,
          CourtZone.Z2 to 2L,
          CourtZone.Z3 to 3L,
          CourtZone.Z4 to 4L,
          CourtZone.Z5 to 5L,
          CourtZone.Z6 to 6L,
        ),
        rotation = RotationNumber.R1,
      )
    )
    composeTestRule.setContent {
      VolleyPulseTheme {
        VolleyballCourt(
          courtState = state,
          players = players,
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("court_zone_Z1").assert(hasText("#10", substring = true))

    // Rotate counter-clockwise: Z1 (#10) -> Z2, Z6 (#60) -> Z1
    val updated = rotateVolleyballCourtCounterClockwise(state) as CourtActionResult.Success
    state = updated.state
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("court_zone_Z1").assert(hasText("#60", substring = true))
    composeTestRule.onNodeWithTag("court_zone_Z2").assert(hasText("#10", substring = true))
    composeTestRule.onNodeWithTag("court_zone_Z3").assert(hasText("#20", substring = true))
    composeTestRule.onNodeWithTag("court_zone_Z4").assert(hasText("#30", substring = true))
    composeTestRule.onNodeWithTag("court_zone_Z5").assert(hasText("#40", substring = true))
    composeTestRule.onNodeWithTag("court_zone_Z6").assert(hasText("#50", substring = true))
  }

  @Test
  fun `volleyball court drag and drop repositions player avatar anywhere on court`() {
    val player1 = PlayerEntity(
      id = 1L,
      teamId = 1L,
      fullName = "Camila Torres",
      jerseyNumber = 8,
      age = 22,
      heightCm = 180,
      weightKg = 70,
      primaryPosition = PlayerPosition.OPUESTO.name,
      dominantHand = DominantHand.DERECHA.name,
      status = PlayerStatus.TITULAR.name,
    )
    val state = CourtState(zoneAssignments = mapOf(CourtZone.Z1 to 1L))
    var movedZone: CourtZone? = null
    var movedPoint: NormalizedPoint? = null

    composeTestRule.setContent {
      VolleyPulseTheme {
        VolleyballCourt(
          courtState = state,
          players = listOf(player1),
          onMoveTacticalPosition = { z, pt ->
            movedZone = z
            movedPoint = pt
          },
        )
      }
    }
    composeTestRule.waitForIdle()

    val beforeBounds = composeTestRule.onNodeWithTag("court_zone_Z1").getUnclippedBoundsInRoot()

    composeTestRule.onNodeWithTag("court_zone_Z1").performTouchInput {
      swipe(
        start = center,
        end = center + Offset(-120f, -140f),
        durationMillis = 300,
      )
    }
    composeTestRule.waitForIdle()

    assertEquals(CourtZone.Z1, movedZone)
    assertTrue(movedPoint != null)
    assertTrue(movedPoint!!.x < CourtZone.Z1.defaultNormX)
    assertTrue(movedPoint.y < CourtZone.Z1.defaultNormY)

    val afterBounds = composeTestRule.onNodeWithTag("court_zone_Z1").getUnclippedBoundsInRoot()
    assertTrue(afterBounds.left < beforeBounds.left)
    assertTrue(afterBounds.top < beforeBounds.top)
  }

  @Test
  fun `auth screen renders google sign in button triggers action and shows error banner`() {
    var signInClicked = false
    var autoAttempted = false
    var errorMsg by mutableStateOf<String?>("Error temporal de red")

    composeTestRule.setContent {
      VolleyPulseTheme {
        AuthScreen(
          isSigningIn = false,
          authError = errorMsg,
          onAttemptAutoSignIn = { autoAttempted = true },
          onGoogleSignInClick = { signInClicked = true },
          onDismissError = { errorMsg = null },
        )
      }
    }
    composeTestRule.waitForIdle()
    assertTrue(autoAttempted)
    composeTestRule.onNodeWithTag("auth_error_banner")
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule.onNodeWithTag("google_sign_in_button")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    composeTestRule.waitForIdle()
    assertTrue(signInClicked)
  }

  @Test
  fun `profile screen displays active google session cloud backups and sign out confirmation`() {
    var signedOut = false
    var backedUp = false

    composeTestRule.setContent {
      VolleyPulseTheme {
        ProfileScreen(
          prefs = UserPreferences(coachName = "Carlos Coach", coachEmail = "carlos@volleypulse.app"),
          sessionAccount = CoachSessionAccountInfo(
            uid = "coach_uid_12345",
            displayName = "Carlos Coach",
            email = "carlos@volleypulse.app",
            photoUrl = null,
          ),
          cloudBackupsState = CloudUiState.Success(
            listOf(
              CloudBackupSummary(
                id = "b1",
                ownerUid = "coach_uid_12345",
                title = "Pulse Club • Hoy",
                deviceLabel = "Pixel 9",
                teamCount = 1,
                playerCount = 8,
                matchCount = 3,
              )
            )
          ),
          sessionLogsState = CloudUiState.Success(
            listOf(
              CloudSessionLog(
                id = "s1",
                ownerUid = "coach_uid_12345",
                provider = "google.com",
                deviceName = "Pixel 9",
                appVersion = "1.0",
                eventType = "SIGN_IN",
              )
            )
          ),
          onSaveProfile = { _, _, _, _, _, _ -> },
          onBackupToCloud = { backedUp = true },
          onSignOut = { signedOut = true },
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("active_session_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("carlos@volleypulse.app").assertIsDisplayed()

    composeTestRule.onNodeWithTag("cloud_backup_button").performScrollTo().performClick()
    assertTrue(backedUp)

    composeTestRule.onNodeWithTag("sign_out_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("confirm_sign_out_button").assertIsDisplayed().performClick()
    assertTrue(signedOut)
  }
}
