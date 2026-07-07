package skulk.virus.evo.data;

import java.util.UUID;

public class PlayerData {
    private final UUID uuid;
    private boolean infected;
    private int stage;
    private long infectionStartTime;
    private long stageStartTime;
    private long lastSonicBoomTime;
    private int sonicBoomCharge;
    private boolean chargingSonicBoom;
    private long lastTeleportTime;
    private int teleportCharges;
    private long lastSoulVisionTime;
    private boolean burrowed;
    private int echoJumpsLeft;
    private long lastLifeStealTime;
    private boolean curing;
    private int cureTicks;
    private boolean weakenedByArrow;
    private long corridaBoomEndTime;

    public PlayerData(UUID uuid) {
        this.uuid = uuid;
        this.infected = false;
        this.stage = 0;
        this.teleportCharges = 4;
        this.echoJumpsLeft = 0;
    }

    public UUID getUuid() { return uuid; }
    public boolean isInfected() { return infected; }
    public void setInfected(boolean infected) { this.infected = infected; }
    public int getStage() { return stage; }
    public void setStage(int stage) { this.stage = stage; this.stageStartTime = System.currentTimeMillis(); }
    public long getInfectionStartTime() { return infectionStartTime; }
    public void setInfectionStartTime(long t) { this.infectionStartTime = t; }
    public long getStageStartTime() { return stageStartTime; }
    public long getLastSonicBoomTime() { return lastSonicBoomTime; }
    public void setLastSonicBoomTime(long t) { this.lastSonicBoomTime = t; }
    public int getSonicBoomCharge() { return sonicBoomCharge; }
    public void setSonicBoomCharge(int v) { this.sonicBoomCharge = v; }
    public boolean isChargingSonicBoom() { return chargingSonicBoom; }
    public void setChargingSonicBoom(boolean v) { this.chargingSonicBoom = v; }
    public long getLastTeleportTime() { return lastTeleportTime; }
    public void setLastTeleportTime(long t) { this.lastTeleportTime = t; }
    public int getTeleportCharges() { return teleportCharges; }
    public void setTeleportCharges(int v) { this.teleportCharges = v; }
    public long getLastSoulVisionTime() { return lastSoulVisionTime; }
    public void setLastSoulVisionTime(long t) { this.lastSoulVisionTime = t; }
    public boolean isBurrowed() { return burrowed; }
    public void setBurrowed(boolean v) { this.burrowed = v; }
    public int getEchoJumpsLeft() { return echoJumpsLeft; }
    public void setEchoJumpsLeft(int v) { this.echoJumpsLeft = v; }
    public long getLastLifeStealTime() { return lastLifeStealTime; }
    public void setLastLifeStealTime(long t) { this.lastLifeStealTime = t; }
    public boolean isCuring() { return curing; }
    public void setCuring(boolean v) { this.curing = v; }
    public int getCureTicks() { return cureTicks; }
    public void setCureTicks(int v) { this.cureTicks = v; }
    public boolean isWeakenedByArrow() { return weakenedByArrow; }
    public void setWeakenedByArrow(boolean v) { this.weakenedByArrow = v; }
    public long getCorridaBoomEndTime() { return corridaBoomEndTime; }
    public void setCorridaBoomEndTime(long t) { this.corridaBoomEndTime = t; }
    public boolean isCorridaBoomActive() { return System.currentTimeMillis() < corridaBoomEndTime; }
}
