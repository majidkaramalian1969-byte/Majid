package com.fa.client;

import java.io.File;
import net.minecraftforge.common.config.Configuration;

public class Settings {
    public boolean info, keys, armor, potions, sprint, crosshair;
    public int x, y;
    private final Configuration config;

    public Settings(File file) {
        config = new Configuration(file);
        config.load();
        info = config.get("hud", "info", true).getBoolean();
        keys = config.get("hud", "keys", true).getBoolean();
        armor = config.get("hud", "armor", true).getBoolean();
        potions = config.get("hud", "potions", true).getBoolean();
        sprint = config.get("game", "sprint", true).getBoolean();
        crosshair = config.get("game", "crosshair", true).getBoolean();
        x = config.get("hud", "x", 4).getInt();
        y = config.get("hud", "y", 4).getInt();
    }

    public void save() {
        config.get("hud", "info", true).set(info);
        config.get("hud", "keys", true).set(keys);
        config.get("hud", "armor", true).set(armor);
        config.get("hud", "potions", true).set(potions);
        config.get("game", "sprint", true).set(sprint);
        config.get("game", "crosshair", true).set(crosshair);
        config.get("hud", "x", 4).set(x);
        config.get("hud", "y", 4).set(y);
        config.save();
    }
}
