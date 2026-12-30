package org.moxqeon.auth.module.bridge;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * 认证请求包：由后端服务端发往代理端，询问指定玩家的认证状态。
 *
 * <p>代理端收到后应回发 {@link AuthResponse}。
 *
 * @see PackType#AUTH_REQUEST
 * @see AuthResponse
 */
public final class AuthRequest extends AuthPack {
    /**
     * 构造认证请求包。
     *
     * @param uuid 被询问玩家的 UUID
     */
    public AuthRequest(@NotNull UUID uuid) {
        super(PackType.AUTH_REQUEST, uuid);
    }

    @Override public byte[] toByteArray() {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF(type.name());
        out.writeUTF(uniqueId.toString());
        return out.toByteArray();
    }
}