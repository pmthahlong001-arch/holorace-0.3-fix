package online.racesmp.holorace.races.impl;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.managers.CooldownManager;
import online.racesmp.holorace.races.RaceHandler;
import online.racesmp.holorace.utils.MessageUtil;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Tộc Rồng — Dragon
 * Passive: Fire Resistance + Resistance I liên tục
 * Flame Body: 30% khi bị đánh cận chiến → đốt attacker 4s (cd 5s)
 * Hơi Thở: Shift+RClick → luồng lửa 3s, 5 block (cd 18s)
 * Cú Đập Cánh: Sneak+Q → AOE 4 block knockup + lửa (cd 14s)
 */
public class DragonRaceHandler implements RaceHandler {

    private static final int PASSIVE_DURATION = 60;
    private final HoloRace plugin;
    private final Random random = new Random();
    private final Map<UUID, Boolean> breathActive = new HashMap<>();

    public DragonRaceHandler(HoloRace plugin) {
        this.plugin = plugin;
    }

    @Override public String getRaceId() { return "dragon"; }

    @Override
    public void onTick(Player player) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, PASSIVE_DURATION, 0, true, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE,      PASSIVE_DURATION, 0, true, false, false));
    }

    @Override public void onRaceAssigned(Player player) { onTick(player); }

    @Override
    public void onRaceRemoved(Player player) {
        player.removePotionEffect(PotionEffectType.FIRE_RESISTANCE);
        player.removePotionEffect(PotionEffectType.RESISTANCE);
    }

    @Override
    public void cleanup(Player player) { breathActive.remove(player.getUniqueId()); }

    // ── Flame Body: khi bị đánh ───────────────────────────────────────────
    @Override
    public void onDamageReceived(Player player, EntityDamageEvent event) {
        if (!(event instanceof EntityDamageByEntityEvent ede)) return;
        if (!(ede.getDamager() instanceof LivingEntity attacker)) return;

        var cm = plugin.getCooldownManager();
        if (cm.isOnCooldown(player.getUniqueId(), "dragon_flame_body")) return;
        if (random.nextInt(100) >= 30) return;

        attacker.setFireTicks(80); // 4s
        cm.setCooldown(player.getUniqueId(), "dragon_flame_body", 5);
        player.sendMessage(MessageUtil.get(plugin, "skill-dragon-flamebody"));
        player.playSound(player.getLocation(), Sound.ENTITY_BLAZE_HURT, 1f, 1f);
        player.spawnParticle(Particle.FLAME, player.getLocation().add(0,1,0), 15, 0.3, 0.3, 0.3, 0.05);
    }

    // ── Hơi Thở Rồng: Shift+RClick ────────────────────────────────────────
    @Override
    public void onShiftRightClick(Player player, PlayerInteractEvent event) {
        var cm = plugin.getCooldownManager();
        if (cm.isOnCooldown(player.getUniqueId(), "dragon_breath")) {
            long rem = cm.getRemaining(player.getUniqueId(), "dragon_breath");
            player.sendMessage(MessageUtil.format(plugin, "skill-cooldown", "%time%", CooldownManager.formatTime(rem)));
            return;
        }
        if (breathActive.getOrDefault(player.getUniqueId(), false)) return;
        event.setCancelled(true);

        breathActive.put(player.getUniqueId(), true);
        player.sendMessage(MessageUtil.get(plugin, "skill-dragon-breath"));
        player.playSound(player.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1f, 0.5f);

        new BukkitRunnable() {
            int elapsed = 0;
            @Override public void run() {
                if (elapsed >= 60 || !player.isOnline()) {
                    breathActive.put(player.getUniqueId(), false);
                    cancel(); return;
                }
                var eye = player.getEyeLocation();
                var dir = eye.getDirection().normalize();
                // Flame particles theo hướng nhìn
                for (double d = 1.0; d <= 5.0; d += 0.5) {
                    eye.getWorld().spawnParticle(Particle.FLAME, eye.clone().add(dir.clone().multiply(d)), 3, 0.15, 0.15, 0.15, 0.01);
                }
                // Damage entities trong cone
                for (Entity e : player.getNearbyEntities(6, 6, 6)) {
                    if (!(e instanceof LivingEntity target) || target.equals(player)) continue;
                    var toTarget = target.getLocation().toVector().subtract(eye.toVector()).normalize();
                    if (toTarget.dot(dir) < 0.6) continue;
                    if (eye.distance(target.getLocation()) > 6) continue;
                    target.damage(4.0, player);
                    target.setFireTicks(100);
                    target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1, true, false, false));
                }
                elapsed += 10;
            }
        }.runTaskTimer(plugin, 0L, 10L);

        cm.setCooldown(player.getUniqueId(), "dragon_breath", 18);
    }

    // ── Cú Đập Cánh: Sneak+Q ──────────────────────────────────────────────
    @Override
    public void onSneakDrop(Player player, PlayerDropItemEvent event) {
        var cm = plugin.getCooldownManager();
        if (cm.isOnCooldown(player.getUniqueId(), "dragon_wing_slam")) {
            long rem = cm.getRemaining(player.getUniqueId(), "dragon_wing_slam");
            player.sendMessage(MessageUtil.format(plugin, "skill-cooldown", "%time%", CooldownManager.formatTime(rem)));
            return;
        }
        event.setCancelled(true);

        for (Entity e : player.getNearbyEntities(4, 4, 4)) {
            if (!(e instanceof LivingEntity target) || target.equals(player)) continue;
            target.damage(6.0, player);
            target.setFireTicks(60);
            Vector up = new Vector((random.nextDouble()-0.5)*0.4, 1.5, (random.nextDouble()-0.5)*0.4);
            plugin.getServer().getRegionScheduler().run(plugin, target.getLocation(), t -> target.setVelocity(up));
        }

        cm.setCooldown(player.getUniqueId(), "dragon_wing_slam", 14);
        player.sendMessage(MessageUtil.get(plugin, "skill-dragon-wingslam"));
        player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 1f, 0.5f);
        player.getWorld().spawnParticle(Particle.EXPLOSION, player.getLocation().add(0,1,0), 3, 1.5, 0.5, 1.5, 0.1);
        player.getWorld().spawnParticle(Particle.FLAME, player.getLocation().add(0,1,0), 30, 2, 0.5, 2, 0.05);
    }
}
