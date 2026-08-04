import kotlin.random.Random

data class QuizQuestion(
    val questionText: String,
    val correctAnswer: String,
    val allOptions: List<String>
)

object QuizGenerator {
    // Note: I also replaced the duplicate "Psychic" with "Water" in your original list!
    private val allTypes: List<String> = listOf("Normal", "Fire", "Water", "Grass", "Electric", "Ice", "Fighting", "Poison", "Ground", "Flying", "Psychic", "Bug", "Rock", "Ghost", "Dragon", "Dark", "Steel", "Fairy")

    fun generateFor(pokemon: PokemonData): QuizQuestion {
        // Now we choose from 5 different question types!
        return when (Random.nextInt(6)) {
            0 -> generatePokedexQuestion(pokemon)
            1 -> generateTypeQuestion(pokemon)
            2 -> generateAbilityQuestion(pokemon)
            3 -> generateGenerationQuestion(pokemon)
            else -> generateStatQuestion(pokemon)
        }
    }

    private fun generatePokedexQuestion(pokemon: PokemonData): QuizQuestion {
        val correct = pokemon.id.toString()
        val distractors = mutableSetOf<String>()
        while (distractors.size < 3) {
            val wrong = (pokemon.id + Random.nextInt(-20, 20)).coerceAtLeast(1)
            if (wrong.toString() != correct) distractors.add(wrong.toString())
        }
        val options = (distractors + correct).shuffled()
        return QuizQuestion("What is the National Pokédex number of ${pokemon.name}?", correct, options)
    }

    private fun generateTypeQuestion(pokemon: PokemonData): QuizQuestion {
        val correct = pokemon.types.joinToString("/")
        val distractors = mutableSetOf<String>()
        while (distractors.size < 3) {
            var wrong = allTypes.random()
            var wrong2 = ""
            if (Random.nextInt(0, 100) < 50) {
                do {
                    wrong2 = allTypes.random()
                } while (wrong2 == wrong)
            }
            if(wrong2 != "") wrong = wrong + "/" + wrong2
            if (wrong != pokemon.types.first() && wrong != correct) distractors.add(wrong)
        }
        val options = (distractors + correct).shuffled()
        return QuizQuestion("What is the type of ${pokemon.name}?", correct, options)
    }

    private fun generateStatQuestion(pokemon: PokemonData): QuizQuestion {
        val statTypes = listOf("HP" to pokemon.baseStats.hp, "Attack" to pokemon.baseStats.attack, "Speed" to pokemon.baseStats.speed,
            "Sp. Attack" to pokemon.baseStats.spAtk, "Sp. Defense" to pokemon.baseStats.spDef, "Defense" to pokemon.baseStats.defense)
        val chosenStat = statTypes.random()

        val correct = chosenStat.second.toString()
        val distractors = mutableSetOf<String>()
        while (distractors.size < 3) {
            val wrong = (chosenStat.second + Random.nextInt(-15, 16)).coerceAtLeast(5)
            if (wrong.toString() != correct) distractors.add(wrong.toString())
        }
        val options = (distractors + correct).shuffled()
        return QuizQuestion("What is the base ${chosenStat.first} stat of ${pokemon.name}?", correct, options)
    }

    // --- NEW LOGIC: GENERATION ---

    private fun getGenerationFromId(id: Int): Int {
        // Official National Pokédex split by Generation
        return when (id) {
            in 1..151 -> 1     // Kanto
            in 152..251 -> 2   // Johto
            in 252..386 -> 3   // Hoenn
            in 387..493 -> 4   // Sinnoh
            in 494..649 -> 5   // Unova
            in 650..721 -> 6   // Kalos
            in 722..809 -> 7   // Alola
            in 810..905 -> 8   // Galar / Hisui
            else -> 9          // Paldea
        }
    }

    private fun generateGenerationQuestion(pokemon: PokemonData): QuizQuestion {
        val correctGen = getGenerationFromId(pokemon.id)
        val correct = "Generation $correctGen"

        val distractors = mutableSetOf<String>()
        while (distractors.size < 3) {
            val wrongGen = Random.nextInt(1, 10) // Generates from 1 to 9
            if (wrongGen != correctGen) {
                distractors.add("Generation $wrongGen")
            }
        }
        val options = (distractors + correct).shuffled()
        return QuizQuestion("In which generation was ${pokemon.name} introduced?", correct, options)
    }

    // --- NEW LOGIC: ABILITIES ---

    private fun generateAbilityQuestion(pokemon: PokemonData): QuizQuestion {
        // Safety check: if you haven't inserted abilities for this Pokémon yet,
        // we change the question type to avoid errors or empty answers!
        if (pokemon.abilities.isEmpty()) {
            return generateTypeQuestion(pokemon)
        }

        // Draw one of the real abilities of the Pokémon
        val correct = pokemon.abilities.random()

        val distractors = mutableSetOf<String>()
        val allPossibleAbilities = PokemonDatabase.allPokemon
            .flatMap { it.abilities }
            .distinct()

        val wrongAnswers = allPossibleAbilities
            .filter { it !in pokemon.abilities }
            .shuffled()
            .take(3)

        wrongAnswers.forEach {
            distractors.add(it)
        }

        val options = (distractors + correct).shuffled()
        return QuizQuestion("Which of these abilities can belong to ${pokemon.name}?", correct, options)
    }
}