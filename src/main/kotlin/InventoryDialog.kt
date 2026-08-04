import Constants.BOX_KEY
import Constants.DEX_KEY
import Constants.SHINY_BOX_KEY
import com.intellij.ide.util.PropertiesComponent
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.GridLayout
import javax.swing.*
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener
import com.intellij.openapi.application.ApplicationManager
import io.ktor.util.toLowerCasePreservingASCIIRules

class InventoryDialog(project: Project?) : DialogWrapper(project) {

    private val props = PropertiesComponent.getInstance()
    private val COINS_KEY = "PokemonCatcher.Coins"
    private val POKEBALLS_KEY = "Ball.Poke"
    private val GREATBALLS_KEY = "Ball.Great"
    private val ULTRABALL_KEY = "Ball.Ultra"
    private val TIMERBALL_KEY = "Ball.Timer"
    private val LUXURYBALL_KEY = "Ball.Luxury"
    private val MASTERBALL_KEY = "Ball.Master"

    private val ALL_ITEMS_MAP = mapOf(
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
        "Item.HelixFossil" to "Helix Fossil",
        "Item.DomeFossil" to "Dome Fossil",
        "Item.OldAmber" to "Old Amber",
        "Item.RootFossil" to "Root Fossil",
        "Item.ClawFossil" to "Claw Fossil",
        "Item.SkullFossil" to "Skull Fossil",
        "Item.ArmorFossil" to "Armor Fossil",
        "Item.CoverFossil" to "Cover Fossil",
        "Item.PlumeFossil" to "Plume Fossil",
        "Item.JawFossil" to "Jaw Fossil",
        "Item.SailFossil" to "Sail Fossil",
        "Item.FossilizedBird" to "Fossilized Bird",
        "Item.FossilizedFish" to "Fossilized Fish",
        "Item.FossilizedDrake" to "Fossilized Drake",
        "Item.FossilizedDino" to "Fossilized Dino"
    )

    private lateinit var coinsLabel: JLabel

    init {
        title = "Pokémon Center"
        init()
    }

    override fun createCenterPanel(): JComponent {
        val tabbedPane = JTabbedPane()

        // TAB 1: Shop and Poké Balls inventory
        tabbedPane.addTab("Shop", createShopPanel())

        // TAB 2: The encyclopedia of all Pokémon (LAZY LOADED)
        val pokedexWrapper = JPanel(BorderLayout())
        pokedexWrapper.add(JLabel("Loading Pokédex data...", SwingConstants.CENTER), BorderLayout.CENTER)
        tabbedPane.addTab("Pokédex", pokedexWrapper)

        // TAB 3: General Items bag
        tabbedPane.addTab("Items", createItemsPanel())

        // TAB 4: Currently owned Pokémon
        tabbedPane.addTab("Box PC", createBoxPanel())
        // TAB 5: Egg Incubator
        tabbedPane.addTab("Incubator", createIncubatorPanel())

        // Listener per caricare il Pokédex solo al primo click
        var isPokedexLoaded = false
        tabbedPane.addChangeListener {
            if (tabbedPane.getTitleAt(tabbedPane.selectedIndex) == "Pokédex" && !isPokedexLoaded) {
                isPokedexLoaded = true

                // Spostiamo il calcolo pesante su un thread secondario (PooledThread)
                ApplicationManager.getApplication().executeOnPooledThread {
                    val actualPokedex = createPokedexPanel()

                    // Riportiamo il risultato renderizzato sul thread dell'interfaccia (EDT)
                    SwingUtilities.invokeLater {
                        pokedexWrapper.removeAll()
                        pokedexWrapper.add(actualPokedex, BorderLayout.CENTER)
                        pokedexWrapper.revalidate()
                        pokedexWrapper.repaint()
                    }
                }
            }
        }

        tabbedPane.preferredSize = Dimension(500, 400)
        return tabbedPane
    }

