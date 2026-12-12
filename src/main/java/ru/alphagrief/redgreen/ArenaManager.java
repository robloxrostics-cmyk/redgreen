package ru.alphagrief.redgreen;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class ArenaManager {
    private final JavaPlugin plugin;

    public ArenaManager(JavaPlugin plugin) { this.plugin = plugin; }

    public void setLocation(String key, Location location) {
        String path = "locations." + key;
        plugin.getConfig().set(path + ".world", location.getWorld().getName());
        plugin.getConfig().set(path + ".x", location.getX());
        plugin.getConfig().set(path + ".y", location.getY());
        plugin.getConfig().set(path + ".z", location.getZ());
        plugin.getConfig().set(path + ".yaw", location.getYaw());
        plugin.getConfig().set(path + ".pitch", location.getPitch());
        plugin.saveConfig();
    }

    public Location getLocation(String key) {
        String path = "locations." + key;
        String worldName = plugin.getConfig().getString(path + ".world");
        World world = worldName == null ? null : plugin.getServer().getWorld(worldName);
        if (world == null) return null;
        return new Location(world, plugin.getConfig().getDouble(path + ".x"),
            plugin.getConfig().getDouble(path + ".y"), plugin.getConfig().getDouble(path + ".z"),
            (float) plugin.getConfig().getDouble(path + ".yaw"),
            (float) plugin.getConfig().getDouble(path + ".pitch"));
    }

    public void setRegion(String key, Location pos1, Location pos2) {
        if (pos1 == null || pos2 == null || pos1.getWorld() == null || !pos1.getWorld().equals(pos2.getWorld())) {
            throw new IllegalArgumentException("Обе точки должны быть в одном мире.");
        }
        String path = "regions." + key;
        plugin.getConfig().set(path + ".world", pos1.getWorld().getName());
        savePoint(path + ".pos1", pos1);
        savePoint(path + ".pos2", pos2);
        plugin.saveConfig();
    }

    private void savePoint(String path, Location location) {
        plugin.getConfig().set(path + ".x", location.getBlockX());
        plugin.getConfig().set(path + ".y", location.getBlockY());
        plugin.getConfig().set(path + ".z", location.getBlockZ());
    }

    public boolean isInsideRegion(String key, Location location) {
        if (location == null || location.getWorld() == null) return false;
        String path = "regions." + key;
        String worldName = plugin.getConfig().getString(path + ".world");
        if (worldName == null || !location.getWorld().getName().equals(worldName)) return false;
        int x1 = plugin.getConfig().getInt(path + ".pos1.x");
        int y1 = plugin.getConfig().getInt(path + ".pos1.y");
        int z1 = plugin.getConfig().getInt(path + ".pos1.z");
        int x2 = plugin.getConfig().getInt(path + ".pos2.x");
        int y2 = plugin.getConfig().getInt(path + ".pos2.y");
        int z2 = plugin.getConfig().getInt(path + ".pos2.z");
        if (!plugin.getConfig().contains(path + ".pos1.x") || !plugin.getConfig().contains(path + ".pos2.x")) return false;
        return location.getBlockX() >= Math.min(x1, x2) && location.getBlockX() <= Math.max(x1, x2)
            && location.getBlockY() >= Math.min(y1, y2) && location.getBlockY() <= Math.max(y1, y2)
            && location.getBlockZ() >= Math.min(z1, z2) && location.getBlockZ() <= Math.max(z1, z2);
    }

    public Location getRegionCenter(String key) {
        String path = "regions." + key;
        String worldName = plugin.getConfig().getString(path + ".world");
        World world = worldName == null ? null : plugin.getServer().getWorld(worldName);
        if (world == null || !plugin.getConfig().contains(path + ".pos1.x") || !plugin.getConfig().contains(path + ".pos2.x")) return null;
        double x = (plugin.getConfig().getDouble(path + ".pos1.x") + plugin.getConfig().getDouble(path + ".pos2.x")) / 2.0 + 0.5;
        double y = Math.min(plugin.getConfig().getInt(path + ".pos1.y"), plugin.getConfig().getInt(path + ".pos2.y"));
        double z = (plugin.getConfig().getDouble(path + ".pos1.z") + plugin.getConfig().getDouble(path + ".pos2.z")) / 2.0 + 0.5;
        return new Location(world, x, y, z);
    }

    public void shutdown() { plugin.saveConfig(); }
}