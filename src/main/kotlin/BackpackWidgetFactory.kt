import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.StatusBar
import com.intellij.openapi.wm.StatusBarWidget
import com.intellij.openapi.wm.StatusBarWidgetFactory
import com.intellij.util.Consumer
import java.awt.event.MouseEvent
import javax.swing.Icon
import com.intellij.openapi.util.IconLoader

class BackpackWidgetFactory : StatusBarWidgetFactory {
    override fun getId(): String = "PokemonBackpackWidget"

    override fun getDisplayName(): String = "Pokémon Bag"

    override fun isAvailable(project: Project): Boolean = true

    override fun createWidget(project: Project): StatusBarWidget = BackpackWidget(project)

    override fun disposeWidget(widget: StatusBarWidget) {}

    override fun canBeEnabledOn(statusBar: StatusBar): Boolean = true
}

class BackpackWidget(private val project: Project) : StatusBarWidget, StatusBarWidget.IconPresentation {

    override fun ID(): String = "PokemonBackpackWidget"

    override fun getPresentation(): StatusBarWidget.WidgetPresentation = this

    override fun getTooltipText(): String = "Shop & Bag"

    override fun getIcon(): Icon {
        return IconLoader.getIcon("/icons/backpack.png", javaClass)
    }

    override fun getClickConsumer(): Consumer<MouseEvent> = Consumer {
        val dialog = InventoryDialog(project)
        dialog.show()
    }

    override fun install(statusBar: StatusBar) {}
    override fun dispose() {}
}