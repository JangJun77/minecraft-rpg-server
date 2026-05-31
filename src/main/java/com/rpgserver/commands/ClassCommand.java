package com.rpgserver.commands;

import com.rpgserver.RPGPlugin;
import com.rpgserver.models.PlayerClass;
import com.rpgserver.models.RPGPlayer;
import com.rpgserver.utils.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

// /class 명령어 - 직업 선택 및 정보 확인
public class ClassCommand implements CommandExecutor {
    private final RPGPlugin plugin;

    public ClassCommand(RPGPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("플레이어만 사용할 수 있습니다.");
            return true;
        }

        RPGPlayer rpgPlayer = plugin.getPlayerDataManager().getPlayer(player);
        if (rpgPlayer == null) return true;

        if (args.length == 0) {
            showClassMenu(player, rpgPlayer);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "select", "선택" -> {
                if (args.length < 2) {
                    MessageUtil.sendError(player, "사용법: /class select <직업명>");
                    return true;
                }
                selectClass(player, rpgPlayer, args[1]);
            }
            case "info", "정보" -> {
                if (args.length < 2) {
                    showClassInfo(player, rpgPlayer.getPlayerClass());
                } else {
                    PlayerClass targetClass = parseClass(args[1]);
                    if (targetClass == null) {
                        MessageUtil.sendError(player, "알 수 없는 직업입니다.");
                    } else {
                        showClassInfo(player, targetClass);
                    }
                }
            }
            default -> showClassMenu(player, rpgPlayer);
        }
        return true;
    }

    private void showClassMenu(Player player, RPGPlayer rpgPlayer) {
        MessageUtil.sendHeader(player, "직업 선택");
        MessageUtil.send(player, "§7현재 직업: §e" + rpgPlayer.getPlayerClass().getDisplayName());
        MessageUtil.sendDivider(player);
        for (PlayerClass cls : PlayerClass.values()) {
            if (cls == PlayerClass.NONE) continue;
            MessageUtil.send(player, cls.getIcon() + " §6" + cls.getDisplayName()
                + " §8- §7" + cls.getDescription());
        }
        MessageUtil.sendDivider(player);
        MessageUtil.sendInfo(player, "/class select <직업명> 으로 직업을 선택하세요.");
        MessageUtil.sendInfo(player, "직업: 전사 / 마법사 / 궁수 / 힐러");
    }

    private void selectClass(Player player, RPGPlayer rpgPlayer, String className) {
        // 레벨 5 이상이면 직업 변경 불가 (초보자만 자유 선택)
        if (!rpgPlayer.getPlayerClass().equals(PlayerClass.NONE) && rpgPlayer.getLevel() >= 5) {
            MessageUtil.sendError(player, "레벨 5 이상은 직업을 변경할 수 없습니다.");
            return;
        }

        PlayerClass newClass = parseClass(className);
        if (newClass == null || newClass == PlayerClass.NONE) {
            MessageUtil.sendError(player, "올바른 직업명을 입력하세요: 전사, 마법사, 궁수, 힐러");
            return;
        }

        rpgPlayer.setPlayerClass(newClass);

        // 슬롯 1 기본 스킬 자동 해금
        String slot1SkillId = com.rpgserver.managers.SkillManager.getSkillId(newClass, 1);
        rpgPlayer.setSkillLevel(slot1SkillId, 1);

        MessageUtil.sendTitle(player, newClass.getIcon() + " " + newClass.getDisplayName(),
            "§7" + newClass.getDescription());
        MessageUtil.sendSuccess(player, "직업 [" + newClass.getDisplayName() + "] 선택 완료!");
        MessageUtil.send(player, "§7HP: §a" + rpgPlayer.getMaxHp()
            + " §7마나: §b" + rpgPlayer.getMaxMana()
            + " §7공격: §c" + rpgPlayer.getAttack()
            + " §7방어: §e" + rpgPlayer.getDefense());
        MessageUtil.send(player, "§a기본 스킬 §f[" + com.rpgserver.managers.SkillManager.getSkillDisplayName(slot1SkillId) + "]§a 자동 해금!");
        MessageUtil.sendInfo(player, "F키 + 슬롯 1~3으로 스킬을 사용하세요! §e/skill §7로 스킬 관리");
    }

    private void showClassInfo(Player player, PlayerClass cls) {
        MessageUtil.sendHeader(player, cls.getDisplayName() + " 정보");
        MessageUtil.send(player, "§7설명: " + cls.getDescription());
        MessageUtil.send(player, "§7기본 HP: §a" + cls.getBaseHp());
        MessageUtil.send(player, "§7기본 마나: §b" + cls.getBaseMana());
        MessageUtil.send(player, "§7기본 공격: §c" + cls.getBaseAttack());
        MessageUtil.send(player, "§7기본 방어: §e" + cls.getBaseDefense());
        MessageUtil.sendDivider(player);
        // 스킬 목록 표시
        String[] skills = getClassSkills(cls);
        MessageUtil.send(player, "§6스킬 목록:");
        for (int i = 0; i < skills.length; i++) {
            MessageUtil.send(player, "  §e슬롯 " + (i + 1) + ": §f" + skills[i]);
        }
        MessageUtil.sendDivider(player);
    }

    private String[] getClassSkills(PlayerClass cls) {
        return switch (cls) {
            case WARRIOR -> new String[]{"회오리 베기 (주변 적 전체 공격)",
                "방패 강타 (적 밀어내기)", "전투 함성 (공격력/방어력 증가)"};
            case MAGE -> new String[]{"파이어볼 (화염 피해)",
                "냉기 폭발 (주변 적 둔화)", "비전 폭발 (강력한 마법 공격)"};
            case ARCHER -> new String[]{"연속 사격 (3연속 공격)",
                "독화살 (독 상태이상)", "회피 (속도 증가 + 투명화)"};
            case HEALER -> new String[]{"치유 (HP 회복)",
                "성스러운 빛 (재생 + 흡수 버프)", "파티 치유 (근처 파티원 회복)"};
            default -> new String[]{};
        };
    }

    private PlayerClass parseClass(String input) {
        return switch (input.toLowerCase()) {
            case "전사", "warrior" -> PlayerClass.WARRIOR;
            case "마법사", "mage" -> PlayerClass.MAGE;
            case "궁수", "archer" -> PlayerClass.ARCHER;
            case "힐러", "healer" -> PlayerClass.HEALER;
            default -> null;
        };
    }
}
