import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.project.Project

object NotificationService {

    fun sendNotification(group: String, title: String, message: String, project: Project) {
        val notification = NotificationGroupManager.getInstance()
            .getNotificationGroup(group)
            .createNotification(
                title,
                message,
                NotificationType.INFORMATION
            )

        notification.notify(project)

        val os = System.getProperty("os.name").lowercase()
        if (os.contains("nix") || os.contains("nux") || os.contains("aix")) {
            try {
                // Esegue il comando di sistema nativo di Ubuntu per le notifiche desktop
                Runtime.getRuntime().exec(arrayOf(
                    "notify-send",
                    "-a", "IntelliJ IDEA", // Nome dell'app sulla notifica
                    title,
                    message
                ))
            } catch (e: Exception) {
                println("Impossibile inviare la notifica nativa su Linux: ${e.message}")
            }
        }
    }
}