    // --- TAB 1: SHOP ---
    private fun createShopPanel(): JPanel {
        val panel = JPanel(BorderLayout(10, 10))
        val currentCoins = props.getInt(COINS_KEY, 0)
        coinsLabel = JLabel("💰 Poké-Dollars: $currentCoins")
        panel.add(coinsLabel, BorderLayout.NORTH)

        val shopGrid = JPanel(GridLayout(5, 1, 10, 1))
        shopGrid.add(createShopItem("Poké Ball", POKEBALLS_KEY, 1))
        shopGrid.add(createShopItem("Great Ball", GREATBALLS_KEY, 5))
        shopGrid.add(createShopItem("Ultra Ball", ULTRABALL_KEY, 10))
        shopGrid.add(createShopItem("Timer Ball", TIMERBALL_KEY, 10))
        shopGrid.add(createShopItem("Luxury Ball", LUXURYBALL_KEY, 5))
        shopGrid.add(createShopItem("Master Ball", MASTERBALL_KEY, null))

        panel.add(shopGrid, BorderLayout.CENTER)
        return panel
    }

    // --- TAB 4: BOX PC ---
    private fun createBoxPanel(): JComponent {
        val mainPanel = JPanel(BorderLayout(10, 10))
        val boxString = props.getValue(BOX_KEY, "") ?: ""

        val caughtIds = boxString.split(",").mapNotNull { it.trim().toIntOrNull() }

        if (PokemonDatabase.allPokemon.isEmpty()) {
            return mainPanel
        }

        if (caughtIds.isEmpty()) {
            mainPanel.add(JLabel("Your Box is empty. Catch some Pokémon!", SwingConstants.CENTER), BorderLayout.CENTER)
            return mainPanel
        }

        val pokemonCounts = caughtIds.groupingBy { it }.eachCount()

        // --- BARRA DI RICERCA ---
        val searchPanel = JPanel(BorderLayout(5, 5))
        searchPanel.border = BorderFactory.createEmptyBorder(0, 0, 5, 0)
        searchPanel.add(JLabel("🔍 Search:"), BorderLayout.WEST)
        val searchField = JTextField()
        searchPanel.add(searchField, BorderLayout.CENTER)
        mainPanel.add(searchPanel, BorderLayout.NORTH)

        // --- GRIGLIA POKEMON ---
        val gridPanel = JPanel(GridLayout(0, 1, 5, 5))
        val scrollPane = JScrollPane(gridPanel)
        scrollPane.verticalScrollBar.unitIncrement = 16
        mainPanel.add(scrollPane, BorderLayout.CENTER)

        // Funzione per aggiornare la griglia in base al testo
        fun updateGrid(searchText: String) {
            gridPanel.removeAll()
            val query = searchText.trim().lowercase()

            for ((id, count) in pokemonCounts) {
                val pokemonData = PokemonDatabase.allPokemon.find { it.id == id }
                if (pokemonData != null) {

                    // Se la query non è vuota e il nome NON contiene il testo cercato, saltiamo questo Pokémon
                    if (query.isNotEmpty() && !pokemonData.name.lowercase().contains(query)) {
                        continue
                    }

                    val row = JPanel(BorderLayout(10, 10))
                    row.border = BorderFactory.createEmptyBorder(5, 5, 5, 5)

                    // Testo Info
                    val infoText = " ${pokemonData.name} x$count"
                    row.add(JLabel(infoText), BorderLayout.WEST)

                    // Pannello bottoni a destra
                    val buttonPanel = JPanel(GridLayout(1, 2, 5, 5))
                    val buddyButton = JButton("Buddy")
                    val isBuddy = props.getValue("Player.BuddyPokemonId") == pokemonData.id.toString()
                    buddyButton.isEnabled = !isBuddy

                    buddyButton.addActionListener {
                        props.setValue("Player.BuddyPokemonId", pokemonData.id.toString())
                        props.setValue("Player.BuddyCommits", 0, 0)
                        props.setValue("Player.BuddyFriendship", 0, 0)
                        JOptionPane.showMessageDialog(mainPanel, "${pokemonData.name} is now your buddy!")
                        close(OK_EXIT_CODE)
                    }

                    val evolveButton = JButton("Evolve")
                    evolveButton.isVisible = pokemonData.evolutions.filter { it.type == "Stone" }.isNotEmpty()
                    evolveButton.addActionListener {
                        handleStoneEvolution(pokemonData, mainPanel)
                    }

                    buttonPanel.add(buddyButton)
                    buttonPanel.add(evolveButton)
                    row.add(buttonPanel, BorderLayout.EAST)

                    gridPanel.add(row)
                }
            }
            gridPanel.revalidate()
            gridPanel.repaint()
        }

        updateGrid("")

        searchField.document.addDocumentListener(object : DocumentListener {
            override fun insertUpdate(e: DocumentEvent?) = updateGrid(searchField.text)
            override fun removeUpdate(e: DocumentEvent?) = updateGrid(searchField.text)
            override fun changedUpdate(e: DocumentEvent?) = updateGrid(searchField.text)
        })

        return mainPanel
    }

