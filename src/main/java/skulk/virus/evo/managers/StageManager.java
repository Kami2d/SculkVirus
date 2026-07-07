package skulk.virus.evo.managers;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import skulk.virus.evo.SculkVirus;
import skulk.virus.evo.data.PlayerData;

import java.util.Random;

public class StageManager {
    private static StageManager instance;
    private final Random random = new Random();

    private static final long STAGE_1_DURATION = 600_000; // 10 min
    private static final long STAGE_2_DURATION = 600_000; // 10 min

    private StageManager() {}

    public static StageManager getInstance() {
        if (instance == null) instance = new StageManager();
        return instance;
    }

    public void startStageLoop() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (PlayerData data : InfectionManager.getInstance().getAllPlayers()) {
                    Player player = Bukkit.getPlayer(data.getUuid());
                    if (player == null || !player.isOnline() || !data.isInfected()) continue;

                    long elapsed = System.currentTimeMillis() - data.getInfectionStartTime();
                    int newStage = calculateStage(elapsed);
                    if (newStage != data.getStage()) {
                        data.setStage(newStage);
                        onStageChange(player, data);
                    }
                    applyStageEffects(player, data);
                }
            }
        }.runTaskTimer(SculkVirus.getInstance(), 0L, 20L);
    }

    private int calculateStage(long elapsedMillis) {
        if (elapsedMillis < STAGE_1_DURATION) return 1;
        if (elapsedMillis < STAGE_1_DURATION + STAGE_2_DURATION) return 2;
        return 3;
    }

    private void onStageChange(Player player, PlayerData data) {
        player.sendMessage("§8[§3SculkVirus§8] §7Você evoluiu para o §eEstágio " + data.getStage() + "§7!");
        updateMaxHealth(player, data.getStage());
    }

    public void updateMaxHealth(Player player, int stage) {
        double base = switch (stage) {
            case 1 -> 20.0;
            case 2 -> 16.0;
            case 3 -> 28.0;
            default -> 20.0;
        };
        player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).setBaseValue(base);
    }

    public void resetMaxHealth(Player player) {
        player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).setBaseValue(20.0);
    }

    private void applyStageEffects(Player player, PlayerData data) {
        switch (data.getStage()) {
            case 1 -> applyStage1(player);
            case 2 -> applyStage2(player);
            case 3 -> applyStage3(player, data);
        }
    }

    private void applyStage1(Player player) {
        addEffect(player, PotionEffectType.WEAKNESS, 40, 0, false);
        addEffect(player, PotionEffectType.SLOWNESS, 40, 0, false);
        if (random.nextInt(10) == 0) {
            addEffect(player, PotionEffectType.NAUSEA, 100, 0, false);
        }
    }

    private void applyStage2(Player player) {
        addEffect(player, PotionEffectType.RESISTANCE, 40, 0, false);
    }

    private void applyStage3(Player player, PlayerData data) {
        int timeSinceStage = (int) ((System.currentTimeMillis() - data.getStageStartTime()) / 1000);
        boolean darkPhase = (timeSinceStage % 30) < 10;
        if (darkPhase) {
            addEffect(player, PotionEffectType.DARKNESS, 100, 2, false);
        }
        addEffect(player, PotionEffectType.ABSORPTION, 100, 0, false);
    }

    private void addEffect(Player player, PotionEffectType type, int duration, int amplifier, boolean particles) {
        PotionEffect current = player.getPotionEffect(type);
        if (current == null || current.getAmplifier() < amplifier || current.getDuration() < duration) {
            player.addPotionEffect(new PotionEffect(type, duration, amplifier, false, particles));
        }
    }
}
