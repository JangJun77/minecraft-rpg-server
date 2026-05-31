package com.rpgserver.models;

public enum WeaponRarity {
    NORMAL   ("§f일반",   "§f",    5,  "§7"),
    UNCOMMON ("§a고급",   "§a",   15,  "§a"),
    RARE     ("§9희귀",   "§9",   30,  "§9"),
    EPIC     ("§5영웅",   "§5",   60,  "§5"),
    LEGENDARY("§6§l전설", "§6§l", 100, "§6");

    private final String displayName;
    private final String color;
    private final int price; // XP 레벨 가격
    private final String loreColor;

    WeaponRarity(String displayName, String color, int price, String loreColor) {
        this.displayName = displayName;
        this.color       = color;
        this.price       = price;
        this.loreColor   = loreColor;
    }

    public String getDisplayName() { return displayName; }
    public String getColor()       { return color; }
    public int    getPrice()       { return price; }
    public String getLoreColor()   { return loreColor; }
}
