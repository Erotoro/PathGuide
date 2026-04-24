package com.pathguide.navigation.service;

import org.bukkit.entity.Player;
import net.kyori.adventure.text.Component;

public final class ActionBarService {

    public void send(Player player, Component message) {
        player.sendActionBar(message);
    }
}
