import Constants.BUDDY_FRIENDSHIP_KEY
import Constants.BUDDY_POINTS_KEY
import Constants.DEX_KEY
import Constants.SHINY_BOX_KEY
import com.intellij.ide.util.PropertiesComponent
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.ui.Messages
import com.intellij.ui.JBColor
import java.awt.BorderLayout
import java.awt.Color
import java.awt.GridLayout
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.swing.BorderFactory
import javax.swing.JButton
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.SwingUtilities
import javax.swing.Timer

object BuddyQuizSpawner {
    private var scheduler = Executors.newSingleThreadScheduledExecutor()
    private var scheduledHour: Int = -1

    var isActive: Boolean = false
        private set

    fun toggleSystem() {
        if (isActive) {
            isActive = false
            scheduler.shutdownNow()
            scheduler = Executors.newSingleThreadScheduledExecutor()
        } else {
            isActive = true
            scheduledHour = -1
            scheduleNextQuiz()
        }
    }

    private fun scheduleNextQuiz() {
        if (!isActive) return

        val now = LocalDateTime.now()
        val targetTime: LocalDateTime

        if (scheduledHour != now.hour && now.minute < 56) {

            val minMinute = now.minute + 1

            val randomMinute = if (minMinute <= 56) (minMinute..56).random() else 56
            targetTime = now.withMinute(randomMinute).withSecond(0).withNano(0)

        } else {
            val nextHourTime = now.plusHours(1)
            val randomMinute = (0..56).random()
            targetTime = nextHourTime.withMinute(randomMinute).withSecond(0).withNano(0)
        }

        scheduledHour = targetTime.hour
        println("Buddy will spawn at $targetTime")

        val delayMillis = Duration.between(now, targetTime).toMillis()

        scheduler.schedule({
            SwingUtilities.invokeLater {
                if (isActive) {
                    executeVisualQuiz()
                }
            }
            scheduleNextQuiz()
        }, delayMillis, TimeUnit.MILLISECONDS)
    }

    private fun executeVisualQuiz() {
        val props = PropertiesComponent.getInstance()
        val buddyIdStr = props.getValue("Player.BuddyPokemonId") ?: return
        val buddyId = buddyIdStr.toIntOrNull() ?: return
        val buddyData = PokemonDatabase.allPokemon.find { it.id == buddyId } ?: return

        val project = ProjectManager.getInstance().openProjects.firstOrNull() ?: return
        val editor = FileEditorManager.getInstance(project).selectedTextEditor ?: return
        val contentComponent = editor.contentComponent

        val quiz = QuizGenerator.generateFor(buddyData)

        val quizPanel = JPanel(BorderLayout(10, 10))
        quizPanel.border = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(JBColor.GRAY, 2),
            BorderFactory.createEmptyBorder(10, 10, 10, 10)
        )
        quizPanel.background = Color(60, 63, 65)

        NotificationService.sendNotification("PokemonSpawns", "Buddy Pokémon appeared!",
            "Your buddy appeared to ask you something!", project)

        val questionLabel = JLabel("<html><b>${buddyData.name} asks:</b><br>${quiz.questionText}</html>")
        quizPanel.add(questionLabel, BorderLayout.NORTH)

        val buttonsPanel = JPanel(GridLayout(2, 2, 5, 5))
        buttonsPanel.isOpaque = false

        var despawnTimer: Timer? = null

