package com.rpgserver.ui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

// 커스텀 인벤토리 GUI 식별자
public class MenuHolder implements InventoryHolder {
    public enum MenuType { MAIN, CHARACTER, SKILL, QUEST, PARTY, SHOP }

    private final MenuType type;
    private Inventory inventory;

    public MenuHolder(MenuType type) { this.type = type; }
    public MenuType getType() { return type; }

    @Override
    public Inventory getInventory() { return inventory; }
    public void setInventory(Inventory inv) { this.inventory = inv; }
}
