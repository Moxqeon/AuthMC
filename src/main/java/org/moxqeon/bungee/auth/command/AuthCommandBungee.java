package org.moxqeon.bungee.auth.command;

import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.plugin.Command;
import org.moxqeon.auth.AuthMC;
import org.moxqeon.bukkit.auth.command.AuthCommandBukkitExecutor;

/**
 * BungeeCord 端 {@code /authmc:auth} 命令（别名 {@code /auth}），
 * 目前提供 {@code service} 子命令用于检查代理端认证服务是否在线。
 *
 * @see AuthCommandBukkitExecutor
 */
public final class AuthCommandBungee extends Command {
    /**
     * 注册 {@code auth} 命令及其权限与别名。
     */
    public AuthCommandBungee() {
        super("authmc:auth", "authmc.command.auth", "auth");
    }


    @Override public void execute(CommandSender sender, String[] args) {
        if (args.length == 0) return;
        if (args[0].equals("service")) {
            if (AuthMC.instance().authManager.getAuthService() != null) sender.sendMessage("Service is online");
            else sender.sendMessage("Service is offline");
        }
    }
}