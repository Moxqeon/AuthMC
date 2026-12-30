package org.moxqeon.auth.module.bridge;

import manifold.ext.props.rt.api.val;
import org.jetbrains.annotations.NotNull;
import org.moxqeon.platform.Platform;

/**
 * 桥接数据包类型枚举，每种类型标记其来源平台，用于在 {@link AuthPack#fromBridgePack} 反序列化时分派。
 *
 * @see AuthRequest
 * @see AuthResponse
 * @see AuthSync
 */
public enum PackType {
    /** 认证请求：后端 → 代理 */
    AUTH_REQUEST(Platform.BUKKIT),
    /** 认证响应：代理 → 后端 */
    AUTH_RESPONSE(Platform.BUNGEE),
    /** 认证同步：后端 → 代理 */
    AUTH_SYNC(Platform.BUKKIT);

    @val Platform source;

    PackType(@NotNull Platform source) {
        this.source = source;
    }
}