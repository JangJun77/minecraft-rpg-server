package com.rpgserver.models;

import java.util.Map;

// 퀘스트 데이터 모델
public class Quest {
    private final String id;
    private final String title;
    private final String description;
    private final QuestType type;
    private final String targetId;
    private final int targetAmount;
    private final long expReward;
    private final Map<String, Integer> itemRewards;
    private final int requiredLevel;

    public enum QuestType {
        KILL,       // 몬스터 처치
        COLLECT,    // 아이템 수집
        EXPLORE,    // 특정 위치 방문
        CRAFT       // 아이템 제작
    }

    public Quest(String id, String title, String description, QuestType type,
                 String targetId, int targetAmount, long expReward,
                 Map<String, Integer> itemRewards, int requiredLevel) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.type = type;
        this.targetId = targetId;
        this.targetAmount = targetAmount;
        this.expReward = expReward;
        this.itemRewards = itemRewards;
        this.requiredLevel = requiredLevel;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public QuestType getType() { return type; }
    public String getTargetId() { return targetId; }
    public int getTargetAmount() { return targetAmount; }
    public long getExpReward() { return expReward; }
    public Map<String, Integer> getItemRewards() { return itemRewards; }
    public int getRequiredLevel() { return requiredLevel; }
}
