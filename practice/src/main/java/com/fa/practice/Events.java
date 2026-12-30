package com.fa.practice;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

public class Events implements Listener {
    private final Practice plugin;
    private final Map<UUID, Long> pearls = new HashMap<UUID, Long>();

    public Events(Practice plugin) {
        this.plugin = plugin;
    }

    private Match match(Player p) {
        return plugin.matches.get(p.getUniqueId());
    }

    private static boolean builder(Player p) {
        return p.isOp() && p.getGameMode() == GameMode.CREATIVE;
    }

    private static boolean fighting(Match m) {
        return m != null && m.countdown < 0;
    }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        plugin.toLobby(e.getPlayer());
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        plugin.leaveQueue(p);
        Match m = match(p);
        if (m != null) plugin.end(m, p);
    }

    @EventHandler
    public void click(InventoryClickEvent e) {
        Player p = (Player) e.getWhoClicked();
        if (e.getView().getTopInventory().getTitle().equals(Practice.MENU)) {
            e.setCancelled(true);
            int slot = e.getRawSlot();
            if (slot >= 1 && slot <= 7 && slot % 2 == 1) {
                p.closeInventory();
                plugin.joinQueue(p, Kit.values()[slot / 2]);
            }
        } else if (match(p) == null && !builder(p)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void interact(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        Match m = match(p);
        boolean rightClick = e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK;
        if (m == null) {
            if (rightClick && p.getItemInHand().getType() == Material.DIAMOND_SWORD && !builder(p)) plugin.openMenu(p);
            return;
        }
        if (!fighting(m)) {
            e.setCancelled(true);
            p.updateInventory();
            return;
        }
        if (rightClick && p.getItemInHand().getType() == Material.ENDER_PEARL) {
            Long last = pearls.get(p.getUniqueId());
            long wait = last == null ? 0 : 15000 - (System.currentTimeMillis() - last);
            if (wait > 0) {
                e.setCancelled(true);
                p.updateInventory();
                Practice.msg(p, "Pearl cooldown: " + (wait / 1000 + 1) + "s");
            } else {
                pearls.put(p.getUniqueId(), System.currentTimeMillis());
            }
        }
    }

    @EventHandler
    public void teleport(PlayerTeleportEvent e) {
        // A pearl thrown just before a fight ended must not pull the player back.
        if (e.getCause() == PlayerTeleportEvent.TeleportCause.ENDER_PEARL && match(e.getPlayer()) == null) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void damage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player)) return;
        Player p = (Player) e.getEntity();
        Match m = match(p);
        if (!fighting(m)) {
            e.setCancelled(true);
            return;
        }
        Player attacker = null;
        if (e instanceof EntityDamageByEntityEvent) {
            Object source = ((EntityDamageByEntityEvent) e).getDamager();
            if (source instanceof Projectile) source = ((Projectile) source).getShooter();
            if (source instanceof Player) attacker = (Player) source;
            // Players outside this fight cannot interfere.
            if (attacker != null && match(attacker) != m) {
                e.setCancelled(true);
                return;
            }
        }
        if (e.getCause() == EntityDamageEvent.DamageCause.VOID) {
            e.setCancelled(true);
            plugin.end(m, p);
            return;
        }
        if (m.kit == Kit.SUMO) {
            e.setDamage(0);
            return;
        }
        if (m.kit == Kit.BOXING) {
            boolean counts = attacker != null && !attacker.equals(p) && p.getNoDamageTicks() <= p.getMaximumNoDamageTicks() / 2;
            e.setDamage(0);
            if (counts) {
                Integer old = m.hits.get(attacker.getUniqueId());
                int hits = old == null ? 1 : old + 1;
                m.hits.put(attacker.getUniqueId(), hits);
                attacker.setLevel(hits);
                if (hits >= 100) plugin.end(m, p);
            }
            return;
        }
        if (e.getFinalDamage() >= p.getHealth()) {
            e.setCancelled(true);
            plugin.end(m, p);
        }
    }

    @EventHandler
    public void move(PlayerMoveEvent e) {
        Match m = match(e.getPlayer());
        if (m == null) return;
        Location from = e.getFrom();
        Location to = e.getTo();
        if (m.countdown >= 0) {
            if (from.getX() != to.getX() || from.getZ() != to.getZ()) {
                Location back = from.clone();
                back.setYaw(to.getYaw());
                back.setPitch(to.getPitch());
                e.setTo(back);
            }
            return;
        }
        if (m.kit == Kit.SUMO) {
            Material here = to.getBlock().getType();
            boolean wet = here == Material.WATER || here == Material.STATIONARY_WATER;
            if (wet || to.getY() < Math.min(m.arena.first.getY(), m.arena.second.getY()) - 3) plugin.end(m, e.getPlayer());
        }
    }

    @EventHandler
    public void food(FoodLevelChangeEvent e) {
        Match m = match((Player) e.getEntity());
        if (m == null || m.kit == Kit.SUMO || m.kit == Kit.BOXING) e.setCancelled(true);
    }

    @EventHandler
    public void regain(EntityRegainHealthEvent e) {
        if (!(e.getEntity() instanceof Player)) return;
        Match m = match((Player) e.getEntity());
        if (m != null && m.kit == Kit.BUILDUHC && e.getRegainReason() == EntityRegainHealthEvent.RegainReason.SATIATED) e.setCancelled(true);
    }

    @EventHandler
    public void place(BlockPlaceEvent e) {
        Match m = match(e.getPlayer());
        if (fighting(m) && m.kit == Kit.BUILDUHC && e.getBlockReplacedState().getType() == Material.AIR) {
            m.placed.add(e.getBlock());
        } else if (!builder(e.getPlayer())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void destroy(BlockBreakEvent e) {
        Match m = match(e.getPlayer());
        if (m != null && m.placed.remove(e.getBlock())) return;
        if (!builder(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void pour(PlayerBucketEmptyEvent e) {
        Match m = match(e.getPlayer());
        Block target = e.getBlockClicked().getRelative(e.getBlockFace());
        if (fighting(m) && m.kit == Kit.BUILDUHC && (target.getType() == Material.AIR || m.placed.contains(target))) {
            m.placed.add(target);
        } else if (!builder(e.getPlayer())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void fill(PlayerBucketFillEvent e) {
        Match m = match(e.getPlayer());
        Block target = e.getBlockClicked().getRelative(e.getBlockFace());
        if (m != null && (m.placed.contains(target) || m.placed.contains(e.getBlockClicked()))) return;
        if (!builder(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void flow(BlockFromToEvent e) {
        for (Match m : plugin.matches.values()) {
            if (m.placed.contains(e.getBlock()) && e.getToBlock().getType() == Material.AIR) {
                m.placed.add(e.getToBlock());
                return;
            }
        }
    }

    @EventHandler
    public void drop(PlayerDropItemEvent e) {
        Match m = match(e.getPlayer());
        if (m != null) m.drops.add(e.getItemDrop());
        else if (!builder(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void pickup(PlayerPickupItemEvent e) {
        if (match(e.getPlayer()) == null && !builder(e.getPlayer())) e.setCancelled(true);
    }
}
