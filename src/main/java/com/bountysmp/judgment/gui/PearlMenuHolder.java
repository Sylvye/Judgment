package com.bountysmp.judgment.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

final class PearlMenuHolder implements InventoryHolder {
    private Inventory inventory;
    void setInventory(Inventory inventory) { this.inventory = inventory; }
    @Override public Inventory getInventory() { return inventory; }
}
