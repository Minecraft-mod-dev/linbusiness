package org.lin114514.plugin.linbusiness;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class DataManager {
    private final Linbusiness plugin;
    private File dataFile;
    private FileConfiguration dataConfig;
    private Map<String, Map<String, Organization>> organizations;

    public DataManager(Linbusiness plugin) {
        this.plugin = plugin;
        this.organizations = new HashMap<>();
        loadData();
    }

    public void loadData() {
        dataFile = new File(plugin.getDataFolder(), "data.yml");
        if (!dataFile.exists()) {
            try {
                dataFile.getParentFile().mkdirs();
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("无法创建 data.yml: " + e.getMessage());
                return;
            }
        }

        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        organizations.clear();

        for (String worldName : dataConfig.getKeys(false)) {
            Map<String, Organization> worldOrgs = new HashMap<>();
            for (String orgId : dataConfig.getConfigurationSection(worldName).getKeys(false)) {
                try {
                    Organization org = new Organization(
                        dataConfig.getConfigurationSection(worldName + "." + orgId).getValues(true),
                        worldName,
                        orgId
                    );
                    World world = Bukkit.getWorld(worldName);
                    if (world != null) {
                        org.getB().setWorld(world);
                        org.getE().setWorld(world);
                        org.getT().setWorld(world);
                    }
                    worldOrgs.put(orgId, org);
                } catch (Exception e) {
                    plugin.getLogger().warning("加载组织 " + orgId + " 失败: " + e.getMessage());
                }
            }
            organizations.put(worldName, worldOrgs);
        }
    }

    public void saveData() {
        dataConfig = new YamlConfiguration();

        for (Map.Entry<String, Map<String, Organization>> worldEntry : organizations.entrySet()) {
            String worldName = worldEntry.getKey();
            for (Map.Entry<String, Organization> orgEntry : worldEntry.getValue().entrySet()) {
                String orgId = orgEntry.getKey();
                Organization org = orgEntry.getValue();
                dataConfig.set(worldName + "." + orgId, org.serialize());
            }
        }

        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("保存 data.yml 失败: " + e.getMessage());
        }
    }

    public boolean addOrganization(Organization org) {
        if (isOrgIdExists(org.getId())) {
            return false;
        }

        if (isAreaOverlapping(org)) {
            return false;
        }

        organizations.computeIfAbsent(org.getWorldName(), k -> new HashMap<>());
        organizations.get(org.getWorldName()).put(org.getId(), org);
        saveData();
        return true;
    }

    public boolean isOrgIdExists(String orgId) {
        for (Map<String, Organization> worldOrgs : organizations.values()) {
            if (worldOrgs.containsKey(orgId)) {
                return true;
            }
        }
        return false;
    }

    public boolean isAreaOverlapping(Organization newOrg) {
        Map<String, Organization> worldOrgs = organizations.get(newOrg.getWorldName());
        if (worldOrgs == null) {
            return false;
        }

        for (Organization existing : worldOrgs.values()) {
            if (isTwoAreasOverlapping(newOrg, existing)) {
                return true;
            }
        }
        return false;
    }

    private boolean isTwoAreasOverlapping(Organization org1, Organization org2) {
        double minX1 = Math.min(org1.getB().getX(), org1.getE().getX());
        double maxX1 = Math.max(org1.getB().getX(), org1.getE().getX());
        double minY1 = Math.min(org1.getB().getY(), org1.getE().getY());
        double maxY1 = Math.max(org1.getB().getY(), org1.getE().getY());
        double minZ1 = Math.min(org1.getB().getZ(), org1.getE().getZ());
        double maxZ1 = Math.max(org1.getB().getZ(), org1.getE().getZ());

        double minX2 = Math.min(org2.getB().getX(), org2.getE().getX());
        double maxX2 = Math.max(org2.getB().getX(), org2.getE().getX());
        double minY2 = Math.min(org2.getB().getY(), org2.getE().getY());
        double maxY2 = Math.max(org2.getB().getY(), org2.getE().getY());
        double minZ2 = Math.min(org2.getB().getZ(), org2.getE().getZ());
        double maxZ2 = Math.max(org2.getB().getZ(), org2.getE().getZ());

        return !(maxX1 < minX2 || minX1 > maxX2 ||
                 maxY1 < minY2 || minY1 > maxY2 ||
                 maxZ1 < minZ2 || minZ1 > maxZ2);
    }

    public Organization getOrganization(String orgId) {
        for (Map<String, Organization> worldOrgs : organizations.values()) {
            if (worldOrgs.containsKey(orgId)) {
                return worldOrgs.get(orgId);
            }
        }
        return null;
    }

    public Organization getOrganizationAtLocation(Location loc) {
        Map<String, Organization> worldOrgs = organizations.get(loc.getWorld().getName());
        if (worldOrgs == null) {
            return null;
        }

        for (Organization org : worldOrgs.values()) {
            if (org.isPlayerInArea(loc)) {
                return org;
            }
        }
        return null;
    }

    public Map<String, Organization> getOrganizationsInWorld(String worldName) {
        return organizations.getOrDefault(worldName, new HashMap<>());
    }

    public void updateOrganization(String orgId, Organization org) {
        for (Map<String, Organization> worldOrgs : organizations.values()) {
            if (worldOrgs.containsKey(orgId)) {
                worldOrgs.put(orgId, org);
                saveData();
                return;
            }
        }
    }
}
