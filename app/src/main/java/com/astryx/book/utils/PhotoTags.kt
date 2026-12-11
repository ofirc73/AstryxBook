package com.astryx.book.utils

/** One of Facebook's music tags (a mood or a theme; the music panel's Browse categories are tags too). */
data class MusicTag(val name: String, val id: String)

/**
 * The music picker's songs for a photo: Facebook's caption of it (the alt text it writes for a photo
 * in the story editor, "May be an image of 2 people, beach, ocean and twilight") read as concepts, and
 * the concepts as searches of Facebook's music and as its music tags, the scene's first (Christmas, a
 * beach, a birthday), the mood of what's in it after (people smiling, nature). Facebook's own app
 * suggests songs for the photo; its website doesn't, but its music search finds the well-known songs
 * about a scene ("flowers": Miley Cyrus first), every song there carries tags, and its music query
 * takes any tag, which gives mostly library songs of that mood (story_music.js askSearch, askTag). The
 * tags' ids were read from Facebook's answers on the emulator (2026-12-10), each giving songs; each
 * search's songs were read there 2026-12-11 (a scene whose search gave only library songs, such as
 * travel, nature or food, has none); the live checks ask for every one. The captions are in the
 * language of the user's Facebook: only English ones are read.
 */
object PhotoTags {
    val CHRISTMAS = MusicTag("Christmas", "1858362414207838")
    val WINTER = MusicTag("Winter Vibes", "3812470188839801")
    val BIRTHDAY = MusicTag("Birthday", "1672174239536836")
    val CELEBRATORY = MusicTag("Celebratory", "2300004740087693")
    val LOVE = MusicTag("Love", "1227920177310851")
    val ROMANTIC = MusicTag("Romantic", "3103059589765182")
    val PARTY = MusicTag("party", "1818561031546613")
    val DANCY = MusicTag("Dancy", "2500347106642668")
    val ENERGETIC = MusicTag("Energetic", "2233982530008128")
    val PEACEFUL = MusicTag("Peaceful", "2289766824434544")
    val BEACH = MusicTag("Beach", "2239901789414553")
    val SUMMER = MusicTag("summer", "1852590074836166")
    val CHILL = MusicTag("Chill", "2148480685186215")
    val SUNSET = MusicTag("Sunset", "1486455808123304")
    val DREAMY = MusicTag("Dreamy", "2244102132328619")
    val TRAVEL = MusicTag("travel", "2258346514238231")
    val VACATION = MusicTag("vacation", "1733157456807020")
    val DRIVING = MusicTag("Driving", "1564834006948607")
    val UPBEAT = MusicTag("Upbeat", "1324701624296130")
    val FAMILY = MusicTag("Family", "1873296126048920")
    val HAPPY = MusicTag("Happy", "2220492084687628")
    val FUN = MusicTag("Fun", "2549948591704506")
    val MORNING = MusicTag("Morning", "1797553690291613")
    val GROOVY = MusicTag("Groovy", "2999070606830864")
    val INSPIRATIONAL = MusicTag("Inspirational", "1687340358055529")
    val BRIGHT = MusicTag("Bright", "3016803341694578")
    val CAREFREE = MusicTag("Carefree", "2559923164096914")

    // What a caption's concept is about (any of these words in it, or their plural), what to search
    // Facebook's music for (null: nothing a search finds well-known songs for), and its tags. In
    // order: a concept of an earlier row gives its search and tags first.
    private class Scene(words: String, val search: String?, vararg val tags: MusicTag) {
        val pattern = Regex("\\b(?:" + words.split(",").joinToString("|") { Regex.escape(it.trim()) } + ")(?:s|es)?\\b")
    }

