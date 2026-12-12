package ru.alphagrief.redgreen;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class AlphaRedGreenPlugin extends JavaPlugin {
    private final Set<UUID> participants = new HashSet<>();
    private final Set<UUID> eliminated = new HashSet<>();
    private ArenaManager arenaManager;
    private boolean redLight;
    private boolean gameRunning;

    @Override public void onEnable() {
        saveDefaultConfig();
        arenaManager = new ArenaManager(this);
        getServer().getPluginManager().registerEvents(new PlayerStateListener(this), this);
        getCommand("arg").setExecutor(this);
        getLogger().info("AlphaRedGreen 2.0 foundation enabled.");
    }
    @Override public void onDisable() { if (arenaManager != null) arenaManager.shutdown(); }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(color("&6AlphaRedGreen &8» &7join, leave, setstart, setfinish, setdoll, setwatchroom, setlobby, sethouse1-3, start, stop, gui, reload"));
            return true;
        }
        String sub = args[0].toLowerCase();
        if (sub.equals("reload")) {
            if (!sender.hasPermission("alpharedgreen.admin")) return noPermission(sender);
            reloadConfig(); sender.sendMessage(color("&aКонфигурация перезагружена.")); return true;
        }
        if (sub.equals("join") && sender instanceof Player p) {
            if (!p.hasPermission("alpharedgreen.play")) return noPermission(sender);
            participants.add(p.getUniqueId()); eliminated.remove(p.getUniqueId());
            sender.sendMessage(color("&aВы добавлены в список участников. Автоматический игровой цикл ещё не подключён."));
            return true;
        }
        if (sub.equals("leave") && sender instanceof Player p) {
            participants.remove(p.getUniqueId()); eliminated.remove(p.getUniqueId());
            sender.sendMessage(color("&eВы вышли из списка участников.")); return true;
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
        if (sub.equals("start") || sub.equals("stop") || sub.equals("gui")) {
            if (!sender.hasPermission("alpharedgreen.admin")) return noPermission(sender);
            sender.sendMessage(color("&eЭта функция ещё не реализована.")); return true;
        }
        sender.sendMessage(color("&cКоманда не распознана.")); return true;
    }

    public boolean isParticipant(UUID id) { return participants.contains(id) && !eliminated.contains(id); }
    public boolean isEliminated(UUID id) { return eliminated.contains(id); }
    public boolean isRedLight() { return gameRunning && redLight; }
    public boolean isProtectedArena(Location location) { return false; }
    public void eliminate(Player p, String reason) {
        if (!participants.contains(p.getUniqueId()) || !eliminated.add(p.getUniqueId())) return;
        Location room = arenaManager.getLocation("spectator-room");
        if (room != null) { p.teleport(room); p.setGameMode(org.bukkit.GameMode.SPECTATOR); }
        p.sendMessage(color("&cВы выбыли: " + reason + "."));
    }
    public String color(String s) { return ChatColor.translateAlternateColorCodes('&', s); }
    private boolean noPermission(CommandSender s) { s.sendMessage(color("&cНедостаточно прав.")); return true; }
}