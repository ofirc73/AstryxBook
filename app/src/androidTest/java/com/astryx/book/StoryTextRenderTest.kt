package com.astryx.book
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.Paint
import android.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.astryx.book.utils.StoryText
import com.astryx.book.utils.StoryTextLayer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.math.abs

/**
 * A story's photo with the native share screen's texts drawn onto it (StoryText.render), or made
 * smaller for the music picker (StoryText.shrink), on a real canvas: what goes to Facebook in place
 * of the shared photo. No live check: nothing of it depends
 * on Facebook's page.
 */
@RunWith(AndroidJUnit4::class)
class StoryTextRenderTest {
    private val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "story_text_test").apply { mkdirs() }

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    private fun photo(name: String, width: Int, height: Int): File {
        val file = File(dir, name)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.DKGRAY) }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        return file
    }

    @Test
    fun render_drawsTheTextOntoThePhoto_atItsPlace() {
        val source = photo("photo.jpg", 600, 1000)
        val out = File(dir, "out.jpg")
        val layer = StoryTextLayer("MMMM", color = Color.WHITE, background = true, x = 0.5f, y = 0.2f, size = 0.12f)
        assertTrue(StoryText.render(source, listOf(layer), out))
        val drawn = BitmapFactory.decodeFile(out.path)
        assertEquals(600, drawn.width)
        assertEquals(1000, drawn.height)
        // The white box at the text's place, the photo's grey elsewhere.
        val box = StoryText.bounds(layer, 600, 1000)
        val inBox = drawn.getPixel(box.left.toInt() + 4, box.centerY().toInt())
        assertTrue("no box where the text is: ${Integer.toHexString(inBox)}", Color.red(inBox) > 200)
        assertTrue("the photo changed away from the text", Color.red(drawn.getPixel(300, 900)) < 100)
    }

    @Test
    fun render_keepsAPhotoWithinTheStorySize() {
        val source = photo("big.jpg", 4096, 3072)
        val out = File(dir, "big_out.jpg")
        assertTrue(StoryText.render(source, listOf(StoryTextLayer("x")), out))
        val drawn = BitmapFactory.decodeFile(out.path)
        assertEquals(StoryText.STORY_MAX_SIDE, maxOf(drawn.width, drawn.height))
        assertEquals(4096f / 3072, drawn.width.toFloat() / drawn.height, 0.01f)
    }

    @Test
    fun render_failsOnAFileThatIsntAPhoto() {
        val notAPhoto = File(dir, "text.jpg").apply { writeText("not a photo") }
        assertFalse(StoryText.render(notAPhoto, listOf(StoryTextLayer("x")), File(dir, "none.jpg")))
    }

    // A camera's photo with fine detail: at the size Facebook shows a story, its smaller copy looks
    // like the photo itself.
    @Test
    fun shrink_makesALargePhotoStorySized_andKeepsHowItLooks() {
        val photo = Bitmap.createBitmap(3000, 4000, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(photo).apply { drawColor(0xFF4A78A8.toInt()) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.textSize = 80f
        for (row in 0 until 25) {
            paint.color = if (row % 2 == 0) Color.WHITE else 0xFF7A1F2B.toInt()
            canvas.drawText("Fine detail 0123456789 ".repeat(8), 0f, 160f * (row + 1), paint)
        }
        val source = File(dir, "camera.jpg")
        source.outputStream().use { photo.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        photo.recycle()
        val out = File(dir, "camera_story.jpg")
        assertTrue(StoryText.shrink(source, out))
        val small = BitmapFactory.decodeFile(out.path)
        assertEquals(1536 to StoryText.STORY_MAX_SIDE, small.width to small.height)
        // 2.8 on the emulator (2026-12-22); a copy of 1024 px gave 5.9, one of JPEG quality 50 4.9.
        val difference = difference(shown(source), shown(out))
        assertTrue("the smaller copy looks different: $difference of 255 a pixel", difference < 4)
    }

    // The photo as a story shows it, 1080 px wide.
    private fun shown(file: File): IntArray {
        val photo = StoryText.decode(file, 1440)!!
        assertEquals(1080 to 1440, photo.width to photo.height)
        return IntArray(1080 * 1440).also { photo.getPixels(it, 0, 1080, 0, 0, 1080, 1440) }
    }

    private fun difference(a: IntArray, b: IntArray): Double = a.indices.sumOf {
        abs(Color.red(a[it]) - Color.red(b[it])) + abs(Color.green(a[it]) - Color.green(b[it])) + abs(Color.blue(a[it]) - Color.blue(b[it]))
    } / (3.0 * a.size)

    // A phone's camera takes photos in Display P3: read as plain sRGB, the copy's colours would be dull.
    @Test
    fun shrink_keepsAPhotosColours() {
        val p3 = ColorSpace.get(ColorSpace.Named.DISPLAY_P3)
        val source = File(dir, "p3.jpg")
        val red = Color.pack(1f, 0f, 0f, 1f, p3)
        Bitmap.createBitmap(2400, 3000, Bitmap.Config.ARGB_8888, false, p3).run {
            eraseColor(red)
            source.outputStream().use { compress(Bitmap.CompressFormat.JPEG, 95, it) }
        }
        val out = File(dir, "p3_story.jpg")
        assertTrue(StoryText.shrink(source, out))
        val small = BitmapFactory.decodeFile(out.path)
        assertEquals("the copy lost the photo's colour space", BitmapFactory.decodeFile(source.path).colorSpace, small.colorSpace)
        assertTrue("the colours changed", small.getColor(500, 500).convert(p3).red() > 0.98f)
    }

    @Test
    fun shrink_turnsAPhotoAsItsExifSays() {
        val source = photo("turned.jpg", 4000, 3000)
        ExifInterface(source.path).run {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }
        val out = File(dir, "turned_story.jpg")
        assertTrue(StoryText.shrink(source, out))
        val small = BitmapFactory.decodeFile(out.path)
        assertEquals(1536 to 2048, small.width to small.height)
    }

    @Test
    fun shrink_leavesASmallPhoto_aPng_andNoPhotoAsTheyAre() {
        val out = File(dir, "left.jpg")
        assertFalse(StoryText.shrink(photo("small.jpg", 1536, 2048), out))
        val png = File(dir, "screenshot.png")
        png.outputStream().use { Bitmap.createBitmap(1200, 3000, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertFalse(StoryText.shrink(png, out))
        assertFalse(StoryText.shrink(File(dir, "text.jpg").apply { writeText("not a photo") }, out))
        assertFalse("a copy was written", out.exists())
    }
}
