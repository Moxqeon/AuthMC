package org.moxqeon.bukkit.auth.listener;

import ch.njol.skript.command.EffectCommandEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;
import org.moxqeon.bukkit.api.lang.Language;
import org.moxqeon.bukkit.auth.AuthBukkit;
import org.moxqeon.bukkit.auth.core.AuthServiceBukkit;

/**
 * Skript 集成监听器，拦截未验证玩家通过 Skript 的 {@code EffectCommandEvent} 执行命令。
 *
 * <p>仅当服务端安装了 Skript 且 {@link AuthBukkit} 检测到时才会注册该监听器。
 *
 * @see AuthBukkit#onEnable()
 */
public final class SkriptListener implements Listener {

    private final AuthBukkit api;

    /**
     * 构造 Skript 集成监听器。
     *
     * @param api Bukkit 插件主类
     */
    public SkriptListener(@NotNull AuthBukkit api) {
        this.api = api;
    }

    @EventHandler
    private void onEffectCommand(EffectCommandEvent event) {
        if (event.getSender() instanceof Player player) {
            AuthServiceBukkit authService = api.get().authManager.getAuthService();
            if (authService.getAuthResult(player).isAuthenticated) return;
            event.setCancelled(true);
            player.sendMessage(Language.localize(api, "Hint.EventWarning", null));
        }
    }
}