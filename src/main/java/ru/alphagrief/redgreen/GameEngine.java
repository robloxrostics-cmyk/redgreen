package ru.alphagrief.redgreen;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.*;

public final class GameEngine {
    private final AlphaRedGreenPlugin plugin;
    private final LinkedHashSet<UUID> players = new LinkedHashSet<>();
    private final LinkedHashSet<UUID> finishers = new LinkedHashSet<>();
    private BukkitTask task;
    private int remaining;
    private int elapsed;
    private boolean running;
    private boolean red;
    private int lightTicks;

    public GameEngine(AlphaRedGreenPlugin plugin) { this.plugin = plugin; }

    public boolean join(Player p) {
        if (running) return false;
        int max = plugin.getConfig().getInt("settings.max-players", 24);
        if (players.size() >= max) return false;
        players.add(p.getUniqueId());
        int house = (players.size() - 1) % 3 + 1;
        Location spawn = plugin.getArenaManager().getLocation("house-" + house);
        if (spawn != null) p.teleport(spawn);
        p.sendMessage(plugin.color("&aТы записан в игру! Домик №" + house));
        updateBoards();
        if (players.size() >= plugin.getConfig().getInt("settings.min-players", 2) && task == null) startRecruitment();
        return true;
    }

    public void leave(Player p) {
        players.remove(p.getUniqueId());
        finishers.remove(p.getUniqueId());
        clearBoard(p);
        updateBoards();
        if (!running && players.size() < plugin.getConfig().getInt("settings.min-players", 2)) cancelTask();
    }

