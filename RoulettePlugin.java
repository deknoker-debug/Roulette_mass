package ru.server.roulette;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public final class RoulettePlugin extends JavaPlugin {

    private boolean running;
    private List<String> prizes;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadPrizes();

        getCommand("rulete").setExecutor(this);
        getLogger().info("Roulette enabled!");
    }

    private void loadPrizes() {
        prizes = getConfig().getStringList("prizes")
                .stream()
                .map(s -> s.toLowerCase(Locale.ROOT))
                .filter(s -> s.matches("[a-z0-9_-]+"))
                .distinct()
                .toList();
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!sender.hasPermission("roulette.admin")) {
            sender.sendMessage("§cНет прав!");
            return true;
        }

        if (args.length != 1) {
            sender.sendMessage("§6Использование: §e/rulete <приз>");
            sender.sendMessage("§eПризы: §f" + String.join(", ", prizes));
            return true;
        }

        String prize = args[0].toLowerCase(Locale.ROOT);

        if (!prizes.contains(prize)) {
            sender.sendMessage("§cТакого приза нет!");
            return true;
        }

        if (running) {
            sender.sendMessage("§cРулетка уже запущена!");
            return true;
        }

        List<Player> players =
                new ArrayList<>(Bukkit.getOnlinePlayers());

        if (players.isEmpty()) {
            sender.sendMessage("§cНет игроков онлайн!");
            return true;
        }

        startRoulette(players, prize);
        return true;
    }

    private void startRoulette(
            List<Player> players,
            String prize
    ) {
        running = true;

        int total = Math.max(10,
                getConfig().getInt("animation.steps", 50));

        long start = Math.max(1,
                getConfig().getLong("animation.start-interval-ticks", 2));

        long end = Math.max(start,
                getConfig().getLong("animation.end-interval-ticks", 12));

        new BukkitRunnable() {
            int step = 0;
            int index = 0;

            @Override
            public void run() {
                players.removeIf(p -> !p.isOnline());

                if (players.isEmpty()) {
                    Bukkit.broadcastMessage(
                            "§cРулетка отменена: игроков не осталось!"
                    );
                    running = false;
                    cancel();
                    return;
                }

                if (step >= total) {
                    Player winner = players.get(
                            ThreadLocalRandom.current()
                                    .nextInt(players.size())
                    );

                    Bukkit.broadcastMessage(
                            "§6§lРУЛЕТКА §8» §eПобедитель: §a"
                            + winner.getName()
                            + " §7| Приз: §6" + prize
                    );

                    Bukkit.dispatchCommand(
                            Bukkit.getConsoleSender(),
                            "lp user " + winner.getName()
                            + " parent add " + prize
                    );

                    running = false;
                    cancel();
                    return;
                }

                Player current = players.get(
                        index % players.size()
                );

                for (Player player : Bukkit.getOnlinePlayers()) {
                    player.sendTitle(
                            "§6§lРУЛЕТКА",
                            "§e" + current.getName(),
                            0, 8, 2
                    );
                }

                step++;
                index++;

                double progress = (double) step / total;

                long delay = Math.round(
                        start + (end - start)
                        * progress * progress
                );

                runTaskLater(RoulettePlugin.this, delay);
                cancel();
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    @Override
    public void onDisable() {
        running = false;
    }
}
