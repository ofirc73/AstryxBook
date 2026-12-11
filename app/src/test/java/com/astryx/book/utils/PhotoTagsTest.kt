package com.astryx.book.utils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * PhotoTags: Facebook's caption of a photo (its generated alt text, in the forms read from the feed
 * and the story editor, 2026-12-10) read as concepts, the concepts as Facebook's music tags.
 */
class PhotoTagsTest {

    @Test
    fun aCaption_isReadAsWhatItNames() {
        assertEquals(listOf("2 people", "beach", "ocean", "twilight"), PhotoTags.concepts("May be an image of 2 people, beach, ocean and twilight"))
        assertEquals(listOf("christmas tree", "text"), PhotoTags.concepts("May be an image of christmas tree and text"))
        assertEquals(listOf("1 person", "smiling"), PhotoTags.concepts("May be a selfie of 1 person and smiling"))
        assertEquals(listOf("indian paintbrush", "grass"), PhotoTags.concepts("May be an image of Indian paintbrush and grass"))
    }

    @Test
    fun aCaptionNamingNothing_orASignsWords_givesNoConcepts() {
        assertEquals(emptyList<String>(), PhotoTags.concepts("May be an illustration"))
        assertEquals(emptyList<String>(), PhotoTags.concepts("No photo description available."))
        // The words a sign says aren't what's in the photo.
        assertEquals(listOf("text that"), PhotoTags.concepts("May be an image of text that says 'BEACH PARTY, TONIGHT'"))
        assertEquals(emptyList<MusicTag>(), PhotoTags.forCaption("May be an image of text that says \"Happy birthday\""))
    }

    @Test
    fun aDescription_isToldFromFacebooksStandIn() {
        assertTrue(PhotoTags.described("May be an illustration"))
        assertTrue(PhotoTags.described("may be an image of dog"))
        assertFalse(PhotoTags.described("No photo description available."))
        assertFalse(PhotoTags.described("Maybe"))
    }

    @Test
    fun theScenesTags_comeBeforeTheMoods() {
        assertEquals(listOf(PhotoTags.BEACH, PhotoTags.SUMMER, PhotoTags.CHILL),
            PhotoTags.forCaption("May be an image of 2 people, beach, ocean and twilight"))
        assertEquals(listOf(PhotoTags.CHRISTMAS, PhotoTags.WINTER, PhotoTags.PEACEFUL),
            PhotoTags.forCaption("May be an image of christmas tree and text"))
        assertEquals(listOf(PhotoTags.BIRTHDAY, PhotoTags.CELEBRATORY, PhotoTags.FAMILY),
            PhotoTags.forCaption("May be an image of child, birthday cake and candles"))
        assertEquals(listOf(PhotoTags.HAPPY, PhotoTags.BRIGHT), PhotoTags.forCaption("May be an image of 1 person and smiling"))
        // Plurals; a word only as a whole word ("sunglasses" isn't the sun).
        assertEquals(listOf(PhotoTags.FUN, PhotoTags.HAPPY), PhotoTags.forCaption("May be an image of dogs and sunglasses"))
        assertEquals(listOf(PhotoTags.SUNSET, PhotoTags.DREAMY), PhotoTags.forCaption("May be an image of sun", max = 2))
    }

    // Read on the phone 2026-12-11: a Hanukkah menorah's lit candles got birthday songs, and white
    // narcissus flowers only nature's calm moods.
    @Test
    fun candlesAlone_arentABirthday_andFlowersAreBright() {
        assertEquals(listOf(PhotoTags.DREAMY, PhotoTags.PEACEFUL, PhotoTags.CHILL), PhotoTags.forCaption("May be an image of candle"))
        assertEquals(listOf(PhotoTags.CELEBRATORY, PhotoTags.PEACEFUL, PhotoTags.DREAMY),
            PhotoTags.forCaption("May be an image of menorah and candles"))
        assertEquals(listOf(PhotoTags.BRIGHT, PhotoTags.CAREFREE, PhotoTags.PEACEFUL), PhotoTags.forCaption("May be an image of daffodil and flowers"))
        assertEquals(listOf(PhotoTags.BRIGHT, PhotoTags.CAREFREE, PhotoTags.PEACEFUL), PhotoTags.forCaption("May be an image of flower and nature"))
    }

    @Test
    fun songLists_areTakenInTurn_eachSongOnce() {
        fun songs(vararg ids: String) = ids.map { Song(it, it, "", "", 0) }
        assertEquals(listOf("a", "x", "b", "c", "y"),
            PhotoTags.interleave(listOf(songs("a", "b", "c"), songs("x", "a", "y"))).map { it.id })
        assertEquals(listOf("a", "x"), PhotoTags.interleave(listOf(songs("a", "b"), songs("x", "y")), max = 2).map { it.id })
    }

    @Test
    fun everyTag_hasAnId() {
        assertTrue(PhotoTags.ALL.size >= 20)
        assertTrue(PhotoTags.ALL.all { it.id.matches(Regex("\\d{13,}")) })
        assertEquals("a tag's id given twice", PhotoTags.ALL.size, PhotoTags.ALL.map { it.id }.distinct().size)
    }
}
