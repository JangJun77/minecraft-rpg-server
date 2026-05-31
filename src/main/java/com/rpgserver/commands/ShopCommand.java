package com.rpgserver.commands;

import com.rpgserver.RPGPlugin;
import com.rpgserver.models.RPGPlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ShopCommand implements CommandExecutor {
    private final RPGPlugin plugin;

    public ShopCommand(RPGPlugin plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;
        RPGPlayer rp = plugin.getPlayerDataManager().getPlayer(player);
        if (rp == null) return true;
        plugin.getMenuManager().openShopMenu(player, rp);
        return true;
    }
}
