package org.moxqeon.bungee.auth.core;

import manifold.ext.props.rt.api.val;
import org.jetbrains.annotations.NotNull;
import org.moxqeon.auth.api.IAuthResult;
import org.moxqeon.auth.module.bridge.AuthPack;
import org.moxqeon.auth.module.bridge.AuthRequest;
import org.moxqeon.auth.module.bridge.AuthResponse;
import org.moxqeon.auth.module.bridge.AuthSync;
import org.moxqeon.bukkit.auth.core.BridgeHandlerBukkit;
import org.moxqeon.bungee.auth.AuthBungee;
import org.moxqeon.module.bridge.BridgePack;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * BungeeCord 代理端桥接处理器，接收并处理来自后端服务端的桥接数据包。
 *
 * <p>处理逻辑：
 * <ul>
 *   <li>{@link AuthSync} — 调用 {@link AuthServiceBungee#syncAuthResult} 同步认证状态与 IP；</li>
 *   <li>{@link AuthRequest} — 查询内存中的认证结果，回发 {@link AuthResponse}。</li>
 * </ul>
 *
 * @see AuthServiceBungee
 */
public final class BridgeHandlerBungee implements Consumer<BridgePack>, Supplier<AuthBungee> {

    @val AuthBungee api;

    /**
     * 构造代理端桥接处理器。
     *
     * @param api 代理端插件主类
     */
    public BridgeHandlerBungee(@NotNull AuthBungee api) {
        this.api = api;
    }

    @Override public void accept(BridgePack pack) {
        AuthPack authPack = AuthPack.fromBridgePack(pack);
        AuthServiceBungee authService = api.get().authManager.getAuthService();
        switch (authPack.type) {
            case AUTH_SYNC -> {
                AuthSync authSync = (AuthSync) authPack;
                AuthBungee.instance().getLogger().info("Received AuthSync from Bukkit for player: ${authSync.uniqueId}");
                authService.syncAuthResult(authSync);
            }
            case AUTH_REQUEST -> {
                AuthRequest authRequest = (AuthRequest) authPack;
                AuthBungee.instance().getLogger().info("Received AuthRequest from Bukkit for player: ${authRequest.uniqueId}");
                IAuthResult authResult = authService.getAuthResult(authRequest.uniqueId);
                AuthResponse authResponse = new AuthResponse(authRequest.uniqueId, authResult.isAuthenticated());
                api.getBridge().sendPack(authRequest.uniqueId.toString(),authResponse.toBridgePack());
            }
        }

    }

    @Override public AuthBungee get() {
        return api;
    }
}