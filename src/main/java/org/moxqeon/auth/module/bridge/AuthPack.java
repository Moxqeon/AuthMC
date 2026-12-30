package org.moxqeon.auth.module.bridge;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import manifold.ext.props.rt.api.val;
import org.jetbrains.annotations.NotNull;
import org.moxqeon.module.bridge.BridgePack;

import java.util.UUID;

/**
 * 代理与后端服务端之间通信的桥接数据包抽象基类。
 *
 * <p>所有跨端消息（请求、响应、同步）均继承该类，并通过 {@link PackType} 区分类型。
 * 序列化格式：{@code [PackType][UUID][可选布尔值]}，由 Guava 的 {@link ByteArrayDataOutput} 写入。
 *
 * @see PackType
 * @see AuthRequest
 * @see AuthResponse
 * @see AuthSync
 */
public abstract class AuthPack {

    @NotNull
    public static AuthPack fromBridgePack(@NotNull BridgePack pack) {
        ByteArrayDataInput input = ByteStreams.newDataInput(pack.getData());
        PackType type = PackType.valueOf(input.readUTF());
        return switch (type) {
            case AUTH_REQUEST -> new AuthRequest(UUID.fromString(input.readUTF()));
            case AUTH_SYNC -> new AuthSync(UUID.fromString(input.readUTF()), input.readBoolean());
            case AUTH_RESPONSE -> new AuthResponse(UUID.fromString(input.readUTF()), input.readBoolean());
        };
    }

    @val PackType type;
    @val UUID uniqueId;

    protected AuthPack(@NotNull PackType type, @NotNull UUID uuid) {
        this.type = type;
        uniqueId = uuid;
    }

    public abstract byte[] toByteArray();

    public BridgePack toBridgePack() {
        return new BridgePack("auth", toByteArray());
    }
}