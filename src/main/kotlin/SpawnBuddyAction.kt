import Constants.BUDDY_FRIENDSHIP_KEY
import Constants.BUDDY_POINTS_KEY
import com.intellij.ide.util.PropertiesComponent
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.ui.Messages
import com.intellij.ui.JBColor
import java.awt.BorderLayout
import java.awt.Color
import java.awt.GridLayout
import javax.swing.BorderFactory
import javax.swing.JButton
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.SwingUtilities

@Deprecated("Moved to BuddyQuizSpawner", ReplaceWith("BuddyQuizSpawner"))
class SpawnBuddyAction : AnAction() {

    override fun actionPerformed(e: AnActionEvent) {
        val editor = e.getData(CommonDataKeys.EDITOR) ?: return
        val contentComponent = editor.contentComponent
        val props = PropertiesComponent.getInstance()

        val buddyIdStr = props.getValue("Player.BuddyPokemonId")
        if (buddyIdStr == null) {
            Messages.showInfoMessage("You don't have an equipped Buddy Pokémon!", "No Buddy")
            return
        }

        val buddyId = buddyIdStr.toInt()
        val buddyData = PokemonDatabase.allPokemon.find { it.id == buddyId } ?: return

        // 1. Generate the Quiz
        val quiz = QuizGenerator.generateFor(buddyData)

        // 2. Create the UI Panel (The Quiz Popup)
        val quizPanel = JPanel(BorderLayout(10, 10))
        quizPanel.border = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(JBColor.GRAY, 2),
            BorderFactory.createEmptyBorder(10, 10, 10, 10)
        )
        // Slightly different background color to make it stand out
        quizPanel.background = Color(60, 63, 65)

        // Header with the Pokémon's name and the question
        val questionLabel = JLabel("<html><b>${buddyData.name} asks:</b><br>${quiz.questionText}</html>")
        quizPanel.add(questionLabel, BorderLayout.NORTH)

        // 2x2 grid for the answer buttons
        val buttonsPanel = JPanel(GridLayout(2, 2, 5, 5))
        buttonsPanel.isOpaque = false

        for (optionText in quiz.allOptions) {
            val btn = JButton(optionText)
            btn.addActionListener {
                // Immediately remove the panel from the editor after the answer
                contentComponent.remove(quizPanel)
                contentComponent.repaint()

                if (optionText == quiz.correctAnswer) {
                    handleCorrectAnswer(buddyData, props)
                } else {
                    handleWrongAnswer(buddyData, props)
                }
            }
            buttonsPanel.add(btn)
        }
        quizPanel.add(buttonsPanel, BorderLayout.CENTER)

        // 3. Position the Panel in the bottom right corner
        val visibleArea = editor.scrollingModel.visibleArea
        val panelWidth = 350
        val panelHeight = 150

        // Calculate X and Y to place it in the bottom right with a small margin (20px)
        val x = visibleArea.x + visibleArea.width - panelWidth - 20
        val y = visibleArea.y + visibleArea.height - panelHeight - 20

        quizPanel.setBounds(x, y, panelWidth, panelHeight)

