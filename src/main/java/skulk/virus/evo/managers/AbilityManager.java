package skulk.virus.evo.managers;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import skulk.virus.evo.SculkVirus;
import skulk.virus.evo.data.PlayerData;

import java.util.Collection;
import java.util.HashSet;
import java.util.UUID;

public class AbilityManager {
    private static AbilityManager instance;

    private static final long SONIC_BOOM_COOLDOWN = 25_000;
    private static final long SOUL_VISION_COOLDOWN = 20_000;
    private static final long LIFE_STEAL_COOLDOWN_STAGE2 = 2_000;
    private static final long LIFE_STEAL_COOLDOWN_STAGE3 = 1_000;
    private static final double ECHO_DASH_SPEED = 2.5;
    private static final double ECHO_DASH_DISTANCE = 60.0;
    private static final long ECHO_DASH_COOLDOWN = 50_000;
    private static final double SOUL_VISION_RADIUS = 20.0;
    private static final int MAX_ECHO_JUMPS = 5;
    private static final int MIN_ECHO_JUMPS = 3;
    private static final double ATTACK_DAMAGE_MULTIPLIER = 1.4;

    private AbilityManager() {}

    public static AbilityManager getInstance() {
        if (instance == null) instance = new AbilityManager();
        return instance;
    }

    // ---------- SONIC BOOM ----------

    public void startSonicBoomCharge(Player player) {
        PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());
        if (data == null || !data.isInfected() || data.getStage() < 3) return;

        long now = System.currentTimeMillis();
        if (now - data.getLastSonicBoomTime() < SONIC_BOOM_COOLDOWN) {
            long remaining = (SONIC_BOOM_COOLDOWN - (now - data.getLastSonicBoomTime())) / 1000;
            player.sendMessage("§8[§3SculkVirus§8] §cSonic Boom em cooldown! (" + remaining + "s)");
            return;
        }

        if (data.isChargingSonicBoom()) {
            fireSonicBoom(player, data);
            return;
        }

