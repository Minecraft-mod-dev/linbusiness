package org.lin114514.plugin.linbusiness;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public class CommandManager implements CommandExecutor, TabCompleter {
    private final Linbusiness plugin;
    private final DataManager dataManager;
    private final KeyCardManager keyCardManager;
    private final Economy economy;
    private Map<UUID, PendingTransfer> pendingTransfers;

    public CommandManager(Linbusiness plugin, DataManager dataManager, KeyCardManager keyCardManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.keyCardManager = keyCardManager;
        this.economy = plugin.getEconomy();
        this.pendingTransfers = new HashMap<>();

        plugin.getCommand("lb").setExecutor(this);
        plugin.getCommand("lb").setTabCompleter(this);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            showHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "new":
                return handleNewCommand(sender, args);
            case "gcard":
                return handleGcardCommand(sender, args);
            case "setp":
                return handleSetpCommand(sender, args);
            case "info":
                return handleInfoCommand(sender, args);
            case "m-i":
                return handleMoneyInCommand(sender, args);
            case "m-m":
                return handleMoneyMoveCommand(sender, args);
            case "m-o":
                return handleMoneyOutCommand(sender, args);
            default:
                sender.sendMessage("§c未知子命令! 使用 /lb help 查看帮助");
                return true;
        }
    }

    private void showHelp(CommandSender sender) {
        sender.sendMessage("§6========== LinBusiness 帮助菜单 ==========");
        sender.sendMessage("§e/lb help §7- 显示帮助菜单");
        sender.sendMessage("§e/lb new <组织名> <组织ID> <x1> <y1> <z1> <x2> <y2> <z2> §7- 创建新组织");
        sender.sendMessage("§e/lb gcard <组织ID> §7- 获取组织钥匙卡(仅管理员)");
        sender.sendMessage("§e/lb setp <x> <y> <z> <组织ID> §7- 设置传送点(仅管理员)");
        sender.sendMessage("§e/lb info <组织ID> §7- 查看组织信息");
        sender.sendMessage("§e/lb m-i <组织ID> <金额> §7- 存入资金到组织");
        sender.sendMessage("§e/lb m-m <目标组织ID> <源组织ID> <金额> §7- 组织间转账");
        sender.sendMessage("§e/lb m-o <组织ID> <金额> §7- 从组织提现");
        sender.sendMessage("§6==========================================");
    }

    private boolean handleNewCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§c该命令只能由玩家执行!");
            return true;
        }

        if (!sender.hasPermission("linbusiness.admin")) {
            sender.sendMessage("§c你没有权限执行此命令!");
            return true;
        }

        if (args.length != 9) {
            sender.sendMessage("§c用法: /lb new <组织名> <组织ID> <x1> <y1> <z1> <x2> <y2> <z2>");
            return true;
        }

        String orgName = args[1];
        String orgId = args[2];

        if (orgId.contains(" ") || !orgId.matches("[a-zA-Z0-9_-]+")) {
            sender.sendMessage("§c组织ID不能包含空格或特殊字符!");
            return true;
        }

        try {
            int x1 = Integer.parseInt(args[3]);
            int y1 = Integer.parseInt(args[4]);
            int z1 = Integer.parseInt(args[5]);
            int x2 = Integer.parseInt(args[6]);
            int y2 = Integer.parseInt(args[7]);
            int z2 = Integer.parseInt(args[8]);

            Player player = (Player) sender;
            World world = player.getWorld();

            Location b = new Location(world, x1, y1, z1);
            Location e = new Location(world, x2, y2, z2);
            Location t = new Location(world, (x1 + x2) / 2.0, Math.min(y1, y2) + 2, (z1 + z2) / 2.0);

            Organization newOrg = new Organization(orgId, orgName, player.getName(), b, e, t, world.getName());

            if (!dataManager.addOrganization(newOrg)) {
                sender.sendMessage("§c创建失败! 组织ID已存在或领地与其他组织重叠!");
                return true;
            }

            sender.sendMessage("§a组织创建成功!");
            sender.sendMessage("§7组织名: §f" + orgName);
            sender.sendMessage("§7组织ID: §f" + orgId);
            sender.sendMessage("§7领地范围: (" + x1 + ", " + y1 + ", " + z1 + ") 到 (" + x2 + ", " + y2 + ", " + z2 + ")");
            sender.sendMessage("§7默认传送点: (" + t.getBlockX() + ", " + t.getBlockY() + ", " + t.getBlockZ() + ")");

        } catch (NumberFormatException e) {
            sender.sendMessage("§c坐标必须是整数!");
        }

        return true;
    }

    private boolean handleGcardCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§c该命令只能由玩家执行!");
            return true;
        }

        if (args.length != 2) {
            sender.sendMessage("§c用法: /lb gcard <组织ID>");
            return true;
        }

        String orgId = args[1];
        Organization org = dataManager.getOrganization(orgId);

        if (org == null) {
            sender.sendMessage("§c组织不存在!");
            return true;
        }

        Player player = (Player) sender;
        if (!player.getName().equals(org.getAdmin()) && !player.hasPermission("linbusiness.admin")) {
            sender.sendMessage("§c只有组织管理员可以获取钥匙卡!");
            return true;
        }

        ItemStack keyCard = keyCardManager.createKeyCard(orgId, org.getName());
        player.getInventory().addItem(keyCard);
        player.sendMessage("§a已获得组织 §e" + org.getName() + " §a的钥匙卡!");

        return true;
    }

    private boolean handleSetpCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§c该命令只能由玩家执行!");
            return true;
        }

        if (args.length != 5) {
            sender.sendMessage("§c用法: /lb setp <x> <y> <z> <组织ID>");
            return true;
        }

        String orgId = args[4];
        Organization org = dataManager.getOrganization(orgId);

        if (org == null) {
            sender.sendMessage("§c组织不存在!");
            return true;
        }

        Player player = (Player) sender;
        if (!player.getName().equals(org.getAdmin()) && !player.hasPermission("linbusiness.admin")) {
            sender.sendMessage("§c只有组织管理员可以设置传送点!");
            return true;
        }

        try {
            int x = Integer.parseInt(args[1]);
            int y = Integer.parseInt(args[2]);
            int z = Integer.parseInt(args[3]);

            Location newTp = new Location(player.getWorld(), x, y, z);
            org.setT(newTp);
            dataManager.updateOrganization(orgId, org);

            sender.sendMessage("§a传送点设置成功!");
            sender.sendMessage("§7新传送点: (" + x + ", " + y + ", " + z + ")");

        } catch (NumberFormatException e) {
            sender.sendMessage("§c坐标必须是整数!");
        }

        return true;
    }

    private boolean handleInfoCommand(CommandSender sender, String[] args) {
        if (args.length != 2) {
            sender.sendMessage("§c用法: /lb info <组织ID>");
            return true;
        }

        String orgId = args[1];
        Organization org = dataManager.getOrganization(orgId);

        if (org == null) {
            sender.sendMessage("§c组织不存在!");
            return true;
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage("§c该命令只能由玩家执行!");
            return true;
        }

        Player player = (Player) sender;
        if (!player.getName().equals(org.getAdmin()) && !player.hasPermission("linbusiness.member")) {
            sender.sendMessage("§c你没有权限查看此组织信息!");
            return true;
        }

        sender.sendMessage("§6========== 组织信息 ==========");
        sender.sendMessage("§e组织名称: §f" + org.getName());
        sender.sendMessage("§e组织ID: §f" + org.getId());
        sender.sendMessage("§e管理员: §f" + org.getAdmin());
        sender.sendMessage("§e世界: §f" + org.getWorldName());
        sender.sendMessage("§e领地起点: §f(" + org.getB().getBlockX() + ", " + org.getB().getBlockY() + ", " + org.getB().getBlockZ() + ")");
        sender.sendMessage("§e领地终点: §f(" + org.getE().getBlockX() + ", " + org.getE().getBlockY() + ", " + org.getE().getBlockZ() + ")");
        sender.sendMessage("§e传送点: §f(" + org.getT().getBlockX() + ", " + org.getT().getBlockY() + ", " + org.getT().getBlockZ() + ")");
        sender.sendMessage("§e组织资金: §f$" + org.getMoney());
        sender.sendMessage("§6===============================");

        return true;
    }

    private boolean handleMoneyInCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§c该命令只能由玩家执行!");
            return true;
        }

        if (args.length != 3) {
            sender.sendMessage("§c用法: /lb m-i <组织ID> <金额>");
            return true;
        }

        Player player = (Player) sender;
        String orgId = args[1];
        Organization org = dataManager.getOrganization(orgId);

        if (org == null) {
            sender.sendMessage("§c组织不存在!");
            return true;
        }

        if (!player.getName().equals(org.getAdmin())) {
            sender.sendMessage("§c只有组织管理员可以操作资金!");
            return true;
        }

        double amount;
        try {
            amount = Double.parseDouble(args[2]);
        } catch (NumberFormatException e) {
            sender.sendMessage("§c金额必须是数字!");
            return true;
        }

        if (amount <= 0) {
            sender.sendMessage("§c金额必须大于0!");
            return true;
        }

        if (!economy.has(player, amount)) {
            sender.sendMessage("§c你的余额不足! 当前余额: §e$" + economy.getBalance(player));
            return true;
        }

        economy.withdrawPlayer(player, amount);
        org.addMoney(amount);
        dataManager.updateOrganization(orgId, org);

        sender.sendMessage("§a成功存入 §e$" + amount + " §a到组织 §e" + org.getName());
        sender.sendMessage("§7组织当前资金: §e$" + org.getMoney());
        sender.sendMessage("§7你的当前余额: §e$" + economy.getBalance(player));

        return true;
    }

    private boolean handleMoneyMoveCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§c该命令只能由玩家执行!");
            return true;
        }

        if (args.length == 2 && args[1].equalsIgnoreCase("confirm")) {
            return confirmMoneyTransfer(sender);
        }

        if (args.length != 4) {
            sender.sendMessage("§c用法: /lb m-m <目标组织ID> <源组织ID> <金额>");
            sender.sendMessage("§c确认后使用: /lb m-m confirm");
            return true;
        }

        Player player = (Player) sender;
        String toOrgId = args[1];
        String fromOrgId = args[2];
        double amount;

        try {
            amount = Double.parseDouble(args[3]);
        } catch (NumberFormatException e) {
            sender.sendMessage("§c金额必须是数字!");
            return true;
        }

        if (amount <= 0) {
            sender.sendMessage("§c金额必须大于0!");
            return true;
        }

        Organization fromOrg = dataManager.getOrganization(fromOrgId);
        Organization toOrg = dataManager.getOrganization(toOrgId);

        if (fromOrg == null || toOrg == null) {
            sender.sendMessage("§c组织不存在!");
            return true;
        }

        if (!player.getName().equals(fromOrg.getAdmin()) || !player.getName().equals(toOrg.getAdmin())) {
            sender.sendMessage("§c你必须同时是两个组织的管理员才能转账!");
            return true;
        }

        if (fromOrg.getMoney() < amount) {
            sender.sendMessage("§c组织资金不足! 当前资金: §e$" + fromOrg.getMoney());
            return true;
        }

        pendingTransfers.put(player.getUniqueId(), new PendingTransfer(fromOrgId, toOrgId, amount));

        sender.sendMessage("§6========== 转账确认 ==========");
        sender.sendMessage("§e从: §f" + fromOrg.getName() + " (§e$" + fromOrg.getMoney() + "§f)");
        sender.sendMessage("§e到: §f" + toOrg.getName() + " (§e$" + toOrg.getMoney() + "§f)");
        sender.sendMessage("§e金额: §e$" + amount);
        sender.sendMessage("§7请在30秒内输入 §e/lb m-m confirm §7确认转账");
        sender.sendMessage("§6==============================");

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            pendingTransfers.remove(player.getUniqueId());
            sender.sendMessage("§c转账请求已过期!");
        }, 600L);

        return true;
    }

    private boolean confirmMoneyTransfer(CommandSender sender) {
        Player player = (Player) sender;
        UUID playerId = player.getUniqueId();

        if (!pendingTransfers.containsKey(playerId)) {
            sender.sendMessage("§c没有待确认的转账请求!");
            return true;
        }

        PendingTransfer transfer = pendingTransfers.remove(playerId);
        Organization fromOrg = dataManager.getOrganization(transfer.fromOrgId);
        Organization toOrg = dataManager.getOrganization(transfer.toOrgId);

        if (fromOrg == null || toOrg == null) {
            sender.sendMessage("§c组织不存在，转账失败!");
            return true;
        }

        if (fromOrg.getMoney() < transfer.amount) {
            sender.sendMessage("§c组织资金不足，转账失败!");
            return true;
        }

        fromOrg.removeMoney(transfer.amount);
        toOrg.addMoney(transfer.amount);

        dataManager.updateOrganization(transfer.fromOrgId, fromOrg);
        dataManager.updateOrganization(transfer.toOrgId, toOrg);

        sender.sendMessage("§a转账成功!");
        sender.sendMessage("§e" + fromOrg.getName() + " §7剩余资金: §e$" + fromOrg.getMoney());
        sender.sendMessage("§e" + toOrg.getName() + " §7当前资金: §e$" + toOrg.getMoney());

        return true;
    }

    private boolean handleMoneyOutCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§c该命令只能由玩家执行!");
            return true;
        }

        if (args.length != 3) {
            sender.sendMessage("§c用法: /lb m-o <组织ID> <金额>");
            return true;
        }

        Player player = (Player) sender;
        String orgId = args[1];
        Organization org = dataManager.getOrganization(orgId);

        if (org == null) {
            sender.sendMessage("§c组织不存在!");
            return true;
        }

        if (!player.getName().equals(org.getAdmin())) {
            sender.sendMessage("§c只有组织管理员可以操作资金!");
            return true;
        }

        double amount;
        try {
            amount = Double.parseDouble(args[2]);
        } catch (NumberFormatException e) {
            sender.sendMessage("§c金额必须是数字!");
            return true;
        }

        if (amount <= 0) {
            sender.sendMessage("§c金额必须大于0!");
            return true;
        }

        if (org.getMoney() < amount) {
            sender.sendMessage("§c组织资金不足! 当前资金: §e$" + org.getMoney());
            return true;
        }

        org.removeMoney(amount);
        economy.depositPlayer(player, amount);
        dataManager.updateOrganization(orgId, org);

        sender.sendMessage("§a成功从组织 §e" + org.getName() + " §a提现 §e$" + amount);
        sender.sendMessage("§7组织当前资金: §e$" + org.getMoney());
        sender.sendMessage("§7你的当前余额: §e$" + economy.getBalance(player));

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            List<String> subCommands = Arrays.asList("help", "new", "gcard", "setp", "info", "m-i", "m-m", "m-o");
            return subCommands.stream()
                .filter(cmd -> cmd.startsWith(args[0].toLowerCase()))
                .collect(Collectors.toList());
        }

        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("gcard") || args[0].equalsIgnoreCase("info") ||
                args[0].equalsIgnoreCase("m-i") || args[0].equalsIgnoreCase("m-o")) {
                return dataManager.getOrganizationsInWorld(((Player) sender).getWorld().getName())
                    .keySet().stream()
                    .filter(id -> id.startsWith(args[1]))
                    .collect(Collectors.toList());
            }
        }

        return completions;
    }

    private static class PendingTransfer {
        String fromOrgId;
        String toOrgId;
        double amount;

        PendingTransfer(String fromOrgId, String toOrgId, double amount) {
            this.fromOrgId = fromOrgId;
            this.toOrgId = toOrgId;
            this.amount = amount;
        }
    }
}
