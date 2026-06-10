package online.racesmp.holorace.listeners;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.models.PlayerData;
import online.racesmp.holorace.races.RaceHandler;
import online.racesmp.holorace.races.RaceHandlerRegistry;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Listener duy nhất nhận event rồi dispatch tới đúng RaceHandler.
 * Thay thế toàn bộ RaceSkillListener + EntityDamageListener + NewRaceSkillListener cũ.
 * Tick được gọi từ RaceTickTask.
 */
public class RaceMasterListener implements Listener {

    private final HoloRace plugin;
    private final RaceHandlerRegistry registry;

    public RaceMasterListener(HoloRace plugin, RaceHandlerRegistry registry) {
        this.plugin = plugin;
        this.registry = registry;
    }

    // ── Nhận damage ──────────────────────────────────────────────────────
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onDamageReceived(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        RaceHandler handler = getHandler(player);
        if (handler != null) handler.onDamageReceived(player, event);
    }

    // ── Gây damage ────────────────────────────────────────────────────────
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onDamageDealt(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        RaceHandler handler = getHandler(player);
        if (handler != null) handler.onDamageDealt(player, event);
    }

    // ── Shift + RightClick ────────────────────────────────────────────────
    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR &&
                event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!event.getPlayer().isSneaking()) return;
        Player player = event.getPlayer();
        RaceHandler handler = getHandler(player);
        if (handler != null) handler.onShiftRightClick(player, event);
    }

    // ── Sneak + Drop (Q) ──────────────────────────────────────────────────
    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        if (!player.isSneaking()) return;
        RaceHandler handler = getHandler(player);
        if (handler != null) handler.onSneakDrop(player, event);
    }

    // ── Quit: cleanup ─────────────────────────────────────────────────────
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        RaceHandler handler = getHandler(player);
        if (handler != null) handler.cleanup(player);
    }

    // ── Helper ────────────────────────────────────────────────────────────
    private RaceHandler getHandler(Player player) {
        PlayerData data = plugin.getPlayerDataManager().getData(player.getUniqueId());
        if (data == null || data.getCurrentRace() == null) return null;
        return registry.get(data.getCurrentRace());
    }
}
