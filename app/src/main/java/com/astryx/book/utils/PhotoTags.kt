package com.astryx.book.utils

/** One of Facebook's music tags (a mood or a theme; the music panel's Browse categories are tags too). */
data class MusicTag(val name: String, val id: String)

/**
 * The music picker's songs for a photo: Facebook's caption of it (the alt text it writes for a photo
 * in the story editor, "May be an image of 2 people, beach, ocean and twilight") read as concepts, and
 * the concepts as Facebook's music tags, the scene's first (Christmas, a beach, a birthday), the mood
 * of what's in it after (people smiling, nature). Facebook's own app suggests songs for the photo; its
 * website doesn't, but every song there carries tags, and its music query takes any tag
 * (story_music.js askTag). The tags' ids were read from Facebook's answers on the emulator
 * (2026-12-10), each giving songs; the live checks ask for every one. The captions are in the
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

    // What a caption's concept is about (any of these words in it, or their plural), and its tags.
    // In order: a concept of an earlier row gives its tags first.
    private class Scene(words: String, vararg val tags: MusicTag) {
        val pattern = Regex("\\b(?:" + words.split(",").joinToString("|") { Regex.escape(it.trim()) } + ")(?:s|es)?\\b")
    }

    private val SCENES = listOf(
        Scene("christmas, santa, ornament, wreath, reindeer", CHRISTMAS, WINTER),
        // Lit candles alone aren't a birthday (a Hanukkah menorah got birthday songs, 2026-12-11).
        Scene("menorah, hanukkah, dreidel, diwali, diya, kwanzaa, ramadan, eid", CELEBRATORY, PEACEFUL),
        Scene("birthday, cake, balloon, cupcake", BIRTHDAY, CELEBRATORY),
        Scene("wedding, bride, groom, kissing, couple, heart, rose", LOVE, ROMANTIC),
        Scene("party, fireworks, confetti, concert, stage, crowd, nightclub, dancing, disco, festival", PARTY, DANCY, ENERGETIC),
        Scene("snow, ski, skiing, snowman, snowboard, winter", WINTER, PEACEFUL),
        Scene("beach, ocean, sea, sand, surfing, swimming, swimwear, pool, palm tree, boat, island, coast, shore", BEACH, SUMMER, CHILL),
        Scene("twilight, sunset, sunrise, dusk, sun", SUNSET, DREAMY),
        Scene("graduation, diploma", INSPIRATIONAL, CELEBRATORY),
        Scene("airplane, aircraft, airport, train, suitcase, luggage, landmark, tower, monument", TRAVEL, VACATION),
        Scene("car, road, motorcycle, highway, vehicle, truck", DRIVING, ENERGETIC),
        Scene("sport, football, soccer, basketball, tennis, gym, running, bicycle, cycling, stadium", ENERGETIC, UPBEAT),
        Scene("baby, child, children, toddler, kid, family", FAMILY, HAPPY),
        Scene("dog, cat, puppy, kitten, pet, animal, bird, horse", FUN, HAPPY),
        Scene("coffee, breakfast, tea", MORNING, CHILL),
        Scene("food, dessert, pizza, burger, meal, dish, ice cream, fruit, cookie", GROOVY, HAPPY),
        Scene("wine, beer, cocktail, drink, bar", GROOVY, CHILL),
        Scene("night, moon, stars", DREAMY, CHILL),
        Scene("candle, candlelight, fireplace, campfire, lantern", DREAMY, PEACEFUL, CHILL),
        Scene("city, skyscraper, street, cityscape", GROOVY, UPBEAT),
        Scene("flower, blossom, bloom, tulip, daisy, daffodil, narcissus, sunflower, bouquet, garden", BRIGHT, CAREFREE, PEACEFUL),
        Scene("mountain, lake, river, forest, tree, nature, grass, plant, field, sky, cloud, hiking, outdoors, waterfall, park", PEACEFUL, CAREFREE, DREAMY),
        Scene("smiling, people, person, friends, selfie, group, laughing", HAPPY, BRIGHT),
    )

    /** Every tag a caption can give (the live checks ask Facebook for each). */
    val ALL: List<MusicTag> = SCENES.flatMap { it.tags.toList() }.distinct()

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

    /** The tags for the photo [caption] describes, at most [max]: the scene's first. */
    fun forCaption(caption: String, max: Int = MAX_TAGS): List<MusicTag> {
        val concepts = concepts(caption)
        return SCENES.filter { scene -> concepts.any { scene.pattern.containsMatchIn(it) } }
            .flatMap { it.tags.toList() }.distinct().take(max)
    }

    /** [lists] taken in turn, a song from each (each song once), at most [max]. */
    fun interleave(lists: List<List<Song>>, max: Int = MAX_SONGS): List<Song> {
        val seen = mutableSetOf<String>()
        val songs = mutableListOf<Song>()
        for (i in 0 until (lists.maxOfOrNull { it.size } ?: 0)) {
            for (list in lists) list.getOrNull(i)?.takeIf { seen.add(it.id) }?.let { songs += it }
        }
        return songs.take(max)
    }

    /** How many tags a photo gets songs for (each about 20 songs), and how many of them are shown. */
    const val MAX_TAGS = 3
    const val MAX_SONGS = 30
}
