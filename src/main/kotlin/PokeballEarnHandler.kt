import Constants.BOX_KEY
import Constants.DEX_KEY
import Constants.EGG_PROGRESS_KEY
import Constants.SHINY_BOX_KEY
import com.intellij.codeInsight.editorActions.TypedHandlerDelegate
import com.intellij.ide.util.PropertiesComponent
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiFile
import javax.swing.SwingUtilities

class PokeballEarnHandler : TypedHandlerDelegate() {

    private val KEYSTROKES_COUNT_KEY = "PokemonCatcher.Keystrokes"
    private val COINS_KEY = "PokemonCatcher.Coins"
    private val CHARACTERS_FOR_ONE_COIN = 50 // More frequent to reward the user

    override fun charTyped(c: Char, project: Project, editor: Editor, file: PsiFile): Result {
        val props = PropertiesComponent.getInstance()
        var currentStrokes = props.getInt(KEYSTROKES_COUNT_KEY, 0)
        currentStrokes++

        if (currentStrokes >= CHARACTERS_FOR_ONE_COIN) {
            // Add a coin to the wallet
            var currentCoins = props.getInt(COINS_KEY, 0)
            props.setValue(COINS_KEY, currentCoins + 1, 0)

            props.setValue(KEYSTROKES_COUNT_KEY, 0, 0)
        } else {
            props.setValue(KEYSTROKES_COUNT_KEY, currentStrokes, 0)
        }

        val isIncubating = props.getBoolean("Player.IncubatingEgg", false)
        if (isIncubating) {
            var eggProgress = props.getInt(EGG_PROGRESS_KEY, 0)
            eggProgress++

            val eggTarget = props.getInt("Player.EggTarget", 1000)

            if (eggProgress >= eggTarget) {
                // HATCHING COMPLETE! Turn off the incubator.
                props.setValue("Player.IncubatingEgg", false)
                props.setValue(EGG_PROGRESS_KEY, 0, 0)

                // 1. Find a hatchable Pokémon (Only BABY rarity)
                // We use the database to ensure we don't hatch a Charizard or a Mewtwo!
                val hatchablePokemon = PokemonDatabase.allPokemon.filter {
                    it.rarity == Rarity.BABY
                }

                // Draw a random Pokémon from the filtered list
                val hatched = if (hatchablePokemon.isNotEmpty()) {
                    hatchablePokemon.random()
                } else {
                    PokemonDatabase.allPokemon.random()
                }

                val isShiny = (1..128).random() == 1
                if (isShiny) {
                    val currentShinyBox = props.getValue(SHINY_BOX_KEY, "")
                    val updatedShinyBox = if (currentShinyBox.isEmpty()) hatched.id.toString() else "$currentShinyBox,${hatched.id}"
                    props.setValue(SHINY_BOX_KEY, updatedShinyBox)
                }
                val shinyStar = if (isShiny) "✨ " else ""

                // 2. Add it to the Box PC
                val boxString = props.getValue(BOX_KEY, "")
                val updatedBox = if (boxString.isEmpty()) hatched.id.toString() else "$boxString,${hatched.id}"
                props.setValue(BOX_KEY, updatedBox)

                val dexString = props.getValue(DEX_KEY, "")
                val dexList = dexString.split(",").filter { it.isNotEmpty() }.toMutableList()
                if (!dexList.contains(hatched.id.toString())) {
                    dexList.add(hatched.id.toString())
                    props.setValue(DEX_KEY, dexList.joinToString(","))
                }

                // 3. Show the triumphant hatching message!
                SwingUtilities.invokeLater {
                    com.intellij.openapi.ui.Messages.showInfoMessage(
                        "${shinyStar}${hatched.name} was born!",
                        "Egg Hatched!"
                    )
                }
            } else {
                // The egg is just hatching, save the progress
                props.setValue(EGG_PROGRESS_KEY, eggProgress, 0)
            }
        }

        return Result.CONTINUE
    }
}