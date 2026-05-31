package com.rpgserver.models;

import org.bukkit.Material;

public class RPGWeapon {
    private final String id;
    private final String name;
    private final WeaponRarity rarity;
    private final Material material;
    private final PlayerClass requiredClass; // null = 모든 직업
    private final int requiredLevel;
    private final int attackBonus;
    private final int defenseBonus;
    private final int hpBonus;
    private final int manaBonus;
    private final String specialEffect;

    public RPGWeapon(String id, String name, WeaponRarity rarity, Material material,
                     PlayerClass requiredClass, int requiredLevel,
                     int attackBonus, int defenseBonus, int hpBonus, int manaBonus,
                     String specialEffect) {
        this.id            = id;
        this.name          = name;
        this.rarity        = rarity;
        this.material      = material;
        this.requiredClass = requiredClass;
        this.requiredLevel = requiredLevel;
        this.attackBonus   = attackBonus;
        this.defenseBonus  = defenseBonus;
        this.hpBonus       = hpBonus;
        this.manaBonus     = manaBonus;
        this.specialEffect = specialEffect;
    }

    public String       getId()            { return id; }
    public String       getName()          { return name; }
    public WeaponRarity getRarity()        { return rarity; }
    public Material     getMaterial()      { return material; }
    public PlayerClass  getRequiredClass() { return requiredClass; }
    public int          getRequiredLevel() { return requiredLevel; }
    public int          getAttackBonus()   { return attackBonus; }
    public int          getDefenseBonus()  { return defenseBonus; }
    public int          getHpBonus()       { return hpBonus; }
    public int          getManaBonus()     { return manaBonus; }
    public String       getSpecialEffect() { return specialEffect; }
}
