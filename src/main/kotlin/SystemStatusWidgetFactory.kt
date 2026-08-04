import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.StatusBar
import com.intellij.openapi.wm.StatusBarWidget
import com.intellij.openapi.wm.StatusBarWidgetFactory
import com.intellij.util.Consumer
import java.awt.event.MouseEvent
import javax.swing.Icon

class SystemStatusWidgetFactory : StatusBarWidgetFactory {
    override fun getId() = "PokemonSystemStatusWidget"
    override fun getDisplayName() = "Pokémon System Status"
    override fun isAvailable(project: Project) = true
    override fun createWidget(project: Project) = SystemStatusWidget()
    override fun disposeWidget(widget: StatusBarWidget) {}
    override fun canBeEnabledOn(statusBar: StatusBar) = true
}

class SystemStatusWidget : StatusBarWidget, StatusBarWidget.IconPresentation {
    private var statusBar: StatusBar? = null

    override fun ID() = "PokemonSystemStatusWidget"

    override fun getPresentation() = this

    // Mostra un testo al passaggio del mouse
    override fun getTooltipText() = if (WildPokemonSpawner.isActive) {
        "Pokémon System: ON"
    } else {
        "Pokémon System: OFF"
    }

    override fun getClickConsumer(): Consumer<MouseEvent> = Consumer {
        // Al clic sull'icona, fa il toggle del sistema
        WildPokemonSpawner.toggleSystem()
        BuddyQuizSpawner.toggleSystem()

        // Forza l'aggiornamento grafico del widget per mostrare subito il cambio di icona
        statusBar?.updateWidget(ID())
    }

    override fun getIcon(): Icon {
        // Ritorna un'icona diversa in base allo stato
        // Usa le icone native di IntelliJ (un tick verde per ON, un cerchio grigio per OFF)
        return if (WildPokemonSpawner.isActive) {
            com.intellij.icons.AllIcons.RunConfigurations.TestPassed
        } else {
            com.intellij.icons.AllIcons.RunConfigurations.TestIgnored
        }
    }

    override fun install(statusBar: StatusBar) {
        this.statusBar = statusBar
    }

    override fun dispose() {
        statusBar = null
    }
}