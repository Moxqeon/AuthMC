package org.moxqeon.auth.module.bridge;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import manifold.ext.props.rt.api.val;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * 认证同步包：由后端服务端发往代理端，推送或失效指定玩家的认证状态。
 *
 * <p>玩家在后端验证成功后发送 {@code isAuthenticated=true} 同步给代理端；
 * 代理端在判定需要重新验证时也可下发 {@code isAuthenticated=false} 进行失效同步。
 *
 * @see PackType#AUTH_SYNC
 */
public final class AuthSync extends AuthPack {
    @val boolean isAuthenticated;

    /**
     * 构造认证同步包。
     *
     * @param uuid 玩家 UUID
     * @param isAuthenticated 同步的认证状态
     */
    public AuthSync(@NotNull UUID uuid, boolean isAuthenticated) {
        super(PackType.AUTH_SYNC, uuid);
        this.isAuthenticated = isAuthenticated;
    }

    @Override public byte[] toByteArray() {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF(type.name());
        out.writeUTF(uniqueId.toString());
        out.writeBoolean(isAuthenticated);
        return out.toByteArray();
    }
}