package org.moxqeon.bukkit.auth.core;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.moxqeon.auth.api.IAuthResult;
import org.moxqeon.auth.module.bridge.AuthPack;
import org.moxqeon.auth.module.bridge.AuthResponse;
import org.moxqeon.auth.module.bridge.PackType;
import org.moxqeon.bukkit.auth.AuthBukkit;
import org.moxqeon.bukkit.auth.event.PlayerPassVerifyEvent;
import org.moxqeon.bungee.auth.core.BridgeHandlerBungee;
import org.moxqeon.module.bridge.BridgePack;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Bukkit 端桥接处理器，接收来自 BungeeCord 代理端的 {@link AuthResponse} 包，
 * 将代理端的认证结果同步到本地玩家的 PersistentDataContainer 中。
 *
 * <p>处理逻辑：若本地未认证但代理端返回已认证，则写入 {@code authenticated=true}、
 * 清除用户代码、记录 IP，并触发 {@link PlayerPassVerifyEvent}。
 *
 * @see BridgeHandlerBungee
 * @see AuthResponse
 */
public final class BridgeHandlerBukkit implements Consumer<BridgePack>, Supplier<AuthBukkit> {
    private final AuthBukkit api;

    /**
     * 构造 Bukkit 端桥接处理器。
     *
     * @param api Bukkit 插件主类
     */
    public BridgeHandlerBukkit(@NotNull AuthBukkit api) {
        this.api = api;
    }

    @Override public void accept(@NotNull BridgePack bridgePack) {
        AuthPack authPack = AuthPack.fromBridgePack(bridgePack);
        if (authPack.type == PackType.AUTH_RESPONSE) {
            AuthResponse authResponse = (AuthResponse) authPack;
            UUID uuid = authResponse.uniqueId;
            AuthBukkit.instance().getLogger().info("Fetching local authentication result for player: $uuid");
            //查询本地是否已认证
            IAuthResult result = api.get().authManager.getAuthService().getAuthResult(uuid);
            if (result.isAuthenticated) return;
            AuthBukkit.instance().getLogger().info("Local is not authenticated for player: $uuid");
            //将BC端认证结果同步到本地
            Player player = Bukkit.getPlayer(uuid);
            if (player == null) return;
            PersistentDataContainer container = player.getPersistentDataContainer();
            if (!authResponse.isAuthenticated) return;
            container.set(AuthServiceBukkit.AUTH_KEY, PersistentDataType.BOOLEAN, true);
            container.remove(AuthServiceBukkit.USER_CODE_KEY);
            Bukkit.getScheduler().runTask(api, () -> new PlayerPassVerifyEvent(player).callEvent());
            container.set(AuthServiceBukkit.IP_ADDRESS_KEY, PersistentDataType.STRING, player.getAddress().getHostString());
        }
    }

    @Override public AuthBukkit get() {
        return api;
    }
}