        for (optionText in quiz.allOptions) {
            val btn = JButton(optionText)
            btn.addActionListener {
                despawnTimer?.stop()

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

        val visibleArea = editor.scrollingModel.visibleArea
        val panelWidth = 350
        val panelHeight = 150
        val x = visibleArea.x + visibleArea.width - panelWidth - 20
        val y = visibleArea.y + visibleArea.height - panelHeight - 20

        quizPanel.setBounds(x, y, panelWidth, panelHeight)
        contentComponent.add(quizPanel)
        contentComponent.repaint()

        despawnTimer = Timer(3 * 60 * 1000) { e ->
            contentComponent.remove(quizPanel)
            contentComponent.repaint()
            (e.source as Timer).stop()
        }
        despawnTimer.isRepeats = false
        despawnTimer.start()
    }

    private val allEvolutionItems = mapOf(
        "Item.FireStone" to "Fire Stone", "Item.WaterStone" to "Water Stone", "Item.ThunderStone" to "Thunder Stone",
        "Item.LeafStone" to "Leaf Stone", "Item.MoonStone" to "Moon Stone", "Item.SunStone" to "Sun Stone",
        "Item.DawnStone" to "Dawn Stone", "Item.DuskStone" to "Dusk Stone", "Item.ShinyStone" to "Shiny Stone",
        "Item.IceStone" to "Ice Stone", "Item.LinkCable" to "Link Cable", "Item.MetalCoat" to "Metal Coat",
        "Item.KingsRock" to "King's Rock", "Item.DragonScale" to "Dragon Scale", "Item.Upgrade" to "Upgrade",
        "Item.DubiousDisc" to "Dubious Disc", "Item.Protector" to "Protector", "Item.Electirizer" to "Electirizer",
        "Item.Magmarizer" to "Magmarizer", "Item.ReaperCloth" to "Reaper Cloth", "Item.PrismScale" to "Prism Scale",
        "Item.Sachet" to "Sachet", "Item.WhippedDream" to "Whipped Dream", "Item.RazorFang" to "Razor Fang",
        "Item.RazorClaw" to "Razor Claw", "Item.PeatBlock" to "Peat Block", "Item.BlackAugurite" to "Black Augurite",
        "Item.ChippedPot" to "Chipped Pot", "Item.Sweet" to "Sweet", "Item.LeadersCrest" to "Leader's Crest",
        "Item.MoveTutor" to "Move Tutor", "Item.OvalStone" to "Oval Stone", "Item.Scroll" to "Secret Scroll",
        "Item.PokemonEgg" to "Pokémon Egg", "Item.HelixFossil" to "Helix Fossil", "Item.DomeFossil" to "Dome Fossil",
        "Item.OldAmber" to "Old Amber", "Item.RootFossil" to "Root Fossil", "Item.ClawFossil" to "Claw Fossil",
        "Item.SkullFossil" to "Skull Fossil", "Item.ArmorFossil" to "Armor Fossil", "Item.CoverFossil" to "Cover Fossil",
        "Item.PlumeFossil" to "Plume Fossil", "Item.JawFossil" to "Jaw Fossil", "Item.SailFossil" to "Sail Fossil",
        "Item.FossilizedBird" to "Fossilized Bird", "Item.FossilizedFish" to "Fossilized Fish",
        "Item.FossilizedDrake" to "Fossilized Drake", "Item.FossilizedDino" to "Fossilized Dino"
    )

    private fun handleCorrectAnswer(buddyData: PokemonData, props: PropertiesComponent) {
        val friendshipEvo = buddyData.evolutions.find { it.type == "Friendship" }

        if (friendshipEvo != null) {
            var currentFriendship = props.getInt(BUDDY_FRIENDSHIP_KEY, 0)
            currentFriendship++

            if (currentFriendship >= friendshipEvo.requiredFriendshipPoints) {
                val targetPokemon = PokemonDatabase.allPokemon.find { it.id == friendshipEvo.targetId }!!
                val boxString = props.getValue("PokemonCatcher.Box", "")
                val currentBoxList = boxString.split(",").toMutableList()
                val indexOfOld = currentBoxList.indexOf(buddyData.id.toString())
                if (indexOfOld != -1) currentBoxList[indexOfOld] = targetPokemon.id.toString()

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

                props.setValue("PokemonCatcher.Box", currentBoxList.joinToString(","))
                props.setValue("Player.BuddyPokemonId", targetPokemon.id.toString())
                props.setValue(BUDDY_FRIENDSHIP_KEY, 0, 0)

                SwingUtilities.invokeLater { Messages.showInfoMessage("Your bond with ${buddyData.name} reached its peak: it evolved into ${targetPokemon.name}!", "Friendship Evolution!") }
            } else {
                props.setValue(BUDDY_FRIENDSHIP_KEY, currentFriendship, 0)
                SwingUtilities.invokeLater { Messages.showInfoMessage("Friendship increased!", "Correct!") }
            }
        } else {
            var currentPoints = props.getInt(BUDDY_POINTS_KEY, 0)
            currentPoints++

            if (currentPoints >= 3) {
                props.setValue(BUDDY_POINTS_KEY, 0, 0)
                var totalItemsFound = props.getInt("Player.TotalItemsFound", 0)
                totalItemsFound++

                if (totalItemsFound % 10 == 0) {
                    val currentMaster = props.getInt("Ball.Master", 0)
                    props.setValue("Ball.Master", currentMaster + 1, 0)
                    SwingUtilities.invokeLater { Messages.showInfoMessage("Your buddy found a Master Ball!", "Master Ball Found!") }
                } else {
                    props.setValue("Player.TotalItemsFound", totalItemsFound, 0)
                    val randomItemKey = allEvolutionItems.keys.random()
                    val itemName = allEvolutionItems[randomItemKey]
                    val currentItemCount = props.getInt(randomItemKey, 0)
                    props.setValue(randomItemKey, currentItemCount + 1, 0)
                    SwingUtilities.invokeLater { Messages.showInfoMessage("Your buddy ${buddyData.name} is so happy that it rummaged around and found a: $itemName!", "Item Found!") }
                }
            } else {
                props.setValue(BUDDY_POINTS_KEY, currentPoints, 0)
                SwingUtilities.invokeLater { Messages.showInfoMessage("Your buddy ${buddyData.name} is happy!", "Correct!") }
            }
        }
    }

    private fun handleWrongAnswer(buddyData: PokemonData, props: PropertiesComponent) {
        val friendshipEvo = buddyData.evolutions.find { it.type == "Friendship" }
        if (friendshipEvo != null) {
            var currentFriendship = props.getInt(BUDDY_FRIENDSHIP_KEY, 0)
            currentFriendship = (currentFriendship - 1).coerceAtLeast(0)
            props.setValue(BUDDY_FRIENDSHIP_KEY, currentFriendship, 0)
            SwingUtilities.invokeLater { Messages.showErrorDialog("Your Pokémon is disappointed", "Wrong!") }
        } else {
            var currentPoints = props.getInt(BUDDY_POINTS_KEY, 0)
            currentPoints = (currentPoints - 1).coerceAtLeast(0)
            props.setValue(BUDDY_POINTS_KEY, currentPoints, 0)
            SwingUtilities.invokeLater { Messages.showErrorDialog("Your ${buddyData.name} got distracted and lost track of the items", "Wrong!") }
        }
    }
}