import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.InputStreamReader
import kotlin.random.Random

enum class Rarity {
    COMMON, UNCOMMON, RARE, SUPER_RARE, LEGENDARY, EVOLUTION, BABY
}

data class PokemonStats(
    val hp: Int, val attack: Int, val defense: Int,
    val spAtk: Int, val spDef: Int, val speed: Int
)

data class JsonEvolution(
    val type: String,               // "Level", "Stone", "Friendship"
    val targetId: Int,
    val requiredCommits: Int = 0,
    val requiredStoneKey: String? = null,
    val requiredFriendshipPoints: Int = 0
)

data class PokemonData(
    val id: Int,
    val name: String,
    val rarity: Rarity,
    val baseCatchRate: Double,
    val spritePath: String,
    val evolutions: List<JsonEvolution> = emptyList(),
    val types: List<String> = emptyList(),
    val generation: Int = 1,
    val abilities: List<String> = emptyList(),
    val baseStats: PokemonStats
)

object EvolutionItems {
    const val WATER_STONE = "Item.WaterStone"
    const val FIRE_STONE = "Item.FireStone"
    const val THUNDER_STONE = "Item.ThunderStone"
    const val LEAF_STONE = "Item.LeafStone"
    const val MOON_STONE = "Item.MoonStone"
    const val SUN_STONE = "Item.SunStone"
    const val DAWN_STONE = "Item.DawnStone"
    const val DUSK_STONE = "Item.DuskStone"
    const val SHINY_STONE = "Item.ShinyStone"
    const val ICE_STONE = "Item.IceStone"
    const val LINK_CABLE = "Item.LinkCable"
    const val METAL_COAT = "Item.MetalCoat"
    const val KINGS_ROCK = "Item.KingsRock"
    const val DRAGON_SCALE = "Item.DragonScale"
    const val UPGRADE = "Item.Upgrade"
    const val DUBIOUS_DISC = "Item.DubiousDisc"
    const val PROTECTOR = "Item.Protector"
    const val ELECTIRIZER = "Item.Electirizer"
    const val MAGMARIZER = "Item.Magmarizer"
    const val REAPER_CLOTH = "Item.ReaperCloth"
    const val PRISM_SCALE = "Item.PrismScale"
    const val SACHET = "Item.Sachet"
    const val WHIPPED_DREAM = "Item.WhippedDream"
    const val RAZOR_FANG = "Item.RazorFang"
    const val RAZOR_CLAW = "Item.RazorClaw"
    const val PEAT_BLOCK = "Item.PeatBlock"
    const val BLACK_AUGURITE = "Item.BlackAugurite"
    const val CHIPPED_POT = "Item.ChippedPot"
    const val SWEET = "Item.Sweet"
    const val LEADERS_CREST = "Item.LeadersCrest"
    const val MOVE_TUTOR = "Item.MoveTutor"
    const val OVAL_STONE = "Item.OvalStone"
    const val SCROLL = "Item.Scroll"
}

// This is Kotlin's "magic" to safely handle multiple cases
sealed class EvolutionMethod {
    data class Level(val targetId: Int, val requiredCommits: Int) : EvolutionMethod()

    data class Stone(val targetId: Int, val requiredStoneKey: String) : EvolutionMethod()

    data class Friendship(val targetId: Int, val requiredFriendshipPoints: Int) : EvolutionMethod()
}

object PokemonDatabase {
    val allPokemon: List<PokemonData> by lazy {
        loadPokemonFromJson()
    }

    private fun loadPokemonFromJson(): List<PokemonData> {
        return try {
            val inputStream = javaClass.getResourceAsStream("/pokemon_db.json")
                ?: throw IllegalStateException("File pokemon_db.json not found!")

            val reader = InputStreamReader(inputStream)
            val gson = Gson()

            val listType = object : TypeToken<List<PokemonData>>() {}.type

            val pokemonList: List<PokemonData> = gson.fromJson(reader, listType)
            reader.close()

            pokemonList
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun getRandomPokemonToSpawn(): PokemonData {
        if (allPokemon.isEmpty()) {
            return PokemonData(1, "Bulbasaur", Rarity.COMMON, 0.3, "", emptyList(), listOf("Grass"), 1, emptyList(), PokemonStats(45,49,49,65,65,45))
        }
        val wildPokemon = allPokemon.filter {
            it.rarity != Rarity.EVOLUTION && it.rarity != Rarity.BABY
        }

        if (wildPokemon.isEmpty()) return allPokemon.random()

        val roll = Random.nextDouble(100.0)

        val selectedRarity = when {
            roll < 1.0 -> Rarity.LEGENDARY      // 1.0% probability
            roll < 6.0 -> Rarity.SUPER_RARE     // 5.0% probability
            roll < 25.0 -> Rarity.RARE          // 19.0% probability
            roll < 55.0 -> Rarity.UNCOMMON      // 30.0% probability
            else -> Rarity.COMMON               // 45.0% probability
        }

        val pokemonOfRarity = wildPokemon.filter { it.rarity == selectedRarity }

        return if (pokemonOfRarity.isNotEmpty()) {
            pokemonOfRarity.random()
        } else {
            wildPokemon.random()
        }
    }
}