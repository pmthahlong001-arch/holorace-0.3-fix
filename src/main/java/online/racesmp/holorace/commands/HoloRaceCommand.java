package online.racesmp.holorace.commands;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.managers.RaceManager;
import online.racesmp.holorace.models.PlayerData;
import org.bukkit.Bukkit;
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
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {

            // /holorace set <player> <raceId>
            case "set" -> {
                if (!sender.hasPermission("holorace.admin")) {
                    sender.sendMessage("§cBạn không có quyền dùng lệnh này.");
                    return true;
                }
                if (args.length < 3) {
                    sender.sendMessage("§cCú pháp: /holorace set <player> <raceId>");
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage("§cKhông tìm thấy người chơi: " + args[1]);
                    return true;
                }
                String raceId = args[2].toLowerCase();
                if (plugin.getRaceManager().getRace(raceId) == null) {
                    sender.sendMessage("§cTộc không tồn tại: " + raceId);
                    return true;
                }
                plugin.getPlayerDataManager().getPlayerData(target.getUniqueId()).setRaceId(raceId);
                plugin.getRaceHandlerRegistry().onAssign(target, raceId);
                sender.sendMessage("§aĐã đặt tộc §e" + raceId + " §acho §e" + target.getName());
                target.sendMessage("§aTộc của bạn đã được đặt thành §e" + raceId);
            }

            // /holorace info [player]
            case "info" -> {
                Player target;
                if (args.length >= 2 && sender.hasPermission("holorace.admin")) {
                    target = Bukkit.getPlayer(args[1]);
                    if (target == null) {
                        sender.sendMessage("§cKhông tìm thấy người chơi: " + args[1]);
                        return true;
                    }
                } else if (sender instanceof Player p) {
                    target = p;
                } else {
                    sender.sendMessage("§cConsole phải chỉ định player: /holorace info <player>");
                    return true;
                }
                PlayerData data = plugin.getPlayerDataManager().getPlayerData(target.getUniqueId());
                String raceId = data.getRaceId();
                sender.sendMessage("§eTộc của §f" + target.getName() + "§e: §f" + (raceId != null ? raceId : "§7Chưa có"));
            }

            // /holorace reload
            case "reload" -> {
                if (!sender.hasPermission("holorace.admin")) {
                    sender.sendMessage("§cBạn không có quyền dùng lệnh này.");
                    return true;
                }
                plugin.reloadConfig();
                plugin.getRaceManager().loadRaces();
                sender.sendMessage("§aĐã reload config HoloRace!");
            }

            // /holorace gui  (mở GUI chọn tộc)
            case "gui" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("§cChỉ người chơi mới dùng được lệnh này.");
                    return true;
                }
                plugin.getGUIManager().openRaceGUI(p);
            }

            default -> sendHelp(sender);
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§6§lHoloRace §7— §fCác lệnh:");
        sender.sendMessage("§e/holorace set <player> <raceId> §7— Đặt tộc cho người chơi");
        sender.sendMessage("§e/holorace info [player] §7— Xem tộc hiện tại");
        sender.sendMessage("§e/holorace gui §7— Mở menu chọn tộc");
        sender.sendMessage("§e/holorace reload §7— Reload config");
    }
}
