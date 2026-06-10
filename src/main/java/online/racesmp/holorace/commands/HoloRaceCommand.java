package online.racesmp.holorace.commands;

import online.racesmp.holorace.HoloRace;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class HoloRaceCommand implements CommandExecutor {

    private final HoloRace plugin;

    public HoloRaceCommand(HoloRace plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cChỉ người chơi mới dùng được lệnh này.");
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage("§eHoloRace §7| §f/race <set|info|reload>");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "set" -> {
                if (args.length < 3) {
                    sender.sendMessage("§cDùng: /race set <player> <raceId>");
                    return true;
                }
                // delegate sang RaceManager
                plugin.getRaceManager().setRace(args[1], args[2], sender);
            }
            case "info" -> plugin.getRaceManager().sendInfo(player);
            case "reload" -> {
                if (!sender.hasPermission("holorace.admin")) {
                    sender.sendMessage("§cBạn không có quyền.");
                    return true;
                }
                plugin.reloadConfig();
                sender.sendMessage("§aĐã reload config.");
            }
            default -> sender.sendMessage("§cLệnh không hợp lệ.");
        }
        return true;
    }
}