    public void startRecruitment() {
        if (running || task != null) return;
        remaining = plugin.getConfig().getInt("timers.recruitment-seconds", 180);
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (players.size() < plugin.getConfig().getInt("settings.min-players", 2)) { cancelTask(); return; }
            for (UUID id : players) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) {
                    p.sendTitle(plugin.color("&6НАБОР ИГРОКОВ"), plugin.color("&fСтарт через &e" + format(remaining)), 0, 25, 5);
                    p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.6f, 1.2f);
                }
            }
            updateBoards();
            if (--remaining <= 0) { cancelTask(); startGame(); }
        }, 0L, 20L);
    }

    public void startGame() {
        if (running || players.isEmpty()) return;
        running = true;
        elapsed = 0;
        remaining = plugin.getConfig().getInt("timers.game-seconds", 120);
        finishers.clear();
        red = false;
        for (UUID id : players) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                Location start = plugin.getArenaManager().getLocation("start");
                if (start != null) p.teleport(start);
                p.sendTitle(plugin.color("&aИГРА НАЧАЛАСЬ"), plugin.color("&fДоберись до финиша за 2 минуты!"), 5, 50, 10);
            }
        }
        nextLight();
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            elapsed++;
            remaining--;
            if (remaining <= 0) { endGame(); return; }
            if (--lightTicks <= 0) nextLight();
            checkFinishers();
            updateBoards();
        }, 20L, 20L);
    }

    private void nextLight() {
        red = !red;
        int stage = elapsed < 30 ? 0 : elapsed < 70 ? 1 : 2;
        String path = "difficulty.stages." + stage + ".";
        int min = plugin.getConfig().getInt(red ? "timers.red-min-seconds" : "timers.green-min-seconds", red ? 4 : 5);
        int max = plugin.getConfig().getInt(red ? "timers.red-max-seconds" : "timers.green-max-seconds", red ? 8 : 12);
        min = plugin.getConfig().getInt(path + "light-min-seconds", min);
        max = plugin.getConfig().getInt(path + "light-max-seconds", max);
        lightTicks = Math.max(2, min + new Random().nextInt(Math.max(1, max - min + 1)));
        for (UUID id : players) {
            if (finishers.contains(id)) continue;
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            String key = red ? "red" : "green";
            p.sendTitle(plugin.color(red ? "&cКРАСНЫЙ СВЕТ" : "&aЗЕЛЁНЫЙ СВЕТ"),
                plugin.color(red ? "&fНе двигайся!" : "&fБеги к финишу!"), 0, lightTicks * 20, 0);
            p.playSound(p.getLocation(), key.equals("red") ? Sound.BLOCK_NOTE_BLOCK_BELL : Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1f);
            String custom = plugin.getConfig().getString("sounds." + key);
            if (custom != null && !custom.isBlank()) p.playSound(p.getLocation(), custom, 1f, 1f);
        }
    }

    private void checkFinishers() {
        Location finish = plugin.getArenaManager().getLocation("finish");
        if (finish == null) return;
        double radius = plugin.getConfig().getDouble("locations.finish-radius", 5.0);
        for (UUID id : players) {
            if (finishers.contains(id)) continue;
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.getWorld().equals(finish.getWorld()) && p.getLocation().distanceSquared(finish) <= radius * radius) {
                finishers.add(id);
                int place = finishers.size();
                p.sendTitle(plugin.color("&6ФИНИШ!"), plugin.color("&fТвоё место: &e" + place), 5, 50, 10);
                reward(p, place);
                p.teleport(plugin.getArenaManager().getLocation("spectator-room") == null ? finish : plugin.getArenaManager().getLocation("spectator-room"));
            }
        }
    }

    private void reward(Player p, int place) {
        if (!plugin.getConfig().getBoolean("rewards.enabled", true) || place > 3) return;
        for (String command : plugin.getConfig().getStringList("rewards.places." + place)) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("%player%", p.getName()));
        }
    }

    public void eliminate(Player p, String reason) {
        if (!players.contains(p.getUniqueId()) || finishers.contains(p.getUniqueId())) return;
        finishers.add(p.getUniqueId());
        Location room = plugin.getArenaManager().getLocation("spectator-room");
        if (room != null) p.teleport(room);
        p.setGameMode(GameMode.SPECTATOR);
        p.sendMessage(plugin.color("&cТы выбыл: " + reason));
    }

    private void endGame() {
        cancelTask();
        running = false;
        for (UUID id : players) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            if (!finishers.contains(id)) p.sendMessage(plugin.color("&cВремя вышло! Раунд завершён."));
            Location lobby = plugin.getArenaManager().getLocation("lobby");
            if (lobby != null) p.teleport(lobby);
            p.setGameMode(GameMode.ADVENTURE);
            clearBoard(p);
        }
        players.clear();
        finishers.clear();
    }

    public void stop() { if (running) endGame(); else { cancelTask(); players.clear(); } }
    public boolean isParticipant(UUID id) { return players.contains(id) && !finishers.contains(id); }
    public boolean isEliminated(UUID id) { return players.contains(id) && finishers.contains(id); }
    public boolean isRed() { return running && red; }
    public boolean isRunning() { return running; }
    public boolean isProtectedWorld(Location l) { return false; }

    private void updateBoards() {
        for (UUID id : players) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
            Objective obj = board.registerNewObjective("arg", Criteria.DUMMY, plugin.color("&6&lALPHAGRIEF"));
            obj.setDisplaySlot(DisplaySlot.SIDEBAR);
            int score = 8;
            obj.getScore(plugin.color("&7Игроков: &f" + players.size())).setScore(score--);
            obj.getScore(plugin.color("&7Статус: " + (running ? (red ? "&cКрасный" : "&aЗелёный") : "&eНабор"))).setScore(score--);
            obj.getScore(plugin.color("&7Время: &f" + format(remaining))).setScore(score--);
            obj.getScore(plugin.color("&7Раунд: &f" + (elapsed < 30 ? 1 : elapsed < 70 ? 2 : 3))).setScore(score--);
            obj.getScore(plugin.color("&7Финиш: &f" + finishers.size())).setScore(score);
            p.setScoreboard(board);
        }
    }
    private void clearBoard(Player p) { p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard()); }
    private String format(int sec) { return String.format("%02d:%02d", Math.max(0, sec)/60, Math.max(0, sec)%60); }
    private void cancelTask() { if (task != null) { task.cancel(); task = null; } }
}