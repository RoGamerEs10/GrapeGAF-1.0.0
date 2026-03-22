package GrapeStudios.gaf.GrapeAutoFeed;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.stream.Collectors;

public class GafCommand implements CommandExecutor, TabCompleter {

    public static HashSet<UUID> AutoFeedPlayers = new HashSet<>();
    public static HashMap<UUID, HashSet<Material>> PlayerBlacklists = new HashMap<>();

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelpMenu(sender);
            return true;
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Players only. / Solo jugadores.");
            return true;
        }

        Player player = (Player) sender;
        String sub = args[0].toLowerCase();

        switch (sub) {
            case "autofeed":
                handleAutoFeed(player, args);
                break;
            case "blacklist":
                handlePersonalBlacklist(player, args);
                break;
            case "autofeedglobal":
                handleGlobalToggle(player, args);
                break;
            case "globalblacklist":
                handleGlobalBlacklist(player, args);
                break;
            default:
                sendHelpMenu(sender);
                break;
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            completions.addAll(Arrays.asList("help", "autofeed", "blacklist"));
            if (sender.hasPermission("grape.autofeed.admin")) {
                completions.addAll(Arrays.asList("autofeedglobal", "globalblacklist"));
            }
        } else if (args.length == 2) {
            if (args[0].equalsIgnoreCase("autofeed") || args[0].equalsIgnoreCase("autofeedglobal")) {
                completions.addAll(Arrays.asList("true", "false"));
            } else if (args[0].equalsIgnoreCase("blacklist") || args[0].equalsIgnoreCase("globalblacklist")) {
                completions.addAll(Arrays.asList("add", "del"));
            }
        }
        return completions.stream()
                .filter(s -> s.startsWith(args[args.length - 1].toLowerCase()))
                .collect(Collectors.toList());
    }

    private void sendHelpMenu(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "--- GAF Help ---");
        sender.sendMessage(ChatColor.YELLOW + "/gaf autofeed <true/false> " + ChatColor.WHITE + "- Enable/Disable.");
        sender.sendMessage(ChatColor.YELLOW + "/gaf blacklist <add/del> " + ChatColor.WHITE + "- Personal list.");
        if (sender.hasPermission("grape.autofeed.admin")) {
            sender.sendMessage(ChatColor.RED + "Admin:");
            sender.sendMessage(ChatColor.YELLOW + "/gaf autofeedglobal <true/false>");
            sender.sendMessage(ChatColor.YELLOW + "/gaf globalblacklist <add/del>");
        }
    }

    private void handleAutoFeed(Player player, String[] args) {
        if (args.length == 1) {
            boolean status = AutoFeedPlayers.contains(player.getUniqueId());
            player.sendMessage(ChatColor.GOLD + "[GAF] " + ChatColor.YELLOW + "Status: " + (status ? "TRUE" : "FALSE"));
            return;
        }
        if (args[1].equalsIgnoreCase("true")) {
            AutoFeedPlayers.add(player.getUniqueId());
            player.sendMessage(ChatColor.GREEN + "AutoFeed: ENABLED / ACTIVADO");
        } else {
            AutoFeedPlayers.remove(player.getUniqueId());
            player.sendMessage(ChatColor.RED + "AutoFeed: DISABLED / DESACTIVADO");
        }
    }

    private void handlePersonalBlacklist(Player player, String[] args) {
        if (args.length < 2) return;
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType().isAir() || !item.getType().isEdible()) {
            player.sendMessage(ChatColor.RED + "Invalid item. / Item inválido.");
            return;
        }
        Material mat = item.getType();
        HashSet<Material> list = PlayerBlacklists.getOrDefault(player.getUniqueId(), new HashSet<>());
        if (args[1].equalsIgnoreCase("add")) {
            list.add(mat);
            player.sendMessage(ChatColor.RED + mat.name() + " blacklisted.");
        } else {
            list.remove(mat);
            player.sendMessage(ChatColor.GREEN + mat.name() + " unblacklisted.");
        }
        PlayerBlacklists.put(player.getUniqueId(), list);
    }

    private void handleGlobalToggle(Player player, String[] args) {
        if (!player.hasPermission("grape.autofeed.admin") || args.length < 2) return;
        GrapeAutoFeed.GlobalSystemEnabled = args[1].equalsIgnoreCase("true");
        player.sendMessage(ChatColor.AQUA + "Global System updated.");
    }

    private void handleGlobalBlacklist(Player player, String[] args) {
        if (!player.hasPermission("grape.autofeed.admin") || args.length < 2) return;
        Material mat = player.getInventory().getItemInMainHand().getType();
        if (mat.isAir() || !mat.isEdible()) return;
        if (args[1].equalsIgnoreCase("add")) GrapeAutoFeed.GlobalBlackList.add(mat);
        else GrapeAutoFeed.GlobalBlackList.remove(mat);
        player.sendMessage(ChatColor.DARK_RED + "Global Blacklist updated.");
    }
}