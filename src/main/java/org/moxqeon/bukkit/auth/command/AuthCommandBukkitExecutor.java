package org.moxqeon.bukkit.auth.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import org.moxqeon.auth.AuthMC;

/**
 * Bukkit 端 {@code /auth} 命令执行器，目前提供 {@code service} 子命令用于
 * 检查认证服务是否在线。
 *
 * @see org.moxqeon.bungee.auth.command.AuthCommandBungee
 */
public final class AuthCommandBukkitExecutor implements CommandExecutor {
    /**
     * 构造 Bukkit 端 {@code /auth} 命令执行器。
     */
    public AuthCommandBukkitExecutor() {
    }

    @Override public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NonNull @NotNull String[] args) {
        if (args.length == 0) return false;
        if (args[0].equals("service")) {
            if (AuthMC.instance().authManager.getAuthService() != null) sender.sendMessage("Service is online");
            else sender.sendMessage("Service is offline");
        }
        return true;
    }
}