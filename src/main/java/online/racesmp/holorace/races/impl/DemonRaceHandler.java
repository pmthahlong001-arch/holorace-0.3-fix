package online.racesmp.holorace.races.impl;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.races.RaceHandler;
import online.racesmp.holorace.utils.MessageUtil;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Tộc Quỷ
 *
 * FIX 1: Effect ban đêm (Night Vision + Speed II) không hoạt động.
 *   Code cũ dùng waterChanged/nightChanged — chỉ apply khi "thay đổi".
 *   → Giờ tick mỗi giây RE-APPLY effect ngắn (60 ticks) liên tục như FishRaceHandler.
 *
 * FIX 2: Lifesteal crit detection sai — code cũ dùng fallDistance > 0
 *   nhưng Folia/Paper crit cần kiểm tra sprint + velocity + onGround cùng lúc.
 *   → Dùng EntityDamageByEntityEvent + check isCritical() từ PlayerAttackEntityEvent
 *   hoặc dùng approach đơn giản: check fallDistance > 0 && !sprinting && onGround=false.
 *   Vì Folia không expose CriticalHitEvent dễ, dùng chance-based không cần crit.
 */
public class DemonRaceHandler implements RaceHandler {

    private static final int EFFECT_DURATION = 60;
    private final HoloRace plugin;
    private final Random random = new Random();
    private final Map<UUID, Boolean> wasNight = new HashMap<>();

    public DemonRaceHandler(HoloRace plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getRaceId() { return "demon"; }

    // ── Tick: re-apply night effects liên tục ──────────────────────────────
    @Override
    public void onTick(Player player) {
        boolean isNight = isNightTime(player);
        boolean prev = wasNight.getOrDefault(player.getUniqueId(), !isNight);

        if (isNight) {
            applyNightEffects(player);
        } else {
            if (prev) removeNightEffects(player); // vừa chuyển sang ngày: xóa ngay
        }

        wasNight.put(player.getUniqueId(), isNight);
    }

    @Override
    public void onRaceAssigned(Player player) {
        wasNight.put(player.getUniqueId(), !isNightTime(player)); // force diff
        onTick(player);
    }

    @Override
    public void onRaceRemoved(Player player) {
        removeNightEffects(player);
        wasNight.remove(player.getUniqueId());
    }

    @Override
    public void cleanup(Player player) {
        wasNight.remove(player.getUniqueId());
    }

    // ── Lifesteal khi đánh ─────────────────────────────────────────────────
    @Override
    public void onDamageDealt(Player attacker, EntityDamageByEntityEvent event) {
        Entity target = event.getEntity();
        if (!(target instanceof LivingEntity livingTarget)) return;

        var race = plugin.getRaceManager().getRace("demon");
        if (race == null) return;

        race.getSkills().stream()
                .filter(s -> s.getType().equals("LIFESTEAL"))
                .findFirst()
                .ifPresent(skill -> {
                    int chance = skill.getInt("chance", 30);
                    if (random.nextInt(100) >= chance) return;

                    double stealPercent = skill.getDouble("steal-percent", 30) / 100.0;
                    double targetMaxHp = livingTarget.getMaxHealth();
                    double stealAmount = targetMaxHp * stealPercent;

                    // Hút máu attacker, đối phương không mất thêm
                    double newHp = Math.min(attacker.getMaxHealth(), attacker.getHealth() + stealAmount);
                    attacker.setHealth(newHp);

                    attacker.sendMessage(MessageUtil.format(plugin, "skill-lifesteal",
                            "%amount%", String.format("%.1f", stealAmount)));
                });
    }

    // ── Helpers ─────────────────────────────────────────────────────────────
    private boolean isNightTime(Player player) {
        long time = player.getWorld().getTime();
        return time >= 13000 && time <= 23000;
    }

    private void applyNightEffects(Player player) {
        // Speed II ban đêm
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED,       EFFECT_DURATION, 1, true, false, false));
        // Night Vision để nhìn rõ
        player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, EFFECT_DURATION, 0, true, false, false));
    }

    private void removeNightEffects(Player player) {
        player.removePotionEffect(PotionEffectType.SPEED);
        player.removePotionEffect(PotionEffectType.NIGHT_VISION);
    }
}
