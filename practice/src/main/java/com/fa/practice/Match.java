package com.fa.practice;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class Match {
    public final Player a;
    public final Player b;
    public final Kit kit;
    public final Arena arena;
    public final boolean ranked;
    public int countdown = 5;
    public boolean over;
    public final Set<Block> placed = new HashSet<Block>();
    public final Set<Entity> drops = new HashSet<Entity>();
    public final Map<UUID, Integer> hits = new HashMap<UUID, Integer>();

    public Match(Player a, Player b, Kit kit, Arena arena, boolean ranked) {
        this.a = a;
        this.b = b;
        this.kit = kit;
        this.arena = arena;
        this.ranked = ranked;
    }

    public Player other(Player p) {
        return p.equals(a) ? b : a;
    }
}
