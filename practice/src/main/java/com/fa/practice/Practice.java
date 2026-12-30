package com.fa.practice;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;

public class Practice extends JavaPlugin {
    static final String MENU = ChatColor.DARK_GREEN + "FA Practice";
    final Map<String, Arena> arenas = new LinkedHashMap<String, Arena>();
    final Map<UUID, Match> matches = new HashMap<UUID, Match>();
    final Map<Kit, UUID> queue = new HashMap<Kit, UUID>();
    private final Map<UUID, Challenge> challenges = new HashMap<UUID, Challenge>();
    private Location lobby;
    private YamlConfiguration stats;
    private File statsFile;

    private static class Challenge {
        UUID from;
        Kit kit;
        long time;
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        lobby = read(getConfig().getString("lobby"));
        ConfigurationSection section = getConfig().getConfigurationSection("arenas");
        if (section != null) {
            for (String name : section.getKeys(false)) {
                Arena a = new Arena(name, section.getString(name + ".type", "normal"));
                a.first = read(section.getString(name + ".pos1"));
                a.second = read(section.getString(name + ".pos2"));
                arenas.put(name, a);
            }
        }
        statsFile = new File(getDataFolder(), "stats.yml");
        stats = YamlConfiguration.loadConfiguration(statsFile);
        getServer().getPluginManager().registerEvents(new Events(this), this);
    }

    @Override
    public void onDisable() {
        for (Match m : new ArrayList<Match>(matches.values())) cleanArena(m);
    }

    static void msg(CommandSender to, String text) {
        to.sendMessage(ChatColor.GREEN + "FA " + ChatColor.GRAY + "» " + ChatColor.WHITE + text);
    }

    private static String write(Location l) {
        return l.getWorld().getName() + "," + l.getX() + "," + l.getY() + "," + l.getZ() + "," + l.getYaw() + "," + l.getPitch();
    }

