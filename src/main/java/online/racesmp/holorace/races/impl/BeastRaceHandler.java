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
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Tộc Thú — Beast
 * Passive: Speed I liên tục
 * Rage: 20% khi bị đánh → Str III + Speed III 5s (cd 15s)
 * Vọt Săn Mồi: Shift+RClick → lao vào mục tiêu 10 block, chậm 3s (cd 12s)
 * Combo x3: đòn thứ 4 = x2 damage + knockup
 */
public class BeastRaceHandler implements RaceHandler {

    private static final int PASSIVE_DURATION = 60;
    private final HoloRace plugin;
    private final Random random = new Random();

    // Combo tracker
    private final Map<UUID, Integer> comboCount = new HashMap<>();
    private final Map<UUID, Long> lastHitTime  = new HashMap<>();

    public BeastRaceHandler(HoloRace plugin) {
        this.plugin = plugin;
    }

    @Override public String getRaceId() { return "beast"; }

    @Override
    public void onTick(Player player) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, PASSIVE_DURATION, 0, true, false, false));
    }

    @Override
    public void onRaceAssigned(Player player) { onTick(player); }

    @Override
    public void onRaceRemoved(Player player) {
        player.removePotionEffect(PotionEffectType.SPEED);
    }

    @Override
    public void cleanup(Player player) {
        comboCount.remove(player.getUniqueId());
        lastHitTime.remove(player.getUniqueId());
    }

    // ── Rage: khi bị đánh ─────────────────────────────────────────────────
    @Override
    public void onDamageReceived(Player player, EntityDamageEvent event) {
        var cm = plugin.getCooldownManager();
        if (cm.isOnCooldown(player.getUniqueId(), "beast_rage")) return;
        if (random.nextInt(100) >= 20) return;

        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 100, 2, true, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED,    100, 2, true, false, true));
        cm.setCooldown(player.getUniqueId(), "beast_rage", 15);
        player.sendMessage(MessageUtil.get(plugin, "skill-beast-rage"));
        player.playSound(player.getLocation(), Sound.ENTITY_WOLF_GROWL, 1f, 0.8f);
        player.spawnParticle(Particle.FLAME, player.getLocation().add(0,1,0), 15, 0.3, 0.3, 0.3, 0.05);
    }

    // ── Combo x3 ──────────────────────────────────────────────────────────
    @Override
    public void onDamageDealt(Player attacker, EntityDamageByEntityEvent event) {
        long now = System.currentTimeMillis();
        Long last = lastHitTime.get(attacker.getUniqueId());

        // Reset combo nếu quá 4s giữa 2 đòn
        if (last == null || (now - last) > 4000L) {
            comboCount.put(attacker.getUniqueId(), 1);
        } else {
            int count = comboCount.getOrDefault(attacker.getUniqueId(), 0) + 1;
            comboCount.put(attacker.getUniqueId(), count);

            if (count >= 4) { // đòn thứ 4
                event.setDamage(event.getDamage() * 2.0);
                if (event.getEntity() instanceof LivingEntity target) {
                    plugin.getServer().getRegionScheduler().run(plugin, target.getLocation(), t ->
                            target.setVelocity(new Vector(0, 1.2, 0)));
                }
                comboCount.put(attacker.getUniqueId(), 0);
                attacker.sendMessage(MessageUtil.get(plugin, "skill-beast-combo"));
                attacker.playSound(attacker.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.7f);
                attacker.spawnParticle(Particle.CRIT, attacker.getLocation().add(0,1,0), 20, 0.5, 0.5, 0.5, 0.1);
            }
        }
        lastHitTime.put(attacker.getUniqueId(), now);
    }

    // ── Vọt Săn Mồi: Shift+RClick ─────────────────────────────────────────
    @Override
    public void onShiftRightClick(Player player, PlayerInteractEvent event) {
        var cm = plugin.getCooldownManager();
        if (cm.isOnCooldown(player.getUniqueId(), "beast_leap")) {
            long rem = cm.getRemaining(player.getUniqueId(), "beast_leap");
            player.sendMessage(MessageUtil.format(plugin, "skill-cooldown", "%time%", CooldownManager.formatTime(rem)));
            return;
        }
        event.setCancelled(true);

        LivingEntity target = findNearestEnemy(player, 10);
        if (target == null) { player.sendMessage(MessageUtil.get(plugin, "skill-no-target")); return; }

        Vector dir = target.getLocation().toVector()
                .subtract(player.getLocation().toVector()).normalize().multiply(2.5);
        dir.setY(0.5);
        plugin.getServer().getRegionScheduler().run(plugin, player.getLocation(), t -> player.setVelocity(dir));

        plugin.getServer().getRegionScheduler().runDelayed(plugin, player.getLocation(), t -> {
            if (player.getLocation().distanceSquared(target.getLocation()) < 16) {
                target.damage(8.0, player);
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 2, true, false, false));
                target.getWorld().spawnParticle(Particle.CRIT, target.getLocation().add(0,1,0), 20, 0.3, 0.3, 0.3, 0.1);
            }
        }, 10L);

        cm.setCooldown(player.getUniqueId(), "beast_leap", 12);
        player.sendMessage(MessageUtil.get(plugin, "skill-beast-leap"));
        player.playSound(player.getLocation(), Sound.ENTITY_WOLF_GROWL, 1f, 1.2f);
    }

    private LivingEntity findNearestEnemy(Player player, double range) {
        LivingEntity nearest = null;
        double minDist = range * range;
        for (Entity e : player.getNearbyEntities(range, range, range)) {
            if (!(e instanceof LivingEntity living) || e.equals(player)) continue;
            double d = player.getLocation().distanceSquared(living.getLocation());
            if (d < minDist) { minDist = d; nearest = living; }
        }
        return nearest;
    }
}
