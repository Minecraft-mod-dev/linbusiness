package org.lin114514.plugin.linbusiness;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;
import java.util.List;

public class KeyCardManager {
    private final Linbusiness plugin;
    private NamespacedKey orgIdKey;

    public KeyCardManager(Linbusiness plugin) {
        this.plugin = plugin;
        this.orgIdKey = new NamespacedKey(plugin, "org_id");
    }

    public ItemStack createKeyCard(String orgId, String orgName) {
        ItemStack card = new ItemStack(Material.PAPER);
        ItemMeta meta = card.getItemMeta();

        if (meta != null) {
            meta.setDisplayName("§6组织钥匙卡 - §e" + orgName);
            meta.setLore(Arrays.asList(
                "§7组织ID: §f" + orgId,
                "§7右键使用或手持触发传送",
                "",
                "§6管理员专属物品"
            ));
            meta.getPersistentDataContainer().set(orgIdKey, PersistentDataType.STRING, orgId);
            card.setItemMeta(meta);
        }

        return card;
    }

    public String getOrgIdFromCard(ItemStack card) {
        if (card == null || card.getType() != Material.PAPER) {
            return null;
        }

        ItemMeta meta = card.getItemMeta();
        if (meta == null) {
            return null;
        }

        return meta.getPersistentDataContainer().get(orgIdKey, PersistentDataType.STRING);
    }

    public boolean isKeyCard(ItemStack card) {
        if (card == null || card.getType() != Material.PAPER) {
            return false;
        }

        ItemMeta meta = card.getItemMeta();
        if (meta == null) {
            return false;
        }

        return meta.getPersistentDataContainer().has(orgIdKey, PersistentDataType.STRING);
    }
}
