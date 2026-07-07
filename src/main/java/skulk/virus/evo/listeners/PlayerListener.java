package skulk.virus.evo.listeners;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import skulk.virus.evo.data.PlayerData;
import skulk.virus.evo.managers.AbilityManager;
import skulk.virus.evo.managers.InfectionManager;
import skulk.virus.evo.managers.StageManager;

public class PlayerListener implements Listener {

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        InfectionManager.getInstance().getOrCreatePlayerData(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        InfectionManager.getInstance().removePlayer(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();
        PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());

        if (!event.getAction().name().contains("RIGHT_CLICK")) return;
        if (data == null || !data.isInfected()) return;

        if (mainHand.getType() == Material.GOLDEN_APPLE && player.hasPotionEffect(PotionEffectType.WEAKNESS)) {
            event.setCancelled(true);
            mainHand.setAmount(mainHand.getAmount() - 1);
            if (mainHand.getAmount() <= 0) player.getInventory().setItemInMainHand(null);
            InfectionManager.getInstance().startCureProcess(player);
            return;
        }

        if (event.getItem() == null || event.getItem().getType() == Material.AIR) {
            AbilityManager.getInstance().soulVision(player);
        }
    }

    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Player target)) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player healer = event.getPlayer();
        ItemStack item = healer.getInventory().getItemInMainHand();

        if (item.getType() != Material.GOLDEN_APPLE) return;

        PlayerData data = InfectionManager.getInstance().getPlayerData(target.getUniqueId());
        if (data == null || !data.isInfected() || data.isCuring()) return;

        event.setCancelled(true);
        item.setAmount(item.getAmount() - 1);
        if (item.getAmount() <= 0) healer.getInventory().setItemInMainHand(null);

        InfectionManager.getInstance().startCureProcess(target);
        healer.sendMessage("§8[§3SculkVirus§8] §aVocê iniciou a cura de §e" + target.getName() + "§a.");
    }

    @EventHandler
    public void onPlayerSwapHandItems(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());
        if (data == null || !data.isInfected()) return;

        event.setCancelled(true);

        if (data.getStage() >= 3 && !player.isSprinting()) {
            AbilityManager.getInstance().startSonicBoomCharge(player);
        } else if (data.getStage() >= 2) {
            AbilityManager.getInstance().corridaBoom(player);
        }
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());
        if (data != null && data.isInfected() && data.getStage() >= 2) {
            event.setCancelled(true);
            AbilityManager.getInstance().echoTeleport(player);
        }
    }

    @EventHandler
    public void onPlayerToggleFlight(PlayerToggleFlightEvent event) {
        Player player = event.getPlayer();
        PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());
        if (data != null && data.isInfected()) {
            event.setCancelled(true);
            player.setFlying(false);
            AbilityManager.getInstance().doEchoJump(player);
        }
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());
        if (data == null || !data.isInfected()) return;

        long now = System.currentTimeMillis();

        if (data.getStage() >= 2 && now - data.getLastLifeStealTime() > 1000) {
            if (player.isInWater() || (player.getWorld().hasStorm() && player.getWorld().getHighestBlockYAt(player.getLocation()) <= player.getLocation().getBlockY())) {
                player.damage(1.0);
                player.getWorld().spawnParticle(Particle.SCULK_SOUL, player.getLocation().add(0, 1, 0), 5, 0.2, 0.2, 0.2, 0.01);
                data.setLastLifeStealTime(now);
            }
        }

        if (player.isOnGround()) {
            player.setAllowFlight(true);
            AbilityManager.getInstance().resetEchoJumps(player);
        }

        AbilityManager.getInstance().applyNightInvisibility(player);

        Block standing = player.getLocation().getBlock().getType() == Material.SCULK ? player.getLocation().getBlock() : null;
        if (standing == null) standing = player.getLocation().subtract(0, 1, 0).getBlock();
        if (standing != null && standing.getType() == Material.SCULK && player.isSneaking()) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 30, 0, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 30, 1, false, false));
        }
    }

    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player) {
            double multiplier = AbilityManager.getInstance().getAttackDamageMultiplier(player);
            if (multiplier > 1.0) {
                event.setDamage(event.getDamage() * multiplier);
                player.getWorld().spawnParticle(org.bukkit.Particle.SCULK_SOUL, event.getEntity().getLocation().add(0, 1, 0), 5, 0.3, 0.5, 0.3, 0.02);
                player.getWorld().playSound(event.getEntity().getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 0.5f, 0.8f);
            }
        }

        if (event.getDamager() instanceof Arrow arrow && arrow.getShooter() instanceof Player) {
            Player shooter = (Player) arrow.getShooter();
            if (event.getEntity() instanceof Player target) {
                PlayerData data = InfectionManager.getInstance().getPlayerData(target.getUniqueId());
                if (data != null && data.isInfected() && !data.isCuring()) {
                    arrow.getWorld().spawnParticle(org.bukkit.Particle.SCULK_SOUL, event.getEntity().getLocation().add(0, 1, 0), 10, 0.5, 0.5, 0.5, 0.05);
                }
            }
        }
    }

    @EventHandler
    public void onEntityPotionEffect(EntityPotionEffectEvent event) {
        if (event.getEntity() instanceof Player player && event.getNewEffect() != null && event.getNewEffect().getType().equals(PotionEffectType.WEAKNESS) && event.getCause() == EntityPotionEffectEvent.Cause.ARROW) {
            PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());
            if (data != null && data.isInfected()) {
                data.setWeakenedByArrow(true);
                player.sendMessage("§8[§3SculkVirus§8] §7Você foi enfraquecido! Use uma §eMaçã Dourada §7para iniciar a cura.");
            }
        }
    }

    @EventHandler
    public void onPlayerItemConsume(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (skulk.virus.evo.items.InfectionBottle.isBottle(item)) {
            InfectionManager.getInstance().applyInfection(player);
            player.sendMessage("§8[§3SculkVirus§8] §cO SculkVirus toma conta de você...");
            return;
        }

        PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());
        if (data == null || !data.isInfected()) return;

        if (item.getType() == Material.GOLDEN_APPLE && !data.isCuring()) {
            double currentMax = player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).getValue();
            player.setHealth(Math.min(player.getHealth() + 4.0, currentMax));
            player.sendMessage("§8[§3SculkVirus§8] §a+4 HP recuperados.");
        }

        if (item.getType() == Material.ENCHANTED_GOLDEN_APPLE) {
            StageManager.getInstance().resetMaxHealth(player);
            double max = player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).getValue();
            player.setHealth(Math.min(player.getHealth(), max));
            player.sendMessage("§8[§3SculkVirus§8] §a§lVida restaurada ao máximo!");
        }
    }

    @EventHandler
    public void onPlayerToggleSneak(PlayerToggleSneakEvent event) {
        Player player = event.getPlayer();
        if (!event.isSneaking()) return;

        PlayerData data = InfectionManager.getInstance().getPlayerData(player.getUniqueId());
        if (data == null || !data.isInfected()) return;

        AbilityManager.getInstance().tryLifeSteal(player);
    }
}
