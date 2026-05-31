package com.rpgserver.listeners;

import com.rpgserver.RPGPlugin;
import com.rpgserver.models.RPGPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

// 스킬 발동 이벤트 처리 (우클릭 스와핑으로 스킬 사용)
public class SkillListener implements Listener {
    private final RPGPlugin plugin;

    public SkillListener(RPGPlugin plugin) {
        this.plugin = plugin;
    }

    // 오프핸드 스왑 키(F) → 스킬 1번
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.OFF_HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR
            && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        RPGPlayer rpgPlayer = plugin.getPlayerDataManager().getPlayer(player);
        if (rpgPlayer == null) return;

        // 들고 있는 슬롯 번호(0~8) → 스킬 번호 매핑
        int slot = player.getInventory().getHeldItemSlot();
        int skillSlot = switch (slot) {
            case 0 -> 1; // 첫 번째 슬롯 → 스킬 1
            case 1 -> 2; // 두 번째 슬롯 → 스킬 2
            case 2 -> 3; // 세 번째 슬롯 → 스킬 3
            default -> -1;
        };

        if (skillSlot == -1) return;
        event.setCancelled(true);
        plugin.getSkillManager().useSkill(player, rpgPlayer, skillSlot);
    }
}
