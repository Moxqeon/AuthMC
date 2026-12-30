package org.moxqeon.auth.api;

import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import org.moxqeon.auth.core.AuthResult;
import org.moxqeon.auth.module.bridge.AuthResponse;
import org.moxqeon.auth.module.bridge.AuthSync;
import org.moxqeon.bukkit.api.Constructor;
import org.moxqeon.bukkit.auth.AuthBukkit;

import java.util.UUID;

/**
 * 认证结果的抽象表示，封装一个玩家的唯一标识与其当前认证状态。
 *
 * <p>该接口用于在代理端与后端服务端之间传递认证状态，不绑定具体平台实现。
 *
 * @see AuthResult
 * @see AuthResponse
 * @see AuthSync
 */
public interface IAuthResult {
    /**
     * 获取该认证结果对应的玩家 UUID。
     *
     * @return 玩家的唯一标识，永不为 {@code null}
     */
    @NotNull
    UUID getUniqueId();

    /**
     * 判断该玩家是否已通过微软账号验证。
     *
     * @return 已认证返回 {@code true}，否则 {@code false}
     */
    boolean isAuthenticated();
}