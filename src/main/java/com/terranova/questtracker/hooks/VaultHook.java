package com.terranova.questtracker.hooks;

import com.terranova.questtracker.QuestTracker;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public class VaultHook {

    private final QuestTracker plugin;
    private Economy economy;

    public VaultHook(QuestTracker plugin) {
        this.plugin = plugin;
    }

    public boolean setupEconomy() {
        if (plugin.getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }

        RegisteredServiceProvider<Economy> rsp = plugin.getServer()
                .getServicesManager()
                .getRegistration(Economy.class);

        if (rsp == null) {
            return false;
        }

        economy = rsp.getProvider();
        return economy != null;
    }

    public boolean isEnabled() {
        return economy != null;
    }

    public Economy getEconomy() {
        return economy;
    }

    /**
     * Deposit money to a player's account
     */
    public boolean depositMoney(Player player, double amount) {
        if (!isEnabled()) return false;
        if (amount <= 0) return false;

        return economy.depositPlayer(player, amount).transactionSuccess();
    }

    /**
     * Withdraw money from a player's account
     */
    public boolean withdrawMoney(Player player, double amount) {
        if (!isEnabled()) return false;
        if (amount <= 0) return false;

        return economy.withdrawPlayer(player, amount).transactionSuccess();
    }

    /**
     * Get player's balance
     */
    public double getBalance(Player player) {
        if (!isEnabled()) return 0;

        return economy.getBalance(player);
    }

    /**
     * Check if player has enough money
     */
    public boolean hasEnough(Player player, double amount) {
        if (!isEnabled()) return false;

        return economy.has(player, amount);
    }

    /**
     * Format currency amount
     */
    public String format(double amount) {
        if (!isEnabled()) return String.format("$%.2f", amount);

        return economy.format(amount);
    }
}
