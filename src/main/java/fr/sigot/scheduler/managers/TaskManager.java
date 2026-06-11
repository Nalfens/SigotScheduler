package fr.sigot.scheduler.managers;

import fr.sigot.scheduler.SigotScheduler;
import fr.sigot.scheduler.tasks.ScheduledTask;
import fr.sigot.scheduler.tasks.TaskCommand;
import fr.sigot.scheduler.tasks.TaskType;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.time.DayOfWeek;
import java.time.ZonedDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class TaskManager {

    private final SigotScheduler plugin;
    private final List<BukkitTask> allTasks = new ArrayList<>();

    public TaskManager(SigotScheduler plugin) {
        this.plugin = plugin;
    }

    public void loadAndScheduleTasks() {
        List<ScheduledTask> tasks = plugin.getConfigManager().getTasks();
        for (ScheduledTask task : tasks) {
            if (task.isEnabled()) {
                scheduleTask(task);
            } else {
                if (plugin.getConfigManager().isDebug()) {
                    plugin.getLogger().info("Tâche désactivée : " + task.getId());
                }
            }
        }
    }

    public void scheduleTask(ScheduledTask task) {
        switch (task.getType()) {
            case DELAY:
                scheduleDelay(task);
                break;
            case FIXED_TIME:
                scheduleFixedTime(task);
                break;
            case RECURRING:
                scheduleRecurring(task);
                break;
        }
    }

    // ─────────────────────────────────────────────────────────────
    //  Type DELAY : une seule exécution après N secondes
    // ─────────────────────────────────────────────────────────────
    private void scheduleDelay(ScheduledTask task) {
        long tickDelay = task.getDelaySeconds() * 20L;
        BukkitTask bt = new BukkitRunnable() {
            @Override
            public void run() {
                executeTask(task);
            }
        }.runTaskLater(plugin, tickDelay);
        allTasks.add(bt);
        task.addBukkitTaskId(bt.getTaskId());
        plugin.getLogger().info("[" + task.getId() + "] Planifié (DELAY) dans " + task.getDelaySeconds() + "s");
    }

    // ─────────────────────────────────────────────────────────────
    //  Type FIXED_TIME : chaque jour à une heure précise
    // ─────────────────────────────────────────────────────────────
    private void scheduleFixedTime(ScheduledTask task) {
        long delaySeconds = secondsUntilNextTime(task.getFixedTime(), null);
        long periodSeconds = 24 * 60 * 60; // 24h

        BukkitTask bt = new BukkitRunnable() {
            @Override
            public void run() {
                executeTask(task);
            }
        }.runTaskTimer(plugin, delaySeconds * 20L, periodSeconds * 20L);
        allTasks.add(bt);
        task.addBukkitTaskId(bt.getTaskId());
        plugin.getLogger().info("[" + task.getId() + "] Planifié (FIXED_TIME) à " + task.getFixedTime() + " (prochain dans " + formatDelay(delaySeconds) + ")");
    }

    // ─────────────────────────────────────────────────────────────
    //  Type RECURRING : certains jours à une heure précise
    //  On utilise un timer qui se déclenche toutes les minutes
    //  et vérifie si l'heure et le jour correspondent.
    //  Cela évite les dérives sur plusieurs semaines.
    // ─────────────────────────────────────────────────────────────
    private void scheduleRecurring(ScheduledTask task) {
        // On calcule le délai jusqu'à la prochaine minute "00 secondes"
        // puis on vérifie toutes les 60 secondes (1200 ticks)
        long delayToNextMinute = secondsToNextFullMinute();

        BukkitTask bt = new BukkitRunnable() {
            private boolean justFired = false;

            @Override
            public void run() {
                ZonedDateTime now = ZonedDateTime.now(plugin.getConfigManager().getTimezone().toZoneId());
                DayOfWeek today = now.getDayOfWeek();
                int hour = now.getHour();
                int minute = now.getMinute();
                int second = now.getSecond();

                // Parse l'heure cible
                String[] parts = task.getFixedTime().split(":");
                int targetHour = Integer.parseInt(parts[0]);
                int targetMinute = Integer.parseInt(parts[1]);

                boolean dayMatch = task.getDays().contains(today);
                boolean timeMatch = (hour == targetHour && minute == targetMinute && second < 60);

                if (dayMatch && timeMatch && !justFired) {
                    justFired = true;
                    executeTask(task);
                } else if (!timeMatch) {
                    justFired = false;
                }
            }
        }.runTaskTimer(plugin, delayToNextMinute * 20L, 60 * 20L); // Toutes les 60s

        allTasks.add(bt);
        task.addBukkitTaskId(bt.getTaskId());
        plugin.getLogger().info("[" + task.getId() + "] Planifié (RECURRING) - " + task.getScheduleSummary());
    }

    // ─────────────────────────────────────────────────────────────
    //  Exécution réelle d'une tâche (toutes ses commandes)
    // ─────────────────────────────────────────────────────────────
    public void executeTask(ScheduledTask task) {
        plugin.getLogger().info("▶ Exécution de la tâche : [" + task.getId() + "] " + task.getDescription());
        executeCommandsSequentially(task.getCommands(), 0);
    }

    private void executeCommandsSequentially(List<TaskCommand> commands, int index) {
        if (index >= commands.size()) return;

        TaskCommand cmd = commands.get(index);
        long delayTicks = cmd.getDelayAfterPrevious() * 20L;

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            runSingleCommand(cmd);
            // Enchaîne la commande suivante
            executeCommandsSequentially(commands, index + 1);
        }, delayTicks);
    }

    private void runSingleCommand(TaskCommand cmd) {
        // Vérifier si la commande doit être exécutée sur ce serveur
        // (le filtrage par serveur est informatif ici, car le plugin tourne sur UN serveur)
        if (!cmd.getServer().isEmpty() && plugin.getConfigManager().isDebug()) {
            plugin.getLogger().info("  → Serveur cible : " + cmd.getServer());
        }

        // Téléportation optionnelle avant la commande
        if (cmd.isTeleportBefore() && !cmd.getAsPlayer().isEmpty()) {
            Player player = Bukkit.getPlayerExact(cmd.getAsPlayer());
            if (player != null && player.isOnline()) {
                World world = Bukkit.getWorld(cmd.getWorld());
                if (world != null) {
                    Location loc = new Location(world, cmd.getX(), cmd.getY(), cmd.getZ());
                    player.teleport(loc);
                    plugin.getLogger().info("  → Téléportation de " + player.getName() + " vers "
                            + cmd.getWorld() + " (" + cmd.getX() + "," + cmd.getY() + "," + cmd.getZ() + ")");
                } else {
                    plugin.getLogger().warning("  → Monde introuvable : " + cmd.getWorld());
                }
            } else {
                plugin.getLogger().warning("  → Joueur introuvable ou hors-ligne : " + cmd.getAsPlayer());
            }
        }

        // Exécution de la commande
        String finalCmd = cmd.getCommand();
        if (cmd.getAsPlayer().isEmpty()) {
            // Exécution en tant que console
            plugin.getLogger().info("  → Console : /" + finalCmd);
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), finalCmd);
        } else {
            // Exécution en tant que joueur
            Player player = Bukkit.getPlayerExact(cmd.getAsPlayer());
            if (player != null && player.isOnline()) {
                plugin.getLogger().info("  → Joueur " + player.getName() + " : /" + finalCmd);
                player.performCommand(finalCmd);
            } else {
                plugin.getLogger().warning("  → Commande ignorée : joueur '" + cmd.getAsPlayer() + "' hors-ligne");
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    //  Annulation de toutes les tâches
    // ─────────────────────────────────────────────────────────────
    public void cancelAllTasks() {
        for (BukkitTask task : allTasks) {
            task.cancel();
        }
        allTasks.clear();

        // Nettoie aussi les IDs dans les ScheduledTask
        for (ScheduledTask st : plugin.getConfigManager().getTasks()) {
            st.clearBukkitTaskIds();
        }
        plugin.getLogger().info("Toutes les tâches ont été annulées.");
    }

    // ─────────────────────────────────────────────────────────────
    //  Utilitaires de calcul temporel
    // ─────────────────────────────────────────────────────────────

    /**
     * Calcule le nombre de secondes avant la prochaine occurrence de l'heure cible (HH:mm).
     * Si dayOfWeek est fourni, cherche le prochain jour correspondant.
     */
    private long secondsUntilNextTime(String timeStr, DayOfWeek targetDay) {
        String[] parts = timeStr.split(":");
        int targetHour = Integer.parseInt(parts[0]);
        int targetMinute = Integer.parseInt(parts[1]);

        ZonedDateTime now = ZonedDateTime.now(plugin.getConfigManager().getTimezone().toZoneId());
        ZonedDateTime next = now
                .withHour(targetHour)
                .withMinute(targetMinute)
                .withSecond(0)
                .withNano(0);

        if (next.isBefore(now) || next.isEqual(now)) {
            next = next.plusDays(1);
        }

        // Si un jour cible est spécifié, avance jusqu'au bon jour
        if (targetDay != null) {
            while (next.getDayOfWeek() != targetDay) {
                next = next.plusDays(1);
            }
        }

        return java.time.Duration.between(now, next).getSeconds();
    }

    /**
     * Calcule les secondes jusqu'à la prochaine minute entière (secondes = 0).
     */
    private long secondsToNextFullMinute() {
        ZonedDateTime now = ZonedDateTime.now(plugin.getConfigManager().getTimezone().toZoneId());
        int secondsLeft = 60 - now.getSecond();
        return secondsLeft <= 0 ? 60 : secondsLeft;
    }

    private String formatDelay(long seconds) {
        if (seconds < 60) return seconds + "s";
        if (seconds < 3600) return (seconds / 60) + "min " + (seconds % 60) + "s";
        return (seconds / 3600) + "h " + ((seconds % 3600) / 60) + "min";
    }

    public int getTaskCount() {
        return (int) plugin.getConfigManager().getTasks().stream().filter(ScheduledTask::isEnabled).count();
    }

    public List<BukkitTask> getAllTasks() {
        return allTasks;
    }
}
