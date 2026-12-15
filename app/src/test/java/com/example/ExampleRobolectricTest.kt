package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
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
    assertEquals("CricSquad", appName)
  }

  @Test
  fun `buildCricSquadHandle formats deterministic handle`() {
    val handle = com.example.data.buildCricSquadHandle("Virat Sharma", "AbCd1234xyz")
    assertEquals("@virat_sharma_abcd", handle)
  }
}