        data.setChargingSonicBoom(true);
        data.setSonicBoomCharge(0);
        player.sendMessage("§8[§3SculkVirus§8] §7Carregando Sonic Boom... (nível " + (data.getSonicBoomCharge() + 1) + "/5)");

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline() || !data.isChargingSonicBoom()) {
                    cancel();
                    return;
                }

                int charge = data.getSonicBoomCharge();
                if (charge < 5) {
                    charge++;
                    data.setSonicBoomCharge(charge);
                    player.sendMessage("§8[§3SculkVirus§8] §7Nível " + charge + "/5");
                    player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 0.3f, 0.5f + (charge * 0.3f));
                }

                if (charge >= 5) {
                    fireSonicBoom(player, data);
                    cancel();
                }
            }
        }.runTaskTimer(SculkVirus.getInstance(), 20L, 20L);
    }

    public void fireSonicBoom(Player player, PlayerData data) {
        data.setChargingSonicBoom(false);
        data.setLastSonicBoomTime(System.currentTimeMillis());

        int level = data.getSonicBoomCharge();
        data.setSonicBoomCharge(0);

        double damage = switch (level) {
            case 1 -> 4.0;
            case 2 -> 8.0;
            case 3 -> 14.0;
            case 4 -> 22.0;
            case 5 -> 35.0;
            default -> 0;
        };

        double knockback = level * 1.5;
        double range = 8.0 + level * 2.0;
        double radius = 1.0 + level * 0.5;

        World world = player.getWorld();
        Location origin = player.getEyeLocation();
        Vector direction = origin.getDirection().normalize();

        player.sendMessage("§8[§3SculkVirus§8] §c§lSONIC BOOM §8- §7Nível " + level);
        world.playSound(origin, Sound.ENTITY_WARDEN_SONIC_BOOM, 2.0f, 0.5f);
        world.spawnParticle(Particle.SONIC_BOOM, origin.add(direction.clone().multiply(2)), 1, 0, 0, 0, 0);

        for (double d = 0; d < range; d += 0.5) {
            Location point = origin.clone().add(direction.clone().multiply(d));
            world.spawnParticle(Particle.SCULK_SOUL, point, 2, 0.2, 0.2, 0.2, 0.02);
            world.spawnParticle(Particle.SONIC_BOOM, point, 1, 0, 0, 0, 0);

            for (Entity entity : world.getNearbyEntities(point, radius, radius, radius)) {
                if (entity instanceof LivingEntity && entity != player) {
                    LivingEntity living = (LivingEntity) entity;
                    living.damage(damage, player);
                    Vector knockbackDir = living.getLocation().toVector().subtract(player.getLocation().toVector()).normalize();
                    if (!knockbackDir.isZero()) {
                        living.setVelocity(knockbackDir.multiply(knockback).setY(0.5));
                    }
                }
            }
        }

        int maxBlocks = 10 + level * 5;
        int broken = 0;
        HashSet<org.bukkit.block.Block> brokenBlocks = new HashSet<>();
        for (double d = 0; d < range && broken < maxBlocks; d += 0.5) {
            Location point = origin.clone().add(direction.clone().multiply(d));
            org.bukkit.block.Block block = point.getBlock();
            if (block.getType().isSolid() && !block.getType().name().contains("BEDROCK") && brokenBlocks.add(block)) {
                block.breakNaturally();
                broken++;
            }
        }
    }

    // ---------- ECHO DASH ----------

    public void echoTeleport(Player player) {
        PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());
        if (data == null || !data.isInfected() || data.getStage() < 2) {
            player.sendMessage("§8[§3SculkVirus§8] §cEco Dash requer Estágio 2+.");
            return;
        }

        long now = System.currentTimeMillis();

        if (data.getTeleportCharges() <= 0) {
            if (now - data.getLastTeleportTime() < ECHO_DASH_COOLDOWN) {
                long remaining = (ECHO_DASH_COOLDOWN - (now - data.getLastTeleportTime())) / 1000;
                player.sendMessage("§8[§3SculkVirus§8] §cEco Dash em cooldown! (" + remaining + "s)");
                return;
            }
            data.setTeleportCharges(4);
        }

        data.setTeleportCharges(data.getTeleportCharges() - 1);

        if (data.getTeleportCharges() <= 0) {
            data.setLastTeleportTime(now);
        }

        player.sendMessage("§8[§3SculkVirus§8] §7Eco Dash! (" + data.getTeleportCharges() + " cargas restantes)");

        Vector direction = player.getLocation().getDirection().normalize();

        player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 100, 0, false, false));
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 0.5f, 1.5f);

        new BukkitRunnable() {
            int ticks = 0;
            boolean bounced = false;
            Location startLoc = player.getLocation().clone();
            Vector currentDir = direction.clone();

            @Override
            public void run() {
                if (!player.isOnline()) {
                    cancel();
                    return;
                }

                Location loc = player.getLocation();
                Block feet = loc.getBlock();
                Block head = loc.clone().add(0, 1, 0).getBlock();

                if (feet.getType().isSolid() || head.getType().isSolid()) {
                    if (!bounced) {
                        bounced = true;
                        currentDir.multiply(-1);
                        player.setVelocity(currentDir.clone().multiply(ECHO_DASH_SPEED));
                        ticks++;
                        return;
                    } else {
                        cancel();
                        return;
                    }
                }

                player.setVelocity(currentDir.clone().multiply(ECHO_DASH_SPEED));

                if (ticks % 2 == 0) {
                    player.getWorld().spawnParticle(Particle.SONIC_BOOM, loc.add(0, 1, 0), 1, 0.2, 0.2, 0.2, 0.01);
                    player.getWorld().spawnParticle(Particle.SCULK_SOUL, loc.add(0, 1, 0), 2, 0.2, 0.2, 0.2, 0.02);
                }

                ticks++;

                if (startLoc.distance(player.getLocation()) >= ECHO_DASH_DISTANCE) {
                    cancel();
                }

                if (ticks > 80) {
                    cancel();
                }
            }
        }.runTaskTimer(SculkVirus.getInstance(), 0L, 1L);
    }

    // ---------- SOUL VISION ----------

    public void soulVision(Player player) {
        PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());
        if (data == null || !data.isInfected() || data.getStage() < 2) {
            player.sendMessage("§8[§3SculkVirus§8] §cVisão de Almas requer Estágio 2+.");
            return;
        }

        long now = System.currentTimeMillis();
        if (now - data.getLastSoulVisionTime() < SOUL_VISION_COOLDOWN) {
            long remaining = (SOUL_VISION_COOLDOWN - (now - data.getLastSoulVisionTime())) / 1000;
            player.sendMessage("§8[§3SculkVirus§8] §cVisão de Almas em cooldown! (" + remaining + "s)");
            return;
        }

        data.setLastSoulVisionTime(now);

        Collection<Entity> nearby = player.getNearbyEntities(SOUL_VISION_RADIUS, SOUL_VISION_RADIUS, SOUL_VISION_RADIUS);
        int count = 0;
        for (Entity entity : nearby) {
            if (entity instanceof LivingEntity living && entity != player) {
                living.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 100, 0, false, false));
                count++;
            }
        }

        player.sendMessage("§8[§3SculkVirus§8] §7Visão de Almas ativada! (" + count + " entidades marcadas por 5s)");
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ILLUSIONER_PREPARE_MIRROR, 0.5f, 0.8f);
        player.getWorld().spawnParticle(Particle.SCULK_SOUL, player.getLocation().add(0, 1, 0), 50, 8, 5, 8, 0.5);
    }

    // ---------- ECHO STEPS ----------

    public void doEchoJump(Player player) {
        PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());
        if (data == null || !data.isInfected()) return;

        int jumps = data.getEchoJumpsLeft();
        if (jumps <= 0) return;

        if (player.getFoodLevel() < 4) {
            player.sendMessage("§8[§3SculkVirus§8] §cMuita fome para usar Passos de Eco!");
            return;
        }

        int hungerCost = 2 + (MAX_ECHO_JUMPS - jumps);
        player.setFoodLevel(Math.max(0, player.getFoodLevel() - hungerCost));

        Vector vel = player.getVelocity().setY(0.5);
        player.setVelocity(vel);
        player.setFallDistance(0);

        data.setEchoJumpsLeft(jumps - 1);

        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 0.3f, 1.8f);
        player.getWorld().spawnParticle(Particle.SONIC_BOOM, player.getLocation().add(0, 0.5, 0), 5, 0.3, 0.3, 0.3, 0.02);
        player.getWorld().spawnParticle(Particle.SCULK_SOUL, player.getLocation().add(0, 0.5, 0), 8, 0.3, 0.3, 0.3, 0.02);
    }

    public void resetEchoJumps(Player player) {
        PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());
        if (data == null || !data.isInfected()) return;
        int jumps = MIN_ECHO_JUMPS + (data.getStage() >= 3 ? 2 : 0);
        data.setEchoJumpsLeft(jumps);
    }

    // ---------- CORRIDA BOOM ----------

    private static final long CORRIDA_BOOM_COOLDOWN = 30_000;
    private static final long CORRIDA_BOOM_DURATION = 20_000;
    private final HashSet<UUID> corridaBoomCooldown = new HashSet<>();

    public void corridaBoom(Player player) {
        PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());
        if (data == null || !data.isInfected() || data.getStage() < 2) return;

        if (data.isCorridaBoomActive()) {
            player.sendMessage("§8[§3SculkVirus§8] §cCorrida Boom já está ativa!");
            return;
        }

        if (corridaBoomCooldown.contains(player.getUniqueId())) {
            player.sendMessage("§8[§3SculkVirus§8] §cCorrida Boom em cooldown!");
            return;
        }

        player.sendMessage("§8[§3SculkVirus§8] §b§lCORRIDA BOOM!");
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, (int) (CORRIDA_BOOM_DURATION / 50), 3, false, false, true));
        data.setCorridaBoomEndTime(System.currentTimeMillis() + CORRIDA_BOOM_DURATION);

        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (!player.isOnline() || !data.isCorridaBoomActive()) {
                    cancel();
                    return;
                }
                Location loc = player.getLocation().add(0, 0.5, 0);
                player.getWorld().spawnParticle(Particle.SONIC_BOOM, loc, 1, 0.3, 0.3, 0.3, 0.01);
                player.getWorld().spawnParticle(Particle.SCULK_SOUL, loc, 2, 0.3, 0.3, 0.3, 0.02);
                ticks++;
                if (ticks >= CORRIDA_BOOM_DURATION / 50) {
                    cancel();
                    data.setCorridaBoomEndTime(0);
                }
            }
        }.runTaskTimer(SculkVirus.getInstance(), 0L, 1L);

        Bukkit.getScheduler().runTaskLater(SculkVirus.getInstance(), () -> {
            corridaBoomCooldown.add(player.getUniqueId());
            Bukkit.getScheduler().runTaskLater(SculkVirus.getInstance(), () -> {
                corridaBoomCooldown.remove(player.getUniqueId());
                if (player.isOnline()) {
                    player.sendMessage("§8[§3SculkVirus§8] §7Corrida Boom disponível novamente.");
                }
            }, CORRIDA_BOOM_COOLDOWN / 50);
        }, CORRIDA_BOOM_DURATION / 50);
    }

    // ---------- LIFE STEAL ----------

    public void tryLifeSteal(Player player) {
        PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());
        if (data == null || !data.isInfected() || data.getStage() < 2) return;

        long now = System.currentTimeMillis();
        long cooldown = data.getStage() >= 3 ? LIFE_STEAL_COOLDOWN_STAGE3 : LIFE_STEAL_COOLDOWN_STAGE2;
        if (now - data.getLastLifeStealTime() < cooldown) return;

        Collection<Entity> nearby = player.getNearbyEntities(3.0, 2.0, 3.0);
        LivingEntity living = null;
        for (Entity e : nearby) {
            if (e instanceof LivingEntity le && !(e instanceof Player)) {
                Vector toEntity = e.getLocation().add(0, 1, 0).toVector().subtract(player.getEyeLocation().toVector());
                Vector lookDir = player.getEyeLocation().getDirection();
                if (toEntity.length() < 3.0 && toEntity.normalize().dot(lookDir) > 0.85) {
                    living = le;
                    break;
                }
            }
        }
        if (living == null) return;

        data.setLastLifeStealTime(now);
        double damage = 1.0;
        living.damage(damage, player);
        double heal = Math.min(damage, player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).getValue() - player.getHealth());
        player.setHealth(Math.min(player.getHealth() + damage, player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).getValue()));

        player.getWorld().spawnParticle(Particle.SCULK_SOUL, living.getLocation().add(0, 1, 0), 5, 0.3, 0.5, 0.3, 0.02);
        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 20, 0, false, false));
    }

    // ---------- ATTACK BUFF ----------

    public double getAttackDamageMultiplier(Player player) {
        PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());
        if (data != null && data.isInfected() && data.getStage() >= 3) {
            return ATTACK_DAMAGE_MULTIPLIER;
        }
        return 1.0;
    }

    // ---------- INVISIBILITY ----------

    public void applyNightInvisibility(Player player) {
        PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());
        if (data == null || !data.isInfected()) return;

        long time = player.getWorld().getTime();
        boolean isNight = time >= 13000 && time <= 23000;
        boolean isSneaking = player.isSneaking();

        if (isNight && isSneaking) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 30, 0, false, false));
        }
    }
}
