package com.rpgserver.listeners;

import com.rpgserver.RPGPlugin;
import com.rpgserver.models.RPGPlayer;
import com.rpgserver.models.RPGWeapon;
import com.rpgserver.utils.MessageUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

public class PlayerListener implements Listener {
    private final RPGPlugin plugin;

    public PlayerListener(RPGPlugin plugin) { this.plugin = plugin; }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        RPGPlayer rp  = plugin.getPlayerDataManager().loadPlayer(player);

        // 접속 시 들고 있는 무기 스탯 적용
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            ItemStack held = player.getInventory().getItemInMainHand();
            plugin.getWeaponManager().applyWeaponStats(player, rp, held);
        }, 20L);

        if (rp.getPlayerClass().name().equals("NONE")) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                MessageUtil.sendHeader(player, "RPG 서버에 오신 것을 환영합니다!");
                MessageUtil.send(player, "§e/class §7명령어로 직업을 선택하세요.");
                MessageUtil.send(player, "§e/menu §7로 RPG 메뉴 열기 | §e/shop §7무기 상점");
                MessageUtil.sendDivider(player);
            }, 40L);
        } else {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                MessageUtil.send(player, "§7[" + rp.getPlayerClass().getDisplayName() + "] "
                    + "§f" + player.getName() + " §7님 환영합니다! §eLv." + rp.getLevel()
                    + " §8| §e/menu §7RPG 메뉴");
            }, 20L);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        plugin.getHudManager().removePlayer(player.getUniqueId());
        plugin.getPlayerDataManager().unloadPlayer(player.getUniqueId());
    }

    // 슬롯 변경 시 무기 스탯 재적용
    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        RPGPlayer rp  = plugin.getPlayerDataManager().getPlayer(player);
        if (rp == null) return;

        ItemStack newItem = player.getInventory().getItem(event.getNewSlot());
        RPGWeapon newWeapon = plugin.getWeaponManager().getWeaponFromItem(newItem);
        RPGWeapon oldWeapon = plugin.getWeaponManager().getWeaponFromItem(
            player.getInventory().getItemInMainHand());

        plugin.getWeaponManager().applyWeaponStats(player, rp, newItem);

        // 무기 변경 시 알림
        if (newWeapon != null && (oldWeapon == null || !oldWeapon.getId().equals(newWeapon.getId()))) {
            MessageUtil.sendInfo(player, "§f[" + newWeapon.getRarity().getColor()
                + newWeapon.getName() + "§f] §7장착! "
                + (newWeapon.getAttackBonus()  > 0 ? "§c⚔+" + newWeapon.getAttackBonus()  + " " : "")
                + (newWeapon.getDefenseBonus() > 0 ? "§e🛡+" + newWeapon.getDefenseBonus() + " " : "")
                + (newWeapon.getHpBonus()      > 0 ? "§a❤+"  + newWeapon.getHpBonus()      + " " : "")
                + (newWeapon.getManaBonus()    > 0 ? "§b✦+"  + newWeapon.getManaBonus()          : ""));
        }
    }
}
