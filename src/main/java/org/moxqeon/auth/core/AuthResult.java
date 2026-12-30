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

    public AuthResult(@NotNull UUID uuid) {
        this(uuid, false);
    }

    public AuthResult(@NotNull UUID uuid, boolean isAuthenticated) {
        uniqueId = uuid;
        this.isAuthenticated = isAuthenticated;
    }

    @NotNull
    public AuthResponse toResponse() {
        return new AuthResponse(uniqueId, isAuthenticated);
    }

    @NotNull
    public AuthSync toSync() {
        return new AuthSync(uniqueId, isAuthenticated);
    }
}