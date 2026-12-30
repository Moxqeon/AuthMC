package org.moxqeon.auth.module.bridge;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import manifold.ext.props.rt.api.val;
import org.jetbrains.annotations.NotNull;
import org.moxqeon.auth.core.AuthResult;

import java.util.UUID;

/**
 * 认证响应包：由代理端发回后端服务端，携带指定玩家的当前认证状态。
 *
 * @see PackType#AUTH_RESPONSE
 * @see AuthRequest
 */
public final class AuthResponse extends AuthPack {
    @val boolean isAuthenticated;

    public AuthResponse(@NotNull UUID uuid, boolean isAuthenticated) {
        super(PackType.AUTH_RESPONSE,uuid);
        this.isAuthenticated = isAuthenticated;
    }


    @Override public byte[] toByteArray() {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF(type.name());
        out.writeUTF(uniqueId.toString());
        out.writeBoolean(isAuthenticated);
        return out.toByteArray();
    }

    public AuthResult toAuthResult() {
        return new AuthResult(uniqueId, isAuthenticated);
    }
}