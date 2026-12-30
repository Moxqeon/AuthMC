package org.moxqeon.auth.core;

import org.moxqeon.auth.api.IAuthService;
import org.moxqeon.bukkit.auth.AuthBukkit;
import org.moxqeon.bungee.auth.AuthBungee;
import org.moxqeon.platform.Platform;

/**
 * 认证管理器，根据当前运行平台选择并持有对应的 {@link IAuthService} 实现。
 *
 * <p>在 Bukkit 环境下加载 {@code AuthServiceBukkit}，在 BungeeCord 环境下加载
 * {@code AuthServiceBungee}，使上层代码无需关心平台差异即可统一访问认证服务。
 *
 * @see IAuthService
 * @see org.moxqeon.auth.AuthMC
 */
public final class AuthManager {
    private final IAuthService authService;

    /**
     * 构造认证管理器，并根据当前平台反射加载对应的认证服务实现。
     */
    public AuthManager() {
        switch (Platform.get()) {
            case BUKKIT ->
                    authService = IAuthService.createAuthService("org.moxqeon.bukkit.auth.core.AuthServiceBukkit", AuthBukkit.instance());
            case BUNGEE ->
                    authService = IAuthService.createAuthService("org.moxqeon.bungee.auth.core.AuthServiceBungee", AuthBungee.instance());
            default -> throw new RuntimeException();
        }
    }

    /**
     * 获取已按平台加载的认证服务。
     *
     * @param <T> 认证服务的具体类型
     * @return 当前平台的认证服务实例
     */
    public <T extends IAuthService> T getAuthService() {
        return authService.cast();
    }
}