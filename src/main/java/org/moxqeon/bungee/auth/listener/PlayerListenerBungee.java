package org.moxqeon.bungee.auth.listener;

import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.ServerConnectEvent;
import net.md_5.bungee.api.event.ServerDisconnectEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;
import org.jetbrains.annotations.NotNull;
import org.moxqeon.auth.module.bridge.AuthSync;
import org.moxqeon.bungee.auth.AuthBungee;
import org.moxqeon.bungee.auth.core.AuthServiceBungee;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.function.Supplier;

/**
 * BungeeCord 代理端玩家监听器，处理跨服连接与退出事件。
 *
 * <p>核心逻辑：
 * <ul>
 *   <li>{@link ServerConnectEvent} — 玩家切换服务器时，按上次 IP + 时间窗口判定是否自动放行；
 *       若不满足则下发 {@link AuthSync}(false) 强制其在当前后端重新验证；</li>
 *   <li>{@link ServerDisconnectEvent} — 记录玩家退出时间，供下次跨服免验证判定。</li>
 * </ul>
 *
 * @see AuthServiceBungee
 * @see AuthSync
 */
public final class PlayerListenerBungee implements Listener, Supplier<AuthBungee> {

    private final AuthBungee api;

    /**
     * 构造代理端玩家监听器。
     *
     * @param api 代理端插件主类
     */
    public PlayerListenerBungee(@NotNull AuthBungee api) {
        this.api = api;
    }

    /**
     * 处理玩家退出代理事件，记录退出时间。
     *
     * @param event 退出事件
     */
    @EventHandler
    public void onServerDisconnect(ServerDisconnectEvent event) {
        ProxiedPlayer player = event.getPlayer();
        AuthBungee.instance().getLogger().info("Handling player quit event for player: ${player.getName()}");
        AuthServiceBungee authService = api.get().authManager.getAuthService();
        authService.handleDisconnect(player);
    }

    /**
     * 处理玩家跨服连接事件，按 IP + 时间窗口判定是否自动放行。
     *
     * @param event 跨服连接事件
     */
    @EventHandler
    public void onServerConnect(ServerConnectEvent event) {
        ProxiedPlayer player = event.getPlayer();
        AuthBungee.instance().getLogger().info("Handling player join event for player: ${player.getName()}");
        AuthServiceBungee authService = api.get().authManager.getAuthService();
        String lastIP = authService.getIP(player.getUniqueId());
        Long lastQuitTime = authService.getLastActive(player.getUniqueId());
        boolean ipChecked = false;
        boolean loginTimeChecked = false;
        SocketAddress socketAddress = player.getSocketAddress();
        if (socketAddress instanceof InetSocketAddress address) {
            if (api.getConfig().getBoolean("Login.CheckIP") && lastIP != null && lastIP.equals(address.getHostString()))
                ipChecked = true;
            if (lastQuitTime != null && System.currentTimeMillis() - lastQuitTime < api.getConfig().getInt("Login.CheckLoginTime") * 1000L)
                loginTimeChecked = true;
            if (ipChecked && loginTimeChecked) {
                AuthBungee.instance().getLogger().info("Auto log in success for player: ${player.getName()}");
                return;
            }
        }
        AuthBungee.instance().getLogger().info("Auto log in fail for player: ${player.getName()}");
        authService.syncAuthResult(new AuthSync(player.getUniqueId(), false));
    }

    @Override public AuthBungee get() {
        return api;
    }
}