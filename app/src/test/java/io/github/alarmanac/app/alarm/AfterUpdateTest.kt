package io.github.alarmanac.app.alarm

import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AfterUpdateTest {

    private class MemoryStore(var value: Long? = null) : LastVersionStore {
        override fun read() = value
        override fun write(versionCode: Long) {
            value = versionCode
        }
    }

    @Test
    fun firstStart_reschedulesAndStoresTheVersion() = runTest {
        val store = MemoryStore()
        var runs = 0
        assertTrue(rescheduleAfterUpdate(3, store) { runs++ })
        assertEquals(1, runs)
        assertEquals(3L, store.value)
    }

    @Test
    fun sameVersion_doesNothing() = runTest {
        val store = MemoryStore(3)
        var runs = 0
        assertFalse(rescheduleAfterUpdate(3, store) { runs++ })
        assertEquals(0, runs)
    }

    @Test
    fun update_reschedulesOnceForTheNewVersion() = runTest {
        val store = MemoryStore(2)
        var runs = 0
        rescheduleAfterUpdate(3, store) { runs++ }
        rescheduleAfterUpdate(3, store) { runs++ }
        assertEquals(1, runs)
        assertEquals(3L, store.value)
    }

    @Test
    fun failedReschedule_storesNothing_soTheNextStartTriesAgain() = runTest {
        val store = MemoryStore(2)
        val result = runCatching { rescheduleAfterUpdate(3, store) { error("database not ready") } }
        assertTrue(result.isFailure)
        assertEquals(2L, store.value)

        var runs = 0
        assertTrue(rescheduleAfterUpdate(3, store) { runs++ })
        assertEquals(1, runs)
    }

    @Test
    fun fileStore_roundTrips_andMissingOrBadFilesReadAsNull() {
        val dir = Files.createTempDirectory("after-update").toFile()
        try {
            val file = File(dir, "last_version")
            val store = FileLastVersionStore(file)
            assertNull(store.read())
            store.write(3)
            assertEquals(3L, store.read())
            file.writeText("not a number")
            assertNull(store.read())
        } finally {
            dir.deleteRecursively()
        }
    }
}
