package ru.alphagrief.redgreen;

import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class ArenaManager {
    private final JavaPlugin plugin;

    public ArenaManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void setLocation(String key, Location location) {
        FileConfiguration config = plugin.getConfig();
        String path = "locations." + key;
        config.set(path + ".world", location.getWorld().getName());
        config.set(path + ".x", location.getX());
        config.set(path + ".y", location.getY());
        config.set(path + ".z", location.getZ());
        config.set(path + ".yaw", location.getYaw());
        config.set(path + ".pitch", location.getPitch());
        plugin.saveConfig();
    }

    public Location getLocation(String key) {
        String path = "locations." + key;
        String worldName = plugin.getConfig().getString(path + ".world");
        if (worldName == null || plugin.getServer().getWorld(worldName) == null) return null;
        return new Location(
            plugin.getServer().getWorld(worldName),
            plugin.getConfig().getDouble(path + ".x"),
            plugin.getConfig().getDouble(path + ".y"),
            plugin.getConfig().getDouble(path + ".z"),
            (float) plugin.getConfig().getDouble(path + ".yaw"),
            (float) plugin.getConfig().getDouble(path + ".pitch")
        );
    }

    public void shutdown() {
        plugin.saveConfig();
    }
}