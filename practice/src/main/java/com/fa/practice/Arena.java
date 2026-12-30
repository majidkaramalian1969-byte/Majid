package com.fa.practice;

import org.bukkit.Location;

public class Arena {
    public final String name;
    public final String type;
    public Location first;
    public Location second;
    public boolean busy;

    public Arena(String name, String type) {
        this.name = name;
        this.type = type;
    }

    public boolean ready() {
        return first != null && second != null;
    }
}
