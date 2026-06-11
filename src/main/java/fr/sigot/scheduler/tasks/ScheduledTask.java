package fr.sigot.scheduler.tasks;

import java.time.DayOfWeek;
import java.util.*;

public class ScheduledTask {

    private String id;
    private String description;
    private boolean enabled;
    private TaskType type;

    // Pour DELAY
    private long delaySeconds;

    // Pour FIXED_TIME et RECURRING
    private String fixedTime; // format "HH:mm"

    // Pour RECURRING
    private Set<DayOfWeek> days = new HashSet<>();

    // Commandes à exécuter
    private List<TaskCommand> commands = new ArrayList<>();

    // ID des tâches Bukkit actives (pour annulation)
    private final List<Integer> activeBukkitTaskIds = new ArrayList<>();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public TaskType getType() { return type; }
    public void setType(TaskType type) { this.type = type; }

    public long getDelaySeconds() { return delaySeconds; }
    public void setDelaySeconds(long delaySeconds) { this.delaySeconds = delaySeconds; }

    public String getFixedTime() { return fixedTime; }
    public void setFixedTime(String fixedTime) { this.fixedTime = fixedTime; }

    public Set<DayOfWeek> getDays() { return days; }
    public void setDays(Set<DayOfWeek> days) { this.days = days; }

    public List<TaskCommand> getCommands() { return commands; }
    public void setCommands(List<TaskCommand> commands) { this.commands = commands; }

    public List<Integer> getActiveBukkitTaskIds() { return activeBukkitTaskIds; }

    public void addBukkitTaskId(int id) { activeBukkitTaskIds.add(id); }
    public void clearBukkitTaskIds() { activeBukkitTaskIds.clear(); }

    /**
     * Retourne un résumé lisible de la planification.
     */
    public String getScheduleSummary() {
        switch (type) {
            case DELAY:
                return "Délai de " + delaySeconds + "s après démarrage";
            case FIXED_TIME:
                return "Chaque jour à " + fixedTime;
            case RECURRING:
                if (days.isEmpty()) return "Récurrent à " + fixedTime + " (aucun jour défini)";
                StringBuilder sb = new StringBuilder("Tous les ");
                List<DayOfWeek> sortedDays = new ArrayList<>(days);
                sortedDays.sort(Comparator.comparingInt(DayOfWeek::getValue));
                for (int i = 0; i < sortedDays.size(); i++) {
                    if (i > 0) sb.append(", ");
                    sb.append(dayToFrench(sortedDays.get(i)));
                }
                sb.append(" à ").append(fixedTime);
                return sb.toString();
            default:
                return "Type inconnu";
        }
    }

    private String dayToFrench(DayOfWeek day) {
        switch (day) {
            case MONDAY: return "Lundi";
            case TUESDAY: return "Mardi";
            case WEDNESDAY: return "Mercredi";
            case THURSDAY: return "Jeudi";
            case FRIDAY: return "Vendredi";
            case SATURDAY: return "Samedi";
            case SUNDAY: return "Dimanche";
            default: return day.name();
        }
    }
}
