package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.VocaBookDatabase
import com.example.data.repository.VocaBookRepository
import com.example.data.service.StarterDictionaryManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
  fun `starter 5000 dictionary loads from assets and seeds into Room`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = StarterDictionaryManager(context)
    val entries = manager.loadAllEntries()
    assertEquals(5000, entries.size)

    val db = Room.inMemoryDatabaseBuilder(context, VocaBookDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = VocaBookRepository(db.vocaBookDao())
      val (addedWords, addedBooks) = repo.importStarterDictionaryBundle(entries) { _, _, _ -> }
      assertEquals(5000, addedWords)
      assertEquals(63, addedBooks)
      val snapshot = repo.getSnapshotOnce()
      assertEquals(10, snapshot.shelves.size)
      assertEquals(63, snapshot.books.size)
      assertEquals(5000, snapshot.words.size)
    } finally {
      db.close()
    }
  }
}
