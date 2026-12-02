package com.cynocor.cynobot.data

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale
import java.util.zip.GZIPInputStream

/**
 * Deterministic Word Chain engine ported from cyno/wordchain.py.
 * Uses the bundled 204k-word English dictionary (assets/data/words_en.txt.gz)
 * and curated A-Z kid-friendly bot word bank.
 */
class WordChainEngine(private val context: Context) {

    @Volatile
    private var dictionary: Set<String> = emptySet()

    @Volatile
    var isDictionaryReady: Boolean = false
        private set

    data class MoveResult(
        val accepted: Boolean,
        val feedback: String,
        val botWord: String? = null,
        val requiredLetter: Char,
        val streak: Int,
        val history: List<Pair<String, Boolean>> // word -> isBot
    )

    private val usedWords = mutableSetOf<String>()
    private val history = mutableListOf<Pair<String, Boolean>>()
    private var requiredLetter: Char = 't'
    private var streak: Int = 0

    fun preloadDictionary() {
        if (isDictionaryReady) return
        val set = HashSet<String>(210_000)
        try {
            context.assets.open("data/words_en.txt.gz").use { raw ->
                GZIPInputStream(raw).use { gz ->
                    BufferedReader(InputStreamReader(gz, Charsets.UTF_8)).use { br ->
                        var line = br.readLine()
                        while (line != null) {
                            val w = line.trim().lowercase(Locale.US)
                            if (w.length >= 2 && w.all { it in 'a'..'z' } && w !in BLOCKLIST) {
                                set.add(w)
                            }
                            line = br.readLine()
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback to BOT_WORDS if asset fails
            BOT_WORDS.values.flatten().forEach { set.add(it) }
        }
        dictionary = set
        isDictionaryReady = true
    }

    fun startNewRound(): MoveResult {
        usedWords.clear()
        history.clear()
        streak = 0
        val opener = OPENING_WORDS.random()
        usedWords.add(opener)
        history.add(opener to true)
        requiredLetter = opener.last()
        return MoveResult(
            accepted = true,
            feedback = "I'll start with \"${opener.replaceFirstChar { it.uppercase() }}\"! Your turn — say a word starting with '${requiredLetter.uppercaseChar()}'.",
            botWord = opener,
            requiredLetter = requiredLetter,
            streak = streak,
            history = history.toList()
        )
    }

    fun hint(): String {
        val candidates = BOT_WORDS[requiredLetter].orEmpty().filter { it !in usedWords }
        val sample = candidates.randomOrNull() ?: "try any English word"
        return "Hint: you could try \"${sample.replaceFirstChar { it.uppercase() }}\" (starts with ${requiredLetter.uppercaseChar()})."
    }

    fun submitVisitorWord(rawInput: String): MoveResult {
        val cleaned = rawInput.lowercase(Locale.US).replace(Regex("[^a-z\\s]"), " ").trim()
        val word = cleaned.split(Regex("\\s+")).lastOrNull().orEmpty()

        if (word.length < 2) {
            return MoveResult(
                accepted = false,
                feedback = "Please enter a full English word starting with '${requiredLetter.uppercaseChar()}'.",
                requiredLetter = requiredLetter,
                streak = streak,
                history = history.toList()
            )
        }
        if (word in BLOCKLIST) {
            return MoveResult(
                accepted = false,
                feedback = "Let's keep it family-friendly! Try another word starting with '${requiredLetter.uppercaseChar()}'.",
                requiredLetter = requiredLetter,
                streak = streak,
                history = history.toList()
            )
        }
        if (word.first() != requiredLetter) {
            return MoveResult(
                accepted = false,
                feedback = "\"${word.replaceFirstChar { it.uppercase() }}\" starts with '${word.first().uppercaseChar()}', but we need '${requiredLetter.uppercaseChar()}'!",
                requiredLetter = requiredLetter,
                streak = streak,
                history = history.toList()
            )
        }
        if (word in usedWords) {
            return MoveResult(
                accepted = false,
                feedback = "\"${word.replaceFirstChar { it.uppercase() }}\" was already used! Try a fresh '${requiredLetter.uppercaseChar()}' word.",
                requiredLetter = requiredLetter,
                streak = streak,
                history = history.toList()
            )
        }
        if (!isValidEnglishWord(word)) {
            return MoveResult(
                accepted = false,
                feedback = "I don't recognize \"$word\" in my dictionary. Try another '${requiredLetter.uppercaseChar()}' word!",
                requiredLetter = requiredLetter,
                streak = streak,
                history = history.toList()
            )
        }

        // Valid visitor move!
        usedWords.add(word)
        history.add(word to false)
        streak += 1

        val nextLetter = word.last()
        val botPick = pickBotWord(nextLetter)
        if (botPick == null) {
            return MoveResult(
                accepted = true,
                feedback = "Amazing! You stumped Cynobot! Final streak: $streak.",
                botWord = null,
                requiredLetter = nextLetter,
                streak = streak,
                history = history.toList()
            )
        }

        usedWords.add(botPick)
        history.add(botPick to true)
        requiredLetter = botPick.last()
        return MoveResult(
            accepted = true,
            feedback = "Nice! I say \"${botPick.replaceFirstChar { it.uppercase() }}\" — your turn with '${requiredLetter.uppercaseChar()}'!",
            botWord = botPick,
            requiredLetter = requiredLetter,
            streak = streak,
            history = history.toList()
        )
    }

    private fun isValidEnglishWord(w: String): Boolean {
        if (!isDictionaryReady) return BOT_WORDS[w.first()]?.contains(w) == true || w.length >= 3
        if (w in dictionary) return true
        // Simple inflection fallback
        if (w.endsWith("s") && w.dropLast(1) in dictionary) return true
        if (w.endsWith("es") && w.dropLast(2) in dictionary) return true
        if (w.endsWith("ed") && w.dropLast(2) in dictionary) return true
        if (w.endsWith("ing") && w.dropLast(3) in dictionary) return true
        return false
    }

    private fun pickBotWord(letter: Char): String? {
        val bank = BOT_WORDS[letter].orEmpty().filter { it !in usedWords }
        val friendly = bank.filter { it.last() !in HARD_ENDINGS }
        return (friendly.ifEmpty { bank }).randomOrNull()
    }

    companion object {
        private val OPENING_WORDS = listOf(
            "robot", "planet", "tiger", "castle", "rocket", "mango",
            "guitar", "dragon", "lantern", "ocean", "silver", "forest"
        )
        private val HARD_ENDINGS = setOf('q', 'x', 'z')
        private val BLOCKLIST = setOf(
            "ass", "arse", "bastard", "bitch", "boob", "boobs", "cock", "crap", "cunt", "damn",
            "dick", "dildo", "fag", "fuck", "fucker", "fucking", "hell", "horny", "nazi",
            "nigger", "nigga", "nipple", "nude", "orgasm", "penis", "piss", "porn", "prick",
            "pussy", "rape", "retard", "sex", "sexual", "sexy", "shit", "slut", "sperm",
            "stripper", "suck", "suicide", "tit", "tits", "turd", "twat", "vagina", "whore"
        )
        private val BOT_WORDS: Map<Char, List<String>> = mapOf(
            'a' to listOf("apple", "anchor", "artist", "autumn", "arrow", "acorn", "animal", "apron", "atlas", "avocado", "astronaut", "almond", "airport", "amber"),
            'b' to listOf("banana", "bridge", "balloon", "basket", "beacon", "beetle", "blanket", "blossom", "branch", "bread", "bubble", "bucket", "button", "butter", "bicycle"),
            'c' to listOf("castle", "candle", "camera", "carpet", "carrot", "cactus", "canyon", "captain", "circle", "cloud", "clover", "compass", "cookie", "copper", "crystal"),
            'd' to listOf("dragon", "dolphin", "diamond", "desert", "donkey", "drum", "daisy", "dancer", "dinner", "doctor", "drawer", "dream", "droplet", "duck", "dusk"),
            'e' to listOf("eagle", "earth", "echo", "eclipse", "elbow", "elephant", "emerald", "engine", "envelope", "eraser", "evening", "ember", "energy", "elm"),
            'f' to listOf("falcon", "feather", "festival", "fiddle", "finger", "firefly", "flower", "flute", "forest", "fountain", "friend", "frog", "fruit", "funnel", "fern"),
            'g' to listOf("garden", "galaxy", "garlic", "gazelle", "gentle", "geyser", "giraffe", "glacier", "glider", "globe", "gloves", "goblin", "gold", "grape", "guitar"),
            'h' to listOf("harbor", "hammer", "hamster", "handle", "harvest", "hat", "hawk", "hazel", "heart", "helmet", "heron", "hill", "honey", "horizon", "house"),
            'i' to listOf("island", "iceberg", "icicle", "idea", "igloo", "iguana", "image", "inch", "indigo", "ink", "insect", "iron", "ivory", "ivy", "iris"),
            'j' to listOf("jacket", "jaguar", "jam", "jar", "jasmine", "jelly", "jester", "jet", "jewel", "jigsaw", "joker", "journey", "jug", "jungle", "juniper"),
            'k' to listOf("kettle", "kangaroo", "kayak", "kernel", "key", "keyboard", "kind", "king", "kitchen", "kite", "kitten", "kiwi", "knight", "knot", "koala"),
            'l' to listOf("lantern", "ladder", "lagoon", "lake", "lamp", "laptop", "laser", "laurel", "leaf", "lemon", "leopard", "letter", "library", "light", "lion", "lotus"),
            'm' to listOf("mango", "magnet", "map", "marble", "market", "meadow", "medal", "melon", "meteor", "mirror", "mitten", "monkey", "moon", "morning", "mountain", "music"),
            'n' to listOf("needle", "napkin", "narwhal", "nature", "nebula", "nectar", "nest", "net", "newt", "nickel", "night", "noodle", "north", "notebook", "nutmeg"),
            'o' to listOf("ocean", "oak", "oar", "oasis", "oatmeal", "octopus", "olive", "onion", "opal", "orange", "orbit", "orchard", "orchid", "origami", "otter", "owl"),
            'p' to listOf("planet", "paddle", "painter", "palace", "panda", "paper", "parrot", "peach", "peacock", "peanut", "pearl", "pebble", "pelican", "pencil", "penguin", "piano"),
            'q' to listOf("queen", "quail", "quartz", "quest", "quiet", "quill", "quilt", "quince", "quiver", "quota", "quote"),
            'r' to listOf("robot", "rabbit", "radar", "radio", "radish", "rainbow", "raisin", "ranger", "raven", "ribbon", "riddle", "ring", "river", "robin", "rocket", "rose"),
            's' to listOf("silver", "saddle", "safari", "sailor", "salad", "salmon", "sandal", "sapphire", "saturn", "scarf", "school", "scroll", "seal", "shadow", "shell", "star"),
            't' to listOf("tiger", "table", "tablet", "tadpole", "tailor", "tangerine", "teapot", "temple", "tennis", "thistle", "thunder", "ticket", "timber", "toaster", "tomato", "turtle"),
            'u' to listOf("umbrella", "ukulele", "umpire", "uncle", "unicorn", "uniform", "union", "unit", "universe", "uphill", "urchin", "utensil"),
            'v' to listOf("valley", "vacuum", "valentine", "van", "vanilla", "vase", "vault", "velvet", "venture", "veranda", "vessel", "village", "vine", "violet", "violin", "volcano"),
            'w' to listOf("window", "wagon", "walnut", "walrus", "wand", "wasp", "watch", "water", "wave", "weather", "web", "whale", "wheat", "wheel", "whistle", "willow", "winter", "wizard"),
            'x' to listOf("xylophone", "xenon", "xylem"),
            'y' to listOf("yellow", "yacht", "yak", "yam", "yard", "yarn", "yawn", "year", "yeast", "yodel", "yogurt", "yoke", "yolk", "young", "yucca"),
            'z' to listOf("zebra", "zephyr", "zero", "zest", "zigzag", "zinc", "zinnia", "zipper", "zodiac", "zone", "zoo", "zucchini")
        )
    }
}
