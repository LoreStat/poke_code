import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.wm.WindowManager

class SpawnPokemonAction : AnAction() {

    override fun update(e: AnActionEvent) {
        if (WildPokemonSpawner.isActive) {
            e.presentation.text = "Disable Pokémon System"
            e.presentation.description = "Turn off wild encounters and buddy quizzes"
        } else {
            e.presentation.text = "Enable Pokémon System"
            e.presentation.description = "Turn on wild encounters and buddy quizzes"
        }
    }

    override fun actionPerformed(e: AnActionEvent) {
        WildPokemonSpawner.toggleSystem()
        BuddyQuizSpawner.toggleSystem()

        val projects = ProjectManager.getInstance().openProjects
        for (project in projects) {
            val statusBar = WindowManager.getInstance().getStatusBar(project)
            statusBar?.updateWidget("PokemonSystemStatusWidget")
        }
    }
}