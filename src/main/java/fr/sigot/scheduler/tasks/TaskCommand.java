package fr.sigot.scheduler.tasks;

public class TaskCommand {

    private String command = "";
    private String server = "";
    private boolean teleportBefore = false;
    private String world = "world";
    private double x = 0.0;
    private double y = 64.0;
    private double z = 0.0;
    private String asPlayer = "";
    private long delayAfterPrevious = 0;

    public String getCommand() { return command; }
    public void setCommand(String command) { this.command = command; }

    public String getServer() { return server; }
    public void setServer(String server) { this.server = server; }

    public boolean isTeleportBefore() { return teleportBefore; }
    public void setTeleportBefore(boolean teleportBefore) { this.teleportBefore = teleportBefore; }

    public String getWorld() { return world; }
    public void setWorld(String world) { this.world = world; }

    public double getX() { return x; }
    public void setX(double x) { this.x = x; }

    public double getY() { return y; }
    public void setY(double y) { this.y = y; }

    public double getZ() { return z; }
    public void setZ(double z) { this.z = z; }

    public String getAsPlayer() { return asPlayer; }
    public void setAsPlayer(String asPlayer) { this.asPlayer = asPlayer; }

    public long getDelayAfterPrevious() { return delayAfterPrevious; }
    public void setDelayAfterPrevious(long delayAfterPrevious) { this.delayAfterPrevious = delayAfterPrevious; }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("cmd=").append(command);
        if (!server.isEmpty()) sb.append(" srv=").append(server);
        if (teleportBefore) sb.append(" tp=").append(world).append("(").append(x).append(",").append(y).append(",").append(z).append(")");
        if (!asPlayer.isEmpty()) sb.append(" player=").append(asPlayer);
        if (delayAfterPrevious > 0) sb.append(" wait=").append(delayAfterPrevious).append("s");
        return sb.toString();
    }
}
