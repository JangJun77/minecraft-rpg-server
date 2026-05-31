package com.rpgserver.ui;

import com.rpgserver.RPGPlugin;
import com.rpgserver.managers.SkillManager;
import com.rpgserver.models.PlayerClass;
import com.rpgserver.models.Quest;
import com.rpgserver.models.RPGPlayer;
import com.rpgserver.models.RPGWeapon;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MenuManager {
    private final RPGPlugin plugin;

    // 배경용 유리판
    private static final ItemStack PANE_GRAY  = makeItem(Material.GRAY_STAINED_GLASS_PANE,  " ", List.of());
    private static final ItemStack PANE_BLACK = makeItem(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());

    public MenuManager(RPGPlugin plugin) { this.plugin = plugin; }

    // ─── 메인 메뉴 ─────────────────────────────────────────────

    public void openMainMenu(Player player, RPGPlayer rp) {
        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.MAIN);
        Inventory inv = Bukkit.createInventory(holder, 54, "§6§l⚔ RPG 메인 메뉴");
        holder.setInventory(inv);

        fill(inv, PANE_BLACK);

        // 캐릭터 정보 (슬롯 20)
        inv.setItem(20, makeSkull(player, "§e§l캐릭터 정보",
            List.of("§7직업: §f" + rp.getPlayerClass().getIcon() + " " + rp.getPlayerClass().getDisplayName(),
                    "§7레벨: §a" + rp.getLevel(),
                    "§7경험치: §b" + rp.getExperience() + "§7/§b" + rp.getRequiredExperience(),
                    "", "§e▶ 클릭하여 열기")));

        // 스킬 트리 (슬롯 22)
        inv.setItem(22, makeItem(Material.NETHER_STAR, "§b§l스킬 트리",
            List.of("§7스킬 포인트: §b" + rp.getSkillPoints() + "p",
                    "§7스킬을 해금하고 강화하세요.",
                    "", "§e▶ 클릭하여 열기")));

        // 퀘스트 (슬롯 24)
        inv.setItem(24, makeItem(Material.WRITABLE_BOOK, "§a§l퀘스트",
            List.of("§7완료: §a" + rp.getCompletedQuests().size() + "개",
                    "§7진행 중: §e" + rp.getActiveQuests().size() + "개",
                    "", "§e▶ 클릭하여 열기")));

        // 스탯 분배 (슬롯 29)
        inv.setItem(29, makeItem(Material.EXPERIENCE_BOTTLE, "§6§l스탯 분배",
            List.of("§7스탯 포인트: §6" + rp.getStatPoints() + "p",
                    "§c❤ HP: §f" + rp.getMaxHp(),
                    "§b✦ 마나: §f" + rp.getMaxMana(),
                    "§c⚔ 공격: §f" + rp.getAttack(),
                    "§e🛡 방어: §f" + rp.getDefense(),
                    "", "§e▶ 클릭하여 열기")));

        // 파티 (슬롯 31)
        inv.setItem(31, makeItem(Material.TOTEM_OF_UNDYING, "§d§l파티",
            List.of("§7파티원과 함께 모험하세요.",
                    "§7최대 5인 파티 가능",
                    "", "§e▶ 클릭하여 열기")));

        // 무기 상점 (슬롯 33)
        inv.setItem(33, makeItem(Material.GOLDEN_SWORD, "§6§l⚔ 무기 상점",
            List.of("§7직업에 맞는 무기를 구매하세요.",
                    "§7화폐: §bXP 레벨",
                    "", "§8일반§7/§a고급§7/§9희귀§7/§5영웅§7/§6전설",
                    "", "§e▶ 클릭하여 열기")));

        // 닫기 (슬롯 49)
        inv.setItem(49, makeItem(Material.BARRIER, "§c닫기", List.of("§7메뉴를 닫습니다.")));

        player.openInventory(inv);
    }

    // ─── 캐릭터 / 스탯 메뉴 ───────────────────────────────────

    public void openCharacterMenu(Player player, RPGPlayer rp) {
        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.CHARACTER);
        Inventory inv = Bukkit.createInventory(holder, 54, "§6§l📊 캐릭터 정보");
        holder.setInventory(inv);
        fill(inv, PANE_BLACK);
        refreshCharacterMenu(inv, player, rp);
        player.openInventory(inv);
    }

    public void refreshCharacterMenu(Inventory inv, Player player, RPGPlayer rp) {
        String pts = rp.getStatPoints() > 0
            ? "§6✦ 포인트 " + rp.getStatPoints() + "개 보유 - 클릭으로 투자!"
            : "§7스탯 포인트가 없습니다.";

        // 캐릭터 헤드 (슬롯 4)
        inv.setItem(4, makeSkull(player, "§e§l" + player.getName(),
            List.of("§7직업: §f" + rp.getPlayerClass().getIcon() + " " + rp.getPlayerClass().getDisplayName(),
                    "§7레벨: §a" + rp.getLevel(),
                    "§7EXP: §b" + rp.getExperience() + "§7/§b" + rp.getRequiredExperience(),
                    "", pts)));

        boolean hasPoints = rp.getStatPoints() > 0;
        Material hpMat  = hasPoints ? Material.RED_DYE    : Material.GRAY_DYE;
        Material manaMat= hasPoints ? Material.BLUE_DYE   : Material.GRAY_DYE;
        Material atkMat = hasPoints ? Material.IRON_SWORD : Material.STONE_SWORD;
        Material defMat = hasPoints ? Material.IRON_CHESTPLATE : Material.LEATHER_CHESTPLATE;

        // HP (슬롯 19)
        inv.setItem(19, makeItem(hpMat, "§c❤ 최대 HP: §f" + rp.getMaxHp(),
            loreOf(hasPoints, "클릭: HP +10", "스탯 포인트 1 소모")));

        // 마나 (슬롯 21)
        inv.setItem(21, makeItem(manaMat, "§b✦ 최대 마나: §f" + rp.getMaxMana(),
            loreOf(hasPoints, "클릭: 마나 +8", "스탯 포인트 1 소모")));

        // 공격 (슬롯 23)
        inv.setItem(23, makeItem(atkMat, "§c⚔ 공격력: §f" + rp.getAttack(),
            loreOf(hasPoints, "클릭: 공격력 +3", "스탯 포인트 1 소모")));

        // 방어 (슬롯 25)
        inv.setItem(25, makeItem(defMat, "§e🛡 방어력: §f" + rp.getDefense(),
            loreOf(hasPoints, "클릭: 방어력 +3", "스탯 포인트 1 소모")));

        // 스탯 포인트 표시 (슬롯 13)
        inv.setItem(13, makeItem(Material.GOLD_INGOT, "§6✦ 스탯 포인트",
            List.of("§7보유 포인트: §6" + rp.getStatPoints() + "개",
                    hasPoints ? "§a아래 스탯에 투자하세요!" : "§7레벨업으로 획득합니다.")));

        // 뒤로 (슬롯 49)
        inv.setItem(49, makeItem(Material.ARROW, "§7◀ 메인 메뉴", List.of("§7메인 메뉴로 돌아갑니다.")));
    }

    // ─── 스킬 메뉴 ─────────────────────────────────────────────

    public void openSkillMenu(Player player, RPGPlayer rp) {
        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.SKILL);
        Inventory inv = Bukkit.createInventory(holder, 54, "§b§l⚔ 스킬 트리");
        holder.setInventory(inv);
        fill(inv, PANE_BLACK);
        refreshSkillMenu(inv, rp);
        player.openInventory(inv);
    }

    public void refreshSkillMenu(Inventory inv, RPGPlayer rp) {
        PlayerClass cls = rp.getPlayerClass();

        // 스킬 포인트 표시 (슬롯 4)
        inv.setItem(4, makeItem(Material.EXPERIENCE_BOTTLE, "§b✦ 스킬 포인트",
            List.of("§7보유 포인트: §b" + rp.getSkillPoints() + "p",
                    "§7스킬을 §a해금§7하거나 §e강화§7하세요.")));

        int[] slots = {20, 22, 24};
        for (int slot = 1; slot <= 3; slot++) {
            String skillId   = SkillManager.getSkillId(cls, slot);
            String skillName = SkillManager.getSkillDisplayName(skillId);
            String skillDesc = SkillManager.getSkillDescription(skillId);
            int skillLevel   = rp.getSkillLevel(skillId);
            int unlockLevel  = SkillManager.getSkillUnlockLevel(slot);
            boolean canUnlock = rp.getLevel() >= unlockLevel;

            List<String> lore = new ArrayList<>();
            lore.add("§7" + skillDesc);
            lore.add("");

            Material mat;
            String nameColor;
            if (skillLevel > 0) {
                // 해금됨
                mat = Material.LIME_DYE;
                nameColor = "§a§l";
                lore.add("§7레벨: §e" + buildStars(skillLevel));
                lore.add("§7배율: §e" + String.format("%.1f", SkillManager.getSkillMultiplier(skillLevel)) + "x");
                lore.add("");
                if (skillLevel < 5) {
                    int cost = SkillManager.getUpgradeCost(skillLevel);
                    boolean canUpgrade = rp.getSkillPoints() >= cost;
                    lore.add(canUpgrade ? "§a▶ 좌클릭: 강화 (§b" + cost + "p§a)" : "§c포인트 부족 (§b" + cost + "p§c 필요)");
                } else {
                    lore.add("§6★ 최대 레벨 달성!");
                }
            } else if (canUnlock) {
                // 레벨 충족, 미해금
                mat = Material.YELLOW_DYE;
                nameColor = "§e§l";
                lore.add("§7해금 레벨: §a충족 (Lv." + unlockLevel + ")");
                lore.add("");
                boolean canLearn = rp.getSkillPoints() >= 1;
                lore.add(canLearn ? "§a▶ 좌클릭: 해금 (§b1p§a)" : "§c포인트 부족 (§b1p§c 필요)");
            } else {
                // 레벨 미충족
                mat = Material.RED_DYE;
                nameColor = "§c§l";
                lore.add("§c✗ Lv." + unlockLevel + " 이상 필요");
            }

            if (rp.isSkillOnCooldown(skillId)) {
                lore.add("§c⏱ 쿨다운: " + rp.getRemainingCooldown(skillId) + "초");
            }
            lore.add("");
            lore.add("§8슬롯 " + slot + " (F키 + 슬롯" + slot + ")");

            inv.setItem(slots[slot - 1], makeItem(mat, nameColor + skillName, lore));
        }

        // 뒤로 (슬롯 49)
        inv.setItem(49, makeItem(Material.ARROW, "§7◀ 메인 메뉴", List.of("§7메인 메뉴로 돌아갑니다.")));
    }

    // ─── 퀘스트 메뉴 ───────────────────────────────────────────

    public void openQuestMenu(Player player, RPGPlayer rp) {
        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.QUEST);
        Inventory inv = Bukkit.createInventory(holder, 54, "§a§l📜 퀘스트");
        holder.setInventory(inv);
        fill(inv, PANE_BLACK);

        List<Quest> quests = new ArrayList<>(plugin.getQuestManager().getAllQuests().values());
        int[] questSlots = {10,11,12,13,14,15,16, 19,20,21,22,23,24,25, 28,29,30,31,32,33,34};
        int idx = 0;

        for (Quest q : quests) {
            if (idx >= questSlots.length) break;
            boolean completed = rp.getCompletedQuests().contains(q.getId());
            boolean active    = rp.getActiveQuests().containsKey(q.getId());
            boolean canAccept = !completed && !active && rp.getLevel() >= q.getRequiredLevel();

            Material mat;
            String prefix;
            List<String> lore = new ArrayList<>();
            lore.add("§7" + q.getDescription());
            lore.add("");
            lore.add("§7필요 레벨: §e" + q.getRequiredLevel());
            lore.add("§7보상 EXP: §b" + q.getExpReward());

            if (completed) {
                mat = Material.LIME_STAINED_GLASS_PANE;
                prefix = "§a§l✓ ";
                lore.add("");
                lore.add("§a완료된 퀘스트");
            } else if (active) {
                int progress = (int) rp.getActiveQuests().getOrDefault(q.getId() + "_progress", 0);
                mat = Material.YELLOW_STAINED_GLASS_PANE;
                prefix = "§e§l▶ ";
                lore.add("§7진행도: §e" + progress + "§7/§e" + q.getTargetAmount());
                lore.add("");
                lore.add("§e진행 중인 퀘스트");
            } else if (canAccept) {
                mat = Material.BOOK;
                prefix = "§f";
                lore.add("");
                lore.add("§a▶ 클릭하여 수락");
            } else {
                mat = Material.GRAY_STAINED_GLASS_PANE;
                prefix = "§8";
                lore.add("");
                lore.add("§c레벨 부족");
            }

            inv.setItem(questSlots[idx++], makeItem(mat, prefix + q.getTitle(), lore));
        }

        inv.setItem(49, makeItem(Material.ARROW, "§7◀ 메인 메뉴", List.of("§7메인 메뉴로 돌아갑니다.")));
        player.openInventory(inv);
    }

    // ─── 무기 상점 ─────────────────────────────────────────────

    public void openShopMenu(Player player, RPGPlayer rp) {
        if (rp.getPlayerClass().name().equals("NONE")) {
            com.rpgserver.utils.MessageUtil.sendError(player, "직업을 먼저 선택해야 합니다. /class");
            return;
        }
        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.SHOP);
        Inventory inv = Bukkit.createInventory(holder, 54, "§6§l⚔ 무기 상점");
        holder.setInventory(inv);
        fill(inv, PANE_BLACK);

        List<RPGWeapon> weapons = plugin.getWeaponManager().getWeaponsForClass(rp.getPlayerClass());
        int[] slots = {10, 19, 28, 37, 20, 21, 22, 23, 24};
        // 5개 무기를 세로로 배치 (슬롯 10~46)
        int[] weaponSlots = {10, 19, 28, 37, 46};

        for (int i = 0; i < Math.min(weapons.size(), weaponSlots.length); i++) {
            RPGWeapon w    = weapons.get(i);
            ItemStack item = plugin.getWeaponManager().createWeaponItem(w);
            ItemMeta  meta = item.getItemMeta();
            if (meta != null) {
                List<String> lore = new ArrayList<>(meta.getLore() != null ? meta.getLore() : List.of());
                lore.add("");
                boolean canBuy = rp.getLevel() >= w.getRequiredLevel()
                    && player.getLevel() >= w.getRarity().getPrice();
                if (canBuy)
                    lore.add("§a▶ 클릭: 구매 (§b" + w.getRarity().getPrice() + " 레벨§a)");
                else if (rp.getLevel() < w.getRequiredLevel())
                    lore.add("§c✗ 레벨 " + w.getRequiredLevel() + " 필요");
                else
                    lore.add("§c✗ XP 레벨 부족 (§b" + w.getRarity().getPrice() + "§c 필요)");
                meta.setLore(lore);
                item.setItemMeta(meta);
            }
            inv.setItem(weaponSlots[i], item);
        }

        // 보유 XP 레벨 표시
        inv.setItem(4, makeItem(Material.EXPERIENCE_BOTTLE, "§a보유 XP 레벨",
            List.of("§7현재: §b" + player.getLevel() + " 레벨",
                    "", "§8일반 §75lvl | §a고급 §715lvl | §9희귀 §730lvl",
                    "§5영웅 §760lvl | §6전설 §7100lvl")));

        // 내 직업 표시
        inv.setItem(6, makeItem(Material.PLAYER_HEAD, "§e내 직업",
            List.of("§7" + rp.getPlayerClass().getIcon() + " " + rp.getPlayerClass().getDisplayName(),
                    "§7레벨: §a" + rp.getLevel())));

        inv.setItem(49, makeItem(Material.ARROW, "§7◀ 메인 메뉴", List.of("§7메인 메뉴로 돌아갑니다.")));
        player.openInventory(inv);
    }

    // ─── 유틸 ──────────────────────────────────────────────────

    private static void fill(Inventory inv, ItemStack item) {
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, item);
    }

    public static ItemStack makeItem(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.setDisplayName(name);
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack makeSkull(Player player, String name, List<String> lore) {
        ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) skull.getItemMeta();
        if (meta == null) return skull;
        meta.setOwningPlayer(player);
        meta.setDisplayName(name);
        meta.setLore(lore);
        skull.setItemMeta(meta);
        return skull;
    }

    private static List<String> loreOf(boolean hasPoints, String action, String cost) {
        List<String> lore = new ArrayList<>();
        lore.add("§7" + cost);
        lore.add("");
        if (hasPoints) lore.add("§a▶ 클릭: " + action);
        else           lore.add("§c포인트 없음");
        return lore;
    }

    private static String buildStars(int level) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 5; i++) sb.append(i <= level ? "§e★" : "§8★");
        return sb.toString();
    }
}
