package ru.alphagrief.redgreen;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class AlphaRedGreenPlugin extends JavaPlugin {
    private ArenaManager arenaManager;
    private GameEngine gameEngine;\n    private AdminMenu adminMenu;

    @Override public void onEnable() {
        saveDefaultConfig();
        arenaManager = new ArenaManager(this);
        gameEngine = new GameEngine(this);\n        adminMenu = new AdminMenu(this);\n        getServer().getPluginManager().registerEvents(adminMenu, this);
        getServer().getPluginManager().registerEvents(new PlayerStateListener(this), this);
        getCommand("arg").setExecutor(this);
        getLogger().info("AlphaRedGreen core enabled.");
    }
    @Override public void onDisable() {
        if (gameEngine != null) gameEngine.stop();
        if (arenaManager != null) arenaManager.shutdown();
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(color("&6AlphaRedGreen &8» &7gui, join, leave, setstart, setfinish, setdoll, setwatchroom, setlobby, sethouse1-3, start, stop, reload"));
            return true;
        }
        String sub = args[0].toLowerCase();\n        if (sub.equals("gui") && sender instanceof Player p) {\n            if (!sender.hasPermission("alpharedgreen.admin")) return noPermission(sender);\n            adminMenu.open(p); return true;\n        }
        if (sub.equals("reload")) {
            if (!sender.hasPermission("alpharedgreen.admin")) return noPermission(sender);
            reloadConfig(); sender.sendMessage(color("&aКонфигурация перезагружена.")); return true;
        }
        if (sub.equals("join") && sender instanceof Player p) {
            if (!p.hasPermission("alpharedgreen.play")) return noPermission(sender);
            if (!gameEngine.join(p)) p.sendMessage(color("&cНабор закрыт или достигнут лимит игроков."));
            return true;
        }
        if (sub.equals("leave") && sender instanceof Player p) {
            gameEngine.leave(p);
            Location lobby = arenaManager.getLocation("lobby");
            if (lobby != null) p.teleport(lobby);
            p.setGameMode(org.bukkit.GameMode.ADVENTURE);
            return true;
        }
        if (sub.startsWith("set") && sender instanceof Player p) {
            if (!sender.hasPermission("alpharedgreen.admin")) return noPermission(sender);
            String key = switch (sub) {
                case "setstart" -> "start"; case "setfinish" -> "finish"; case "setdoll" -> "doll";
                case "setwatchroom" -> "spectator-room"; case "setlobby" -> "lobby";
                case "sethouse1" -> "house-1"; case "sethouse2" -> "house-2"; case "sethouse3" -> "house-3";
                default -> null;
            };
            if (key == null) { sender.sendMessage(color("&cНеизвестная точка.")); return true; }
            arenaManager.setLocation(key, p.getLocation());
            sender.sendMessage(color("&aТочка " + key + " сохранена.")); return true;
        }
        if (sub.equals("start")) {
            if (!sender.hasPermission("alpharedgreen.admin")) return noPermission(sender);
            gameEngine.startGame(); sender.sendMessage(color("&aРаунд запущен.")); return true;
        }
        if (sub.equals("stop")) {
            if (!sender.hasPermission("alpharedgreen.admin")) return noPermission(sender);
            gameEngine.stop(); sender.sendMessage(color("&cИгра остановлена.")); return true;
        }
        sender.sendMessage(color("&cКоманда не распознана.")); return true;
    }

    public ArenaManager getArenaManager() { return arenaManager; }
    public boolean isParticipant(java.util.UUID id) { return gameEngine.isParticipant(id); }
    public boolean isEliminated(java.util.UUID id) { return gameEngine.isEliminated(id); }
    public boolean isRedLight() { return gameEngine.isRed(); }
    public boolean isProtectedArena(Location location) { return gameEngine.isProtectedWorld(location); }
    public void eliminate(Player p, String reason) { gameEngine.eliminate(p, reason); }
    public String color(String s) { return ChatColor.translateAlternateColorCodes('&', s); }
    private boolean noPermission(CommandSender s) { s.sendMessage(color("&cНедостаточно прав.")); return true; }
}