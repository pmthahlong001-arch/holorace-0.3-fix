package online.racesmp.holorace.races;

import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;

/**
 * Interface mỗi tộc implement.
 * Chỉ override method nào tộc đó dùng thôi.
 * Muốn thêm tộc mới: tạo class mới implement RaceHandler,
 * rồi đăng ký vào RaceHandlerRegistry.
 */
public interface RaceHandler {

    /** ID khớp với id trong file .yml */
    String getRaceId();

    /**
     * Tick mỗi giây cho player thuộc tộc này.
     * Dùng để re-apply passive, check điều kiện môi trường v.v.
     */
    default void onTick(Player player) {}

    /** Khi player được assign tộc này (login hoặc /chonrace) */
    default void onRaceAssigned(Player player) {}

    /** Khi player bị xóa tộc (reset) */
    default void onRaceRemoved(Player player) {}

    /** Khi player nhận damage (bất kỳ nguồn) */
    default void onDamageReceived(Player player, EntityDamageEvent event) {}

    /** Khi player gây damage cho entity khác */
    default void onDamageDealt(Player player, EntityDamageByEntityEvent event) {}

    /** Shift + RightClick */
    default void onShiftRightClick(Player player, PlayerInteractEvent event) {}

    /** Sneak + Drop item (Q) */
    default void onSneakDrop(Player player, PlayerDropItemEvent event) {}

    /** Dọn dẹp state khi player quit */
    default void cleanup(Player player) {}
}
