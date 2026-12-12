package ru.alphagrief.redgreen;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class AlphaRedGreenPlugin extends JavaPlugin {
    private ArenaManager arenaManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.arenaManager = new ArenaManager(this);
        getCommand("arg").setExecutor(this);
        getLogger().info("AlphaRedGreen 2.0 enabled. Configure locations with /arg setstart, /arg setfinish, etc.");
    }

    @Override
    public void onDisable() {
        if (arenaManager != null) arenaManager.shutdown();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(color("&6AlphaRedGreen &8» &7/arg join, leave, setstart, setfinish, setdoll, setwatchroom, start, stop, gui, reload"));
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("alpharedgreen.admin")) return noPermission(sender);
            reloadConfig();
            sender.sendMessage(color("&aКонфигурация перезагружена."));
            return true;
        }
        sender.sendMessage(color("&cЭта команда ещё не подключена в текущей сборке."));
        return true;
    }

    private boolean noPermission(CommandSender sender) {
        sender.sendMessage(color("&cНедостаточно прав."));
        return true;
    }

    private String color(String input) {
        return ChatColor.translateAlternateColorCodes('&', input);
    }
}