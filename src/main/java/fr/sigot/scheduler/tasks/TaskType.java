package fr.sigot.scheduler.tasks;

public enum TaskType {
    /** Délai fixe en secondes depuis le démarrage du serveur ou du rechargement */
    DELAY,
    /** Heure fixe chaque jour (HH:mm) */
    FIXED_TIME,
    /** Jours spécifiques de la semaine à une heure précise */
    RECURRING
}
