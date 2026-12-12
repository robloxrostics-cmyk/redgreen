package ru.alphagrief.redgreen;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class AlphaRedGreenPlugin extends JavaPlugin {
    private ArenaManager arenaManager;
    private GameEngine gameEngine;
    private AdminMenu adminMenu;\n    private RegionSelectionManager regionSelectionManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        arenaManager = new ArenaManager(this);
        gameEngine = new GameEngine(this);
        adminMenu = new AdminMenu(this);\n        regionSelectionManager = new RegionSelectionManager(this);\n        getServer().getPluginManager().registerEvents(regionSelectionManager, this);
        getServer().getPluginManager().registerEvents(adminMenu, this);
        getServer().getPluginManager().registerEvents(new PlayerStateListener(this), this);
        getCommand("arg").setExecutor(this);
        getLogger().info("AlphaRedGreen core enabled.");
    }

    @Override
    public void onDisable() {
        if (gameEngine != null) gameEngine.stop();
        if (arenaManager != null) arenaManager.shutdown();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(color("&6AlphaRedGreen &8» &7gui, wand, setstartregion, setfinishregion, join, leave, setstart, setfinish, setdoll, setwatchroom, setlobby, sethouse1-3, start, stop, reload"));
            return true;
        }

        String sub = args[0].toLowerCase();

        if (sub.equals("wand") && sender instanceof Player player) {\n            if (!sender.hasPermission("alpharedgreen.admin")) return noPermission(sender);\n            regionSelectionManager.giveWand(player);\n            return true;\n        }\n\n        if ((sub.equals("setstartregion") || sub.equals("setfinishregion")) && sender instanceof Player player) {\n            if (!sender.hasPermission("alpharedgreen.admin")) return noPermission(sender);\n            boolean startRegion = sub.equals("setstartregion");\n            regionSelectionManager.saveSelection(player, startRegion ? "start" : "finish", startRegion ? "start" : "finish");\n            return true;\n        }\n\n        if (sub.equals("gui") && sender instanceof Player player) {
            if (!sender.hasPermission("alpharedgreen.admin")) return noPermission(sender);
            adminMenu.open(player);
            return true;
        }

        if (sub.equals("reload")) {
            if (!sender.hasPermission("alpharedgreen.admin")) return noPermission(sender);
            reloadConfig();
            sender.sendMessage(color("&aКонфигурация перезагружена."));
            return true;
        }

        if (sub.equals("join") && sender instanceof Player player) {
            if (!player.hasPermission("alpharedgreen.play")) return noPermission(sender);
            if (!gameEngine.join(player)) player.sendMessage(color("&cНабор закрыт или достигнут лимит игроков."));
            return true;
        }

        if (sub.equals("leave") && sender instanceof Player player) {
            gameEngine.leave(player);
            Location lobby = arenaManager.getLocation("lobby");
            if (lobby != null) player.teleport(lobby);
            player.setGameMode(org.bukkit.GameMode.ADVENTURE);
            return true;
        }

        if (sub.startsWith("set") && sender instanceof Player player) {
            if (!sender.hasPermission("alpharedgreen.admin")) return noPermission(sender);
            String key = switch (sub) {
                case "setstart" -> "start";
                case "setfinish" -> "finish";
                case "setdoll" -> "doll";
                case "setwatchroom" -> "spectator-room";
                case "setlobby" -> "lobby";
                case "sethouse1" -> "house-1";
                case "sethouse2" -> "house-2";
                case "sethouse3" -> "house-3";
                default -> null;
            };
            if (key == null) {
                sender.sendMessage(color("&cНеизвестная точка."));
                return true;
            }
            arenaManager.setLocation(key, player.getLocation());
            sender.sendMessage(color("&aТочка " + key + " сохранена."));
            return true;
        }

        if (sub.equals("start")) {
            if (!sender.hasPermission("alpharedgreen.admin")) return noPermission(sender);
            if (gameEngine.startGame()) sender.sendMessage(color("&aРаунд запущен."));
            else sender.sendMessage(color("&cНельзя запустить игру: проверь число игроков и точки старта/финиша."));
            return true;
        }

        if (sub.equals("stop")) {
            if (!sender.hasPermission("alpharedgreen.admin")) return noPermission(sender);
            gameEngine.stop();
            sender.sendMessage(color("&cИгра остановлена."));
            return true;
        }

        sender.sendMessage(color("&cКоманда не распознана."));
        return true;
    }

    public ArenaManager getArenaManager() { return arenaManager; }
    public boolean isParticipant(java.util.UUID id) { return gameEngine.isParticipant(id); }
    public boolean isEliminated(java.util.UUID id) { return gameEngine.isEliminated(id); }
    public boolean isRedLight() { return gameEngine.isRed(); }
    public boolean isProtectedArena(Location location) { return gameEngine.isProtectedWorld(location); }
    public void eliminate(Player player, String reason) { gameEngine.eliminate(player, reason); }
    public void handleQuit(java.util.UUID playerId) { gameEngine.handleQuit(playerId); }
    public String color(String message) { return ChatColor.translateAlternateColorCodes('&', message); }

    private boolean noPermission(CommandSender sender) {
        sender.sendMessage(color("&cНедостаточно прав."));
        return true;
    }
}