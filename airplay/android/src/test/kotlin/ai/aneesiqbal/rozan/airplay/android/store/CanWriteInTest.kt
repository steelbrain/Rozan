package ai.aneesiqbal.rozan.airplay.android.store

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CanWriteInTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val readOnly = ArrayList<File>()
    private val closed = ArrayList<File>()

    @After
    fun restore() {
        // TemporaryFolder cannot delete what it may not write or enter.
        for (dir in readOnly) dir.setWritable(true)
        for (dir in closed) dir.setExecutable(true)
    }

    private fun readOnly(dir: File): File {
        dir.mkdirs()
        assertTrue(dir.setWritable(false))
        readOnly += dir
        return dir
    }

    @Test
    fun aWritableFolderCanBeWritten() {
        assertTrue(canWriteIn(temp.newFolder("airplay")))
    }

    @Test
    fun aMissingFolderIsCreated() {
        val dir = File(temp.root, "no_backup/airplay")
        assertTrue(canWriteIn(dir))
        assertTrue(dir.isDirectory)
    }

    @Test
    fun aFolderThatCannotBeCreatedCannotBeWritten() {
        // A file is in its place.
        val blocked = File(temp.root, "no_backup")
        blocked.writeText("")
        assertFalse(canWriteIn(File(blocked, "airplay")))
    }

    @Test
    fun aMissingFolderInAReadOnlyOneCannotBeWritten() {
        val parent = readOnly(File(temp.root, "no_backup"))
        val dir = File(parent, "airplay")
        assertFalse(canWriteIn(dir))
        assertFalse(dir.exists())
    }

    @Test
    fun aFolderInsideOneThatCannotBeEnteredCannotBeWritten() {
        // As on the TV: the app's data folder still belongs to the removed copy's uid.
        val parent = File(temp.root, "no_backup")
        val dir = File(parent, "airplay")
        dir.mkdirs()
        assertTrue(parent.setExecutable(false))
        closed += parent
        assertFalse(canWriteIn(dir))
    }

    @Test
    fun aReadOnlyFolderCannotBeWritten() {
        assertFalse(canWriteIn(readOnly(File(temp.root, "airplay"))))
    }
}
