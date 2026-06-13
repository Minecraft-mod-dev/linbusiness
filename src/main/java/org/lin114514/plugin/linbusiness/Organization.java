package org.lin114514.plugin.linbusiness;

import org.bukkit.Location;
import org.bukkit.configuration.serialization.ConfigurationSerializable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Organization implements ConfigurationSerializable {
    private String id;
    private String name;
    private String admin;
    private Location b;
    private Location e;
    private Location t;
    private String worldName;
    private double money;

    public Organization(String id, String name, String admin, Location b, Location e, Location t, String worldName) {
        this.id = id;
        this.name = name;
        this.admin = admin;
        this.b = b;
        this.e = e;
        this.t = t;
        this.worldName = worldName;
        this.money = 0.0;
    }

    public Organization(String id, String name, String admin, Location b, Location e, Location t, String worldName, double money) {
        this.id = id;
        this.name = name;
        this.admin = admin;
        this.b = b;
        this.e = e;
        this.t = t;
        this.worldName = worldName;
        this.money = money;
    }

    @SuppressWarnings("unchecked")
    public Organization(Map<String, Object> map, String worldName, String orgId) {
        this.id = orgId;
        this.worldName = worldName;
        this.name = (String) map.get("name");
        this.admin = (String) map.get("admin");

        List<Integer> bList = (List<Integer>) map.get("b");
        List<Integer> eList = (List<Integer>) map.get("e");
        List<Integer> tList = (List<Integer>) map.get("t");

        this.b = new Location(null, bList.get(0), bList.get(1), bList.get(2));
        this.e = new Location(null, eList.get(0), eList.get(1), eList.get(2));
        this.t = new Location(null, tList.get(0), tList.get(1), tList.get(2));

        Object moneyObj = map.get("money");
        if (moneyObj instanceof Number) {
            this.money = ((Number) moneyObj).doubleValue();
        } else {
            this.money = 0.0;
        }
    }

    @Override
    public Map<String, Object> serialize() {
        Map<String, Object> map = new HashMap<>();
        map.put("name", name);
        map.put("admin", admin);
        map.put("b", List.of(b.getBlockX(), b.getBlockY(), b.getBlockZ()));
        map.put("e", List.of(e.getBlockX(), e.getBlockY(), e.getBlockZ()));
        map.put("t", List.of(t.getBlockX(), t.getBlockY(), t.getBlockZ()));
        map.put("money", money);
        return map;
    }

    public boolean isPlayerInArea(Location loc) {
        if (!loc.getWorld().getName().equals(worldName)) {
            return false;
        }
        double minX = Math.min(b.getX(), e.getX());
        double maxX = Math.max(b.getX(), e.getX());
        double minY = Math.min(b.getY(), e.getY());
        double maxY = Math.max(b.getY(), e.getY());
        double minZ = Math.min(b.getZ(), e.getZ());
        double maxZ = Math.max(b.getZ(), e.getZ());

        return loc.getX() >= minX && loc.getX() <= maxX &&
               loc.getY() >= minY && loc.getY() <= maxY &&
               loc.getZ() >= minZ && loc.getZ() <= maxZ;
    }

    public Location getDefaultTeleportPoint() {
        double x = (b.getX() + e.getX()) / 2.0;
        double y = Math.min(b.getY(), e.getY()) + 2;
        double z = (b.getZ() + e.getZ()) / 2.0;
        return new Location(null, x, y, z);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getAdmin() { return admin; }
    public Location getB() { return b; }
    public Location getE() { return e; }
    public Location getT() { return t; }
    public String getWorldName() { return worldName; }
    public double getMoney() { return money; }

    public void setT(Location t) { this.t = t; }
    public void setMoney(double money) { this.money = money; }
    public void addMoney(double amount) { this.money += amount; }
    public void removeMoney(double amount) { this.money -= amount; }
}
