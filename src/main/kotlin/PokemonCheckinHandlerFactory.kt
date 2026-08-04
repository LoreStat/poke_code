import Constants.BUDDY_COMMITS_KEY
import Constants.BUDDY_ID_KEY
import Constants.DEX_KEY
import Constants.SHINY_BOX_KEY
import com.intellij.ide.util.PropertiesComponent
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.vcs.CheckinProjectPanel
import com.intellij.openapi.vcs.changes.CommitContext
import com.intellij.openapi.vcs.checkin.CheckinHandler
import com.intellij.openapi.vcs.checkin.CheckinHandlerFactory
import javax.swing.SwingUtilities

// 1. THE FACTORY: Tells IntelliJ to create our Handler when the commit window opens
class PokemonCheckinHandlerFactory : CheckinHandlerFactory() {
    override fun createHandler(panel: CheckinProjectPanel, commitContext: CommitContext): CheckinHandler {
        return PokemonCheckinHandler(panel.project)
    }
}

// 2. THE HANDLER: The logic that triggers during and after the commit
class PokemonCheckinHandler(private val project: Project) : CheckinHandler() {

    // This method triggers ONLY if the commit is successful
    override fun checkinSuccessful() {
        val props = PropertiesComponent.getInstance()

        val buddyIdStr = props.getValue(BUDDY_ID_KEY) ?: return
        val buddyId = buddyIdStr.toIntOrNull() ?: return
        val buddyData = PokemonDatabase.allPokemon.find { it.id == buddyId } ?: return

        // 1. Increment the commits
        var currentCommits = props.getInt(BUDDY_COMMITS_KEY, 0)
        currentCommits++

        // 2. Filter valid evolutions by commits
        val possibleEvolutions = buddyData.evolutions.filter {
            it.type == "Level" && currentCommits >= it.requiredCommits
        }

        // Prepare the Box list in advance (needed for both checks and saves)
        val boxString = props.getValue(Constants.BOX_KEY, "") ?: ""
        val currentBoxList = boxString.split(",").toMutableList()
        val indexOfOld = currentBoxList.indexOf(buddyData.id.toString())

        // --- SPECIAL CASE: MANTYKE (ID 458) ---
        // If it is Mantyke and it is ready to evolve, check if there is a Remoraid (ID 223) in the Box
        if (buddyData.id == 458 && possibleEvolutions.isNotEmpty()) {
            if (!currentBoxList.contains("223")) {
                // No Remoraid found! Save the commits but block the evolution.
                props.setValue(BUDDY_COMMITS_KEY, currentCommits, 0)
                return // Block execution here
            }
        }

        // 3. EVOLUTION CHECK (If all filters pass)
        if (possibleEvolutions.isNotEmpty()) {

            // --- SPECIAL CASE: NINCADA (ID 290) ---
            if (buddyData.id == 290) {
                // Retrieve Ninjask (291) and Shedinja (292) from the DB
                val ninjask = PokemonDatabase.allPokemon.find { it.id == 291 } ?: return
                val shedinja = PokemonDatabase.allPokemon.find { it.id == 292 } ?: return

                // Replace Nincada with Ninjask in the Box
                if (indexOfOld != -1) {
                    currentBoxList[indexOfOld] = ninjask.id.toString()
                }
                // Add Shedinja to the end of the Box
                currentBoxList.add(shedinja.id.toString())

                props.setValue(Constants.BOX_KEY, currentBoxList.joinToString(","))
                props.setValue(BUDDY_ID_KEY, ninjask.id.toString())
                props.setValue(BUDDY_COMMITS_KEY, 0, 0)

                val shinyBoxString = props.getValue(SHINY_BOX_KEY, "")
                val shinyBoxList = shinyBoxString.split(",").filter { it.isNotEmpty() }.toMutableList()
                if (shinyBoxList.contains(buddyData.id.toString()) && !shinyBoxList.contains(ninjask.id.toString())) {
                    shinyBoxList.add(ninjask.id.toString())
                    props.setValue(SHINY_BOX_KEY, shinyBoxList.joinToString(","))
                }
                if (shinyBoxList.contains(buddyData.id.toString()) && !shinyBoxList.contains(shedinja.id.toString())) {
                    shinyBoxList.add(shedinja.id.toString())
                    props.setValue(SHINY_BOX_KEY, shinyBoxList.joinToString(","))
                }
                val dexString = props.getValue(DEX_KEY, "")
                val dexList = dexString.split(",").filter { it.isNotEmpty() }.toMutableList()
                if (!dexList.contains(ninjask.id.toString())) {
                    dexList.add(ninjask.id.toString())
                    props.setValue(DEX_KEY, dexList.joinToString(","))
                }
                if (!dexList.contains(shedinja.id.toString())) {
                    dexList.add(shedinja.id.toString())
                    props.setValue(DEX_KEY, dexList.joinToString(","))
                }
                SwingUtilities.invokeLater {
                    Messages.showInfoMessage(
                        "Your ${buddyData.name} evolved into ${ninjask.name}!",
                        "Pokémon Evolution!"
                    )
                }
            }
            // --- NORMAL LOGIC FOR ALL OTHERS ---
            else {
                val chosenEvolution = possibleEvolutions.random()
                val targetPokemon = PokemonDatabase.allPokemon.find { it.id == chosenEvolution.targetId } ?: return

                if (indexOfOld != -1) {
                    currentBoxList[indexOfOld] = targetPokemon.id.toString()
                }
                props.setValue(Constants.BOX_KEY, currentBoxList.joinToString(","))
                props.setValue(BUDDY_ID_KEY, targetPokemon.id.toString())
                props.setValue(BUDDY_COMMITS_KEY, 0, 0)


                val shinyBoxString = props.getValue(SHINY_BOX_KEY, "")
                val shinyBoxList = shinyBoxString.split(",").filter { it.isNotEmpty() }.toMutableList()
                if (shinyBoxList.contains(buddyData.id.toString()) && !shinyBoxList.contains(targetPokemon.id.toString())) {
                    shinyBoxList.add(targetPokemon.id.toString())
                    props.setValue(SHINY_BOX_KEY, shinyBoxList.joinToString(","))
                }
                val dexString = props.getValue(DEX_KEY, "")
                val dexList = dexString.split(",").filter { it.isNotEmpty() }.toMutableList()
                if (!dexList.contains(targetPokemon.id.toString())) {
                    dexList.add(targetPokemon.id.toString())
                    props.setValue(DEX_KEY, dexList.joinToString(","))
                }

                SwingUtilities.invokeLater {
                    Messages.showInfoMessage(
                        "Your buddy ${buddyData.name} evolved into ${targetPokemon.name}",
                        "Pokémon Evolution!"
                    )
                }
            }
        } else {
            // No evolution, just update the progress
            props.setValue(BUDDY_COMMITS_KEY, currentCommits, 0)
        }
    }
}