    // --- TAB 2: GRID POKÉDEX ---
    private fun createPokedexPanel(): JComponent {
        val mainPanel = JPanel(BorderLayout(10, 10))
        val dexKey = props.getValue(DEX_KEY, "") ?: ""
        val caughtIds = dexKey.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()

        val shinyString = props.getValue(SHINY_BOX_KEY, "") ?: ""
        val shinyIds = shinyString.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()

        if (PokemonDatabase.allPokemon.isEmpty()) {
            return mainPanel
        }

        // Fossil Map: Pokémon ID -> List of required Items
        val fossilMap = mapOf(
            138 to listOf("Item.HelixFossil"),
            140 to listOf("Item.DomeFossil"),
            142 to listOf("Item.OldAmber"),
            345 to listOf("Item.RootFossil"),
            347 to listOf("Item.ClawFossil"),
            408 to listOf("Item.SkullFossil"),
            410 to listOf("Item.ArmorFossil"),
            564 to listOf("Item.CoverFossil"),
            566 to listOf("Item.PlumeFossil"),
            696 to listOf("Item.JawFossil"),
            698 to listOf("Item.SailFossil"),

            // --- GALAR HYBRIDS (Require 2 combined fossils) ---
            880 to listOf("Item.FossilizedBird", "Item.FossilizedDrake"), // Dracozolt
            881 to listOf("Item.FossilizedBird", "Item.FossilizedDino"),  // Arctozolt
            882 to listOf("Item.FossilizedFish", "Item.FossilizedDrake"), // Dracovish
            883 to listOf("Item.FossilizedFish", "Item.FossilizedDino")   // Arctovish
        )

        val gridPanel = JPanel(GridLayout(0, 6, 10, 10))
        gridPanel.border = BorderFactory.createEmptyBorder(10, 10, 10, 10)

        for (pokemon in PokemonDatabase.allPokemon) {
            val hasBeenCaught = caughtIds.contains(pokemon.id)
            val isShinyOwned = shinyIds.contains(pokemon.id)

            val cellPanel = JPanel(BorderLayout())
            cellPanel.border = BorderFactory.createLineBorder(java.awt.Color.DARK_GRAY, 1)

            val iconLabel = JLabel("", SwingConstants.CENTER)
            val nameLabel = JLabel("", SwingConstants.CENTER)

            if (hasBeenCaught) {
                val lastPartOfPath = if (isShinyOwned) "-shiny.png" else ".png"
                val spriteIcon = com.intellij.openapi.util.IconLoader.getIcon("/sprites" + pokemon.spritePath.toLowerCasePreservingASCIIRules() + lastPartOfPath, javaClass)
                iconLabel.icon = spriteIcon
                iconLabel.text = "" // Remove text emoji
                val shinyStar = if (isShinyOwned) "✨ " else ""
                nameLabel.text = "<html><center><b>N°${pokemon.id.toString().padStart(3, '0')}</b><br>$shinyStar${pokemon.name}</center></html>"
            } else {
                // Multiple Fossils Check: the .all{} function ensures you have ALL the required ones
                val requiredFossils = fossilMap[pokemon.id]
                val hasFossil = requiredFossils != null && requiredFossils.all { props.getInt(it, 0) > 0 }

                iconLabel.font = iconLabel.font.deriveFont(32f)

                if (hasFossil) {
                    iconLabel.text = "🏺"
                    nameLabel.text = "<html><center><b>N°${pokemon.id.toString().padStart(3, '0')}</b><br><font color='#FF8C00'>Revive!</font></center></html>"

                    cellPanel.cursor = java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR)
                    cellPanel.addMouseListener(object: java.awt.event.MouseAdapter() {
                        override fun mouseClicked(e: java.awt.event.MouseEvent) {

                            // Dynamic message: Single vs Combined
                            val promptMessage = if (requiredFossils!!.size > 1) {
                                "You have the two compatible fossil parts in your bag!\nDo you want to use the machine to combine them and generate ${pokemon.name}?"
                            } else {
                                "You have a compatible fossil in your bag!\nDo you want to use the DNA extractor to revive ${pokemon.name}?"
                            }

                            val result = JOptionPane.showConfirmDialog(
                                mainPanel, promptMessage, "Revive Fossil",
                                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE
                            )

                            if (result == JOptionPane.YES_OPTION) {
                                // 1. Consume ALL required fossils (1 or 2 depending on the Pokémon)
                                requiredFossils.forEach { fossilKey ->
                                    val currentCount = props.getInt(fossilKey, 0)
                                    props.setValue(fossilKey, currentCount - 1, 0)
                                }

                                // 2. Add the Pokémon to the Box
                                val currentBox = props.getValue(BOX_KEY, "") ?: ""
                                val updatedBox = if (currentBox.isEmpty()) pokemon.id.toString() else "$currentBox,${pokemon.id}"
                                props.setValue(BOX_KEY, updatedBox)

                                val isShiny = (1..256).random() == 1
                                if (isShiny) {
                                    val currentShinyBox = props.getValue(SHINY_BOX_KEY, "")
                                    val updatedShinyBox = if (currentShinyBox.isEmpty()) pokemon.id.toString() else "$currentShinyBox,${pokemon.id}"
                                    props.setValue(SHINY_BOX_KEY, updatedShinyBox)
                                }

                                val dexString = props.getValue(DEX_KEY, "")
                                val dexList = dexString.split(",").filter { it.isNotEmpty() }.toMutableList()
                                if (!dexList.contains(pokemon.id.toString())) {
                                    dexList.add(pokemon.id.toString())
                                    props.setValue(DEX_KEY, dexList.joinToString(","))
                                }

                                val shinyStar = if (isShiny) "✨ " else ""
                                // 3. Victory feedback
                                JOptionPane.showMessageDialog(
                                    mainPanel,
                                    "${shinyStar}${pokemon.name} came back to life!"
                                )
                                close(OK_EXIT_CODE)
                            }
                        }
                    })
                } else {
                    iconLabel.text = "❓"
                    nameLabel.text = "<html><center><b>N°${pokemon.id.toString().padStart(3, '0')}</b><br>???</center></html>"
                }
            }

            cellPanel.add(iconLabel, BorderLayout.CENTER)
            cellPanel.add(nameLabel, BorderLayout.SOUTH)
            gridPanel.add(cellPanel)
        }

