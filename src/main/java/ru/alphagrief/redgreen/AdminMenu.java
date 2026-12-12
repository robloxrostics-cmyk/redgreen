package ru.alphagrief.redgreen;

import java.util.Arrays;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class AdminMenu implements Listener {
    private static final String TITLE = "§6§lAlphaRedGreen §8» §0Управление";
    private final AlphaRedGreenPlugin plugin;

    public AdminMenu(AlphaRedGreenPlugin plugin) { this.plugin = plugin; }

    public void open(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);
        inv.setItem(10, item(Material.LIME_DYE, "§aЗапустить игру", "§7Начать раунд вручную"));
        inv.setItem(12, item(Material.BARRIER, "§cОстановить игру", "§7Завершить текущий раунд"));
        inv.setItem(14, item(Material.CLOCK, "§eПерезагрузить конфиг", "§7Применить настройки"));
        inv.setItem(16, item(Material.PAPER, "§bПроверить точки", "§7Показать сохранённые координаты"));
        inv.setItem(18, item(Material.RED_BED, "§cУстановить старт", "§7Сохранить текущую позицию"));
        inv.setItem(19, item(Material.GOLD_BLOCK, "§6Установить финиш", "§7Сохранить текущую позицию"));
        inv.setItem(20, item(Material.WHITE_BED, "§fУстановить лобби", "§7Сохранить текущую позицию"));
        inv.setItem(21, item(Material.OAK_DOOR, "§eДомик №1", "§7Сохранить текущую позицию"));
        inv.setItem(22, item(Material.SPRUCE_DOOR, "§eДомик №2", "§7Сохранить текущую позицию"));
        inv.setItem(23, item(Material.BIRCH_DOOR, "§eДомик №3", "§7Сохранить текущую позицию"));
        inv.setItem(24, item(Material.ARMOR_STAND, "§dКомната наблюдателей", "§7Сохранить текущую позицию"));
        inv.setItem(25, item(Material.CLOCK, "§dПозиция куклы", "§7Сохранить текущую позицию"));
        player.openInventory(inv);
    }

    private ItemStack item(Material material, String name, String lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(Arrays.asList(lore));
        stack.setItemMeta(meta);
        return stack;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || !player.hasPermission("alpharedgreen.admin")) return;
        switch (event.getRawSlot()) {
            case 10 -> player.performCommand("arg start");
            case 12 -> player.performCommand("arg stop");
            case 14 -> player.performCommand("arg reload");
            case 16 -> {
                for (String key : new String[]{"start","finish","lobby","house-1","house-2","house-3","spectator-room","doll"}) {
                    player.sendMessage(plugin.color("&6" + key + " &8» &7" + (plugin.getArenaManager().getLocation(key) == null ? "не задано" : plugin.getArenaManager().getLocation(key).getBlockX()+", "+plugin.getArenaManager().getLocation(key).getBlockY()+", "+plugin.getArenaManager().getLocation(key).getBlockZ())));
                }
                player.closeInventory();
            }
            case 18 -> player.performCommand("arg setstart");
            case 19 -> player.performCommand("arg setfinish");
            case 20 -> player.performCommand("arg setlobby");
            case 21 -> player.performCommand("arg sethouse1");
            case 22 -> player.performCommand("arg sethouse2");
            case 23 -> player.performCommand("arg sethouse3");
            case 24 -> player.performCommand("arg setwatchroom");
            case 25 -> player.performCommand("arg setdoll");
            default -> { return; }
        }
        if (event.getRawSlot() != 16) player.closeInventory();
    }
}