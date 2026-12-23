package com.example

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.profile.TeacherPhotoStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TeacherPhotoStoreTest {

    @Test
    fun `centerCropSquareAndScale crops landscape bitmap cleanly to square`() {
        val landscape = Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(13, 79, 75))
        }
        val squared = TeacherPhotoStore.centerCropSquareAndScale(landscape, maxSizePx = 128)
        assertEquals(128, squared.width)
        assertEquals(128, squared.height)
    }

    @Test
    fun `saveBitmap loadPhoto and deletePhoto persist per user`() = runTest {
        val tempDir = Files.createTempDirectory("teacher_photo_test").toFile()
        try {
            val store = TeacherPhotoStore(tempDir)
            assertNull(store.loadPhoto("guru_1"))

            val bmp = Bitmap.createBitmap(100, 80, Bitmap.Config.ARGB_8888).apply {
                eraseColor(Color.BLUE)
            }
            val saved = store.saveBitmap("guru_1", bmp)
            assertTrue(saved.isSuccess)

            val loaded = store.loadPhoto("guru_1")
            assertNotNull(loaded)
            assertEquals(80, loaded!!.width)
            assertEquals(80, loaded.height)
            assertNull(store.loadPhoto("guru_lain"))

            store.deletePhoto("guru_1")
            assertNull(store.loadPhoto("guru_1"))
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
