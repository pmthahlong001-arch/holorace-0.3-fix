package online.racesmp.holorace.races.impl;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.races.RaceHandler;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tộc Cá
 *
 * FIX 1: Code cũ chỉ apply khi trạng thái "thay đổi" (waterChanged).
 *   → Nếu player login đang ở trạng thái không thay đổi thì không bao giờ nhận effect.
 *   → Giờ tick mỗi giây RE-APPLY liên tục đúng effect theo vị trí.
 *
 * FIX 2: Thêm Resistance I + Slowness II trên cạn (theo yêu cầu).
 *   Dưới nước: Dolphin's Grace II + Strength II + Speed II (giữ nguyên).
 *
 * Kỹ thuật: duration = 60 ticks (3s) mỗi tick, tick mỗi 20 ticks (1s)
 *   → effect luôn còn ít nhất 2s, không bao giờ hết → mượt hơn INFINITE
 *   và dễ remove khi đổi trạng thái.
 */
public class FishRaceHandler implements RaceHandler {

    private static final int EFFECT_DURATION = 60; // ticks — phải > tick interval (20)
    private final HoloRace plugin;
    private final Map<UUID, Boolean> wasInWater = new HashMap<>();

    public FishRaceHandler(HoloRace plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getRaceId() { return "fish"; }

    @Override
    public void onTick(Player player) {
        boolean inWater = player.isInWater();
        boolean prev = wasInWater.getOrDefault(player.getUniqueId(), !inWater); // force apply lần đầu

        if (inWater) {
            if (!prev) removeOnLandEffects(player);   // vừa vào nước: xóa trên cạn
            applyWaterEffects(player);
        } else {
            if (prev) removeWaterEffects(player);     // vừa ra khỏi nước: xóa dưới nước
            applyLandEffects(player);
        }

        wasInWater.put(player.getUniqueId(), inWater);
    }

    @Override
    public void onRaceAssigned(Player player) {
        // Force apply ngay khi được gán tộc
        wasInWater.put(player.getUniqueId(), !player.isInWater()); // force diff để trigger apply
        onTick(player);
    }

    @Override
    public void onRaceRemoved(Player player) {
        removeWaterEffects(player);
        removeOnLandEffects(player);
        wasInWater.remove(player.getUniqueId());
    }

    @Override
    public void cleanup(Player player) {
        wasInWater.remove(player.getUniqueId());
    }

    // ── Effects dưới nước ─────────────────────────────────────────────────
    private void applyWaterEffects(Player player) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.DOLPHINS_GRACE, EFFECT_DURATION, 1, true, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH,       EFFECT_DURATION, 1, true, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED,          EFFECT_DURATION, 1, true, false, false));
    }

    private void removeWaterEffects(Player player) {
        player.removePotionEffect(PotionEffectType.DOLPHINS_GRACE);
        player.removePotionEffect(PotionEffectType.STRENGTH);
        player.removePotionEffect(PotionEffectType.SPEED);
    }

    // ── Effects trên cạn ─────────────────────────────────────────────────
    private void applyLandEffects(Player player) {
        // Resistance I + Slowness II (yêu cầu mới)
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, EFFECT_DURATION, 0, true, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,   EFFECT_DURATION, 1, true, false, false));
    }

    private void removeOnLandEffects(Player player) {
        player.removePotionEffect(PotionEffectType.RESISTANCE);
        player.removePotionEffect(PotionEffectType.SLOWNESS);
    }
}