    private static Location read(String s) {
        if (s == null) return null;
        String[] p = s.split(",");
        if (Bukkit.getWorld(p[0]) == null) return null;
        return new Location(Bukkit.getWorld(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2]),
                Double.parseDouble(p[3]), Float.parseFloat(p[4]), Float.parseFloat(p[5]));
    }

    private static ItemStack named(Material material, String name) {
        ItemStack s = new ItemStack(material);
        ItemMeta meta = s.getItemMeta();
        meta.setDisplayName(name);
        s.setItemMeta(meta);
        return s;
    }

    void reset(Player p) {
        p.setGameMode(GameMode.SURVIVAL);
        p.closeInventory();
        p.setItemOnCursor(null);
        p.getInventory().clear();
        p.getInventory().setArmorContents(new ItemStack[4]);
        for (PotionEffect e : p.getActivePotionEffects()) p.removePotionEffect(e.getType());
        p.setHealth(p.getMaxHealth());
        p.setFoodLevel(20);
        p.setSaturation(10f);
        p.setFireTicks(0);
        p.setFallDistance(0);
        p.setLevel(0);
        p.setExp(0);
    }

    void toLobby(Player p) {
        reset(p);
        if (lobby != null) p.teleport(lobby);
        p.getInventory().setItem(0, named(Material.DIAMOND_SWORD, ChatColor.GREEN + "Play (right click)"));
        p.updateInventory();
    }

    void openMenu(Player p) {
        Inventory inv = Bukkit.createInventory(null, 9, MENU);
        int slot = 1;
        for (Kit k : Kit.values()) {
            inv.setItem(slot, named(k.icon, ChatColor.GREEN + k.title + ChatColor.GRAY + (queue.containsKey(k) ? " (1 waiting)" : "")));
            slot += 2;
        }
        p.openInventory(inv);
    }

    void leaveQueue(Player p) {
        queue.values().remove(p.getUniqueId());
    }

    void joinQueue(Player p, Kit kit) {
        if (matches.containsKey(p.getUniqueId())) return;
        leaveQueue(p);
        UUID waiting = queue.get(kit);
        Player other = waiting == null ? null : Bukkit.getPlayer(waiting);
        if (other == null) {
            queue.put(kit, p.getUniqueId());
            msg(p, "Waiting for an opponent in " + kit.title + ". /leave to cancel.");
        } else if (start(other, p, kit, true)) {
            queue.remove(kit);
        }
    }

    boolean start(Player a, Player b, Kit kit, boolean ranked) {
        Arena arena = null;
        for (Arena x : arenas.values()) {
            if (!x.busy && x.ready() && x.type.equals(kit.arenaType)) {
                arena = x;
                break;
            }
        }
        if (arena == null) {
            msg(a, "No free " + kit.arenaType + " arena right now.");
            msg(b, "No free " + kit.arenaType + " arena right now.");
            return false;
        }
        leaveQueue(a);
        leaveQueue(b);
        final Match m = new Match(a, b, kit, arena, ranked);
        arena.busy = true;
        matches.put(a.getUniqueId(), m);
        matches.put(b.getUniqueId(), m);
        reset(a);
        reset(b);
        a.teleport(arena.first);
        b.teleport(arena.second);
        kit.give(a);
        kit.give(b);
        new BukkitRunnable() {
            @Override
            public void run() {
                if (m.over) {
                    cancel();
                    return;
                }
                String text = m.countdown > 0 ? "Starting in " + m.countdown : "Fight!";
                msg(m.a, text);
                msg(m.b, text);
                if (m.countdown-- <= 0) cancel();
            }
        }.runTaskTimer(this, 0L, 20L);
        return true;
    }

    private void cleanArena(Match m) {
        for (Block b : m.placed) b.setType(Material.AIR);
        for (Entity e : m.drops) e.remove();
        m.arena.busy = false;
    }

    void end(final Match m, final Player loser) {
        if (m.over) return;
        m.over = true;
        final Player winner = m.other(loser);
        matches.remove(m.a.getUniqueId());
        matches.remove(m.b.getUniqueId());
        String result = winner.getName() + " beat " + loser.getName() + " in " + m.kit.title;
        if (m.ranked) result += " (+" + rate(winner, loser, m.kit) + " ELO)";
        msg(m.a, result);
        msg(m.b, result);
        // Run on the next tick so we never teleport from inside a damage event.
        getServer().getScheduler().runTask(this, new Runnable() {
            @Override
            public void run() {
                cleanArena(m);
                if (winner.isOnline()) toLobby(winner);
                if (loser.isOnline()) toLobby(loser);
            }
        });
    }

    private int elo(UUID id, Kit kit) {
        return stats.getInt(id + "." + kit.name(), 1000);
    }

    private int rate(Player winner, Player loser, Kit kit) {
        int w = elo(winner.getUniqueId(), kit);
        int l = elo(loser.getUniqueId(), kit);
        int change = (int) Math.round(32 * (1 - 1 / (1 + Math.pow(10, (l - w) / 400.0))));
        stats.set(winner.getUniqueId() + "." + kit.name(), w + change);
        stats.set(loser.getUniqueId() + "." + kit.name(), l - change);
        try {
            stats.save(statsFile);
        } catch (IOException e) {
            getLogger().warning("Could not save stats: " + e.getMessage());
        }
        return change;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Players only.");
            return true;
        }
        Player p = (Player) sender;
        String name = command.getName().toLowerCase();
        Match m = matches.get(p.getUniqueId());
        if (name.equals("practice")) {
            if (m == null) openMenu(p);
        } else if (name.equals("leave")) {
            if (m != null) end(m, p);
            else {
                leaveQueue(p);
                toLobby(p);
            }
        } else if (name.equals("elo")) {
            for (Kit k : Kit.values()) msg(p, k.title + ": " + elo(p.getUniqueId(), k));
        } else if (name.equals("duel")) {
            Player other = args.length == 2 ? Bukkit.getPlayer(args[0]) : null;
            Kit kit = args.length == 2 ? Kit.find(args[1]) : null;
            if (other == null || kit == null || other.equals(p)) {
                msg(p, "/duel <player> <NoDebuff|BuildUHC|Sumo|Boxing>");
                return true;
            }
            Challenge c = new Challenge();
            c.from = p.getUniqueId();
            c.kit = kit;
            c.time = System.currentTimeMillis();
            challenges.put(other.getUniqueId(), c);
            msg(p, "Duel request sent.");
            msg(other, p.getName() + " challenged you to " + kit.title + ". Type /accept (30s).");
        } else if (name.equals("accept")) {
            Challenge c = challenges.remove(p.getUniqueId());
            Player from = c == null ? null : Bukkit.getPlayer(c.from);
            if (from == null || System.currentTimeMillis() - c.time > 30000 || m != null || matches.containsKey(from.getUniqueId())) {
                msg(p, "No duel to accept.");
                return true;
            }
            start(from, p, c.kit, false);
        } else if (name.equals("setlobby")) {
            lobby = p.getLocation();
            getConfig().set("lobby", write(lobby));
            saveConfig();
            msg(p, "Lobby saved.");
        } else if (name.equals("arena")) {
            arenaCommand(p, args);
        }
        return true;
    }

    private void arenaCommand(Player p, String[] args) {
        String action = args.length > 0 ? args[0].toLowerCase() : "";
        if (action.equals("list")) {
            for (Arena a : arenas.values()) msg(p, a.name + " [" + a.type + "] " + (a.ready() ? "ready" : "needs positions"));
            return;
        }
        if (action.equals("create") && args.length == 3) {
            String type = args[2].toLowerCase();
            List<String> types = java.util.Arrays.asList("normal", "build", "sumo");
            if (!types.contains(type) || arenas.containsKey(args[1]) || !args[1].matches("[A-Za-z0-9_]+")) {
                msg(p, "Use a new name (letters, numbers) and a type: normal, build, sumo.");
                return;
            }
            arenas.put(args[1], new Arena(args[1], type));
            getConfig().set("arenas." + args[1] + ".type", type);
            saveConfig();
            msg(p, "Arena created. Now use /arena pos1 and /arena pos2.");
            return;
        }
        Arena a = args.length == 2 ? arenas.get(args[1]) : null;
        if (a != null && !a.busy && (action.equals("pos1") || action.equals("pos2"))) {
            if (action.equals("pos1")) a.first = p.getLocation();
            else a.second = p.getLocation();
            getConfig().set("arenas." + a.name + "." + action, write(p.getLocation()));
            saveConfig();
            msg(p, action + " saved for " + a.name);
            return;
        }
        msg(p, "/arena create <name> <normal|build|sumo>, pos1 <name>, pos2 <name>, list");
    }
}
