package com.rpgserver.listeners;

import com.rpgserver.RPGPlugin;
import com.rpgserver.managers.SkillManager;
import com.rpgserver.models.RPGPlayer;
import com.rpgserver.models.RPGWeapon;
import com.rpgserver.ui.MenuHolder;
import com.rpgserver.ui.MenuHolder.MenuType;
import com.rpgserver.ui.MenuManager;
import com.rpgserver.utils.MessageUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class MenuListener implements Listener {
    private final RPGPlugin plugin;

    public MenuListener(RPGPlugin plugin) { this.plugin = plugin; }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player player)) return;
        if (!(e.getInventory().getHolder() instanceof MenuHolder holder)) return;

        e.setCancelled(true);
        if (e.getCurrentItem() == null) return;

        RPGPlayer rp = plugin.getPlayerDataManager().getPlayer(player);
        if (rp == null) return;

        String name = e.getCurrentItem().getItemMeta() != null
            ? e.getCurrentItem().getItemMeta().getDisplayName() : "";

        switch (holder.getType()) {
            case MAIN       -> handleMainClick(player, rp, name);
            case CHARACTER  -> handleCharacterClick(player, rp, name, e.getInventory());
            case SKILL      -> handleSkillClick(player, rp, name, e.getInventory());
            case QUEST      -> handleQuestClick(player, rp, name);
            case SHOP       -> handleShopClick(player, rp, e.getCurrentItem());
        }
    }

    // ─── 메인 메뉴 클릭 ─────────────────────────────────────────

    private void handleMainClick(Player player, RPGPlayer rp, String name) {
        MenuManager mm = plugin.getMenuManager();
        if (name.contains("캐릭터 정보") || name.contains("스탯 분배")) {
            mm.openCharacterMenu(player, rp);
        } else if (name.contains("스킬 트리")) {
            mm.openSkillMenu(player, rp);
        } else if (name.contains("퀘스트")) {
            mm.openQuestMenu(player, rp);
        } else if (name.contains("무기 상점")) {
            mm.openShopMenu(player, rp);
        } else if (name.contains("닫기")) {
            player.closeInventory();
        }
    }

    // ─── 캐릭터/스탯 클릭 ──────────────────────────────────────

    private void handleCharacterClick(Player player, RPGPlayer rp, String name, Inventory inv) {
        if (name.contains("메인 메뉴")) { plugin.getMenuManager().openMainMenu(player, rp); return; }
        if (rp.getStatPoints() <= 0) { MessageUtil.sendError(player, "스탯 포인트가 없습니다!"); return; }

        if (name.contains("HP")) {
            rp.setMaxHp(rp.getMaxHp() + 10);
            rp.setHp(rp.getHp() + 10);
            rp.setStatPoints(rp.getStatPoints() - 1);
            MessageUtil.sendSuccess(player, "최대 HP +10 → " + rp.getMaxHp());
        } else if (name.contains("마나")) {
            rp.setMaxMana(rp.getMaxMana() + 8);
            rp.setMana(rp.getMana() + 8);
            rp.setStatPoints(rp.getStatPoints() - 1);
            MessageUtil.sendSuccess(player, "최대 마나 +8 → " + rp.getMaxMana());
        } else if (name.contains("공격")) {
            rp.setAttack(rp.getAttack() + 3);
            rp.setStatPoints(rp.getStatPoints() - 1);
            MessageUtil.sendSuccess(player, "공격력 +3 → " + rp.getAttack());
        } else if (name.contains("방어")) {
            rp.setDefense(rp.getDefense() + 3);
            rp.setStatPoints(rp.getStatPoints() - 1);
            MessageUtil.sendSuccess(player, "방어력 +3 → " + rp.getDefense());
        } else { return; }

        // GUI 즉시 갱신
        plugin.getMenuManager().refreshCharacterMenu(inv, player, rp);
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
    }

    // ─── 스킬 클릭 ─────────────────────────────────────────────

    private void handleSkillClick(Player player, RPGPlayer rp, String name, Inventory inv) {
        if (name.contains("메인 메뉴")) { plugin.getMenuManager().openMainMenu(player, rp); return; }

        // 스킬 이름 추출 (§ 컬러코드 제거)
        String cleanName = name.replaceAll("§.", "").trim();

        for (int slot = 1; slot <= 3; slot++) {
            String skillId   = SkillManager.getSkillId(rp.getPlayerClass(), slot);
            String skillName = SkillManager.getSkillDisplayName(skillId);
            if (!cleanName.equals(skillName)) continue;

            int skillLevel  = rp.getSkillLevel(skillId);
            int unlockLevel = SkillManager.getSkillUnlockLevel(slot);

            if (rp.getLevel() < unlockLevel) {
                MessageUtil.sendError(player, "레벨 " + unlockLevel + " 이상 필요합니다.");
                return;
            }

            if (skillLevel == 0) {
                // 해금
                if (rp.getSkillPoints() < 1) { MessageUtil.sendError(player, "스킬 포인트 부족!"); return; }
                rp.setSkillLevel(skillId, 1);
                rp.setSkillPoints(rp.getSkillPoints() - 1);
                player.sendTitle("§a§l스킬 해금!", "§f" + skillName, 5, 40, 10);
                player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.5f, 1.5f);
                MessageUtil.sendSuccess(player, "[" + skillName + "] 해금! 잔여: §b" + rp.getSkillPoints() + "p");
            } else if (skillLevel < 5) {
                // 강화
                int cost = SkillManager.getUpgradeCost(skillLevel);
                if (rp.getSkillPoints() < cost) { MessageUtil.sendError(player, "스킬 포인트 부족! (필요: " + cost + "p)"); return; }
                rp.setSkillLevel(skillId, skillLevel + 1);
                rp.setSkillPoints(rp.getSkillPoints() - cost);
                player.sendTitle("§b§l스킬 강화!", "§f" + skillName + " §eLv." + (skillLevel + 1), 5, 40, 10);
                player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1f, 1f);
                MessageUtil.sendSuccess(player, "[" + skillName + "] Lv." + (skillLevel + 1) + " 강화! 잔여: §b" + rp.getSkillPoints() + "p");
            } else {
                MessageUtil.sendInfo(player, skillName + "은 이미 최대 레벨입니다!");
            }

            plugin.getMenuManager().refreshSkillMenu(inv, rp);
            return;
        }
    }

    // ─── 상점 클릭 ─────────────────────────────────────────────

    private void handleShopClick(Player player, RPGPlayer rp, ItemStack item) {
        if (item == null) return;
        String name = item.hasItemMeta() ? item.getItemMeta().getDisplayName() : "";
        if (name.contains("메인 메뉴")) { plugin.getMenuManager().openMainMenu(player, rp); return; }

        RPGWeapon weapon = plugin.getWeaponManager().getWeaponFromItem(item);
        if (weapon != null) {
            plugin.getWeaponManager().buyWeapon(player, rp, weapon.getId());
            // 상점 새로고침
            plugin.getMenuManager().openShopMenu(player, rp);
        }
    }

    // ─── 퀘스트 클릭 ───────────────────────────────────────────

    private void handleQuestClick(Player player, RPGPlayer rp, String name) {
        if (name.contains("메인 메뉴")) { plugin.getMenuManager().openMainMenu(player, rp); return; }

        String cleanName = name.replaceAll("§.", "").trim();
        plugin.getQuestManager().getAllQuests().values().stream()
            .filter(q -> q.getTitle().equals(cleanName))
            .findFirst()
            .ifPresent(q -> {
                if (rp.getCompletedQuests().contains(q.getId())) {
                    MessageUtil.sendInfo(player, "이미 완료한 퀘스트입니다.");
                } else if (rp.getActiveQuests().containsKey(q.getId())) {
                    MessageUtil.sendInfo(player, "이미 진행 중인 퀘스트입니다.");
                } else if (rp.getLevel() < q.getRequiredLevel()) {
                    MessageUtil.sendError(player, "레벨 " + q.getRequiredLevel() + " 이상 필요합니다.");
                } else {
                    plugin.getQuestManager().acceptQuest(player, rp, q.getId());
                    player.closeInventory();
                    player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_VILLAGER_YES, 1f, 1f);
                }
            });
    }
}
