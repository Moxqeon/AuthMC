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

    /**
     * 将底层桥接包反序列化为具体的 {@link AuthPack} 子类。
     *
     * @param pack 底层桥接包
     * @return 对应的请求/响应/同步包实例
     */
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

    /**
     * 构造桥接数据包。
     *
     * @param type 数据包类型
     * @param uuid 关联玩家的 UUID
     */
    protected AuthPack(@NotNull PackType type, @NotNull UUID uuid) {
        this.type = type;
        uniqueId = uuid;
    }

    /**
     * 将该包序列化为字节数组。
     *
     * @return 序列化后的字节
     */
    public abstract byte[] toByteArray();

    /**
     * 将该包装为可在 {@code auth} 通道上发送的底层桥接包。
     *
     * @return 底层桥接包
     */
    public BridgePack toBridgePack() {
        return new BridgePack("auth", toByteArray());
    }
}