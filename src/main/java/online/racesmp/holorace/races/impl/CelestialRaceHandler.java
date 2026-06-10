package online.racesmp.holorace.races.impl;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.managers.CooldownManager;
import online.racesmp.holorace.races.RaceHandler;
import online.racesmp.holorace.utils.MessageUtil;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Tộc Tiên — Celestial
 * Passive: Slow Falling + Jump Boost I liên tục
 * Divine Barrier: HP < 20% → Absorption 8♥ (cd 45s)
 * Bước Thiên Đình: Shift+RClick → teleport 15 block, aura hồi (cd 10s)
 * Lời Nguyền: Sneak+Q → Weakness + Slow + Blind kẻ thù (cd 20s)
 */
public class CelestialRaceHandler implements RaceHandler {

    private static final int PASSIVE_DURATION = 60;
    private final HoloRace plugin;

    public CelestialRaceHandler(HoloRace plugin) {
        this.plugin = plugin;
    }

    @Override public String getRaceId() { return "celestial"; }

    @Override
    public void onTick(Player player) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, PASSIVE_DURATION, 0, true, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST,   PASSIVE_DURATION, 1, true, false, false));

        // Divine Barrier: check HP < 20%
        var cm = plugin.getCooldownManager();
        if (!cm.isOnCooldown(player.getUniqueId(), "celestial_shield")) {
            double hpPct = (player.getHealth() / player.getMaxHealth()) * 100.0;
            if (hpPct <= 20) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 200, 1, true, false, true));
                cm.setCooldown(player.getUniqueId(), "celestial_shield", 45);
                player.sendMessage(MessageUtil.get(plugin, "skill-celestial-shield"));
                player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.2f);
                player.spawnParticle(Particle.END_ROD, player.getLocation().add(0,1,0), 20, 0.3, 0.5, 0.3, 0.05);
            }
        }
    }

    @Override public void onRaceAssigned(Player player) { onTick(player); }

    @Override
    public void onRaceRemoved(Player player) {
        player.removePotionEffect(PotionEffectType.SLOW_FALLING);
        player.removePotionEffect(PotionEffectType.JUMP_BOOST);
    }

    // ── Bước Thiên Đình: Shift+RClick ─────────────────────────────────────
    @Override
    public void onShiftRightClick(Player player, PlayerInteractEvent event) {
        var cm = plugin.getCooldownManager();
        if (cm.isOnCooldown(player.getUniqueId(), "celestial_step")) {
            long rem = cm.getRemaining(player.getUniqueId(), "celestial_step");
            player.sendMessage(MessageUtil.format(plugin, "skill-cooldown", "%time%", CooldownManager.formatTime(rem)));
            return;
        }
        event.setCancelled(true);

        Location from = player.getLocation().clone();
        Location dest = getTargetLocation(player, 15);

        plugin.getServer().getRegionScheduler().run(plugin, from, t -> {
            player.teleport(dest);
            player.playSound(dest, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.2f);
            from.getWorld().spawnParticle(Particle.PORTAL, from.clone().add(0,1,0), 30, 0.3, 0.5, 0.3, 0.1);
            dest.getWorld().spawnParticle(Particle.PORTAL, dest.clone().add(0,1,0), 30, 0.3, 0.5, 0.3, 0.1);

            // Heal aura đồng minh xung quanh điểm đến
            for (Entity e : dest.getWorld().getNearbyEntities(dest, 4, 4, 4)) {
                if (!(e instanceof Player ally)) continue;
                double newHp = Math.min(ally.getMaxHealth(), ally.getHealth() + 6.0);
                ally.setHealth(newHp);
                ally.spawnParticle(Particle.HAPPY_VILLAGER, ally.getLocation().add(0,1,0), 8, 0.3, 0.5, 0.3, 0.01);
            }
        });

        cm.setCooldown(player.getUniqueId(), "celestial_step", 10);
        player.sendMessage(MessageUtil.get(plugin, "skill-celestial-step"));
    }

    // ── Lời Nguyền: Sneak+Q ───────────────────────────────────────────────
    @Override
    public void onSneakDrop(Player player, PlayerDropItemEvent event) {
        var cm = plugin.getCooldownManager();
        if (cm.isOnCooldown(player.getUniqueId(), "celestial_curse")) {
            long rem = cm.getRemaining(player.getUniqueId(), "celestial_curse");
            player.sendMessage(MessageUtil.format(plugin, "skill-cooldown", "%time%", CooldownManager.formatTime(rem)));
            return;
        }
        event.setCancelled(true);

        LivingEntity target = findNearestEnemy(player, 8);
        if (target == null) { player.sendMessage(MessageUtil.get(plugin, "skill-no-target")); return; }

        target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS,  120, 1, true, false, false));
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,  120, 1, true, false, false));
        target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS,  20, 0, true, false, false));

        cm.setCooldown(player.getUniqueId(), "celestial_curse", 20);
        player.sendMessage(MessageUtil.get(plugin, "skill-celestial-curse"));
        player.playSound(player.getLocation(), Sound.ENTITY_WITCH_CELEBRATE, 1f, 0.8f);
        target.getWorld().spawnParticle(Particle.WITCH, target.getLocation().add(0,1,0), 25, 0.3, 0.5, 0.3, 0.02);
    }

    private LivingEntity findNearestEnemy(Player player, double range) {
        LivingEntity nearest = null;
        double min = range * range;
        for (Entity e : player.getNearbyEntities(range, range, range)) {
            if (!(e instanceof LivingEntity l) || e.equals(player)) continue;
            double d = player.getLocation().distanceSquared(l.getLocation());
            if (d < min) { min = d; nearest = l; }
        }
        return nearest;
    }

    private Location getTargetLocation(Player player, double maxRange) {
        var result = player.rayTraceBlocks(maxRange);
        if (result != null && result.getHitBlock() != null) {
            Location loc = result.getHitBlock().getLocation().add(0, 1, 0);
            loc.setYaw(player.getLocation().getYaw());
            loc.setPitch(player.getLocation().getPitch());
            return loc;
        }
        Location dest = player.getEyeLocation().add(
                player.getEyeLocation().getDirection().multiply(maxRange));
        dest.setYaw(player.getLocation().getYaw());
        dest.setPitch(player.getLocation().getPitch());
        return dest;
    }
}
