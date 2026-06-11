package fr.sigot.scheduler.commands;

import fr.sigot.scheduler.SigotScheduler;
import fr.sigot.scheduler.tasks.ScheduledTask;
import fr.sigot.scheduler.tasks.TaskCommand;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.time.ZonedDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class SchedulerCommand implements CommandExecutor, TabCompleter {

    private final SigotScheduler plugin;

    public SchedulerCommand(SigotScheduler plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("sigotscheduler.use")) {
            sender.sendMessage(color("&cVous n'avez pas la permission d'utiliser cette commande."));
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "list":
                cmdList(sender);
                break;
            case "info":
                if (args.length < 2) { sender.sendMessage(color("&cUsage: /scheduler info <id>")); return true; }
                cmdInfo(sender, args[1]);
                break;
            case "run":
                if (args.length < 2) { sender.sendMessage(color("&cUsage: /scheduler run <id>")); return true; }
                cmdRun(sender, args[1]);
                break;
            case "enable":
                if (args.length < 2) { sender.sendMessage(color("&cUsage: /scheduler enable <id>")); return true; }
                cmdSetEnabled(sender, args[1], true);
                break;
            case "disable":
                if (args.length < 2) { sender.sendMessage(color("&cUsage: /scheduler disable <id>")); return true; }
                cmdSetEnabled(sender, args[1], false);
                break;
            case "reload":
                cmdReload(sender);
                break;
            case "time":
                cmdTime(sender);
                break;
            case "status":
                cmdStatus(sender);
                break;
            default:
                sendHelp(sender);
                break;
        }
        return true;
    }

    // ─────────────────────────────────────────────
    //  Commandes
    // ─────────────────────────────────────────────

    private void cmdList(CommandSender sender) {
        List<ScheduledTask> tasks = plugin.getConfigManager().getTasks();
        sender.sendMessage(color("&8&m─────────────────────────────────────"));
        sender.sendMessage(color("&6  SigotScheduler &8- &7Tâches planifiées"));
        sender.sendMessage(color("&8&m─────────────────────────────────────"));
        if (tasks.isEmpty()) {
            sender.sendMessage(color("  &7Aucune tâche configurée."));
        } else {
            for (ScheduledTask task : tasks) {
                String status = task.isEnabled() ? "&a✔" : "&c✘";
                sender.sendMessage(color("  " + status + " &f" + task.getId()
                        + " &7- " + task.getDescription()));
                sender.sendMessage(color("    &8→ &e" + task.getScheduleSummary()
                        + " &8(" + task.getCommands().size() + " cmd(s))"));
            }
        }
        sender.sendMessage(color("&8&m─────────────────────────────────────"));
    }

    private void cmdInfo(CommandSender sender, String id) {
        ScheduledTask task = findTask(id);
        if (task == null) {
            sender.sendMessage(color("&cTâche introuvable : &f" + id));
            return;
        }
        sender.sendMessage(color("&8&m─────────────────────────────────────"));
        sender.sendMessage(color("&6  Tâche : &f" + task.getId()));
        sender.sendMessage(color("&7  Description : &f" + task.getDescription()));
        sender.sendMessage(color("&7  État       : " + (task.isEnabled() ? "&aActivée" : "&cDésactivée")));
        sender.sendMessage(color("&7  Type       : &e" + task.getType().name()));
        sender.sendMessage(color("&7  Planif.    : &e" + task.getScheduleSummary()));
        sender.sendMessage(color("&7  Commandes  : &f" + task.getCommands().size()));
        int i = 1;
        for (TaskCommand cmd : task.getCommands()) {
            sender.sendMessage(color("    &8[" + i + "] &f/" + cmd.getCommand()));
            if (!cmd.getServer().isEmpty())
                sender.sendMessage(color("         &8→ Serveur : &e" + cmd.getServer()));
            if (cmd.isTeleportBefore())
                sender.sendMessage(color("         &8→ Téléport : &e" + cmd.getWorld()
                        + " &7(" + cmd.getX() + ", " + cmd.getY() + ", " + cmd.getZ() + ")"));
            if (!cmd.getAsPlayer().isEmpty())
                sender.sendMessage(color("         &8→ Joueur : &e" + cmd.getAsPlayer()));
            if (cmd.getDelayAfterPrevious() > 0)
                sender.sendMessage(color("         &8→ Délai avant : &e" + cmd.getDelayAfterPrevious() + "s"));
            i++;
        }
        sender.sendMessage(color("&8&m─────────────────────────────────────"));
    }

    private void cmdRun(CommandSender sender, String id) {
        if (!sender.hasPermission("sigotscheduler.admin")) {
            sender.sendMessage(color("&cPermission manquante : sigotscheduler.admin"));
            return;
        }
        ScheduledTask task = findTask(id);
        if (task == null) {
            sender.sendMessage(color("&cTâche introuvable : &f" + id));
            return;
        }
        sender.sendMessage(color("&a▶ Exécution manuelle de &f[" + id + "]&a..."));
        plugin.getTaskManager().executeTask(task);
    }

    private void cmdSetEnabled(CommandSender sender, String id, boolean enable) {
        if (!sender.hasPermission("sigotscheduler.admin")) {
            sender.sendMessage(color("&cPermission manquante : sigotscheduler.admin"));
            return;
        }
        ScheduledTask task = findTask(id);
        if (task == null) {
            sender.sendMessage(color("&cTâche introuvable : &f" + id));
            return;
        }

        // Met à jour dans la config YAML
        plugin.getConfig().set("tasks." + id + ".enabled", enable);
        plugin.saveConfig();

        // Met à jour en mémoire et replanifie
        task.setEnabled(enable);
        plugin.getTaskManager().cancelAllTasks();
        plugin.getTaskManager().loadAndScheduleTasks();

        sender.sendMessage(color("&aTâche &f[" + id + "] " + (enable ? "&aactivée" : "&cdésactivée") + " &aet sauvegardée."));
    }

    private void cmdReload(CommandSender sender) {
        if (!sender.hasPermission("sigotscheduler.reload")) {
            sender.sendMessage(color("&cPermission manquante : sigotscheduler.reload"));
            return;
        }
        plugin.reload();
        sender.sendMessage(color("&aSigotScheduler rechargé avec succès ! &7("
                + plugin.getTaskManager().getTaskCount() + " tâche(s) active(s))"));
    }

    private void cmdTime(CommandSender sender) {
        ZonedDateTime now = ZonedDateTime.now(plugin.getConfigManager().getTimezone().toZoneId());
        sender.sendMessage(color("&7Heure serveur &8(" + plugin.getConfigManager().getTimezone().getID() + ")&7 : &e"
                + String.format("%02d:%02d:%02d", now.getHour(), now.getMinute(), now.getSecond())
                + " &7(" + now.getDayOfWeek().name() + ")"));
    }

    private void cmdStatus(CommandSender sender) {
        sender.sendMessage(color("&8&m─────────────────────────────────────"));
        sender.sendMessage(color("&6  SigotScheduler &8- &7Statut"));
        sender.sendMessage(color("&8&m─────────────────────────────────────"));
        List<ScheduledTask> tasks = plugin.getConfigManager().getTasks();
        long enabled = tasks.stream().filter(ScheduledTask::isEnabled).count();
        long disabled = tasks.stream().filter(t -> !t.isEnabled()).count();
        sender.sendMessage(color("  &7Tâches totales  : &f" + tasks.size()));
        sender.sendMessage(color("  &7Actives         : &a" + enabled));
        sender.sendMessage(color("  &7Désactivées     : &c" + disabled));
        sender.sendMessage(color("  &7Fuseau horaire  : &e" + plugin.getConfigManager().getTimezone().getID()));
        sender.sendMessage(color("  &7Serveurs connus : &f" + String.join(", ", plugin.getConfigManager().getKnownServers())));
        ZonedDateTime now = ZonedDateTime.now(plugin.getConfigManager().getTimezone().toZoneId());
        sender.sendMessage(color("  &7Heure actuelle  : &e"
                + String.format("%02d:%02d:%02d", now.getHour(), now.getMinute(), now.getSecond())));
        sender.sendMessage(color("&8&m─────────────────────────────────────"));
    }

    // ─────────────────────────────────────────────
    //  Aide
    // ─────────────────────────────────────────────

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(color("&8&m─────────────────────────────────────"));
        sender.sendMessage(color("&6  SigotScheduler &8v" + plugin.getDescription().getVersion() + " &7- Aide"));
        sender.sendMessage(color("&8&m─────────────────────────────────────"));
        sender.sendMessage(color("  &e/scheduler list           &7- Lister les tâches"));
        sender.sendMessage(color("  &e/scheduler info <id>      &7- Détails d'une tâche"));
        sender.sendMessage(color("  &e/scheduler run <id>       &7- Exécuter maintenant"));
        sender.sendMessage(color("  &e/scheduler enable <id>    &7- Activer une tâche"));
        sender.sendMessage(color("  &e/scheduler disable <id>   &7- Désactiver une tâche"));
        sender.sendMessage(color("  &e/scheduler time           &7- Heure du serveur"));
        sender.sendMessage(color("  &e/scheduler status         &7- Statut global"));
        sender.sendMessage(color("  &e/scheduler reload         &7- Recharger la config"));
        sender.sendMessage(color("&8&m─────────────────────────────────────"));
    }

    // ─────────────────────────────────────────────
    //  Tab completion
    // ─────────────────────────────────────────────

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("sigotscheduler.use")) return Collections.emptyList();

        if (args.length == 1) {
            return filterStart(Arrays.asList("list", "info", "run", "enable", "disable", "reload", "time", "status"), args[0]);
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase();
            if (Arrays.asList("info", "run", "enable", "disable").contains(sub)) {
                List<String> ids = plugin.getConfigManager().getTasks().stream()
                        .map(ScheduledTask::getId)
                        .collect(Collectors.toList());
                return filterStart(ids, args[1]);
            }
        }

        return Collections.emptyList();
    }

    // ─────────────────────────────────────────────
    //  Utilitaires
    // ─────────────────────────────────────────────

    private ScheduledTask findTask(String id) {
        return plugin.getConfigManager().getTasks().stream()
                .filter(t -> t.getId().equalsIgnoreCase(id))
                .findFirst().orElse(null);
    }

    private String color(String msg) {
        return ChatColor.translateAlternateColorCodes('&', msg);
    }

    private List<String> filterStart(List<String> list, String prefix) {
        return list.stream()
                .filter(s -> s.toLowerCase().startsWith(prefix.toLowerCase()))
                .collect(Collectors.toList());
    }
}
