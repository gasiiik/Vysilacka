package org.vysilacka;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.bukkit.ChatColor;

public class Vysilacka extends JavaPlugin implements Listener {


    private FileConfiguration config;
    private Map<Player, Boolean> vysilackaStatus;

    // Cesta k souboru historie
    private File historyFile;

    @Override
    public void onEnable() {
        getLogger().info("Vysilacka plugin byl aktivován.");

        // Zaregistruj listener
        Bukkit.getPluginManager().registerEvents(this, this);

        // Inicializace mapy pro sledování stavu vysílačky
        vysilackaStatus = new HashMap<>();

        // Načtení konfigurace
        saveDefaultConfig();
        config = getConfig();

        // Vytvoření souboru historie
        historyFile = new File(getDataFolder(), "history.yml");
        if (!historyFile.exists()) {
            try {
                historyFile.createNewFile();
            } catch (IOException e) {
                getLogger().warning("Nepodařilo se vytvořit soubor historie: " + e.getMessage());
            }
        }

        // Spustit plánovač pro mazání starých zpráv
        int retentionMinutes = config.getInt("history.retention_minutes", 10);
        Bukkit.getScheduler().runTaskTimer(this, () -> removeOldHistory(retentionMinutes), 0, 1200); // 1200 ticks = 1 min
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cTento příkaz může použít pouze hráč!");
            return true;
        }

        Player player = (Player) sender;

        // Kontrola příkazů pro zapnutí a vypnutí vysílačky
        if (command.getName().equalsIgnoreCase("vyon")) {
            zapniVysilacku(player);
            return true;
        } else if (command.getName().equalsIgnoreCase("vyoff")) {
            vypniVysilacku(player);
            return true;
        }

        // Příkaz pro oznámení
        if (command.getName().equalsIgnoreCase("vpr")) {
            return handleVprCommand(player, args);
        }

        // Pokud není dostatek argumentů pro zprávu
        if (args.length == 0) {
            player.sendMessage("§cMusíš zadat nějaký text pro zprávu!");
            return false;
        }

        String message = String.join(" ", args);

        // Načítání příkazů a prefixů z configu
        String commandName = command.getName().toLowerCase();
        if (config.contains("commands." + commandName)) {
            String prefix = config.getString("commands." + commandName + ".prefix", "[Chat]");
            String permission = config.getString("commands." + commandName + ".permission", "vysilacka." + commandName);

            for (Player p : Bukkit.getOnlinePlayers()) {
                // Zprávu pošleme všem hráčům, kteří mají oprávnění a mají zapnutou vysílačku
                if (p.hasPermission(permission) && isVysilackaOn(p)) {
                    p.sendMessage(prefix + " §r" + player.getName() + ": " + message);
                    logMessageToHistory(prefix, player.getName() + ": " + message); // Uložení zprávy do historie
                }
            }


            return true;
        }

        return false;
    }

    // Nová metoda pro zpracování příkazu /vpr
    private boolean handleVprCommand(Player player, String[] args) {
        // Oprávnění pro odeslání oznámení
        if (!player.hasPermission("vysilacka.vpr")) {
            player.sendMessage("§cNemáš oprávnění k odeslání oznámení.");
            return true;
        }

        if (args.length == 0) {
            player.sendMessage("§cMusíš zadat nějaký text pro oznámení!");
            return false;
        }

        String message = String.join(" ", args);
        String prefix = config.getString("commands.vpr.prefix", "[Oznámení]");

        for (Player p : Bukkit.getOnlinePlayers()) {
            // Zprávu pošleme všem hráčům, kteří mají oprávnění pro sledování
            if (p.hasPermission("vysilacka.all")) {
                p.sendMessage(prefix + " §r" + message);
                logMessageToHistory(prefix, player.getName() + ": " + message); // Uložení zprávy do historie
            }
        }

        return true;
    }

    private boolean mafie(Player player, String[] args) {
        // Oprávnění pro odeslání oznámení
        if (!player.hasPermission("vysilacka.vm")) {
            player.sendMessage("§cNemáš oprávnění k odeslání do chatu mafie.");
            return true;
        }

        if (args.length == 0) {
            player.sendMessage("§cMusíš zadat nějaký text!");
            return false;
        }

        String message = String.join(" ", args);
        String prefix = config.getString("commands.vm.prefix");

        for (Player p : Bukkit.getOnlinePlayers()) {
            // Zprávu pošleme všem hráčům, kteří mají oprávnění pro sledování
            if (p.hasPermission("vysilacka.vm")) {
                p.sendMessage(ChatColor.DARK_RED +  prefix  + ChatColor.WHITE +  player.getName() + ChatColor.GOLD + message);
                logMessageToHistory(prefix, player.getName() + ": " + message); // Uložení zprávy do historie
            }
        }

        return true;
    }

    // Funkce pro zapnutí vysílačky
    private void zapniVysilacku(Player player) {
        vysilackaStatus.put(player, true);
        player.sendMessage("§aVysílačka byla zapnuta.");
    }

    // Funkce pro vypnutí vysílačky
    private void vypniVysilacku(Player player) {
        vysilackaStatus.put(player, false);
        player.sendMessage("§cVysílačka byla vypnuta.");
    }

    // Kontrola, zda je vysílačka zapnutá pro daného hráče
    private boolean isVysilackaOn(Player player) {
        return vysilackaStatus.getOrDefault(player, false);
    }

    // Metoda pro automatické zapnutí vysílačky při připojení hráče
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // Zapni vysílačku pouze pokud má hráč oprávnění "vysilacka.all"
        if (player.hasPermission("vysilacka.zapnout")) {
            zapniVysilacku(player);
        }
    }

    // Metoda pro logování zpráv do historie
    private void logMessageToHistory(String prefix, String message) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(historyFile, true))) {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            writer.write(timestamp + " " + prefix + " " + message);
            writer.newLine();
        } catch (IOException e) {
            getLogger().warning("Nepodařilo se zapsat zprávu do historie: " + e.getMessage());
        }
    }

    // Metoda pro mazání starých zpráv
    private void removeOldHistory(int retentionMinutes) {
        try {
            List<String> lines = Files.readAllLines(Paths.get(historyFile.getPath()));
            LocalDateTime cutoffTime = LocalDateTime.now().minusMinutes(retentionMinutes);
            List<String> updatedLines = lines.stream()
                    .filter(line -> {
                        String timestampStr = line.split(" ")[0] + " " + line.split(" ")[1];
                        LocalDateTime timestamp = LocalDateTime.parse(timestampStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                        return timestamp.isAfter(cutoffTime);
                    })
                    .collect(Collectors.toList());

            // Přepiš soubor s aktualizovanými řádky
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(historyFile))) {
                for (String line : updatedLines) {
                    writer.write(line);
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            getLogger().warning("Nepodařilo se načíst nebo přepsat soubor historie: " + e.getMessage());
        }
    }
}
