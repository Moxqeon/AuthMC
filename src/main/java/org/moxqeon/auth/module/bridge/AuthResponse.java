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

    /**
     * 构造认证响应包。
     *
     * @param uuid 被响应玩家的 UUID
     * @param isAuthenticated 当前认证状态
     */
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

    /**
     * 将该响应转换为 {@link AuthResult}。
     *
     * @return 对应的认证结果对象
     */
    public AuthResult toAuthResult() {
        return new AuthResult(uniqueId, isAuthenticated);
    }
}