package org.moxqeon.bungee.auth.core;

import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.moxqeon.auth.api.IAuthResult;
import org.moxqeon.auth.api.IAuthService;
import org.moxqeon.auth.core.AuthResult;
import org.moxqeon.auth.module.bridge.AuthRequest;
import org.moxqeon.auth.module.bridge.AuthSync;
import org.moxqeon.bungee.auth.AuthBungee;
import org.moxqeon.bungee.auth.listener.PlayerListenerBungee;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * BungeeCord 代理端认证服务实现，在内存中集中维护所有在线玩家的认证结果、
 * 上次连接 IP 与上次退出时间。
 *
 * <p>代理端不执行微软验证流程，而是接收后端服务端推送的 {@link AuthSync} 结果，
 * 并在收到 {@link AuthRequest} 时回查内存映射。
 *
 * @see IAuthService
 * @see BridgeHandlerBungee
 * @see PlayerListenerBungee
 */
public final class AuthServiceBungee implements IAuthService {
    private final AuthBungee api;
    private final Map<UUID, Boolean> authResults = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastActives = new ConcurrentHashMap<>();
    private final Map<UUID, String> ipAddresses = new ConcurrentHashMap<>();

    public AuthServiceBungee(@NotNull AuthBungee api) {
        this.api = api;
    }

    @Override public @NotNull IAuthResult getAuthResult(@NotNull UUID uuid) {
        return new AuthResult(uuid, authResults.getOrDefault(uuid, false));
    }

    public void syncAuthResult(@NotNull AuthSync authSync) {
        authResults.put(authSync.uniqueId, authSync.isAuthenticated);
        ProxiedPlayer player = ProxyServer.getInstance().getPlayer(authSync.uniqueId);
        if (player == null) return;
        SocketAddress socketAddress = player.getSocketAddress();
        if (socketAddress instanceof InetSocketAddress address)
            ipAddresses.put(player.getUniqueId(), address.getHostString());
    }

    public void handleDisconnect(@NotNull ProxiedPlayer player) {
        lastActives.put(player.getUniqueId(), System.currentTimeMillis());
    }

    @Nullable public String getIP(@NotNull UUID uuid) {
        return ipAddresses.get(uuid);
    }

    @Nullable public Long getLastActive(@NotNull UUID uuid) {
        return lastActives.get(uuid);
    }
}