package online.racesmp.holorace.races.impl;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.races.RaceHandler;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Tộc Khủng Lồ
 *
 * FIX: Khi nổ Totem of Undying hoặc die rồi respawn, tất cả potion effects bị xóa.
 *   Code cũ chỉ apply một lần khi login → effect mất vĩnh viễn đến lần login sau.
 *
 * → Giờ tick mỗi giây RE-APPLY tất cả effects với duration 60 ticks.
 *   Totem xóa effect? Không sao — tick tiếp theo (1s sau) apply lại ngay.
 *   Die/respawn? Apply lại trong onTick() lần kế tiếp.
 *
 * Scale (size +25%) cũng được re-apply mỗi tick để không bị reset bởi server/plugin khác.
 */
public class GiantRaceHandler implements RaceHandler {

    private static final int EFFECT_DURATION = 60; // ticks — luôn > interval (20 ticks)
    private final HoloRace plugin;

    public GiantRaceHandler(HoloRace plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getRaceId() { return "giant"; }

    @Override
    public void onTick(Player player) {
        applyEffects(player);
        applyScale(player, 1.25);
    }

    @Override
    public void onRaceAssigned(Player player) {
        applyEffects(player);
        applyScale(player, 1.25);
    }

    @Override
    public void onRaceRemoved(Player player) {
        removeEffects(player);
        applyScale(player, 1.0);
    }

    private void applyEffects(Player player) {
        // Slowness I vĩnh viễn (re-apply)
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,  EFFECT_DURATION, 0, true, false, false));
        // Strength II vĩnh viễn (re-apply)
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH,  EFFECT_DURATION, 1, true, false, false));
    }

    private void removeEffects(Player player) {
        player.removePotionEffect(PotionEffectType.SLOWNESS);
        player.removePotionEffect(PotionEffectType.STRENGTH);
    }

    private void applyScale(Player player, double scale) {
        try {
            var attr = player.getAttribute(Attribute.SCALE);
            if (attr != null && Math.abs(attr.getBaseValue() - scale) > 0.001) {
                attr.setBaseValue(scale);
            }
        } catch (Exception ignored) {}
    }
}
