package com.astryx.book.utils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * PhotoTags: Facebook's caption of a photo (its generated alt text, in the forms read from the feed
 * and the story editor, 2026-12-10) read as concepts, the concepts as searches of Facebook's music
 * and as its music tags.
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

    // A scene's search finds the well-known songs about it; a raw concept could miss ("narcissus"
    // found songs about narcissists, 2026-12-11), so each scene has its own.
    @Test
    fun theScenesSearches_comeFirst_andAConceptIsSearchedByItsScene() {
        assertEquals(listOf("hanukkah", "candlelight"), PhotoTags.searchesFor("May be an image of menorah and candles"))
        assertEquals(listOf("flowers"), PhotoTags.searchesFor("May be an image of narcissus and grass"))
        // A flower named only by its plant (Facebook's caption of the user's photo, 2026-12-11).
        assertEquals(listOf("flowers"), PhotoTags.searchesFor("May be an image of Lewisia"))
        assertEquals(listOf("flowers"), PhotoTags.searchesFor("May be an image of crocuses and lilies"))
        assertEquals(listOf("happy birthday", "baby"), PhotoTags.searchesFor("May be an image of child, birthday cake and candles", max = 2))
        assertEquals(listOf("dog"), PhotoTags.searchesFor("May be an image of dog and suitcase"))
        // A scene no search finds well-known songs for (travel, nature, people) has none.
        assertEquals(emptyList<String>(), PhotoTags.searchesFor("May be an image of 2 people, mountain and airplane"))
        assertTrue(PhotoTags.SEARCHES.size >= 15)
    }

    // Read on the phone 2026-12-11: Facebook described a lit Hanukkiah as a "candle holder". In a
    // holiday, what shows it is the holiday's first; the rest of the year, and what doesn't show it,
    // as on any day.
    @Test
    fun inAHoliday_whatShowsIt_isItsFirst() {
        val hanukkiah = "May be an image of candle holder"
        val december = setOf(Holiday.HANUKKAH, Holiday.CHRISTMAS)
        assertEquals(listOf("hanukkah", "candlelight"), PhotoTags.searchesFor(hanukkiah, holidays = december))
        assertEquals(listOf(PhotoTags.CELEBRATORY, PhotoTags.PEACEFUL, PhotoTags.DREAMY), PhotoTags.forCaption(hanukkiah, holidays = december))
        assertEquals(listOf("candlelight"), PhotoTags.searchesFor(hanukkiah))
        assertEquals(listOf("dog"), PhotoTags.searchesFor("May be an image of dog", holidays = december))
        // Lights in both of December's holidays: each, in Holiday's order.
        assertEquals(listOf("hanukkah", "christmas"), PhotoTags.searchesFor("May be an image of lights", holidays = december))
        assertEquals(listOf("diwali", "candlelight"), PhotoTags.searchesFor("May be an image of candle", holidays = setOf(Holiday.DIWALI)))
        assertEquals(listOf("halloween"), PhotoTags.searchesFor("May be an image of 2 people and pumpkin", holidays = setOf(Holiday.HALLOWEEN)))
        assertEquals(listOf("shana tova", "family"), PhotoTags.searchesFor("May be an image of family and table", holidays = setOf(Holiday.ROSH_HASHANAH)))
        // A holiday's own searches (the songs shown before the photo's description comes), in Holiday's order.
        assertEquals(listOf("hanukkah", "christmas"), PhotoTags.holidaySearches(setOf(Holiday.CHRISTMAS, Holiday.HANUKKAH)))
        assertEquals(emptyList<String>(), PhotoTags.holidaySearches(emptySet()))
        assertTrue(Holiday.entries.all { PhotoTags.holidaySearches(setOf(it)).single() in PhotoTags.SEARCHES })
        // Each holiday's search is among those the live check asks Facebook for.
        assertTrue(listOf("new year", "valentine", "easter", "passover", "ramadan", "eid mubarak", "chinese new year").all { it in PhotoTags.SEARCHES })
    }

    // What's written on the photo is its first search, in any language; only a short text.
    @Test
    fun theWordsWrittenOnThePhoto_areItsFirstSearch() {
        assertEquals(listOf("Happy Hanukkah", "hanukkah", "candlelight"),
            PhotoTags.searchesFor("May be an image of candle holder", holidays = setOf(Holiday.HANUKKAH), texts = listOf("Happy  Hanukkah ")))
        assertEquals("\u05D7\u05D2 \u05E9\u05DE\u05D7", PhotoTags.textSearch(listOf("\u05D7\u05D2", "\u05E9\u05DE\u05D7")))
        assertEquals(listOf("Me and Dana"), PhotoTags.searchesFor("No photo description available.", texts = listOf("Me and Dana")))
        // A sentence finds songs sharing a word with it: none, unless a layer of its own is short.
        assertEquals(null, PhotoTags.textSearch(listOf("What a wonderful evening we had at the lake with everyone")))
        assertEquals("Summer!", PhotoTags.textSearch(listOf("Summer!", "What a wonderful evening we had at the lake with everyone")))
        assertEquals(null, PhotoTags.textSearch(listOf(" ", "")))
    }

    // Most relevant first: the first search's songs (the written text's, the holiday's), then the
    // next's, then the tags'.
    @Test
    fun aPhotosSongs_areItsSearchesFirstFew_mostRelevantFirst_thenItsTags() {
        fun songs(prefix: String, n: Int) = (1..n).map { Song("$prefix$it", "", "", "", 0) }
        val songs = PhotoTags.forPhoto(listOf(songs("a", 20), songs("b", 20)), listOf(songs("t", 20), songs("u", 20))).map { it.id }
        assertEquals(PhotoTags.MAX_SONGS, songs.size)
        assertEquals((1..PhotoTags.SEARCH_SONGS).map { "a$it" } + (1..PhotoTags.SEARCH_SONGS).map { "b$it" } + listOf("t1", "t2"),
            songs.take(2 * PhotoTags.SEARCH_SONGS + 2))
        // Without searches, the tags' alone.
        assertEquals(listOf("t1", "u1"), PhotoTags.forPhoto(emptyList(), listOf(songs("t", 1), songs("u", 1))).map { it.id })
    }

    // In a list, a song other lists found too comes first (found by more, sooner); each song once.
    @Test
    fun songLists_byRelevance_listByList_songsFoundByOthersFirst() {
        fun songs(vararg ids: String) = ids.map { Song(it, it, "", "", 0) }
        assertEquals(listOf("a", "b", "c", "x", "y"), PhotoTags.byRelevance(listOf(songs("a", "b", "c"), songs("x", "a", "y"))).map { it.id })
        assertEquals(listOf("c", "b", "a", "d"),
            PhotoTags.byRelevance(listOf(songs("a", "b", "c"), songs("c", "b", "d"), songs("c"))).map { it.id })
    }

    @Test
    fun everyTag_hasAnId() {
        assertTrue(PhotoTags.ALL.size >= 20)
        assertTrue(PhotoTags.ALL.all { it.id.matches(Regex("\\d{13,}")) })
        assertEquals("a tag's id given twice", PhotoTags.ALL.size, PhotoTags.ALL.map { it.id }.distinct().size)
    }
}