    private val SCENES = listOf(
        Scene("christmas, santa, ornament, wreath, reindeer", "christmas", CHRISTMAS, WINTER),
        // Lit candles alone aren't a birthday (a Hanukkah menorah got birthday songs, 2026-12-11).
        Scene("menorah, hanukkah, chanukah, dreidel", "hanukkah", CELEBRATORY, PEACEFUL),
        Scene("diwali, diya", "diwali", CELEBRATORY, PEACEFUL),
        Scene("ramadan, eid", "ramadan", CELEBRATORY, PEACEFUL),
        Scene("birthday, cake, balloon, cupcake", "happy birthday", BIRTHDAY, CELEBRATORY),
        Scene("wedding, bride, groom", "wedding", LOVE, ROMANTIC),
        Scene("kissing, couple, heart, rose", "love", LOVE, ROMANTIC),
        Scene("party, fireworks, confetti, concert, stage, crowd, nightclub, dancing, disco, festival", "party", PARTY, DANCY, ENERGETIC),
        Scene("snow, ski, skiing, snowman, snowboard, winter", "snow", WINTER, PEACEFUL),
        Scene("beach, ocean, sea, sand, surfing, swimming, swimwear, pool, palm tree, boat, island, coast, shore", "beach", BEACH, SUMMER, CHILL),
        Scene("twilight, sunset, sunrise, dusk, sun", "sunset", SUNSET, DREAMY),
        Scene("graduation, diploma", null, INSPIRATIONAL, CELEBRATORY),
        Scene("airplane, aircraft, airport, train, suitcase, luggage, landmark, tower, monument", null, TRAVEL, VACATION),
        Scene("car, road, motorcycle, highway, vehicle, truck", "driving", DRIVING, ENERGETIC),
        Scene("sport, football, soccer, basketball, tennis, gym, running, bicycle, cycling, stadium", null, ENERGETIC, UPBEAT),
        Scene("baby, child, children, toddler, kid", "baby", FAMILY, HAPPY),
        Scene("family", "family", FAMILY, HAPPY),
        Scene("dog, puppy", "dog", FUN, HAPPY),
        Scene("cat, kitten", "cat", FUN, HAPPY),
        Scene("pet, animal, bird, horse", null, FUN, HAPPY),
        Scene("coffee, breakfast, tea", "coffee", MORNING, CHILL),
        Scene("food, dessert, pizza, burger, meal, dish, ice cream, fruit, cookie", null, GROOVY, HAPPY),
        Scene("wine, beer, cocktail, drink, bar", "cheers", GROOVY, CHILL),
        Scene("night, moon, stars", "moonlight", DREAMY, CHILL),
        Scene("candle, candlelight, fireplace, campfire, lantern", "candlelight", DREAMY, PEACEFUL, CHILL),
        Scene("city, skyscraper, street, cityscape", "city", GROOVY, UPBEAT),
        // Facebook may name only the plant ("May be an image of Lewisia", a photo it had called "pasque
        // flower and Lewisia" earlier that day, the phone 2026-12-11): flowers by name too.
        Scene("flower, blossom, bloom, bouquet, garden, tulip, daisy, daisies, daffodil, narcissus, sunflower, lewisia, crocus, " +
            "anemone, orchid, lily, lilies, poppy, poppies, peony, peonies, lavender, hibiscus, magnolia, iris, lotus, jasmine, " +
            "marigold, carnation, hydrangea, dahlia, chrysanthemum, camellia, azalea, begonia, geranium, petunia, cyclamen, " +
            "gerbera, freesia, zinnia, snowdrop, hyacinth, bluebell, buttercup, primrose, lilac, wildflower", "flowers", BRIGHT, CAREFREE, PEACEFUL),
        Scene("mountain, lake, river, forest, tree, nature, grass, plant, field, sky, cloud, hiking, outdoors, waterfall, park", null, PEACEFUL, CAREFREE, DREAMY),
        Scene("smiling, people, person, friends, selfie, group, laughing", null, HAPPY, BRIGHT),
    )

    // In a holiday ([Holidays]), what in a photo shows it: its scene comes first. Facebook describes
    // what a photo shows, never the occasion (a lit Hanukkiah: "candle holder", the phone 2026-12-11).
    private val HOLIDAY_SCENES = mapOf(
        Holiday.HANUKKAH to Scene("candle, candlelight, candelabra, candlestick, menorah, dreidel, lights", "hanukkah", CELEBRATORY, PEACEFUL),
        Holiday.CHRISTMAS to Scene("christmas, lights, gift, present, snowman, stocking, ornament", "christmas", CHRISTMAS, WINTER),
        Holiday.NEW_YEAR to Scene("fireworks, champagne, confetti, sparkler, party", "new year", PARTY, CELEBRATORY),
        Holiday.VALENTINES to Scene("heart, rose, bouquet, couple, chocolate, kissing", "valentine", LOVE, ROMANTIC),
        Holiday.HALLOWEEN to Scene("pumpkin, costume, skull, ghost, mask, candy", "halloween", FUN, PARTY),
        Holiday.EASTER to Scene("egg, bunny, rabbit, chick", "easter", HAPPY, BRIGHT),
        Holiday.PASSOVER to Scene("table, meal, food, wine, family", "passover", FAMILY, CELEBRATORY),
        Holiday.ROSH_HASHANAH to Scene("apple, honey, pomegranate, table, meal, food, wine, family", "shana tova", FAMILY, CELEBRATORY),
        Holiday.RAMADAN to Scene("lantern, crescent, moon, table, meal, food, family, mosque", "ramadan", PEACEFUL, FAMILY),
        Holiday.EID to Scene("lantern, crescent, table, meal, food, dessert, family, mosque", "eid mubarak", CELEBRATORY, FAMILY),
        Holiday.DIWALI to Scene("candle, lamp, diya, lights, fireworks, rangoli", "diwali", CELEBRATORY, BRIGHT),
        Holiday.LUNAR_NEW_YEAR to Scene("lantern, dragon, fireworks, envelope", "chinese new year", CELEBRATORY, HAPPY),
    )

    /** Every tag a caption can give (the live checks ask Facebook for each). */
    val ALL: List<MusicTag> = (HOLIDAY_SCENES.values + SCENES).flatMap { it.tags.toList() }.distinct()

    /** Every search a caption can give (the live checks ask Facebook for each). */
    val SEARCHES: List<String> = (HOLIDAY_SCENES.values + SCENES).mapNotNull { it.search }.distinct()

