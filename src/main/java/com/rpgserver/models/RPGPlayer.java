package com.rpgserver.models;

import java.util.*;

public class RPGPlayer {
    private final UUID uuid;
    private String name;
    private PlayerClass playerClass;
    private int level;
    private long experience;
    private int hp;
    private int maxHp;
    private int mana;
    private int maxMana;
    private int attack;
    private int defense;
    private int statPoints;
    private int skillPoints;
    // 무기 장착 보너스 (저장 안 함 - 장착 시 계산)
    private transient int weaponAttackBonus  = 0;
    private transient int weaponDefenseBonus = 0;
    private transient int weaponHpBonus      = 0;
    private transient int weaponManaBonus    = 0;
    private Map<String, Long> skillCooldowns;
    private Map<String, Integer> skillLevels; // 0=잠김, 1~5=해금+레벨
    private Set<String> completedQuests;
    private Map<String, Object> activeQuests;
    private String partyId;

    public RPGPlayer(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
        this.playerClass = PlayerClass.NONE;
        this.level = 1;
        this.experience = 0;
        this.statPoints = 0;
        this.skillPoints = 0;
        this.partyId = null;
        this.skillCooldowns = new HashMap<>();
        this.skillLevels = new HashMap<>();
        this.completedQuests = new HashSet<>();
        this.activeQuests = new HashMap<>();
        applyClassStats();
    }

    public void applyClassStats() {
        int bonus = (level - 1) * 10;
        this.maxHp = playerClass.getBaseHp() + bonus;
        this.maxMana = playerClass.getBaseMana() + bonus / 2;
        this.attack = playerClass.getBaseAttack() + (level - 1) * 2;
        this.defense = playerClass.getBaseDefense() + (level - 1) * 2;
        this.hp = maxHp;
        this.mana = maxMana;
    }

    // 레벨업 시 true 반환, 레벨업 정보도 반환
    public boolean addExperience(long amount) {
        this.experience += amount;
        long requiredExp = getRequiredExperience();
        if (this.experience >= requiredExp) {
            this.experience -= requiredExp;
            this.level++;
            this.statPoints += 3;
            // 5레벨마다 스킬 포인트 보너스
            this.skillPoints += (this.level % 5 == 0) ? 2 : 1;
            applyClassStats();
            return true;
        }
        return false;
    }

    public long getRequiredExperience() {
        return (long) (100 * Math.pow(1.5, level - 1));
    }

    // 스킬 레벨 조회 (0=잠김)
    public int getSkillLevel(String skillId) {
        return skillLevels.getOrDefault(skillId, 0);
    }

    public void setSkillLevel(String skillId, int level) {
        skillLevels.put(skillId, level);
    }

    public boolean isSkillOnCooldown(String skillId) {
        Long cooldownEnd = skillCooldowns.get(skillId);
        if (cooldownEnd == null) return false;
        return System.currentTimeMillis() < cooldownEnd;
    }

    public void setSkillCooldown(String skillId, int seconds) {
        skillCooldowns.put(skillId, System.currentTimeMillis() + (seconds * 1000L));
    }

    public long getRemainingCooldown(String skillId) {
        Long cooldownEnd = skillCooldowns.get(skillId);
        if (cooldownEnd == null) return 0;
        long remaining = (cooldownEnd - System.currentTimeMillis()) / 1000;
        return Math.max(0, remaining);
    }

    // Getter / Setter
    public UUID getUuid() { return uuid; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public PlayerClass getPlayerClass() { return playerClass; }
    public void setPlayerClass(PlayerClass playerClass) {
        this.playerClass = playerClass;
        applyClassStats();
    }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    public long getExperience() { return experience; }
    public void setExperience(long experience) { this.experience = experience; }
    public int getHp() { return hp; }
    public void setHp(int hp) { this.hp = Math.max(0, Math.min(hp, maxHp)); }
    public int getMaxHp() { return maxHp; }
    public void setMaxHp(int maxHp) { this.maxHp = maxHp; }
    public int getMana() { return mana; }
    public void setMana(int mana) { this.mana = Math.max(0, Math.min(mana, maxMana)); }
    public int getMaxMana() { return maxMana; }
    public void setMaxMana(int maxMana) { this.maxMana = maxMana; }
    public int getAttack() { return attack; }
    public void setAttack(int attack) { this.attack = attack; }
    public int getDefense() { return defense; }
    public void setDefense(int defense) { this.defense = defense; }
    public int getStatPoints() { return statPoints; }
    public void setStatPoints(int statPoints) { this.statPoints = statPoints; }
    public int getSkillPoints() { return skillPoints; }
    public void setSkillPoints(int skillPoints) { this.skillPoints = skillPoints; }
    // 무기 보너스 getter/setter
    public int getWeaponAttackBonus()           { return weaponAttackBonus; }
    public void setWeaponAttackBonus(int v)     { this.weaponAttackBonus  = v; }
    public int getWeaponDefenseBonus()          { return weaponDefenseBonus; }
    public void setWeaponDefenseBonus(int v)    { this.weaponDefenseBonus = v; }
    public int getWeaponHpBonus()               { return weaponHpBonus; }
    public void setWeaponHpBonus(int v)         { this.weaponHpBonus      = v; }
    public int getWeaponManaBonus()             { return weaponManaBonus; }
    public void setWeaponManaBonus(int v)       { this.weaponManaBonus    = v; }
    // 무기 포함 실제 공격/방어력
    public int getEffectiveAttack()  { return attack  + weaponAttackBonus; }
    public int getEffectiveDefense() { return defense + weaponDefenseBonus; }
    public String getPartyId() { return partyId; }
    public void setPartyId(String partyId) { this.partyId = partyId; }
    public Map<String, Integer> getSkillLevels() { return skillLevels; }
    public Set<String> getCompletedQuests() { return completedQuests; }
    public Map<String, Object> getActiveQuests() { return activeQuests; }
}
