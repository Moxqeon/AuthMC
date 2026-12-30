package org.moxqeon.auth.core;

import manifold.ext.props.rt.api.override;
import manifold.ext.props.rt.api.val;
import org.jetbrains.annotations.NotNull;
import org.moxqeon.auth.api.IAuthResult;
import org.moxqeon.auth.module.bridge.AuthResponse;
import org.moxqeon.auth.module.bridge.AuthSync;

import java.util.UUID;

/**
 * {@link IAuthResult} 的默认实现，持有玩家 UUID 与认证状态，
 * 并提供向桥接数据包（{@link AuthResponse} / {@link AuthSync}）的转换能力。
 *
 * @see IAuthResult
 * @see AuthResponse
 * @see AuthSync
 */
public final class AuthResult implements IAuthResult {
    @override @val UUID uniqueId;
    @override @val boolean isAuthenticated;

    /**
     * 构造未认证的结果对象。
     *
     * @param uuid 玩家 UUID
     */
    public AuthResult(@NotNull UUID uuid) {
        this(uuid, false);
    }

    /**
     * 构造认证结果对象。
     *
     * @param uuid 玩家 UUID
     * @param isAuthenticated 是否已认证
     */
    public AuthResult(@NotNull UUID uuid, boolean isAuthenticated) {
        uniqueId = uuid;
        this.isAuthenticated = isAuthenticated;
    }

    /**
     * 转换为 {@link AuthResponse} 桥接包。
     *
     * @return 对应的响应包
     */
    @NotNull
    public AuthResponse toResponse() {
        return new AuthResponse(uniqueId, isAuthenticated);
    }

    /**
     * 转换为 {@link AuthSync} 桥接包。
     *
     * @return 对应的同步包
     */
    @NotNull
    public AuthSync toSync() {
        return new AuthSync(uniqueId, isAuthenticated);
    }
}