package fr.sigot.scheduler.config;

import fr.sigot.scheduler.SigotScheduler;
import fr.sigot.scheduler.tasks.ScheduledTask;
import fr.sigot.scheduler.tasks.TaskCommand;
import fr.sigot.scheduler.tasks.TaskType;
import org.bukkit.configuration.ConfigurationSection;

import java.time.DayOfWeek;
import java.util.*;
import java.util.logging.Level;

public class ConfigManager {

    private final SigotScheduler plugin;
    private TimeZone timezone;
    private String prefix;
    private boolean debug;
    private List<ScheduledTask> tasks;
    private List<String> knownServers;

    public ConfigManager(SigotScheduler plugin) {
        this.plugin = plugin;
        this.tasks = new ArrayList<>();
        this.knownServers = new ArrayList<>();
    }

    public void loadConfig() {
        tasks.clear();
        knownServers.clear();

        // Fuseau horaire
        String tzId = plugin.getConfig().getString("timezone", "Europe/Paris");
        this.timezone = TimeZone.getTimeZone(tzId);

        // Préfixe
        this.prefix = plugin.getConfig().getString("prefix", "&8[&6SigotScheduler&8] &r");

        // Debug
        this.debug = plugin.getConfig().getBoolean("debug", false);

        // Serveurs connus
        List<String> servers = plugin.getConfig().getStringList("known_servers");
        if (servers != null) knownServers.addAll(servers);

        // Chargement des tâches
        ConfigurationSection tasksSection = plugin.getConfig().getConfigurationSection("tasks");
        if (tasksSection == null) {
            plugin.getLogger().warning("Aucune section 'tasks' trouvée dans config.yml");
            return;
        }

        for (String taskId : tasksSection.getKeys(false)) {
            try {
                ScheduledTask task = parseTask(taskId, tasksSection.getConfigurationSection(taskId));
                if (task != null) {
                    tasks.add(task);
                    if (debug) plugin.getLogger().info("Tâche chargée : " + taskId);
                }
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Erreur lors du chargement de la tâche '" + taskId + "': " + e.getMessage(), e);
            }
        }

        plugin.getLogger().info(tasks.size() + " tâche(s) chargée(s) depuis la configuration.");
    }

    private ScheduledTask parseTask(String id, ConfigurationSection section) {
        if (section == null) return null;

        boolean enabled = section.getBoolean("enabled", true);
        String description = section.getString("description", id);
        String typeStr = section.getString("type", "DELAY").toUpperCase();

        TaskType type;
        try {
            type = TaskType.valueOf(typeStr);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Type inconnu '" + typeStr + "' pour la tâche '" + id + "'. Ignorée.");
            return null;
        }

        ScheduledTask task = new ScheduledTask();
        task.setId(id);
        task.setDescription(description);
        task.setEnabled(enabled);
        task.setType(type);

        // Paramètres selon le type
        switch (type) {
            case DELAY:
                task.setDelaySeconds(section.getLong("delay", 60));
                break;
            case FIXED_TIME:
                task.setFixedTime(section.getString("time", "12:00"));
                break;
            case RECURRING:
                task.setFixedTime(section.getString("time", "12:00"));
                List<String> dayNames = section.getStringList("days");
                Set<DayOfWeek> days = new HashSet<>();
                for (String dayName : dayNames) {
                    try {
                        days.add(DayOfWeek.valueOf(dayName.toUpperCase()));
                    } catch (IllegalArgumentException e) {
                        plugin.getLogger().warning("Jour inconnu '" + dayName + "' dans la tâche '" + id + "'");
                    }
                }
                task.setDays(days);
                break;
        }

        // Commandes
        List<Map<?, ?>> commandsList = section.getMapList("commands");
        List<TaskCommand> commands = new ArrayList<>();
        for (Map<?, ?> cmdMap : commandsList) {
            TaskCommand cmd = new TaskCommand();
            cmd.setCommand(getString(cmdMap, "command", ""));
            cmd.setServer(getString(cmdMap, "server", ""));
            cmd.setTeleportBefore(getBoolean(cmdMap, "teleport_before", false));
            cmd.setWorld(getString(cmdMap, "world", "world"));
            cmd.setX(getDouble(cmdMap, "x", 0.0));
            cmd.setY(getDouble(cmdMap, "y", 64.0));
            cmd.setZ(getDouble(cmdMap, "z", 0.0));
            cmd.setAsPlayer(getString(cmdMap, "as_player", ""));
            cmd.setDelayAfterPrevious(getLong(cmdMap, "delay_after_previous", 0));
            if (!cmd.getCommand().isEmpty()) {
                commands.add(cmd);
            }
        }
        task.setCommands(commands);

        return task;
    }

    private String getString(Map<?, ?> map, String key, String def) {
        Object val = map.get(key);
        return val != null ? val.toString() : def;
    }

    private boolean getBoolean(Map<?, ?> map, String key, boolean def) {
        Object val = map.get(key);
        if (val instanceof Boolean) return (Boolean) val;
        if (val != null) return Boolean.parseBoolean(val.toString());
        return def;
    }

    private double getDouble(Map<?, ?> map, String key, double def) {
        Object val = map.get(key);
        if (val instanceof Number) return ((Number) val).doubleValue();
        if (val != null) {
            try { return Double.parseDouble(val.toString()); } catch (NumberFormatException ignored) {}
        }
        return def;
    }

    private long getLong(Map<?, ?> map, String key, long def) {
        Object val = map.get(key);
        if (val instanceof Number) return ((Number) val).longValue();
        if (val != null) {
            try { return Long.parseLong(val.toString()); } catch (NumberFormatException ignored) {}
        }
        return def;
    }

    public TimeZone getTimezone() { return timezone; }
    public String getPrefix() { return prefix; }
    public boolean isDebug() { return debug; }
    public List<ScheduledTask> getTasks() { return tasks; }
    public List<String> getKnownServers() { return knownServers; }
}
