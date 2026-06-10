package online.racesmp.holorace.races;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.races.impl.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Đăng ký tất cả RaceHandler.
 * Muốn thêm tộc mới: tạo class trong races/impl/ rồi register ở đây.
 */
public class RaceHandlerRegistry {

    private final Map<String, RaceHandler> handlers = new HashMap<>();

    public RaceHandlerRegistry(HoloRace plugin) {
        // ── Tộc cũ ──
        register(new HumanRaceHandler(plugin));
        register(new FishRaceHandler(plugin));
        register(new DemonRaceHandler(plugin));
        register(new GiantRaceHandler(plugin));

        // ── Tộc mới ──
        register(new BeastRaceHandler(plugin));
        register(new CelestialRaceHandler(plugin));
        register(new DragonRaceHandler(plugin));
        register(new GhostRaceHandler(plugin));

        plugin.getLogger().info("RaceHandlerRegistry: loaded " + handlers.size() + " handlers.");
    }

    private void register(RaceHandler handler) {
        handlers.put(handler.getRaceId(), handler);
    }

    public RaceHandler get(String raceId) {
        return raceId == null ? null : handlers.get(raceId);
    }

    public Map<String, RaceHandler> getAll() {
        return handlers;
    }
}
