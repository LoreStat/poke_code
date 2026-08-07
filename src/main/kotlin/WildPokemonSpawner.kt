import Constants.BOX_KEY
import Constants.DEX_KEY
import Constants.EQUIPPED_BALL_KEY
import Constants.GREATBALL_KEY
import Constants.LUXURYBALL_KEY
import Constants.MASTERBALL_KEY
import Constants.POKEBALL_KEY
import Constants.SHINY_BOX_KEY
import Constants.TIMERBALL_KEY
import Constants.ULTRABALL_KEY
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.ui.Messages
import com.intellij.ui.JBColor
import io.ktor.util.toLowerCasePreservingASCIIRules
import java.awt.*
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.SwingUtilities
import javax.swing.Timer
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.pow

object WildPokemonSpawner {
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
            scheduleNextSpawn()
        }
    }

    private fun scheduleNextSpawn() {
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
        println("Pokèmon will spawn at $targetTime")

        val delayMillis = Duration.between(now, targetTime).toMillis()

        scheduler.schedule({
            SwingUtilities.invokeLater {
                if (isActive) {
                    executeVisualSpawn()
                }
            }
            scheduleNextSpawn()
        }, delayMillis, TimeUnit.MILLISECONDS)
    }

    private fun executeVisualSpawn() {
        val project = ProjectManager.getInstance().openProjects.firstOrNull() ?: return
        val editor = FileEditorManager.getInstance(project).selectedTextEditor ?: return
        val contentComponent = editor.contentComponent

        val currentPokemon = PokemonDatabase.getRandomPokemonToSpawn()
        val isShiny = (1..512).random() == 1
        println("Wild ${currentPokemon.name} appeared!")

        NotificationService.sendNotification("PokemonSpawns", "Wild Pokémon appeared!",
            "A wild Pokémon has spawned! Open the IDE to catch it!", project)

        val pokemonSprite = JLabel();
        val lastPathPart = if (isShiny) "-shiny.png" else ".png"
        val spriteIcon = com.intellij.openapi.util.IconLoader.getIcon("/sprites" + currentPokemon.spritePath.toLowerCasePreservingASCIIRules() + lastPathPart, javaClass)
        pokemonSprite.icon = spriteIcon

        val spriteW = spriteIcon.iconWidth.takeIf { it > 0 } ?: 60
        val spriteH = spriteIcon.iconHeight.takeIf { it > 0 } ?: 60

        val visibleArea = editor.scrollingModel.visibleArea
        var x = visibleArea.x + (visibleArea.width / 2)
        var y = visibleArea.y + (visibleArea.height / 2)

        pokemonSprite.setBounds(x, y, spriteW, spriteH)
        contentComponent.add(pokemonSprite)

        var deltaX = 5
        var deltaY = 5

        // --- STATI DEL GIOCO ---
        var isPokeballFlying = false
        var isPokeballWobbling = false
        var isEncounterActive = true
        var isCaught = false

        var throwsThisEncounter = 0
        val baseCatchRate = currentPokemon.baseCatchRate

        // Variabili Traiettoria
        var throwT = 0.0
        var startX = 0.0
        var startY = 0.0
        var targetX = 0.0
        var targetY = 0.0
        val startSize = 80.0
        val endSize = 24.0
        val arcHeight = 150.0
        val throwSpeed = 0.05

        var wobbleAngle = 0.0
        var wobbleTicks = 0
        var wobblesCompleted = 0
        var chancePerWobble = 0.0

        val thrownBall = object : JPanel() {
            init { isOpaque = false }
            override fun paintComponent(g: Graphics) {
                super.paintComponent(g)
                val g2d = g as Graphics2D
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

                val actualBallSize = width / 2
                val offsetX = width / 4
                val offsetY = height / 4

                val oldTransform = g2d.transform
                val pivotX = width / 2.0
                val pivotY = (offsetY + actualBallSize).toDouble()
                g2d.rotate(Math.toRadians(wobbleAngle), pivotX, pivotY)

                val baseShape = java.awt.geom.Ellipse2D.Double(offsetX.toDouble(), offsetY.toDouble(), actualBallSize.toDouble(), actualBallSize.toDouble())
                val originalClip = g2d.clip
                g2d.clip = baseShape

                val props = com.intellij.ide.util.PropertiesComponent.getInstance()
                val equippedBall = props.getValue(EQUIPPED_BALL_KEY, POKEBALL_KEY)

                val goldColor = Color(212, 175, 55)
                val redColor = Color(200, 30, 30)
                val darkColor = Color(30, 30, 30)

                when (equippedBall) {
                    GREATBALL_KEY -> {
                        g2d.color = Color.BLUE
                        g2d.fillRect(offsetX, offsetY, actualBallSize, actualBallSize / 2)
                        g2d.color = Color.WHITE
                        g2d.fillRect(offsetX, offsetY + actualBallSize / 2, actualBallSize, actualBallSize / 2)
                        g2d.color = Color.RED
                        g2d.fillRect(offsetX + actualBallSize / 4, offsetY + actualBallSize / 8, actualBallSize / 8, actualBallSize / 4)
                        g2d.fillRect(offsetX + actualBallSize * 5 / 8, offsetY + actualBallSize / 8, actualBallSize / 8, actualBallSize / 4)
                    }
                    ULTRABALL_KEY -> {
                        g2d.color = darkColor
                        g2d.fillRect(offsetX, offsetY, actualBallSize, actualBallSize / 2)
                        g2d.color = Color.WHITE
                        g2d.fillRect(offsetX, offsetY + actualBallSize / 2, actualBallSize, actualBallSize / 2)
                        g2d.color = Color.YELLOW
                        g2d.fillRect(offsetX + actualBallSize / 4, offsetY + actualBallSize / 8, actualBallSize / 2, actualBallSize / 8)
                        g2d.fillRect(offsetX + actualBallSize / 4, offsetY + actualBallSize / 8, actualBallSize / 8, actualBallSize / 4)
                        g2d.fillRect(offsetX + actualBallSize * 5 / 8, offsetY + actualBallSize / 8, actualBallSize / 8, actualBallSize / 4)
                    }
                    TIMERBALL_KEY -> {
                        g2d.color = Color.WHITE
                        g2d.fillRect(offsetX, offsetY, actualBallSize, actualBallSize)
                        g2d.color = Color.WHITE
                        g2d.fillRect(offsetX, offsetY, actualBallSize, actualBallSize / 2)
                        g2d.color = redColor
                        val sidePanelWidth = actualBallSize / 5
                        val sidePanelHeight = actualBallSize / 3
                        val sidePanelY = offsetY + actualBallSize / 6
                        g2d.fillRect(offsetX, sidePanelY, sidePanelWidth, sidePanelHeight)
                        g2d.fillRect(offsetX + actualBallSize - sidePanelWidth, sidePanelY, sidePanelWidth, sidePanelHeight)
                        g2d.color = darkColor
                        g2d.fillRect(offsetX, offsetY, actualBallSize, actualBallSize / 4)
                        g2d.color = redColor
                        g2d.fillOval(offsetX + actualBallSize / 2 - actualBallSize / 8, offsetY - actualBallSize / 12, actualBallSize / 4, actualBallSize / 4 + actualBallSize / 12)
                    }
                    LUXURYBALL_KEY -> {
                        g2d.color = darkColor
                        g2d.fillRect(offsetX, offsetY, actualBallSize, actualBallSize)
                        g2d.color = redColor
                        g2d.fillRect(offsetX, offsetY + actualBallSize / 7, actualBallSize, actualBallSize / 10)
                        g2d.color = goldColor
                        g2d.fillRect(offsetX, offsetY + actualBallSize / 7 + actualBallSize / 10, actualBallSize, actualBallSize / 16)
                        g2d.color = goldColor
                        g2d.fillRect(offsetX, offsetY + actualBallSize / 7 - actualBallSize / 14, actualBallSize, actualBallSize / 16)
                    }
                    MASTERBALL_KEY -> {
                        g2d.color = Color(102, 0, 153)
                        g2d.fillRect(offsetX, offsetY, actualBallSize, actualBallSize / 2)

                        g2d.color = Color.WHITE
                        g2d.fillRect(offsetX, offsetY + actualBallSize / 2, actualBallSize, actualBallSize / 2)

                        g2d.color = Color(220, 50, 120) // Rosa fedele al design della Masterball
                        val spotSize = actualBallSize * 4 / 10 // Aumentiamo la dimensione al 40% della palla
                        val overstep = actualBallSize / 12 // Sbavatura per spingere i cerchi fuori dai bordi

                        g2d.fillOval(offsetX - overstep, offsetY - overstep, spotSize, spotSize)

                        g2d.fillOval(offsetX + actualBallSize - spotSize + overstep, offsetY - overstep, spotSize, spotSize)
                        g2d.color = Color.WHITE
                        g2d.font = g2d.font.deriveFont(Font.BOLD, (actualBallSize / 3).toFloat())
                        val fm = g2d.fontMetrics
                        val mWidth = fm.stringWidth("M")
                        g2d.drawString("M", offsetX + (actualBallSize - mWidth) / 2, offsetY + actualBallSize * 3 / 8)
                    }
                    else -> {
                        g2d.color = Color.RED
                        g2d.fillRect(offsetX, offsetY, actualBallSize, actualBallSize / 2)
                        g2d.color = Color.WHITE
                        g2d.fillRect(offsetX, offsetY + actualBallSize / 2, actualBallSize, actualBallSize / 2)
                    }
                }

                val isLuxury = equippedBall == LUXURYBALL_KEY
                g2d.color = if (isLuxury) goldColor else Color.BLACK
                g2d.fillRect(offsetX, offsetY + actualBallSize / 2 - actualBallSize / 16, actualBallSize, actualBallSize / 8)
                g2d.color = if (isLuxury) goldColor else Color.BLACK
                g2d.fillOval(offsetX + actualBallSize / 2 - actualBallSize / 6, offsetY + actualBallSize / 2 - actualBallSize / 6, actualBallSize / 3, actualBallSize / 3)
                g2d.color = if (isLuxury) darkColor else Color.WHITE
                g2d.fillOval(offsetX + actualBallSize / 2 - actualBallSize / 10, offsetY + actualBallSize / 2 - actualBallSize / 10, actualBallSize / 5, actualBallSize / 5)

                if (isLuxury) {
                    g2d.color = goldColor
                    g2d.fillOval(offsetX + actualBallSize / 2 - actualBallSize / 10, offsetY + actualBallSize / 2 - actualBallSize / 10, actualBallSize / 5, actualBallSize / 5)
                }
                if (isCaught) {
                    g2d.color = redColor
                    g2d.fillOval(offsetX + actualBallSize / 2 - actualBallSize / 10, offsetY + actualBallSize / 2 - actualBallSize / 10, actualBallSize / 5, actualBallSize / 5)
                }
                g2d.clip = originalClip
                g2d.color = Color.BLACK
                g2d.drawOval(offsetX, offsetY, actualBallSize - 1, actualBallSize - 1)
                g2d.transform = oldTransform
            }
        }

        val mouseAdapter = object : MouseAdapter() {
            override fun mousePressed(event: MouseEvent) {
                if (!isEncounterActive || isPokeballFlying || isPokeballWobbling) return

                val props = com.intellij.ide.util.PropertiesComponent.getInstance()
                val equippedBall = props.getValue(EQUIPPED_BALL_KEY, POKEBALL_KEY)
                val ballCount = props.getInt(equippedBall, 0)
                if (ballCount <= 0) return

                props.setValue(equippedBall, ballCount - 1, 0)
                throwsThisEncounter++

                val currentVisible = editor.scrollingModel.visibleArea
                startX = currentVisible.x + currentVisible.width - 100.0
                startY = currentVisible.y + currentVisible.height - 100.0
                targetX = event.x.toDouble()
                targetY = event.y.toDouble()
                throwT = 0.0
                wobbleAngle = 0.0

                val currentX = startX + (targetX - startX) * throwT
                val linearY = startY + (targetY - startY) * throwT
                val currentY = linearY - (sin(throwT * PI) * arcHeight)
                val currentSize = startSize + (endSize - startSize) * throwT
                val panelSize = currentSize * 2

                thrownBall.setBounds((currentX - panelSize / 2).toInt(), (currentY - panelSize / 2).toInt(), panelSize.toInt(), panelSize.toInt())
                contentComponent.add(thrownBall, 0)
                isPokeballFlying = true
            }
        }

        contentComponent.addMouseListener(mouseAdapter)

        val timer = Timer(30) { timerEvent ->
            val currentVisible = editor.scrollingModel.visibleArea

            if (!isPokeballWobbling) {
                x += deltaX
                y += deltaY
                if (x <= currentVisible.x || x + spriteW >= currentVisible.x + currentVisible.width) {
                    deltaX *= -1
                    x = x.coerceIn(currentVisible.x, currentVisible.x + currentVisible.width - spriteW)
                }
                if (y <= currentVisible.y || y + spriteH >= currentVisible.y + currentVisible.height) {
                    deltaY *= -1
                    y = y.coerceIn(currentVisible.y, currentVisible.y + currentVisible.height - spriteH)
                }
                pokemonSprite.setBounds(x, y, spriteW, spriteH)
            }

            if (isPokeballFlying) {
                throwT += throwSpeed
                if (throwT >= 1.0) {
                    throwT = 1.0
                    val hitRect = Rectangle(targetX.toInt() + 12, targetY.toInt() - 12, 24, 24)
                    val pokemonRect = Rectangle(x, y, spriteW, spriteH)

                    if (hitRect.intersects(pokemonRect)) {
                        pokemonSprite.isVisible = false
                        isPokeballFlying = false
                        isPokeballWobbling = true
                        wobbleTicks = 0
                        wobblesCompleted = 0

                        val props = com.intellij.ide.util.PropertiesComponent.getInstance()
                        val equippedBall = props.getValue(EQUIPPED_BALL_KEY, POKEBALL_KEY)
                        var ballMultiplier = 1.0

                        when (equippedBall) {
                            POKEBALL_KEY -> ballMultiplier = 1.0
                            GREATBALL_KEY -> ballMultiplier = 1.5
                            ULTRABALL_KEY -> ballMultiplier = 2.0
                            LUXURYBALL_KEY -> ballMultiplier = 1.0
                            MASTERBALL_KEY -> ballMultiplier = 1000000.0
                            TIMERBALL_KEY -> {
                                val calculated = 1.0 + (0.3 * (throwsThisEncounter - 1))
                                ballMultiplier = calculated.coerceAtMost(4.0)
                            }
                        }
                        val finalCatchChance = (baseCatchRate * ballMultiplier).coerceAtMost(1.0)
                        chancePerWobble = finalCatchChance.pow(1.0 / 3.0)
                    } else {
                        isPokeballFlying = false
                        contentComponent.remove(thrownBall)
                    }
                } else {
                    val currentX = startX + (targetX - startX) * throwT
                    val linearY = startY + (targetY - startY) * throwT
                    val currentY = linearY - (sin(throwT * PI) * arcHeight)
                    val currentSize = startSize + (endSize - startSize) * throwT
                    val panelSize = currentSize * 2
                    thrownBall.setBounds((currentX - panelSize / 2).toInt(), (currentY - panelSize / 2).toInt(), panelSize.toInt(), panelSize.toInt())
                }
            } else if (isPokeballWobbling) {
                wobbleTicks++
                val cycleTick = wobbleTicks % 35
                wobbleAngle = if (cycleTick < 20) sin(cycleTick * PI / 10.0) * 30.0 else 0.0

                if (cycleTick == 34) {
                    val roll = Math.random()
                    if (roll > chancePerWobble) {
                        isPokeballWobbling = false
                        contentComponent.remove(thrownBall)
                        pokemonSprite.isVisible = true
                        val originalColor = pokemonSprite.background
                        pokemonSprite.background = Color.WHITE
                        Timer(150) { colorTimer ->
                            pokemonSprite.background = originalColor
                            contentComponent.repaint()
                            (colorTimer.source as Timer).stop()
                        }.start()
                    } else {
                        wobblesCompleted++
                        if (wobblesCompleted == 3) {
                            isCaught = true
                            isEncounterActive = false
                            isPokeballWobbling = false
                            (timerEvent.source as Timer).stop()

                            thrownBall.repaint()

                            val props = com.intellij.ide.util.PropertiesComponent.getInstance()
                            val currentBox = props.getValue(BOX_KEY, "")
                            val updatedBox = if (currentBox.isEmpty()) currentPokemon.id.toString() else "$currentBox,${currentPokemon.id}"
                            if (isShiny) {
                                val currentShinyBox = props.getValue(SHINY_BOX_KEY, "")
                                val updatedShinyBox = if (currentShinyBox.isEmpty()) currentPokemon.id.toString() else "$currentShinyBox,${currentPokemon.id}"
                                props.setValue(SHINY_BOX_KEY, updatedShinyBox)
                            }
                            val dexString = props.getValue(DEX_KEY, "")
                            val dexList = dexString.split(",").filter { it.isNotEmpty() }.toMutableList()
                            if (!dexList.contains(currentPokemon.id.toString())) {
                                dexList.add(currentPokemon.id.toString())
                                props.setValue(DEX_KEY, dexList.joinToString(","))
                            }
                            props.setValue(BOX_KEY, updatedBox)
                            println("Gotcha! ${currentPokemon.name} was caught!")

                            Timer(2000) { cleanupTimer ->
                                contentComponent.remove(pokemonSprite)
                                contentComponent.remove(thrownBall)
                                contentComponent.removeMouseListener(mouseAdapter)
                                contentComponent.repaint()
                                (cleanupTimer.source as Timer).stop()
                            }.start()
                        }
                    }
                }
            }
            contentComponent.repaint()
        }

        timer.start()

        val despawnTimer = Timer(3 * 60 * 1000) { e ->
            if (isEncounterActive) {
                isEncounterActive = false
                timer.stop()
                contentComponent.remove(pokemonSprite)
                contentComponent.remove(thrownBall)
                contentComponent.removeMouseListener(mouseAdapter)
                contentComponent.repaint()
                println("Wild ${currentPokemon.name} run away!")
            }
            (e.source as Timer).stop()
        }
        despawnTimer.isRepeats = false
        despawnTimer.start()
    }
}