package fr.sigot.scheduler;

import fr.sigot.scheduler.commands.SchedulerCommand;
import fr.sigot.scheduler.config.ConfigManager;
import fr.sigot.scheduler.managers.TaskManager;
import org.bukkit.plugin.java.JavaPlugin;

public class SigotScheduler extends JavaPlugin {

    private static SigotScheduler instance;
    private ConfigManager configManager;
    private TaskManager taskManager;

    @Override
    public void onEnable() {
        instance = this;

        // Sauvegarde la config par défaut si absente
        saveDefaultConfig();

        // Initialisation des managers
        this.configManager = new ConfigManager(this);
        this.taskManager = new TaskManager(this);

        // Chargement de la config et des tâches
        configManager.loadConfig();
        taskManager.loadAndScheduleTasks();

        // Enregistrement de la commande principale
        SchedulerCommand schedulerCmd = new SchedulerCommand(this);
        getCommand("scheduler").setExecutor(schedulerCmd);
        getCommand("scheduler").setTabCompleter(schedulerCmd);

        getLogger().info("══════════════════════════════════════");
        getLogger().info("  SigotScheduler v" + getDescription().getVersion() + " activé !");
        getLogger().info("  " + taskManager.getTaskCount() + " tâche(s) chargée(s)");
        getLogger().info("  Fuseau : " + configManager.getTimezone().getID());
        getLogger().info("══════════════════════════════════════");
    }

    @Override
    public void onDisable() {
        if (taskManager != null) {
            taskManager.cancelAllTasks();
        }
        getLogger().info("SigotScheduler désactivé. Au revoir !");
    }

    public static SigotScheduler getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public TaskManager getTaskManager() {
        return taskManager;
    }

    public void reload() {
        reloadConfig();
        configManager.loadConfig();
        taskManager.cancelAllTasks();
        taskManager.loadAndScheduleTasks();
        getLogger().info("SigotScheduler rechargé avec succès.");
    }
}
