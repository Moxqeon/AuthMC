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

    /**
     * 构造代理端认证服务。
     *
     * @param api 代理端插件主类
     */
    public AuthServiceBungee(@NotNull AuthBungee api) {
        this.api = api;
    }

    @Override public @NotNull IAuthResult getAuthResult(@NotNull UUID uuid) {
        return new AuthResult(uuid, authResults.getOrDefault(uuid, false));
    }

    /**
     * 同步后端推送的认证结果，并记录该玩家的当前连接 IP。
     *
     * @param authSync 后端发来的同步包
     */
    public void syncAuthResult(@NotNull AuthSync authSync) {
        authResults.put(authSync.uniqueId, authSync.isAuthenticated);
        ProxiedPlayer player = ProxyServer.getInstance().getPlayer(authSync.uniqueId);
        if (player == null) return;
        SocketAddress socketAddress = player.getSocketAddress();
        if (socketAddress instanceof InetSocketAddress address)
            ipAddresses.put(player.getUniqueId(), address.getHostString());
    }

    /**
     * 记录玩家退出代理的时间戳，供下次跨服免验证判定。
     *
     * @param player 退出的玩家
     */
    public void handleDisconnect(@NotNull ProxiedPlayer player) {
        lastActives.put(player.getUniqueId(), System.currentTimeMillis());
    }

    /**
     * 查询玩家上次记录的连接 IP。
     *
     * @param uuid 玩家 UUID
     * @return 上次 IP，无记录时返回 {@code null}
     */
    @Nullable public String getIP(@NotNull UUID uuid) {
        return ipAddresses.get(uuid);
    }

    /**
     * 查询玩家上次退出代理的时间戳。
     *
     * @param uuid 玩家 UUID
     * @return 上次退出时间（毫秒），无记录时返回 {@code null}
     */
    @Nullable public Long getLastActive(@NotNull UUID uuid) {
        return lastActives.get(uuid);
    }
}