    /**
     * Whether [caption] is a description Facebook wrote ("May be ..."), not its stand-in for a photo
     * it hasn't described ("No photo description available.", or one in another language).
     */
    fun described(caption: String) = Regex("^\\s*may be\\b", RegexOption.IGNORE_CASE).containsMatchIn(caption)

    /**
     * What [caption] says is in the photo: "May be an image of 2 people, beach and ocean" gives "2
     * people", "beach" and "ocean". The text it quotes ("text that says '...'", a sign's words) isn't
     * what's in the photo; a caption without "of" ("May be an illustration") names nothing.
     */
    fun concepts(caption: String): List<String> {
        val text = caption.replace(Regex("says\\s+(?:'[^']*'|\"[^\"]*\"|\u201C[^\u201D]*\u201D|\u2018[^\u2019]*\u2019)"), " ")
        val named = Regex("^\\s*may be (?:an? )?[\\w ]*? of (.*)$", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)
            ?: return emptyList()
        return named.split(Regex(",\\s*|\\s+and\\s+")).map { it.trim().trimEnd('.').lowercase() }.filter { it.isNotEmpty() }
    }

    /** The tags for the photo [caption] describes, at most [max]: the scene's first, a [holidays]' before all. */
    fun forCaption(caption: String, max: Int = MAX_TAGS, holidays: Set<Holiday> = emptySet()): List<MusicTag> =
        scenes(caption, holidays).flatMap { it.tags.toList() }.distinct().take(max)

    /**
     * What to search Facebook's music for, for the photo [caption] describes, at most [max]: the
     * words written on it first ([texts], [textSearch]), then a [holidays]' it shows, then its
     * scenes'.
     */
    fun searchesFor(caption: String, max: Int = MAX_SEARCHES, holidays: Set<Holiday> = emptySet(), texts: List<String> = emptyList()): List<String> =
        (listOfNotNull(textSearch(texts)) + scenes(caption, holidays).mapNotNull { it.search }).distinct().take(max)

    /** What to search Facebook's music for, for the [holidays] (in Holiday's order): "hanukkah", "christmas"... */
    fun holidaySearches(holidays: Set<Holiday>): List<String> =
        Holiday.entries.filter { it in holidays }.mapNotNull { HOLIDAY_SCENES[it]?.search }.distinct()

    /**
     * The words written on a photo ([texts], its text layers), as a search: "Happy Hanukkah", "חג
     * שמח", in any language, said by its maker. Only a short one ([TEXT_WORDS] words, [TEXT_CHARS]
     * characters): a sentence finds songs that share a word with it. All the layers together, else
     * the first that's short enough; null for none.
     */
    fun textSearch(texts: List<String>): String? {
        fun short(text: String) = text.split(' ').size <= TEXT_WORDS && text.length <= TEXT_CHARS
        val written = texts.map { it.replace(Regex("\\s+"), " ").trim() }.filter { it.isNotEmpty() }
        return written.joinToString(" ").takeIf { it.isNotEmpty() && short(it) } ?: written.firstOrNull(::short)
    }

    // The scenes [caption]'s concepts are of: the [holidays]' (in Holiday's order), then SCENES'.
    private fun scenes(caption: String, holidays: Set<Holiday>): List<Scene> {
        val concepts = concepts(caption)
        val scenes = Holiday.entries.filter { it in holidays }.mapNotNull { HOLIDAY_SCENES[it] } + SCENES
        return scenes.filter { scene -> concepts.any { scene.pattern.containsMatchIn(it) } }
    }

    /**
     * The photo's songs, most relevant first (the user: a Hanukkiah's "hanukkah" and "candlelight"
     * songs taken in turn put Leonard Cohen's "Winter Lady" second): its searches' first
     * [SEARCH_SONGS] each (well-known songs about what's in it), then its tags' (its moods' songs),
     * each [byRelevance], each song once, at most [MAX_SONGS]. Searches and tags come already ranked
     * ([searchesFor], [forCaption]).
     */
    fun forPhoto(searched: List<List<Song>>, tagged: List<List<Song>>): List<Song> =
        (byRelevance(searched.map { it.take(SEARCH_SONGS) }) + byRelevance(tagged)).distinctBy { it.id }.take(MAX_SONGS)

    /**
     * The songs of [lists], each list's in turn (the most relevant list's first), each song once: in a
     * list, the songs other lists found too first (more of them, sooner), then in the list's own order.
     */
    fun byRelevance(lists: List<List<Song>>): List<Song> {
        val found = lists.flatMap { list -> list.distinctBy { it.id } }.groupingBy { it.id }.eachCount()
        val seen = mutableSetOf<String>()
        return lists.flatMap { list -> list.filter { seen.add(it.id) }.sortedByDescending { found[it.id] } }
    }

    /**
     * How many tags and searches a photo gets songs for (each about 20 songs), how many of a search's
     * are taken (its later ones are less about the photo: "candles" gave Candlebox), and how many of
     * them all are shown.
     */
    const val MAX_TAGS = 3
    const val MAX_SEARCHES = 3
    const val SEARCH_SONGS = 8
    private const val TEXT_WORDS = 5
    private const val TEXT_CHARS = 40
    const val MAX_SONGS = 30
}
