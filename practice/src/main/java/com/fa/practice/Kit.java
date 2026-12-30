package com.fa.practice;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public enum Kit {
    NODEBUFF("NoDebuff", Material.POTION, "normal"),
    BUILDUHC("BuildUHC", Material.LAVA_BUCKET, "build"),
    SUMO("Sumo", Material.LEASH, "sumo"),
    BOXING("Boxing", Material.DIAMOND_CHESTPLATE, "normal");

    public final String title;
    public final Material icon;
    public final String arenaType;

    Kit(String title, Material icon, String arenaType) {
        this.title = title;
        this.icon = icon;
        this.arenaType = arenaType;
    }

    public static Kit find(String name) {
        for (Kit k : values()) if (k.title.equalsIgnoreCase(name)) return k;
        return null;
    }

    private static ItemStack item(Material m, int amount, Enchantment e, int level) {
        ItemStack s = new ItemStack(m, amount);
        if (e != null) s.addUnsafeEnchantment(e, level);
        if (m.getMaxDurability() > 0) s.addUnsafeEnchantment(Enchantment.DURABILITY, 3);
        return s;
    }

    private static ItemStack item(Material m, int amount) {
        return item(m, amount, null, 0);
    }

    private static void armor(PlayerInventory inv) {
        Enchantment p = Enchantment.PROTECTION_ENVIRONMENTAL;
        inv.setHelmet(item(Material.DIAMOND_HELMET, 1, p, 2));
        inv.setChestplate(item(Material.DIAMOND_CHESTPLATE, 1, p, 2));
        inv.setLeggings(item(Material.DIAMOND_LEGGINGS, 1, p, 2));
        inv.setBoots(item(Material.DIAMOND_BOOTS, 1, p, 2));
    }

    public void give(Player player) {
        PlayerInventory inv = player.getInventory();
        if (this == NODEBUFF) {
            armor(inv);
            inv.setItem(0, item(Material.DIAMOND_SWORD, 1, Enchantment.DAMAGE_ALL, 2));
            inv.setItem(1, item(Material.ENDER_PEARL, 16));
            inv.setItem(2, new ItemStack(Material.POTION, 1, (short) 8259));
            inv.setItem(3, new ItemStack(Material.POTION, 1, (short) 8226));
            inv.setItem(8, item(Material.COOKED_BEEF, 64));
            for (int slot = 4; slot < 36; slot++) {
                if (inv.getItem(slot) == null) inv.setItem(slot, new ItemStack(Material.POTION, 1, (short) 16421));
            }
            inv.setItem(17, new ItemStack(Material.POTION, 1, (short) 8226));
            inv.setItem(26, new ItemStack(Material.POTION, 1, (short) 8226));
        } else if (this == BUILDUHC) {
            armor(inv);
            inv.setItem(0, item(Material.DIAMOND_SWORD, 1, Enchantment.DAMAGE_ALL, 3));
            inv.setItem(1, item(Material.FISHING_ROD, 1));
            inv.setItem(2, item(Material.BOW, 1, Enchantment.ARROW_DAMAGE, 2));
            inv.setItem(3, item(Material.GOLDEN_APPLE, 6));
            inv.setItem(4, item(Material.LAVA_BUCKET, 1));
            inv.setItem(5, item(Material.WATER_BUCKET, 1));
            inv.setItem(6, item(Material.COBBLESTONE, 64));
            inv.setItem(7, item(Material.WOOD, 64));
            inv.setItem(8, item(Material.DIAMOND_PICKAXE, 1));
            inv.setItem(9, item(Material.ARROW, 16));
            inv.setItem(10, item(Material.LAVA_BUCKET, 1));
            inv.setItem(11, item(Material.WATER_BUCKET, 1));
            inv.setItem(12, item(Material.DIAMOND_AXE, 1));
        } else if (this == BOXING) {
            inv.setItem(0, item(Material.DIAMOND_SWORD, 1));
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 1));
        }
        player.updateInventory();
    }
}
