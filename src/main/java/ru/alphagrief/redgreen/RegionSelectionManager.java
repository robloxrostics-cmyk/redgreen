package ru.alphagrief.redgreen;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class RegionSelectionManager implements Listener {
    private final AlphaRedGreenPlugin plugin;
    private final Map<UUID, Location> pos1 = new HashMap<>();
    private final Map<UUID, Location> pos2 = new HashMap<>();

    public RegionSelectionManager(AlphaRedGreenPlugin plugin) { this.plugin = plugin; }

    public void giveWand(Player player) {
        ItemStack axe = new ItemStack(Material.WOODEN_AXE);
        ItemMeta meta = axe.getItemMeta();
        meta.setDisplayName(plugin.color("&6AlphaRedGreen &8» &eВыделитель арены"));
        meta.setLore(java.util.List.of(
            plugin.color("&7ЛКМ по блоку — первая точка"),
            plugin.color("&7ПКМ по блоку — вторая точка"),
            plugin.color("&7Затем: &f/arg setstartregion &7или &f/arg setfinishregion")
        ));
        axe.setItemMeta(meta);
        player.getInventory().addItem(axe).values().forEach(item ->
            player.getWorld().dropItemNaturally(player.getLocation(), item));
        player.sendMessage(plugin.color("&aТопорик выдан! ЛКМ и ПКМ по блокам для выделения."));
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.HIGHEST)
    public void onWandUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getClickedBlock() == null) return;
        Player player = event.getPlayer();
        if (!player.hasPermission("alpharedgreen.admin")) return;
        ItemStack hand = event.getItem();
        if (hand == null || hand.getType() != Material.WOODEN_AXE) return;
        if (event.getAction() != Action.LEFT_CLICK_BLOCK && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (hand.hasItemMeta() && hand.getItemMeta().hasDisplayName()
                && !hand.getItemMeta().getDisplayName().equals(plugin.color("&6AlphaRedGreen &8» &eВыделитель арены"))) return;
        event.setCancelled(true);
        Location clicked = event.getClickedBlock().getLocation();
        if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
            pos1.put(player.getUniqueId(), clicked);
            player.sendMessage(plugin.color("&6AlphaRedGreen &8» &aТочка 1: &f" + coords(clicked)));
        } else {
            pos2.put(player.getUniqueId(), clicked);
            player.sendMessage(plugin.color("&6AlphaRedGreen &8» &aТочка 2: &f" + coords(clicked)));
        }
    }

    public boolean saveSelection(Player player, String regionKey, String pointKey) {
        Location a = pos1.get(player.getUniqueId());
        Location b = pos2.get(player.getUniqueId());
        if (a == null || b == null) {
            player.sendMessage(plugin.color("&cСначала выдели две точки топориком: ЛКМ и ПКМ."));
            return false;
        }
        if (!a.getWorld().equals(b.getWorld())) {
            player.sendMessage(plugin.color("&cТочки должны быть в одном мире."));
            return false;
        }
        plugin.getArenaManager().setRegion(regionKey, a, b);
        Location center = plugin.getArenaManager().getRegionCenter(regionKey);
        if (center != null) plugin.getArenaManager().setLocation(pointKey, center);
        player.sendMessage(plugin.color("&aОбласть " + regionKey + " сохранена."));
        return true;
    }

    private String coords(Location l) {
        return l.getWorld().getName() + " " + l.getBlockX() + " " + l.getBlockY() + " " + l.getBlockZ();
    }
}