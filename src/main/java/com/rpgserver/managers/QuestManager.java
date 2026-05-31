package com.rpgserver.managers;

import com.rpgserver.RPGPlugin;
import com.rpgserver.models.Quest;
import com.rpgserver.models.RPGPlayer;
import com.rpgserver.utils.MessageUtil;
import org.bukkit.entity.Player;

import java.util.*;

// 퀘스트 관리자
public class QuestManager {
    private final RPGPlugin plugin;
    private final Map<String, Quest> quests;

    public QuestManager(RPGPlugin plugin) {
        this.plugin = plugin;
        this.quests = new LinkedHashMap<>();
        registerDefaultQuests();
    }

    // 기본 퀘스트 등록
    private void registerDefaultQuests() {
        // 초보자 퀘스트
        registerQuest(new Quest(
            "beginner_01", "첫 번째 사냥",
            "좀비 10마리를 처치하세요.",
            Quest.QuestType.KILL, "ZOMBIE", 10,
            200L, Map.of("ROTTEN_FLESH", 5), 1
        ));
        registerQuest(new Quest(
            "beginner_02", "모험가의 시작",
            "거미 5마리를 처치하세요.",
            Quest.QuestType.KILL, "SPIDER", 5,
            150L, Map.of("STRING", 10), 1
        ));
        registerQuest(new Quest(
            "beginner_03", "광부의 꿈",
            "철광석 20개를 수집하세요.",
            Quest.QuestType.COLLECT, "IRON_ORE", 20,
            300L, Map.of("IRON_INGOT", 10), 2
        ));

        // 중급 퀘스트
        registerQuest(new Quest(
            "mid_01", "뼈의 수집가",
            "스켈레톤 15마리를 처치하세요.",
            Quest.QuestType.KILL, "SKELETON", 15,
            500L, Map.of("BONE", 20), 5
        ));
        registerQuest(new Quest(
            "mid_02", "크리퍼 사냥꾼",
            "크리퍼 10마리를 처치하세요.",
            Quest.QuestType.KILL, "CREEPER", 10,
            600L, Map.of("GUNPOWDER", 15), 5
        ));
        registerQuest(new Quest(
            "mid_03", "다이아몬드 채굴",
            "다이아몬드 5개를 수집하세요.",
            Quest.QuestType.COLLECT, "DIAMOND", 5,
            800L, Map.of("DIAMOND", 2), 8
        ));

        // 고급 퀘스트
        registerQuest(new Quest(
            "hard_01", "엔더맨 정복",
            "엔더맨 20마리를 처치하세요.",
            Quest.QuestType.KILL, "ENDERMAN", 20,
            1500L, Map.of("ENDER_PEARL", 10), 15
        ));
        registerQuest(new Quest(
            "hard_02", "마녀를 물리쳐라",
            "마녀 10마리를 처치하세요.",
            Quest.QuestType.KILL, "WITCH", 10,
            2000L, Map.of("GLOWSTONE_DUST", 20, "SUGAR", 20), 15
        ));
        registerQuest(new Quest(
            "boss_01", "최후의 용",
            "엔더드래곤을 처치하세요.",
            Quest.QuestType.KILL, "ENDER_DRAGON", 1,
            10000L, Map.of("DRAGON_EGG", 1), 20
        ));
    }

    public void registerQuest(Quest quest) {
        quests.put(quest.getId(), quest);
    }

    // 퀘스트 수락
    public boolean acceptQuest(Player player, RPGPlayer rpgPlayer, String questId) {
        Quest quest = quests.get(questId);
        if (quest == null) {
            MessageUtil.sendError(player, "존재하지 않는 퀘스트입니다.");
            return false;
        }
        if (rpgPlayer.getLevel() < quest.getRequiredLevel()) {
            MessageUtil.sendError(player, "레벨이 부족합니다. (필요: " + quest.getRequiredLevel() + "레벨)");
            return false;
        }
        if (rpgPlayer.getCompletedQuests().contains(questId)) {
            MessageUtil.sendError(player, "이미 완료한 퀘스트입니다.");
            return false;
        }
        if (rpgPlayer.getActiveQuests().containsKey(questId)) {
            MessageUtil.sendError(player, "이미 진행 중인 퀘스트입니다.");
            return false;
        }

        rpgPlayer.getActiveQuests().put(questId, 0); // 진행도 0으로 시작
        MessageUtil.sendSuccess(player, "퀘스트 수락: [" + quest.getTitle() + "]");
        MessageUtil.sendInfo(player, quest.getDescription());
        return true;
    }

    // 퀘스트 진행도 업데이트 (몬스터 처치 등)
    public void updateQuestProgress(Player player, RPGPlayer rpgPlayer,
                                     Quest.QuestType type, String targetId) {
        for (Map.Entry<String, Object> entry : rpgPlayer.getActiveQuests().entrySet()) {
            Quest quest = quests.get(entry.getKey());
            if (quest == null) continue;
            if (quest.getType() != type) continue;
            if (!quest.getTargetId().equalsIgnoreCase(targetId)) continue;

            int current = (int) entry.getValue();
            current++;
            rpgPlayer.getActiveQuests().put(entry.getKey(), current);

            MessageUtil.sendInfo(player, "퀘스트 [" + quest.getTitle() + "]: "
                + current + "/" + quest.getTargetAmount());

            if (current >= quest.getTargetAmount()) {
                completeQuest(player, rpgPlayer, entry.getKey());
            }
        }
    }

    // 퀘스트 완료 처리
    private void completeQuest(Player player, RPGPlayer rpgPlayer, String questId) {
        Quest quest = quests.get(questId);
        if (quest == null) return;

        rpgPlayer.getActiveQuests().remove(questId);
        rpgPlayer.getCompletedQuests().add(questId);

        // 경험치 보상
        boolean levelUp = rpgPlayer.addExperience(quest.getExpReward());
        if (levelUp) MessageUtil.sendLevelUp(player, rpgPlayer.getLevel());

        MessageUtil.sendHeader(player, "퀘스트 완료!");
        MessageUtil.send(player, "§6[" + quest.getTitle() + "] §a완료!");
        MessageUtil.send(player, "§7경험치 획득: §e" + quest.getExpReward() + " EXP");

        // 아이템 보상 지급
        for (Map.Entry<String, Integer> reward : quest.getItemRewards().entrySet()) {
            try {
                org.bukkit.Material mat = org.bukkit.Material.valueOf(reward.getKey());
                org.bukkit.inventory.ItemStack item = new org.bukkit.inventory.ItemStack(mat, reward.getValue());
                player.getInventory().addItem(item);
                MessageUtil.send(player, "§7아이템: §b" + reward.getKey() + " x" + reward.getValue());
            } catch (IllegalArgumentException ignored) {}
        }

        player.playSound(player.getLocation(),
            org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
    }

    public Quest getQuest(String id) { return quests.get(id); }
    public Map<String, Quest> getAllQuests() { return Collections.unmodifiableMap(quests); }
}