        val scrollPane = JScrollPane(gridPanel)
        scrollPane.verticalScrollBar.unitIncrement = 16
        mainPanel.add(scrollPane, BorderLayout.CENTER)

        return mainPanel
    }

    // --- TAB 2: ITEMS ---
    private fun createItemsPanel(): JComponent {
        val mainPanel = JPanel(BorderLayout(10, 10))
        val gridPanel = JPanel(GridLayout(0, 1, 5, 5))
        var hasItems = false

        for ((key, readableName) in ALL_ITEMS_MAP) {
            val count = props.getInt(key, 0)
            if (count > 0) {
                hasItems = true
                val row = JPanel(BorderLayout(10, 10))
                row.border = BorderFactory.createEmptyBorder(5, 5, 5, 5)
                row.add(JLabel("$readableName x$count"), BorderLayout.WEST)
                gridPanel.add(row)
            }
        }

        if (!hasItems) {
            mainPanel.add(JLabel("Your bag is empty.", SwingConstants.CENTER), BorderLayout.CENTER)
        } else {
            val scrollPane = JScrollPane(gridPanel)
            mainPanel.add(scrollPane, BorderLayout.CENTER)
        }

        return mainPanel
    }

    private fun createShopItem(name: String, storageKey: String, cost: Int?): JPanel {
        val panel = JPanel(BorderLayout())
        val owned = props.getInt(storageKey, 0)

        val equippedBall = props.getValue("Player.EquippedBall", "Ball.Poke")
        val isEquipped = equippedBall == storageKey

        // 1. HTML FORMATTING FOR COLOR
        // If the ball is equipped, make it bold (<b>) and green (#4CAF50)
        val labelText = if (isEquipped) {
            "<html><font color='#4CAF50'><b>$name - Inventory: $owned</b></font></html>"
        } else {
            "$name - Inventory: $owned"
        }

        val infoLabel = JLabel(labelText)
        val actionPanel = JPanel(GridLayout(1, 2, 5, 5))
        if(cost != null) {
            val buyButton = JButton("Buy ($cost 💰)")
            buyButton.addActionListener {
                val currentCoins = props.getInt(COINS_KEY, 0)
                if (currentCoins >= cost) {
                    props.setValue(COINS_KEY, currentCoins - cost, 0)
                    val newOwned = props.getInt(storageKey, 0) + 1
                    props.setValue(storageKey, newOwned, 0)

                    coinsLabel.text = "💰 Poké-Dollars: ${props.getInt(COINS_KEY, 0)}"

                    // Dynamically update the text keeping the HTML format if it's the active ball
                    if (props.getValue("Player.EquippedBall", "Ball.Poke") == storageKey) {
                        infoLabel.text = "<html><font color='#4CAF50'><b>$name - Inventory: $newOwned</b></font></html>"
                    } else {
                        infoLabel.text = "$name - Inventory: $newOwned"
                    }
                } else {
                    JOptionPane.showMessageDialog(panel, "You do not have enough money!")
                }
            }
            actionPanel.add(buyButton)
        }

        val equipButton = JButton("Equip")

        // 2. DISABLE BUTTON IF ALREADY EQUIPPED (Good UX practice)
        equipButton.isEnabled = !isEquipped

        equipButton.addActionListener {
            props.setValue("Player.EquippedBall", storageKey)

            // 3. IMMEDIATE MODAL CLOSURE
            // close() is a native DialogWrapper method. We pass OK_EXIT_CODE to simulate a successful exit.
            close(OK_EXIT_CODE)
        }

        actionPanel.add(equipButton)

        panel.add(infoLabel, BorderLayout.WEST)
        panel.add(actionPanel, BorderLayout.EAST)
        return panel
    }

    private fun handleStoneEvolution(pokemonData: PokemonData, parentComponent: JComponent) {
        // 1. Filter only "Stone" type evolutions using a great Kotlin function
        val stoneEvolutions = pokemonData.evolutions.filter { it.type == "Stone" }

        if (stoneEvolutions.isEmpty()) {
            JOptionPane.showMessageDialog(parentComponent, "${pokemonData.name} does not evolve using items!")
            return
        }

        // 2. Filter evolutions based on what the user REALLY has in the inventory
        val availableOptions = stoneEvolutions.filter { stoneEv ->
            var reqStones = stoneEv.requiredStoneKey
            if (reqStones == null) {reqStones = "NO_STONE"}
            val count = props.getInt(reqStones, 0)
            count > 0 // The user must have at least 1
        }

        if (availableOptions.isEmpty()) {
            JOptionPane.showMessageDialog(parentComponent, "You don't have the necessary items in your inventory to evolve ${pokemonData.name}!")
            return
        }

        // 3. Create readable options for the user (e.g., "Use Water Stone to evolve into Vaporeon")
        val optionsMapping = availableOptions.associateBy { stoneEv ->
            val targetPokemon = PokemonDatabase.allPokemon.find { it.id == stoneEv.targetId }
            val stoneName = when(stoneEv.requiredStoneKey) {
                EvolutionItems.WATER_STONE -> "Water Stone"
                EvolutionItems.FIRE_STONE -> "Fire Stone"
                EvolutionItems.THUNDER_STONE -> "Thunder Stone"
                EvolutionItems.LEAF_STONE -> "Leaf Stone"
                EvolutionItems.MOON_STONE -> "Moon Stone"
                EvolutionItems.SUN_STONE -> "Sun Stone"
                EvolutionItems.DAWN_STONE -> "Dawn Stone"
                EvolutionItems.DUSK_STONE -> "Dusk Stone"
                EvolutionItems.SHINY_STONE -> "Shiny Stone"
                EvolutionItems.ICE_STONE -> "Ice Stone"
                EvolutionItems.LINK_CABLE -> "Link Cable"
                EvolutionItems.METAL_COAT -> "Metal Coat"
                EvolutionItems.KINGS_ROCK -> "King's Rock"
                EvolutionItems.DRAGON_SCALE -> "Dragon Scale"
                EvolutionItems.UPGRADE -> "Upgrade"
                EvolutionItems.DUBIOUS_DISC -> "Dubious Disc"
                EvolutionItems.PROTECTOR -> "Protector"
                EvolutionItems.ELECTIRIZER -> "Electirizer"
                EvolutionItems.MAGMARIZER -> "Magmarizer"
                EvolutionItems.REAPER_CLOTH -> "Reaper Cloth"
                EvolutionItems.PRISM_SCALE -> "Prism Scale"
                EvolutionItems.SACHET -> "Sachet"
                EvolutionItems.WHIPPED_DREAM -> "Whipped Dream"
                EvolutionItems.RAZOR_FANG -> "Razor Fang"
                EvolutionItems.RAZOR_CLAW -> "Razor Claw"
                EvolutionItems.PEAT_BLOCK -> "Peat Block"
                EvolutionItems.BLACK_AUGURITE -> "Black Augurite"
                EvolutionItems.CHIPPED_POT -> "Chipped Pot"
                EvolutionItems.SWEET -> "Sweet"
                EvolutionItems.LEADERS_CREST -> "Leader's Crest"
                EvolutionItems.MOVE_TUTOR -> "Move Tutor"
                EvolutionItems.OVAL_STONE -> "Oval Stone"
                EvolutionItems.SCROLL -> "Secret Scroll"
                else -> "Unknown Item"
            }
            "$stoneName -> ${targetPokemon?.name}"
        }

        // 4. Show a native popup dropdown to the user with only the available stones
        val choices = optionsMapping.keys.toTypedArray()
        val selection = JOptionPane.showInputDialog(
            parentComponent,
            "Choose how to evolve ${pokemonData.name}:",
            "Pokémon Evolution",
            JOptionPane.QUESTION_MESSAGE,
            null,
            choices,
            choices[0]
        ) as String?

        // If the user cancels the popup, we stop
        if (selection == null) return

        // 5. RETRIEVE THE CHOSEN EVOLUTION AND EXECUTE MAGIC
        val chosenEvolution = optionsMapping[selection]!!
        val targetPokemon = PokemonDatabase.allPokemon.find { it.id == chosenEvolution.targetId }!!

        // Consume 1 stone from the inventory
        var reqStones = chosenEvolution.requiredStoneKey
        if (reqStones == null) {reqStones = "NO_STONE"}
        val currentStoneCount = props.getInt(reqStones, 0)
        props.setValue(reqStones, currentStoneCount - 1, 0)

        // Update the PC Box: remove old ID and insert the new evolved ID
        val boxString = props.getValue(BOX_KEY, "")
        val currentBoxList = boxString.split(",").toMutableList()

        val indexOfOld = currentBoxList.indexOf(pokemonData.id.toString())
        if (indexOfOld != -1) {
            currentBoxList[indexOfOld] = targetPokemon.id.toString()
        }

        // Save the updated box
        props.setValue(BOX_KEY, currentBoxList.joinToString(","))

        val shinyBoxString = props.getValue(SHINY_BOX_KEY, "")
        val shinyBoxList = shinyBoxString.split(",").filter { it.isNotEmpty() }.toMutableList()
        if (shinyBoxList.contains(pokemonData.id.toString()) && !shinyBoxList.contains(targetPokemon.id.toString())) {
            shinyBoxList.add(targetPokemon.id.toString())
            props.setValue(SHINY_BOX_KEY, shinyBoxList.joinToString(","))
        }

        val dexString = props.getValue(DEX_KEY, "")
        val dexList = dexString.split(",").filter { it.isNotEmpty() }.toMutableList()
        if (!dexList.contains(targetPokemon.id.toString())) {
            dexList.add(targetPokemon.id.toString())
            props.setValue(DEX_KEY, dexList.joinToString(","))
        }

        // 6. Show the success message and close the modal to update everything
        JOptionPane.showMessageDialog(
            parentComponent,
            "✨ Your ${pokemonData.name} evolved into ${targetPokemon.name}! ✨"
        )
        close(OK_EXIT_CODE) // Close the dialog so when it reopens it reloads the updated UI
    }

    private fun createIncubatorPanel(): JPanel {
        val panel = JPanel(BorderLayout(10, 10))
        panel.border = BorderFactory.createEmptyBorder(20, 20, 20, 20)

        // Retrieve data
        val eggsOwned = props.getInt("Item.PokemonEgg", 0)
        val isIncubating = props.getBoolean("Player.IncubatingEgg", false)
        val progress = props.getInt("Player.EggProgress", 0)
        val target = props.getInt("Player.EggTarget", 1000) // 3000 keystrokes to hatch (modifiable)

        // Graphic UI
        val infoLabel = JLabel(
            "<html><center><font size='5'><b>🥚 Eggs in bag: $eggsOwned</b></font><br><br><br>" +
                    if (isIncubating) "Hatch progress: <b>$progress / $target</b> keystrokes<br>"
                    else "No egg in incubation.<br>Select one to start hatching it.</center></html>",
            SwingConstants.CENTER
        )
        panel.add(infoLabel, BorderLayout.CENTER)

        // Action button
        val incubateButton = JButton("Put an Egg in the Incubator")

        // The button is clickable only if you HAVE eggs and are NOT already incubating
        incubateButton.isEnabled = !isIncubating && eggsOwned > 0

        incubateButton.addActionListener {
            // Remove 1 egg from inventory
            props.setValue("Item.PokemonEgg", eggsOwned - 1, 0)

            // Activate the incubator
            props.setValue("Player.IncubatingEgg", true)
            props.setValue("Player.EggProgress", 0, 0)
            props.setValue("Player.EggTarget", 1000, 1000) // Set required keystrokes

            JOptionPane.showMessageDialog(panel, "You put an Egg in the incubator! Start programming to hatch it.")
            close(OK_EXIT_CODE) // Close to update the interface
        }

        panel.add(incubateButton, BorderLayout.SOUTH)
        return panel
    }
}