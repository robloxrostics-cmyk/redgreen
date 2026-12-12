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
    private final Set<UUID> eliminated = new HashSet<>();
    private final Map<UUID, GameMode> previousModes = new HashMap<>();
    private BukkitTask task;
    private int remaining, elapsed, lightTicks;
    private boolean running, red;

    public GameEngine(AlphaRedGreenPlugin plugin) { this.plugin = plugin; }

    public boolean join(Player p) {
        if (running || players.contains(p.getUniqueId())) return false;
        int max = plugin.getConfig().getInt("settings.max-players", 24);
        if (players.size() >= max) return false;
        previousModes.put(p.getUniqueId(), p.getGameMode());
        players.add(p.getUniqueId());
        int house = (players.size() - 1) % 3 + 1;
        Location spawn = plugin.getArenaManager().getLocation("house-" + house);
        if (spawn != null) p.teleport(spawn);
        p.setGameMode(GameMode.ADVENTURE);
        p.sendMessage(plugin.color("&aТы записан в игру! Домик №" + house));
        updateBoards();
        if (players.size() >= plugin.getConfig().getInt("settings.min-players", 2) && task == null
                && plugin.getConfig().getBoolean("settings.auto-start", true)) startRecruitment();
        return true;
    }

    public void leave(Player p) {
        UUID id = p.getUniqueId();
        if (!players.remove(id)) return;
        finishers.remove(id);
        eliminated.remove(id);
        clearBoard(p);
        restoreMode(p);
        Location lobby = plugin.getArenaManager().getLocation("lobby");
        if (lobby != null) p.teleport(lobby);
        if (!running && players.size() < plugin.getConfig().getInt("settings.min-players", 2)) cancelTask();
        updateBoards();
        checkGameEmpty();
    }

    public void handleQuit(UUID id) {
        players.remove(id);
        finishers.remove(id);
        eliminated.remove(id);
        previousModes.remove(id);
        if (!running && players.size() < plugin.getConfig().getInt("settings.min-players", 2)) cancelTask();
        updateBoards();
        checkGameEmpty();
    }

    private void checkGameEmpty() {
        if (running && players.isEmpty()) endGame();
    }

    public void startRecruitment() {
        if (running || task != null || players.size() < plugin.getConfig().getInt("settings.min-players", 2)) return;
        remaining = Math.max(5, plugin.getConfig().getInt("timers.recruitment-seconds", 180));
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (players.size() < plugin.getConfig().getInt("settings.min-players", 2)) { cancelTask(); return; }
            for (UUID id : players) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) {
                    p.sendTitle(plugin.color("&6НАБОР ИГРОКОВ"), plugin.color("&fСтарт через &e" + format(remaining)), 0, 25, 5);
                }
            }
            updateBoards();
            if (--remaining <= 0) { cancelTask(); startGame(); }
        }, 0L, 20L);
    }

    public boolean startGame() {
        if (running || players.size() < plugin.getConfig().getInt("settings.min-players", 2)) return false;
        Location start = plugin.getArenaManager().getLocation("start");
        Location finish = plugin.getArenaManager().getLocation("finish");
        if (start == null || finish == null) {
            for (UUID id : players) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) p.sendMessage(plugin.color("&cАдминистратор не установил старт и финиш."));
            }
            return false;
        }
        running = true;
        elapsed = 0;
        remaining = Math.max(10, plugin.getConfig().getInt("timers.game-seconds", 120));
        finishers.clear();
        eliminated.clear();
        red = false;
        for (UUID id : players) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.setGameMode(GameMode.ADVENTURE);
                p.teleport(start);
                p.sendTitle(plugin.color("&aИГРА НАЧАЛАСЬ"), plugin.color("&fДоберись до финиша!"), 5, 50, 10);
            }
        }
        nextLight();
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            elapsed++;
            remaining--;
            if (remaining <= 0 || finishers.size() + eliminated.size() >= players.size()) { endGame(); return; }
            if (--lightTicks <= 0) nextLight();
            checkFinishers();
            updateBoards();
        }, 20L, 20L);
        return true;
    }

    private void nextLight() {
        red = !red;
        int stage = elapsed < 30 ? 0 : elapsed < 70 ? 1 : 2;
        String path = "difficulty.stages." + stage + ".";
        int min = plugin.getConfig().getInt(red ? "timers.red-min-seconds" : "timers.green-min-seconds", red ? 4 : 5);
        int max = plugin.getConfig().getInt(red ? "timers.red-max-seconds" : "timers.green-max-seconds", red ? 8 : 12);
        min = plugin.getConfig().getInt(path + "light-min-seconds", min);
        max = plugin.getConfig().getInt(path + "light-max-seconds", max);
        if (max < min) max = min;
        lightTicks = Math.max(2, min + new Random().nextInt(max - min + 1));
        for (UUID id : players) {
            if (finishers.contains(id) || eliminated.contains(id)) continue;
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            String key = red ? "red" : "green";
            p.sendTitle(plugin.color(red ? "&cКРАСНЫЙ СВЕТ" : "&aЗЕЛЁНЫЙ СВЕТ"),
                plugin.color(red ? "&fНе двигайся!" : "&fБеги к финишу!"), 0, lightTicks * 20, 0);
            p.playSound(p.getLocation(), red ? Sound.BLOCK_NOTE_BLOCK_BELL : Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1f);
            if (plugin.getConfig().getBoolean("sounds.enabled", false)) {
                String custom = plugin.getConfig().getString("sounds." + key);
                if (custom != null && !custom.isBlank() && !custom.contains(":")) {
                    try { p.playSound(p.getLocation(), custom, 1f, 1f); } catch (IllegalArgumentException ignored) {}
                }
            }
        }
    }

    private void checkFinishers() {
        Location finish = plugin.getArenaManager().getLocation("finish");
        if (finish == null) return;
        double radius = Math.max(1.0, plugin.getConfig().getDouble("locations.finish-radius", 5.0));
        for (UUID id : players) {
            if (finishers.contains(id) || eliminated.contains(id)) continue;
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.getWorld().equals(finish.getWorld()) && p.getLocation().distanceSquared(finish) <= radius * radius) {
                finishers.add(id);
                int place = finishers.size();
                p.sendTitle(plugin.color("&6ФИНИШ!"), plugin.color("&fТвоё место: &e" + place), 5, 50, 10);
                reward(p, place);
                p.setGameMode(GameMode.SPECTATOR);
                Location room = plugin.getArenaManager().getLocation("spectator-room");
                if (room != null) p.teleport(room);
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
        UUID id = p.getUniqueId();
        if (!players.contains(id) || finishers.contains(id) || eliminated.contains(id)) return;
        eliminated.add(id);
        Location room = plugin.getArenaManager().getLocation("spectator-room");
        p.setGameMode(GameMode.SPECTATOR);
        if (room != null) p.teleport(room);
        p.sendMessage(plugin.color("&cТы выбыл: " + reason));
        updateBoards();
    }

    private void endGame() {
        cancelTask();
        running = false;
        for (UUID id : new HashSet<>(players)) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            if (!finishers.contains(id) && !eliminated.contains(id)) p.sendMessage(plugin.color("&cВремя вышло! Раунд завершён."));
            Location lobby = plugin.getArenaManager().getLocation("lobby");
            if (lobby != null) p.teleport(lobby);
            restoreMode(p);
            clearBoard(p);
        }
        players.clear();
        finishers.clear();
        eliminated.clear();
        previousModes.clear();
    }

    private void restoreMode(Player p) {
        GameMode old = previousModes.remove(p.getUniqueId());
        p.setGameMode(old == null ? GameMode.ADVENTURE : old);
    }

    public void stop() {
        if (running) { endGame(); return; }
        cancelTask();
        for (UUID id : new HashSet<>(players)) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                Location lobby = plugin.getArenaManager().getLocation("lobby");
                if (lobby != null) p.teleport(lobby);
                restoreMode(p);
                clearBoard(p);
            }
        }
        players.clear(); finishers.clear(); eliminated.clear(); previousModes.clear();
    }

    public boolean isParticipant(UUID id) { return players.contains(id) && !finishers.contains(id) && !eliminated.contains(id); }
    public boolean isEliminated(UUID id) { return players.contains(id) && (eliminated.contains(id) || finishers.contains(id)); }
    public boolean isRed() { return running && red; }
    public boolean isRunning() { return running; }
    public boolean isProtectedWorld(Location location) { return false; }

    private void updateBoards() {
        if (!plugin.getConfig().getBoolean("scoreboard.enabled", true)) return;
        for (UUID id : players) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
            Objective obj = board.registerNewObjective("arg", Criteria.DUMMY, plugin.color(plugin.getConfig().getString("scoreboard.title", "&6&lALPHAGRIEF")));
            obj.setDisplaySlot(DisplaySlot.SIDEBAR);
            int score = 5;
            obj.getScore(plugin.color("&7Игроков: &f" + players.size())).setScore(score--);
            obj.getScore(plugin.color("&7Статус: " + (!running ? "&eНабор" : red ? "&cКрасный" : "&aЗелёный"))).setScore(score--);
            obj.getScore(plugin.color("&7Время: &f" + format(remaining))).setScore(score--);
            obj.getScore(plugin.color("&7Финиш: &f" + finishers.size())).setScore(score--);
            obj.getScore(plugin.color("&7Выбыло: &f" + eliminated.size())).setScore(score);
            p.setScoreboard(board);
        }
    }

    private void clearBoard(Player p) { p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard()); }
    private String format(int sec) { return String.format("%02d:%02d", Math.max(0, sec)/60, Math.max(0, sec)%60); }
    private void cancelTask() { if (task != null) { task.cancel(); task = null; } }
}