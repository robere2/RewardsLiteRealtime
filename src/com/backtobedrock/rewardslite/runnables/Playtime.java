package com.backtobedrock.rewardslite.runnables;

import com.backtobedrock.rewardslite.Rewardslite;
import com.backtobedrock.rewardslite.domain.RewardData;
import com.backtobedrock.rewardslite.domain.data.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.List;

public class Playtime extends BukkitRunnable {
    private final Rewardslite plugin;
    private final Player player;
    private final PlayerData playerData;
    private final List<RewardData> rewards;

    private long lastSavedMillis = System.currentTimeMillis();
    private long lastUpdatedMillis = System.currentTimeMillis();

    public Playtime(Player player, PlayerData playerData) {
        this.plugin = JavaPlugin.getPlugin(Rewardslite.class);
        this.player = player;
        this.playerData = playerData;
        this.rewards = this.playerData.getRewards();
    }

    public void start() {
        this.runTaskTimer(this.plugin, 0, 20);
    }

    public void stop() {
        this.cancel();
    }

    @Override
    public void run() {
        long now = System.currentTimeMillis();
        long elapsed = now - this.lastUpdatedMillis;
        this.lastUpdatedMillis = now;

        // This function slows down with TPS. As a quick patch, estimate real the number
        // of ticks that would've passed without lag, based on clock
        int realTicksElapsed = (int) (elapsed / 50);

        if (this.playerData.isAfk()) {
            this.playerData.increaseAfkTime(realTicksElapsed);
        } else {
            this.playerData.increasePlaytime(realTicksElapsed);
        }

        boolean alteredRewards = false;
        for (RewardData rewardData : this.rewards) {
            if (!rewardData.hasCountedPrevious()) {
                rewardData.countPrevious(this.player, this.playerData);
                continue;
            }

            if (this.player.getLocation().getWorld() != null && rewardData.getDisableGainingPlaytimeInWorlds().contains(this.player.getLocation().getWorld().getName().toLowerCase())) {
                continue;
            }

            if((this.playerData.isAfk() && rewardData.isCountAfk()) || !this.playerData.isAfk()) {
                alteredRewards = rewardData.decreaseTimeLeft(realTicksElapsed, this.player, false) || alteredRewards;
            }
        }

        if (alteredRewards) {
            this.plugin.getPlayerRepository().updatePlayerData(this.playerData);
        }

        if (now - this.lastSavedMillis >= 300_000) {
            this.lastSavedMillis = now;
            this.plugin.getPlayerRepository().updatePlayerData(this.playerData);
        }
    }
}
