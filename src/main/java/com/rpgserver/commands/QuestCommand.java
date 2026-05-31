package com.rpgserver.commands;

import com.rpgserver.RPGPlugin;
import com.rpgserver.models.Quest;
import com.rpgserver.models.RPGPlayer;
import com.rpgserver.utils.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

// /quest 명령어 - 퀘스트 목록 및 수락
public class QuestCommand implements CommandExecutor {
    private final RPGPlugin plugin;

    public QuestCommand(RPGPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;
        RPGPlayer rpgPlayer = plugin.getPlayerDataManager().getPlayer(player);
        if (rpgPlayer == null) return true;

        if (args.length == 0) {
            showActiveQuests(player, rpgPlayer);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "list", "목록" -> showAvailableQuests(player, rpgPlayer);
            case "accept", "수락" -> {
                if (args.length < 2) {
                    MessageUtil.sendError(player, "사용법: /quest accept <퀘스트ID>");
                    return true;
                }
                plugin.getQuestManager().acceptQuest(player, rpgPlayer, args[1]);
            }
            case "done", "완료" -> showCompletedQuests(player, rpgPlayer);
            default -> showActiveQuests(player, rpgPlayer);
        }
        return true;
    }

    // 현재 진행 중인 퀘스트
    private void showActiveQuests(Player player, RPGPlayer rpgPlayer) {
        MessageUtil.sendHeader(player, "진행 중인 퀘스트");
        if (rpgPlayer.getActiveQuests().isEmpty()) {
            MessageUtil.sendInfo(player, "진행 중인 퀘스트가 없습니다. /quest list 로 확인하세요.");
            return;
        }
        for (Map.Entry<String, Object> entry : rpgPlayer.getActiveQuests().entrySet()) {
            Quest quest = plugin.getQuestManager().getQuest(entry.getKey());
            if (quest == null) continue;
            int progress = (int) entry.getValue();
            MessageUtil.send(player, "§6[" + quest.getTitle() + "]");
            MessageUtil.send(player, "  §7" + quest.getDescription());
            MessageUtil.send(player, "  §7진행도: §e" + progress + " / " + quest.getTargetAmount());
        }
        MessageUtil.sendDivider(player);
    }

    // 수락 가능한 퀘스트 목록
    private void showAvailableQuests(Player player, RPGPlayer rpgPlayer) {
        MessageUtil.sendHeader(player, "퀘스트 목록");
        boolean found = false;
        for (Quest quest : plugin.getQuestManager().getAllQuests().values()) {
            if (rpgPlayer.getCompletedQuests().contains(quest.getId())) continue;
            if (rpgPlayer.getActiveQuests().containsKey(quest.getId())) continue;

            boolean available = rpgPlayer.getLevel() >= quest.getRequiredLevel();
            String status = available ? "§a[수락 가능]" : "§c[Lv." + quest.getRequiredLevel() + " 필요]";
            MessageUtil.send(player, status + " §6" + quest.getTitle()
                + " §8(" + quest.getId() + ")");
            MessageUtil.send(player, "  §7" + quest.getDescription()
                + " §e+" + quest.getExpReward() + "EXP");
            found = true;
        }
        if (!found) MessageUtil.sendInfo(player, "수락 가능한 퀘스트가 없습니다.");
        MessageUtil.sendDivider(player);
        MessageUtil.sendInfo(player, "/quest accept <ID> 로 퀘스트를 수락하세요.");
    }

    // 완료한 퀘스트 목록
    private void showCompletedQuests(Player player, RPGPlayer rpgPlayer) {
        MessageUtil.sendHeader(player, "완료한 퀘스트");
        if (rpgPlayer.getCompletedQuests().isEmpty()) {
            MessageUtil.sendInfo(player, "완료한 퀘스트가 없습니다.");
            return;
        }
        for (String questId : rpgPlayer.getCompletedQuests()) {
            Quest quest = plugin.getQuestManager().getQuest(questId);
            if (quest != null) {
                MessageUtil.send(player, "§a✓ §f" + quest.getTitle());
            }
        }
        MessageUtil.sendDivider(player);
    }
}
