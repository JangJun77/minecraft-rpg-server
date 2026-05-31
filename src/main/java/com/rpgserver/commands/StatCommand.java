package com.rpgserver.commands;

import com.rpgserver.RPGPlugin;
import com.rpgserver.models.RPGPlayer;
import com.rpgserver.utils.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

// /stat 명령어 - 스탯 확인 및 투자
public class StatCommand implements CommandExecutor {
    private final RPGPlugin plugin;

    public StatCommand(RPGPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;
        RPGPlayer rpgPlayer = plugin.getPlayerDataManager().getPlayer(player);
        if (rpgPlayer == null) return true;

        if (args.length == 0) {
            showStats(player, rpgPlayer);
            return true;
        }

        if (args[0].equalsIgnoreCase("up") || args[0].equalsIgnoreCase("올리기")) {
            if (args.length < 2) {
                MessageUtil.sendError(player, "사용법: /stat up <hp|mana|attack|defense>");
                return true;
            }
            investStat(player, rpgPlayer, args[1]);
        }
        return true;
    }

    private void showStats(Player player, RPGPlayer rpgPlayer) {
        MessageUtil.sendHeader(player, "캐릭터 정보");
        MessageUtil.send(player, "§7플레이어: §f" + player.getName());
        MessageUtil.send(player, "§7직업: §e" + rpgPlayer.getPlayerClass().getIcon()
            + " " + rpgPlayer.getPlayerClass().getDisplayName());
        MessageUtil.send(player, "§7레벨: §6" + rpgPlayer.getLevel());
        MessageUtil.send(player, "§7경험치: §a" + rpgPlayer.getExperience()
            + " §7/ §a" + rpgPlayer.getRequiredExperience());

        // 경험치 바 표시
        int barLength = 20;
        double ratio = (double) rpgPlayer.getExperience() / rpgPlayer.getRequiredExperience();
        int filled = (int) (ratio * barLength);
        StringBuilder bar = new StringBuilder("§a");
        for (int i = 0; i < barLength; i++) {
            bar.append(i < filled ? "█" : "§8█");
        }
        MessageUtil.send(player, "§7EXP: [" + bar + "§7] " + String.format("%.1f", ratio * 100) + "%");

        MessageUtil.sendDivider(player);
        MessageUtil.send(player, "§c❤ HP: §f" + rpgPlayer.getHp() + " / " + rpgPlayer.getMaxHp());
        MessageUtil.send(player, "§b✦ 마나: §f" + rpgPlayer.getMana() + " / " + rpgPlayer.getMaxMana());
        MessageUtil.send(player, "§c⚔ 공격력: §f" + rpgPlayer.getAttack());
        MessageUtil.send(player, "§e🛡 방어력: §f" + rpgPlayer.getDefense());
        MessageUtil.sendDivider(player);
        MessageUtil.send(player, "§6✦ 투자 가능한 스탯 포인트: §e" + rpgPlayer.getStatPoints());
        if (rpgPlayer.getStatPoints() > 0) {
            MessageUtil.sendInfo(player, "/stat up <hp|mana|attack|defense> 으로 스탯을 올리세요.");
        }
        MessageUtil.sendDivider(player);

        // 완료한 퀘스트 수
        MessageUtil.send(player, "§7완료 퀘스트: §e" + rpgPlayer.getCompletedQuests().size() + "개");
        MessageUtil.send(player, "§7진행 중인 퀘스트: §e" + rpgPlayer.getActiveQuests().size() + "개");
        MessageUtil.sendDivider(player);
    }

    private void investStat(Player player, RPGPlayer rpgPlayer, String stat) {
        if (rpgPlayer.getStatPoints() <= 0) {
            MessageUtil.sendError(player, "스탯 포인트가 없습니다.");
            return;
        }

        switch (stat.toLowerCase()) {
            case "hp" -> {
                rpgPlayer.setMaxHp(rpgPlayer.getMaxHp() + 10);
                rpgPlayer.setHp(rpgPlayer.getHp() + 10);
                rpgPlayer.setStatPoints(rpgPlayer.getStatPoints() - 1);
                MessageUtil.sendSuccess(player, "최대 HP +10 (현재: " + rpgPlayer.getMaxHp() + ")");
            }
            case "mana" -> {
                rpgPlayer.setMaxMana(rpgPlayer.getMaxMana() + 8);
                rpgPlayer.setMana(rpgPlayer.getMana() + 8);
                rpgPlayer.setStatPoints(rpgPlayer.getStatPoints() - 1);
                MessageUtil.sendSuccess(player, "최대 마나 +8 (현재: " + rpgPlayer.getMaxMana() + ")");
            }
            case "attack" -> {
                rpgPlayer.setAttack(rpgPlayer.getAttack() + 3);
                rpgPlayer.setStatPoints(rpgPlayer.getStatPoints() - 1);
                MessageUtil.sendSuccess(player, "공격력 +3 (현재: " + rpgPlayer.getAttack() + ")");
            }
            case "defense" -> {
                rpgPlayer.setDefense(rpgPlayer.getDefense() + 3);
                rpgPlayer.setStatPoints(rpgPlayer.getStatPoints() - 1);
                MessageUtil.sendSuccess(player, "방어력 +3 (현재: " + rpgPlayer.getDefense() + ")");
            }
            default -> MessageUtil.sendError(player, "올바른 스탯: hp, mana, attack, defense");
        }
        MessageUtil.sendInfo(player, "남은 스탯 포인트: " + rpgPlayer.getStatPoints());
    }
}
