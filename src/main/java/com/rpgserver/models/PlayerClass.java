package com.rpgserver.models;

// 플레이어 직업 열거형
public enum PlayerClass {
    WARRIOR("전사", "⚔", "강력한 근접 전투 능력을 가진 탱커", 120, 80, 60, 100),
    MAGE("마법사", "✦", "강력한 마법으로 원거리 공격", 70, 120, 100, 60),
    ARCHER("궁수", "🏹", "빠른 공격 속도와 원거리 정확도", 90, 100, 90, 80),
    HEALER("힐러", "✚", "파티원을 치유하고 버프를 부여", 80, 110, 80, 90),
    NONE("없음", "?", "직업 미선택", 100, 100, 100, 100);

    private final String displayName;
    private final String icon;
    private final String description;
    private final int baseHp;
    private final int baseMana;
    private final int baseAttack;
    private final int baseDefense;

    PlayerClass(String displayName, String icon, String description,
                int baseHp, int baseMana, int baseAttack, int baseDefense) {
        this.displayName = displayName;
        this.icon = icon;
        this.description = description;
        this.baseHp = baseHp;
        this.baseMana = baseMana;
        this.baseAttack = baseAttack;
        this.baseDefense = baseDefense;
    }

    public String getDisplayName() { return displayName; }
    public String getIcon() { return icon; }
    public String getDescription() { return description; }
    public int getBaseHp() { return baseHp; }
    public int getBaseMana() { return baseMana; }
    public int getBaseAttack() { return baseAttack; }
    public int getBaseDefense() { return baseDefense; }
}
