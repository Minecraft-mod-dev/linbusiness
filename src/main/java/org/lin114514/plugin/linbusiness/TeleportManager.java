package org.lin114514.plugin.linbusiness;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TeleportManager {
    private final Linbusiness plugin;
    private final DataManager dataManager;
    private final KeyCardManager keyCardManager;
    private Map<UUID, Long> lastTeleportTime;
    private static final long TELEPORT_COOLDOWN = 3000; // 3秒冷却

    public TeleportManager(Linbusiness plugin, DataManager dataManager, KeyCardManager keyCardManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.keyCardManager = keyCardManager;
        this.lastTeleportTime = new HashMap<>();

        startTeleportCheck();
    }

    private void startTeleportCheck() {
        new BukkitRunnable() {
            @Override
            public void run() {
                checkAllPlayers();
            }
        }.runTaskTimer(plugin, 0L, 10L); // 每0.5秒检查一次
    }

    private void checkAllPlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            checkPlayerTeleport(player);
        }
    }

    private void checkPlayerTeleport(Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();

        if (!keyCardManager.isKeyCard(mainHand)) {
            return;
        }

        String orgId = keyCardManager.getOrgIdFromCard(mainHand);
        if (orgId == null) {
            return;
        }

        Organization org = dataManager.getOrganization(orgId);
        if (org == null) {
            return;
        }

        if (!player.getWorld().getName().equals(org.getWorldName())) {
            return;
        }

        if (!org.isPlayerInArea(player.getLocation())) {
            return;
        }

        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();
        Long lastTime = lastTeleportTime.get(playerId);

        if (lastTime != null && (currentTime - lastTime) < TELEPORT_COOLDOWN) {
            return;
        }

        teleportPlayer(player, org.getT());
        lastTeleportTime.put(playerId, currentTime);

        player.sendTitle("§a传送成功!", "§e请不要继续手持钥匙卡", 10, 40, 10);
    }

    private void teleportPlayer(Player player, Location target) {
        Location teleportLoc = target.clone();
        teleportLoc.setWorld(player.getWorld());
        teleportLoc.setYaw(player.getLocation().getYaw());
        teleportLoc.setPitch(player.getLocation().getPitch());

        player.teleport(teleportLoc);
    }

    public void clearCooldown(UUID playerId) {
        lastTeleportTime.remove(playerId);
    }
}
