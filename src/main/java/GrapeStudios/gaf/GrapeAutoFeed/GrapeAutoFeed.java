package GrapeStudios.gaf.GrapeAutoFeed;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class GrapeAutoFeed extends JavaPlugin {

    public static boolean GlobalSystemEnabled = true;
    public static HashSet<Material> GlobalBlackList = new HashSet<>();
    private final HashMap<UUID, Long> messageCooldown = new HashMap<>();

    private File playersFile;
    private FileConfiguration playersConfig;

    @Override
    public void onEnable() {
        // 1. Initial configuration setup
        saveDefaultConfig();
        loadGlobalConfig();

        // 2. Load player data from disk
        createPlayersConfig();
        loadPlayerData();

        // 3. Register command and tab completer
        GafCommand cmd = new GafCommand();
        if (getCommand("gaf") != null) {
            getCommand("gaf").setExecutor(cmd);
            getCommand("gaf").setTabCompleter(cmd);
        }

        // 4. Start the high-performance task
        startNutritionTask();

        getServer().getConsoleSender().sendMessage(ChatColor.GOLD + "[GAF] Persistent Engine Online.");
    }

    @Override
    public void onDisable() {
        // Save everything before shutdown/reload
        savePlayerData();
        saveGlobalConfig();
        getServer().getConsoleSender().sendMessage(ChatColor.RED + "[GAF] Data saved. Shutdown complete.");
    }

    private void loadGlobalConfig() {
        GlobalSystemEnabled = getConfig().getBoolean("global-system-enabled", true);
        List<String> globalList = getConfig().getStringList("global-blacklist");
        for (String s : globalList) {
            Material mat = Material.getMaterial(s);
            if (mat != null) GlobalBlackList.add(mat);
        }
    }

    private void saveGlobalConfig() {
        getConfig().set("global-system-enabled", GlobalSystemEnabled);
        List<String> list = new ArrayList<>();
        for (Material m : GlobalBlackList) list.add(m.name());
        getConfig().set("global-blacklist", list);
        saveConfig();
    }

    private void createPlayersConfig() {
        playersFile = new File(getDataFolder(), "players.yml");
        if (!playersFile.exists()) {
            playersFile.getParentFile().mkdirs();
            try {
                playersFile.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        playersConfig = YamlConfiguration.loadConfiguration(playersFile);
    }

    private void loadPlayerData() {
        // Load active players
        List<String> activePlayers = playersConfig.getStringList("active-players");
        for (String s : activePlayers) GafCommand.AutoFeedPlayers.add(UUID.fromString(s));

        // Load personal blacklists
        if (playersConfig.getConfigurationSection("blacklists") != null) {
            for (String key : playersConfig.getConfigurationSection("blacklists").getKeys(false)) {
                UUID uuid = UUID.fromString(key);
                List<String> mats = playersConfig.getStringList("blacklists." + key);
                HashSet<Material> set = new HashSet<>();
                for (String s : mats) {
                    Material m = Material.getMaterial(s);
                    if (m != null) set.add(m);
                }
                GafCommand.PlayerBlacklists.put(uuid, set);
            }
        }
    }

    public void savePlayerData() {
        // Save active status
        List<String> activeList = new ArrayList<>();
        for (UUID id : GafCommand.AutoFeedPlayers) activeList.add(id.toString());
        playersConfig.set("active-players", activeList);

        // Save blacklists
        for (Map.Entry<UUID, HashSet<Material>> entry : GafCommand.PlayerBlacklists.entrySet()) {
            List<String> mats = new ArrayList<>();
            for (Material m : entry.getValue()) mats.add(m.name());
            playersConfig.set("blacklists." + entry.getKey().toString(), mats);
        }
        try {
            playersConfig.save(playersFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void startNutritionTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!GlobalSystemEnabled) return;
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE) {
                        if (GafCommand.AutoFeedPlayers.contains(player.getUniqueId()) && player.getFoodLevel() < 19) {
                            processAutoFeed(player);
                        }
                    }
                }
            }
        }.runTaskTimer(this, 0L, 20L);
    }

    private void processAutoFeed(Player player) {
        HashSet<Material> personalList = GafCommand.PlayerBlacklists.getOrDefault(player.getUniqueId(), new HashSet<>());
        boolean found = false;

        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || !item.getType().isEdible()) continue;
            Material mat = item.getType();
            if (GlobalBlackList.contains(mat) || personalList.contains(mat)) continue;

            item.setAmount(item.getAmount() - 1);
            player.setFoodLevel(Math.min(player.getFoodLevel() + 4, 20));
            player.setSaturation(Math.min(player.getSaturation() + 4.0f, 20.0f));
            found = true;
            break;
        }

        if (!found) {
            long now = System.currentTimeMillis();
            if (now - messageCooldown.getOrDefault(player.getUniqueId(), 0L) > 10000) {
                player.sendMessage(ChatColor.RED + "[GAF] Out of food! / ¡Sin comida!");
                messageCooldown.put(player.getUniqueId(), now);
            }
        }
    }
}