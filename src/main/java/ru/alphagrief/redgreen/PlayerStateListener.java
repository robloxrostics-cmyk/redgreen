package ru.alphagrief.redgreen;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class PlayerStateListener implements Listener {
    private final AlphaRedGreenPlugin plugin;

    public PlayerStateListener(AlphaRedGreenPlugin plugin) { this.plugin = plugin; }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null) return;
        Player player = event.getPlayer();
        if (!plugin.isParticipant(player.getUniqueId()) || !plugin.isRedLight()) return;
        Location from = event.getFrom();
        Location to = event.getTo();
        boolean moved = from.getWorld() != to.getWorld()
            || from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ();
        if (!moved) return;
        event.setTo(from);
        plugin.eliminate(player, "движение на красный свет");
    }

    @EventHandler(ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!plugin.isEliminated(event.getPlayer().getUniqueId())) return;
        String raw = event.getMessage();
        String command = raw.length() > 1 ? raw.substring(1).split(" ")[0].toLowerCase() : "";
        if (command.equals("arg") || command.equals("msg") || command.equals("tell") || command.equals("r")) return;
        event.setCancelled(true);
        event.getPlayer().sendMessage(plugin.color("&cВы выбыли! Дождитесь окончания раунда."));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.handleQuit(event.getPlayer().getUniqueId());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (plugin.isProtectedArena(event.getBlock().getLocation())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (plugin.isProtectedArena(event.getBlock().getLocation())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (plugin.isEliminated(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }
}