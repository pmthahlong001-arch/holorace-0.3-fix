package online.racesmp.holorace.races.impl;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.races.RaceHandler;
import online.racesmp.holorace.utils.MessageUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Tộc Người — Adrenaline khi HP < 50%
 *
 * FIX: Code cũ chỉ check lúc bị đánh (EntityDamageEvent).
 * Nếu HP đã dưới 50% sẵn rồi không bị đánh thêm thì skill không bao giờ trigger.
 * → Giờ tick mỗi giây kiểm tra liên tục, cooldown vẫn giữ để không spam.
 */
public class HumanRaceHandler implements RaceHandler {

    private final HoloRace plugin;

    public HumanRaceHandler(HoloRace plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getRaceId() { return "human"; }

    // ── Tick mỗi giây: check HP < 50% ──────────────────────────────────────
    @Override
    public void onTick(Player player) {
        double hpPercent = (player.getHealth() / player.getMaxHealth()) * 100.0;
        int threshold = plugin.getConfig().getInt("skills.human.adrenaline-hp-threshold", 50);

        if (hpPercent > threshold) {
            // Khi HP hồi lại trên threshold: xóa adrenaline effects nếu còn
            // (không xóa ngay vì có thể duration đang chạy — để tự hết)
            return;
        }

        var cm = plugin.getCooldownManager();
        if (cm.isOnCooldown(player.getUniqueId(), "human_adrenaline")) return;

        // Apply Adrenaline
        applyAdrenaline(player);
    }

    // ── Cũng trigger ngay khi nhận đòn và HP về dưới threshold ─────────────
    @Override
    public void onDamageReceived(Player player, EntityDamageEvent event) {
        double hpAfter = player.getHealth() - event.getFinalDamage();
        if (hpAfter <= 0) return; // player sắp chết, không apply

        double hpPercent = (hpAfter / player.getMaxHealth()) * 100.0;
        int threshold = plugin.getConfig().getInt("skills.human.adrenaline-hp-threshold", 50);
        if (hpPercent > threshold) return;

        var cm = plugin.getCooldownManager();
        if (cm.isOnCooldown(player.getUniqueId(), "human_adrenaline")) return;

        applyAdrenaline(player);
    }

    private void applyAdrenaline(Player player) {
        var cm = plugin.getCooldownManager();
        var race = plugin.getRaceManager().getRace("human");
        if (race == null) return;

        race.getSkills().stream()
                .filter(s -> s.getType().equals("ADRENALINE"))
                .findFirst()
                .ifPresent(skill -> {
                    // Str III 5s + Speed III 10s
                    player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 100, 2, true, false, true));
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 2, true, false, true));

                    long cd = skill.getInt("cooldown", 120);
                    cm.setCooldown(player.getUniqueId(), "human_adrenaline", cd);
                    player.sendMessage(MessageUtil.get(plugin, "skill-adrenaline"));
                });
    }
}
