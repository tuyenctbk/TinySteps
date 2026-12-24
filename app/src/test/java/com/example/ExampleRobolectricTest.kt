package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActiveSession
import com.example.data.BreakdownSource
import com.example.data.EnergyLevel
import com.example.data.MicroStep
import com.example.data.SessionSnapshotSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `session snapshot serializer round trips active session state`() {
    val session = ActiveSession(
      id = "session-42",
      taskTitle = "Clear kitchen island",
      encouragement = "One gentle pebble at a time.",
      energyLevel = EnergyLevel.LOW_SPOON,
      steps = listOf(
        MicroStep(
          id = "step-1",
          instruction = "Put 2 mugs in the sink",
          estimatedSeconds = 60,
          gentleTip = "Just two.",
          isCompleted = true
        ),
        MicroStep(
          id = "step-2",
          instruction = "Wipe one corner of the counter",
          estimatedSeconds = 120,
          isCompleted = false,
          shrinkLevel = 1
        )
      ),
      currentStepIndex = 1,
      source = BreakdownSource.CloudAi,
      focusedSecondsTotal = 95,
      isSavedAsPack = true
    )

    val json = SessionSnapshotSerializer.toJson(session, timerRemainingSeconds = 77)
    val restored = SessionSnapshotSerializer.fromJson(json)

    assertNotNull(restored)
    assertEquals(77, restored!!.timerRemainingSeconds)
    assertEquals("Clear kitchen island", restored.session.taskTitle)
    assertEquals(1, restored.session.currentStepIndex)
    assertEquals(EnergyLevel.LOW_SPOON, restored.session.energyLevel)
    assertEquals(BreakdownSource.CloudAi, restored.session.source)
    assertEquals(2, restored.session.steps.size)
    assertTrue(restored.session.steps[0].isCompleted)
    assertEquals(1, restored.session.steps[1].shrinkLevel)
    assertEquals(95, restored.session.focusedSecondsTotal)
    assertTrue(restored.session.isSavedAsPack)
  }
}
