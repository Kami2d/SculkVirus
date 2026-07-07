package skulk.virus.evo.managers;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import skulk.virus.evo.SculkVirus;
import skulk.virus.evo.data.PlayerData;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class InfectionManager {
    private static InfectionManager instance;
    private final Map<UUID, PlayerData> playerDataMap = new HashMap<>();
    private final Random random = new Random();

    private InfectionManager() {}

    public static InfectionManager getInstance() {
        if (instance == null) instance = new InfectionManager();
        return instance;
    }

    public PlayerData getOrCreatePlayerData(UUID uuid) {
        return playerDataMap.computeIfAbsent(uuid, PlayerData::new);
    }

    public PlayerData getPlayerData(UUID uuid) {
        return playerDataMap.get(uuid);
    }

    public Collection<PlayerData> getAllPlayers() {
        return playerDataMap.values();
    }

    public void removePlayer(UUID uuid) {
        PlayerData data = playerDataMap.remove(uuid);
        if (data != null && data.isInfected()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                StageManager.getInstance().resetMaxHealth(player);
                player.setAllowFlight(false);
            }
        }
    }

    public void applyInfection(Player player) {
        PlayerData data = getOrCreatePlayerData(player.getUniqueId());
        data.setInfected(true);
        data.setStage(1);
        data.setInfectionStartTime(System.currentTimeMillis());
        data.setTeleportCharges(4);
        data.setCuring(false);
        data.setCureTicks(0);
        data.setWeakenedByArrow(false);

        StageManager.getInstance().updateMaxHealth(player, 1);

        player.setAllowFlight(true);
        player.sendMessage("§8[§3SculkVirus§8] §cVocê foi infectado pelo SculkVirus!");
        player.playSound(player.getLocation(), Sound.BLOCK_SCULK_SENSOR_CLICKING, 1.0f, 0.5f);
        player.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 200, 1, false, true));
    }

    public void startCureProcess(Player player) {
        PlayerData data = getPlayerData(player.getUniqueId());
        if (data == null || data.isCuring()) return;

        data.setCuring(true);
        data.setCureTicks(0);
        data.setWeakenedByArrow(false);

        player.sendMessage("§8[§3SculkVirus§8] §aO processo de cura começou...");
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_SCULK_CATALYST_BLOOM, 1.0f, 0.8f);
        player.getWorld().spawnParticle(Particle.WITCH, player.getLocation().add(0, 1, 0), 50, 0.8, 0.5, 0.8, 0.1);

        new BukkitRunnable() {
            int beamTick = 0;

            @Override
            public void run() {
                if (!player.isOnline() || !data.isCuring()) {
                    cancel();
                    return;
                }

                Location base = player.getLocation().add(0, 1, 0);

                if (beamTick % 2 == 0) {
                    for (double y = 0; y < 20; y += 0.8) {
                        Location point = base.clone().add(0, y, 0);
                        player.getWorld().spawnParticle(Particle.END_ROD, point, 0, 0, 0, 0, 0.15);
                        player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, point, 0, 0, 0, 0, 0.1);
                    }
                }

                player.getWorld().spawnParticle(Particle.WITCH, base, 5, 0.4, 0.3, 0.4, 0.05);

                beamTick++;
            }
        }.runTaskTimer(SculkVirus.getInstance(), 0L, 2L);

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline() || !data.isCuring()) {
                    cancel();
                    return;
                }

                data.setCureTicks(data.getCureTicks() + 1);
                int tick = data.getCureTicks();

                if (tick % 5 == 0) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 40, 1, false, true));
                    player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 40, 0, false, true));
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 1, false, true));
                    player.getWorld().playSound(player.getLocation(), Sound.BLOCK_BONE_BLOCK_BREAK, 0.5f, 0.5f + random.nextFloat() * 0.5f);
                    player.getWorld().playSound(player.getLocation(), Sound.BLOCK_SCULK_SENSOR_CLICKING, 0.3f, 0.3f + random.nextFloat() * 0.3f);
                }

                double rx = (random.nextDouble() - 0.5) * 0.4;
                double rz = (random.nextDouble() - 0.5) * 0.4;
                player.setVelocity(new Vector(rx, 0, rz));

                if (random.nextDouble() < 0.3) {
                    player.damage(0.5);
                }

                if (tick >= 40) {
                    curePlayer(player);
                    cancel();
                }
            }
        }.runTaskTimer(SculkVirus.getInstance(), 0L, 10L);
    }

    public void curePlayer(Player player) {
        PlayerData data = getPlayerData(player.getUniqueId());
        if (data == null) return;

        data.setInfected(false);
        data.setStage(0);
        data.setCuring(false);
        data.setCureTicks(0);
        data.setWeakenedByArrow(false);
        data.setChargingSonicBoom(false);
        data.setSonicBoomCharge(0);
        data.setEchoJumpsLeft(0);

        player.setAllowFlight(false);
        StageManager.getInstance().resetMaxHealth(player);
        player.setHealth(Math.min(player.getHealth(), player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).getValue()));

        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }

        player.sendMessage("§8[§3SculkVirus§8] §aVocê foi completamente curado!");
        player.playSound(player.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 0.5f, 2.0f);
        player.getWorld().spawnParticle(org.bukkit.Particle.HEART, player.getLocation().add(0, 1, 0), 30, 1, 1, 1, 0.1);
    }
}
