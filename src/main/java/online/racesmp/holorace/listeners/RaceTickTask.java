package online.racesmp.holorace.listeners;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.models.PlayerData;
import online.racesmp.holorace.races.RaceHandler;
import online.racesmp.holorace.races.RaceHandlerRegistry;
import org.bukkit.entity.Player;

/**
 * Tick task chạy mỗi 20 ticks (1 giây).
 * Gọi RaceHandler.onTick() cho tất cả player online.
 *
 * Đây là lý do tại sao tất cả passive effects (Night Vision của Quỷ,
 * Water/Land của Cá, Giant stats, v.v.) giờ hoạt động ổn định:
 * chúng được re-apply với duration 60 ticks mỗi giây thay vì apply một lần.
 */
public class RaceTickTask {

    private final HoloRace plugin;
    private final RaceHandlerRegistry registry;

    public RaceTickTask(HoloRace plugin, RaceHandlerRegistry registry) {
        this.plugin = plugin;
        this.registry = registry;
    }

    public void start() {
        plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
            for (Player player : plugin.getServer().getOnlinePlayers()) {
                PlayerData data = plugin.getPlayerDataManager().getData(player.getUniqueId());
                if (data == null || data.getCurrentRace() == null) continue;
                RaceHandler handler = registry.get(data.getCurrentRace());
                if (handler != null) handler.onTick(player);
            }
        }, 20L, 20L);
    }
}
