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

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Tộc Ma — Ghost
 * Passive: Night Vision liên tục + Lifesteal 1♥/đòn
 * Ám Hồn: 25% khi bị đánh → Wither + Blind attacker (cd 10s)
 * Tàng Hình: Shift+RClick → 6s invisible+speed, backstab x2.5 (cd 22s)
 * Hút Hồn: Sneak+Q → AOE 5 block drain 4s, hồi 50% (cd 25s)
 */
public class GhostRaceHandler implements RaceHandler {

    private static final int PASSIVE_DURATION = 60;
    private final HoloRace plugin;
    private final Random random = new Random();

    private final Map<UUID, Long> veilExpire       = new HashMap<>();
    private final Map<UUID, Long> backstabExpire   = new HashMap<>();

    public GhostRaceHandler(HoloRace plugin) {
        this.plugin = plugin;
    }

    @Override public String getRaceId() { return "ghost"; }

    @Override
    public void onTick(Player player) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, PASSIVE_DURATION, 0, true, false, false));
    }

    @Override public void onRaceAssigned(Player player) { onTick(player); }

    @Override
    public void onRaceRemoved(Player player) {
        player.removePotionEffect(PotionEffectType.NIGHT_VISION);
        cancelVeil(player);
    }

    @Override
    public void cleanup(Player player) {
        veilExpire.remove(player.getUniqueId());
        backstabExpire.remove(player.getUniqueId());
    }

    // ── Lifesteal + Backstab + Ám Hồn khi bị đánh ─────────────────────────
    @Override
    public void onDamageDealt(Player attacker, EntityDamageByEntityEvent event) {
        // Lifesteal
        double newHp = Math.min(attacker.getMaxHealth(), attacker.getHealth() + 2.0);
        attacker.setHealth(newHp);

        // Backstab nếu trong window
        Long bsExp = backstabExpire.get(attacker.getUniqueId());
        if (bsExp != null && System.currentTimeMillis() < bsExp) {
            event.setDamage(event.getDamage() * 2.5);
            backstabExpire.remove(attacker.getUniqueId());
            attacker.sendMessage(MessageUtil.get(plugin, "skill-ghost-backstab"));
            attacker.playSound(attacker.getLocation(), Sound.ENTITY_CREEPER_DEATH, 1f, 1.5f);
        }
    }

    @Override
    public void onDamageReceived(Player player, EntityDamageEvent event) {
        // Thoát tàng hình khi bị đánh
        if (veilExpire.containsKey(player.getUniqueId())) {
            cancelVeil(player);
        }

        // Ám Hồn
        if (!(event instanceof EntityDamageByEntityEvent ede)) return;
        if (!(ede.getDamager() instanceof LivingEntity attacker)) return;

        var cm = plugin.getCooldownManager();
        if (cm.isOnCooldown(player.getUniqueId(), "ghost_haunt")) return;
        if (random.nextInt(100) >= 25) return;

        attacker.addPotionEffect(new PotionEffect(PotionEffectType.WITHER,    40, 1, true, false, false));
        attacker.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 20, 0, true, false, false));
        cm.setCooldown(player.getUniqueId(), "ghost_haunt", 10);
        player.sendMessage(MessageUtil.get(plugin, "skill-ghost-haunt"));
        player.playSound(player.getLocation(), Sound.ENTITY_PHANTOM_BITE, 1f, 0.6f);
        player.spawnParticle(Particle.ASH, player.getLocation().add(0,1,0), 20, 0.5, 0.5, 0.5, 0.05);
    }

    // ── Tàng Hình: Shift+RClick ────────────────────────────────────────────
    @Override
    public void onShiftRightClick(Player player, PlayerInteractEvent event) {
        var cm = plugin.getCooldownManager();
        if (cm.isOnCooldown(player.getUniqueId(), "ghost_veil")) {
            long rem = cm.getRemaining(player.getUniqueId(), "ghost_veil");
            player.sendMessage(MessageUtil.format(plugin, "skill-cooldown", "%time%", CooldownManager.formatTime(rem)));
            return;
        }
        event.setCancelled(true);

        player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 120, 0, true, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED,        120, 2, true, false, false));
        veilExpire.put(player.getUniqueId(), System.currentTimeMillis() + 6000L);

        player.sendMessage(MessageUtil.get(plugin, "skill-ghost-veil"));
        player.playSound(player.getLocation(), Sound.ENTITY_PHANTOM_FLAP, 1f, 1.5f);
        player.spawnParticle(Particle.ASH, player.getLocation().add(0,1,0), 20, 0.3, 0.5, 0.3, 0.02);

        // Tự hết sau 6s
        plugin.getServer().getRegionScheduler().runDelayed(plugin, player.getLocation(), t -> {
            if (veilExpire.containsKey(player.getUniqueId())) {
                veilExpire.remove(player.getUniqueId());
                player.removePotionEffect(PotionEffectType.INVISIBILITY);
                // Mở backstab window 2s
                backstabExpire.put(player.getUniqueId(), System.currentTimeMillis() + 2000L);
            }
        }, 120L);

        cm.setCooldown(player.getUniqueId(), "ghost_veil", 22);
    }

    // ── Hút Hồn: Sneak+Q ──────────────────────────────────────────────────
    @Override
    public void onSneakDrop(Player player, PlayerDropItemEvent event) {
        var cm = plugin.getCooldownManager();
        if (cm.isOnCooldown(player.getUniqueId(), "ghost_siphon")) {
            long rem = cm.getRemaining(player.getUniqueId(), "ghost_siphon");
            player.sendMessage(MessageUtil.format(plugin, "skill-cooldown", "%time%", CooldownManager.formatTime(rem)));
            return;
        }
        event.setCancelled(true);

        var center = player.getLocation().clone();
        player.sendMessage(MessageUtil.get(plugin, "skill-ghost-siphon"));
        player.playSound(center, Sound.ENTITY_WITHER_SHOOT, 0.8f, 1.5f);

        new BukkitRunnable() {
            int sec = 0;
            @Override public void run() {
                if (sec >= 4 || !player.isOnline()) { cancel(); return; }
                double siphoned = 0;
                for (Entity e : center.getWorld().getNearbyEntities(center, 5, 5, 5)) {
                    if (!(e instanceof LivingEntity target) || target.equals(player)) continue;
                    target.damage(3.0, player);
                    target.addPotionEffect(new PotionEffect(PotionEffectType.WITHER,    40, 0, true, false, false));
                    target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,  40, 1, true, false, false));
                    siphoned += 3.0;
                }
                if (siphoned > 0) {
                    double heal = siphoned * 0.5;
                    double newHp = Math.min(player.getMaxHealth(), player.getHealth() + heal);
                    player.setHealth(newHp);
                }
                center.getWorld().spawnParticle(Particle.SOUL, center.clone().add(0,0.5,0), 15, 2.5, 0.3, 2.5, 0.02);
                sec++;
            }
        }.runTaskTimer(plugin, 0L, 20L);

        cm.setCooldown(player.getUniqueId(), "ghost_siphon", 25);
    }

    private void cancelVeil(Player player) {
        veilExpire.remove(player.getUniqueId());
        player.removePotionEffect(PotionEffectType.INVISIBILITY);
        backstabExpire.put(player.getUniqueId(), System.currentTimeMillis() + 2000L);
    }
}
