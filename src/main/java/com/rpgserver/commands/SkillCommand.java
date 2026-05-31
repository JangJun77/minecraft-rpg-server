package com.rpgserver.commands;

import com.rpgserver.RPGPlugin;
import com.rpgserver.managers.SkillManager;
import com.rpgserver.models.PlayerClass;
import com.rpgserver.models.RPGPlayer;
import com.rpgserver.utils.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SkillCommand implements CommandExecutor {
    private final RPGPlugin plugin;

    public SkillCommand(RPGPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;
        RPGPlayer rp = plugin.getPlayerDataManager().getPlayer(player);
        if (rp == null) return true;

        if (rp.getPlayerClass() == PlayerClass.NONE) {
            MessageUtil.sendError(player, "직업을 먼저 선택하세요. /class");
            return true;
        }

        if (args.length == 0) {
            showSkillTree(player, rp);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "learn", "배우기" -> {
                if (args.length < 2) { MessageUtil.sendError(player, "사용법: /skill learn <스킬명>"); return true; }
                learnSkill(player, rp, args[1]);
            }
            case "upgrade", "강화" -> {
                if (args.length < 2) { MessageUtil.sendError(player, "사용법: /skill upgrade <스킬명>"); return true; }
                upgradeSkill(player, rp, args[1]);
            }
            case "info", "정보" -> {
                if (args.length < 2) { MessageUtil.sendError(player, "사용법: /skill info <스킬명>"); return true; }
                showSkillInfo(player, rp, args[1]);
            }
            default -> showSkillTree(player, rp);
        }
        return true;
    }

    private void showSkillTree(Player player, RPGPlayer rp) {
        PlayerClass cls = rp.getPlayerClass();
        MessageUtil.sendHeader(player, cls.getIcon() + " " + cls.getDisplayName() + " 스킬 트리");

        for (int slot = 1; slot <= 3; slot++) {
            String skillId = SkillManager.getSkillId(cls, slot);
            String name = SkillManager.getSkillDisplayName(skillId);
            int unlockLevel = SkillManager.getSkillUnlockLevel(slot);
            int currentLevel = rp.getSkillLevel(skillId);

            String stars = buildStars(currentLevel);
            String levelTag = currentLevel > 0 ? " §eLv." + currentLevel : "";

            if (currentLevel > 0) {
                // 해금됨
                double multi = SkillManager.getSkillMultiplier(currentLevel);
                String upgradeInfo = currentLevel < 5
                    ? " §7(강화: §b" + SkillManager.getUpgradeCost(currentLevel) + "p§7)"
                    : " §6§lMAX";
                player.sendMessage("  §a[슬롯 " + slot + "] §f" + name + levelTag + " " + stars + upgradeInfo);
                player.sendMessage("         §7배율: §e" + String.format("%.1f", multi) + "x §8| §7"
                    + SkillManager.getSkillDescription(skillId));
            } else if (rp.getLevel() >= unlockLevel) {
                // 레벨 충족, 미해금
                player.sendMessage("  §e[슬롯 " + slot + "] §7" + name + " §8[잠김]"
                    + " §7(해금 비용: §b1p§7)");
                player.sendMessage("         §7해금 가능! §e/skill learn " + name);
            } else {
                // 레벨 부족
                player.sendMessage("  §8[슬롯 " + slot + "] §8" + name + " §8[Lv." + unlockLevel + " 필요]");
            }
        }

        MessageUtil.sendDivider(player);
        player.sendMessage("  §b✦ 스킬 포인트: §e" + rp.getSkillPoints() + "p");
        player.sendMessage("  §7/skill learn §f<스킬명> §8│ §7/skill upgrade §f<스킬명>");
        player.sendMessage("  §7/skill info §f<스킬명> §8│ §7슬롯 1~3: F키+해당슬롯");
        MessageUtil.sendDivider(player);
    }

    private void learnSkill(Player player, RPGPlayer rp, String skillName) {
        String skillId = parseSkillName(rp.getPlayerClass(), skillName);
        if (skillId == null) {
            MessageUtil.sendError(player, "스킬명을 확인하세요. §e/skill§c 으로 목록 확인");
            return;
        }

        int currentLevel = rp.getSkillLevel(skillId);
        if (currentLevel > 0) {
            MessageUtil.sendError(player, "이미 배운 스킬입니다. §e/skill upgrade§c 로 강화하세요.");
            return;
        }

        int slot = getSlotForSkill(rp.getPlayerClass(), skillId);
        int unlockLevel = SkillManager.getSkillUnlockLevel(slot);
        if (rp.getLevel() < unlockLevel) {
            MessageUtil.sendError(player, "레벨 " + unlockLevel + " 이상이어야 배울 수 있습니다. (현재: " + rp.getLevel() + ")");
            return;
        }

        if (rp.getSkillPoints() < 1) {
            MessageUtil.sendError(player, "스킬 포인트가 부족합니다. (필요: 1p, 보유: " + rp.getSkillPoints() + "p)");
            return;
        }

        rp.setSkillLevel(skillId, 1);
        rp.setSkillPoints(rp.getSkillPoints() - 1);
        player.sendTitle("§a§l스킬 해금!", "§f" + SkillManager.getSkillDisplayName(skillId), 10, 50, 10);
        MessageUtil.sendSuccess(player, "§a[" + SkillManager.getSkillDisplayName(skillId) + "] §f해금! "
            + "§7잔여 스킬 포인트: §b" + rp.getSkillPoints() + "p");
    }

    private void upgradeSkill(Player player, RPGPlayer rp, String skillName) {
        String skillId = parseSkillName(rp.getPlayerClass(), skillName);
        if (skillId == null) {
            MessageUtil.sendError(player, "스킬명을 확인하세요.");
            return;
        }

        int currentLevel = rp.getSkillLevel(skillId);
        if (currentLevel == 0) {
            MessageUtil.sendError(player, "먼저 스킬을 배워야 합니다. §e/skill learn " + skillName);
            return;
        }
        if (currentLevel >= 5) {
            MessageUtil.sendError(player, "이미 최대 레벨입니다. (MAX Lv.5)");
            return;
        }

        int cost = SkillManager.getUpgradeCost(currentLevel);
        if (rp.getSkillPoints() < cost) {
            MessageUtil.sendError(player, "스킬 포인트 부족 (필요: §b" + cost + "p§c, 보유: §b" + rp.getSkillPoints() + "p§c)");
            return;
        }

        rp.setSkillLevel(skillId, currentLevel + 1);
        rp.setSkillPoints(rp.getSkillPoints() - cost);
        int newLevel = currentLevel + 1;
        double newMulti = SkillManager.getSkillMultiplier(newLevel);
        player.sendTitle("§b§l스킬 강화!", "§f" + SkillManager.getSkillDisplayName(skillId)
            + " §eLv." + newLevel, 10, 50, 10);
        MessageUtil.sendSuccess(player, "[" + SkillManager.getSkillDisplayName(skillId)
            + "] §eLv." + currentLevel + " → §6Lv." + newLevel
            + " §7(배율: §e" + String.format("%.1f", newMulti) + "x§7) "
            + "잔여: §b" + rp.getSkillPoints() + "p");
    }

    private void showSkillInfo(Player player, RPGPlayer rp, String skillName) {
        String skillId = parseSkillName(rp.getPlayerClass(), skillName);
        if (skillId == null) {
            MessageUtil.sendError(player, "스킬명을 확인하세요.");
            return;
        }

        int currentLevel = rp.getSkillLevel(skillId);
        int slot = getSlotForSkill(rp.getPlayerClass(), skillId);

        MessageUtil.sendHeader(player, SkillManager.getSkillDisplayName(skillId) + " 정보");
        player.sendMessage("  §7설명: §f" + SkillManager.getSkillDescription(skillId));
        player.sendMessage("  §7슬롯: §e" + slot + " §8│ §7해금 레벨: §e" + SkillManager.getSkillUnlockLevel(slot));
        player.sendMessage("  §7현재 레벨: §e" + (currentLevel == 0 ? "미해금" : "Lv." + currentLevel));
        MessageUtil.sendDivider(player);
        player.sendMessage("  §7레벨별 데미지 배율:");
        for (int lv = 1; lv <= 5; lv++) {
            String mark = lv == currentLevel ? " §a◀ 현재" : "";
            String costStr = lv < 5 ? SkillManager.getUpgradeCost(lv) + "p" : "MAX";
            player.sendMessage("  §8Lv." + lv + " §e" + String.format("%.1f", SkillManager.getSkillMultiplier(lv))
                + "x §8│ §7강화 비용: §b" + costStr + mark);
        }
        MessageUtil.sendDivider(player);
    }

    // 스킬명 → skillId 변환 (한글/영문 모두 지원)
    private String parseSkillName(PlayerClass cls, String input) {
        String lower = input.toLowerCase().replace(" ", "").replace("_", "");
        for (int slot = 1; slot <= 3; slot++) {
            String skillId = SkillManager.getSkillId(cls, slot);
            String displayName = SkillManager.getSkillDisplayName(skillId).replace(" ", "").replace("_", "");
            if (lower.equals(skillId.toLowerCase()) || lower.equals(displayName.toLowerCase())) {
                return skillId;
            }
        }
        return null;
    }

    private int getSlotForSkill(PlayerClass cls, String skillId) {
        for (int slot = 1; slot <= 3; slot++) {
            if (SkillManager.getSkillId(cls, slot).equals(skillId)) return slot;
        }
        return 0;
    }

    private String buildStars(int level) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            sb.append(i <= level ? "§e★" : "§8★");
        }
        return sb.toString();
    }
}