        contentComponent.add(quizPanel)
        contentComponent.repaint()
    }

    // Map of all evolutionary items present in your JSON with their readable name
    private val allEvolutionItems = mapOf(
        "Item.FireStone" to "Fire Stone",
        "Item.WaterStone" to "Water Stone",
        "Item.ThunderStone" to "Thunder Stone",
        "Item.LeafStone" to "Leaf Stone",
        "Item.MoonStone" to "Moon Stone",
        "Item.SunStone" to "Sun Stone",
        "Item.DawnStone" to "Dawn Stone",
        "Item.DuskStone" to "Dusk Stone",
        "Item.ShinyStone" to "Shiny Stone",
        "Item.IceStone" to "Ice Stone",
        "Item.LinkCable" to "Link Cable",
        "Item.MetalCoat" to "Metal Coat",
        "Item.KingsRock" to "King's Rock",
        "Item.DragonScale" to "Dragon Scale",
        "Item.Upgrade" to "Upgrade",
        "Item.DubiousDisc" to "Dubious Disc",
        "Item.Protector" to "Protector",
        "Item.Electirizer" to "Electirizer",
        "Item.Magmarizer" to "Magmarizer",
        "Item.ReaperCloth" to "Reaper Cloth",
        "Item.PrismScale" to "Prism Scale",
        "Item.Sachet" to "Sachet",
        "Item.WhippedDream" to "Whipped Dream",
        "Item.RazorFang" to "Razor Fang",
        "Item.RazorClaw" to "Razor Claw",
        "Item.PeatBlock" to "Peat Block",
        "Item.BlackAugurite" to "Black Augurite",
        "Item.ChippedPot" to "Chipped Pot",
        "Item.Sweet" to "Sweet",
        "Item.LeadersCrest" to "Leader's Crest",
        "Item.MoveTutor" to "Move Tutor",
        "Item.OvalStone" to "Oval Stone",
        "Item.Scroll" to "Secret Scroll",
        "Item.PokemonEgg" to "Pokémon Egg",
        "Item.HelixFossil" to "Helix Fossil",     // Omanyte
        "Item.DomeFossil" to "Dome Fossil",         // Kabuto
        "Item.OldAmber" to "Old Amber",         // Aerodactyl
        "Item.RootFossil" to "Root Fossil",        // Lileep
        "Item.ClawFossil" to "Claw Fossil",       // Anorith
        "Item.SkullFossil" to "Skull Fossil",      // Cranidos
        "Item.ArmorFossil" to "Armor Fossil",       // Shieldon
        "Item.CoverFossil" to "Cover Fossil",     // Tirtouga
        "Item.PlumeFossil" to "Plume Fossil",       // Archen
        "Item.JawFossil" to "Jaw Fossil",      // Tyrunt
        "Item.SailFossil" to "Sail Fossil",         // Amaura
        "Item.FossilizedBird" to "Fossilized Bird",
        "Item.FossilizedFish" to "Fossilized Fish",
        "Item.FossilizedDrake" to "Fossilized Drake",
        "Item.FossilizedDino" to "Fossilized Dino"
    )

    private fun handleCorrectAnswer(buddyData: PokemonData, props: PropertiesComponent) {
        // Check if this Pokémon has an evolution tied to friendship
        val friendshipEvo = buddyData.evolutions.find { it.type == "Friendship" }

        if (friendshipEvo != null) {
            // PATH 1: FRIENDSHIP EVOLUTION
            var currentFriendship = props.getInt(BUDDY_FRIENDSHIP_KEY, 0)
            currentFriendship++ // +1 Friendship!

            if (currentFriendship >= friendshipEvo.requiredFriendshipPoints) {
                // EVOLUTION!
                val targetPokemon = PokemonDatabase.allPokemon.find { it.id == friendshipEvo.targetId }!!

                val boxString = props.getValue("PokemonCatcher.Box", "")
                val currentBoxList = boxString.split(",").toMutableList()
                val indexOfOld = currentBoxList.indexOf(buddyData.id.toString())
                if (indexOfOld != -1) currentBoxList[indexOfOld] = targetPokemon.id.toString()

                props.setValue("PokemonCatcher.Box", currentBoxList.joinToString(","))
                props.setValue("Player.BuddyPokemonId", targetPokemon.id.toString())
                props.setValue(BUDDY_FRIENDSHIP_KEY, 0, 0)

                SwingUtilities.invokeLater {
                    Messages.showInfoMessage(
                        "You answered correctly! 💖 Your bond with ${buddyData.name} reached its peak: it evolved into ${targetPokemon.name}!",
                        "Friendship Evolution!"
                    )
                }
            } else {
                props.setValue(BUDDY_FRIENDSHIP_KEY, currentFriendship, 0)
                SwingUtilities.invokeLater {
                    Messages.showInfoMessage("Correct answer! Friendship increased to $currentFriendship.", "Correct!")
                }
            }
        } else {
            // PATH 2: FARMING EVOLUTION ITEMS
            var currentPoints = props.getInt(BUDDY_POINTS_KEY, 0)
            currentPoints++

            if (currentPoints >= 3) {
                // Reached 3 correct answers: Reset the counter and give the reward
                props.setValue(BUDDY_POINTS_KEY, 0, 0)

                var totalItemsFound = props.getInt("Player.TotalItemsFound", 0)
                totalItemsFound++
                if (totalItemsFound % 10 == 0) {
                    val currentMaster = props.getInt("Ball.Master", 0)
                    props.setValue("Ball.Master", currentMaster + 1, 0)

                    SwingUtilities.invokeLater {
                        Messages.showInfoMessage(
                            "Incredible! 🌟\n\nYour buddy ${buddyData.name} found a legendary item:\n**Master Ball**!\n\n(Total items found: $totalItemsFound)",
                            "Master Ball Found!"
                        )
                    }
                } else {
                    props.setValue("Player.TotalItemsFound", totalItemsFound, 0)
                    // Draw a random item from our map
                    val randomItemKey = allEvolutionItems.keys.random()
                    val itemName = allEvolutionItems[randomItemKey]

                    // Add 1 unit of that item to the inventory
                    val currentItemCount = props.getInt(randomItemKey, 0)
                    props.setValue(randomItemKey, currentItemCount + 1, 0)

                    SwingUtilities.invokeLater {
                        Messages.showInfoMessage(
                            "Correct answer! 🎁\n\nYour buddy ${buddyData.name} is so happy that it rummaged around and found a: **$itemName**!\n\nThe item has been added to your inventory (you can use it from the Box PC).",
                            "Item Found!"
                        )
                    }
                }
            } else {
                props.setValue(BUDDY_POINTS_KEY, currentPoints, 0)
                val missing = 3 - currentPoints
                SwingUtilities.invokeLater {
                    Messages.showInfoMessage("Correct answer! Answer $missing more question(s) correctly to find a special item.", "Correct!")
                }
            }
        }
    }

    private fun handleWrongAnswer(buddyData: PokemonData, props: PropertiesComponent) {
        val friendshipEvo = buddyData.evolutions.find { it.type == "Friendship" }

        if (friendshipEvo != null) {
            // Loses friendship
            var currentFriendship = props.getInt(BUDDY_FRIENDSHIP_KEY, 0)
            currentFriendship = (currentFriendship - 1).coerceAtLeast(0)
            props.setValue(BUDDY_FRIENDSHIP_KEY, currentFriendship, 0)

            SwingUtilities.invokeLater {
                Messages.showErrorDialog("Wrong! Your Pokémon is disappointed. Friendship decreased to $currentFriendship.", "Wrong!")
            }
        } else {
            // Loses a point for item searching
            var currentPoints = props.getInt(BUDDY_POINTS_KEY, 0)
            currentPoints = (currentPoints - 1).coerceAtLeast(0)
            props.setValue(BUDDY_POINTS_KEY, currentPoints, 0)

            SwingUtilities.invokeLater {
                Messages.showErrorDialog("Wrong! Your ${buddyData.name} got distracted and lost track of the items... (-1 search point).", "Wrong!")
            }
        }
    }
}