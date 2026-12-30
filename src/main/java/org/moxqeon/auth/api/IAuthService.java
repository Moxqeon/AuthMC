package org.moxqeon.auth.api;

import org.jetbrains.annotations.NotNull;
import org.moxqeon.auth.AuthMC;
import org.moxqeon.auth.core.AuthManager;
import org.moxqeon.bukkit.auth.core.AuthServiceBukkit;
import org.moxqeon.bungee.auth.core.AuthServiceBungee;
import org.moxqeon.platform.*;

import java.lang.reflect.InvocationTargetException;
import java.util.UUID;

/**
 * 认证服务的抽象接口，定义了查询玩家认证状态的契约。
 *
 * <p>根据运行平台（Bukkit 或 BungeeCord），由 {@link AuthManager} 通过反射加载
 * 对应的实现类（{@code AuthServiceBukkit} 或 {@code AuthServiceBungee}）。
 *
 * @see AuthManager
 * @see AuthServiceBukkit
 * @see AuthServiceBungee
 */
public interface IAuthService  {

    /**
     * 查询指定玩家当前的认证结果。
     *
     * @param uuid 玩家的 UUID
     * @return 该玩家的认证结果，永不为 {@code null}；若玩家离线或无记录，返回未认证结果
     */
    @NotNull IAuthResult getAuthResult(@NotNull UUID uuid);


    /**
     * 通过反射加载并实例化对应平台的认证服务实现。
     *
     * <p>实现类必须接受一个 {@link PlatformPluginSupplier} 构造参数（即插件主类）。
     *
     * @param className 实现类的全限定名
     * @param plugin    当前平台的插件供应器
     * @return 已实例化的认证服务
     * @throws RuntimeException 若反射加载或实例化失败
     */
    static IAuthService createAuthService(@NotNull String className, @NotNull PlatformPluginSupplier<AuthMC> plugin) {
        try {
            return Class.forName(className).getConstructors()[0].newInstance(plugin).castAs(IAuthService.class);
        } catch (ClassNotFoundException | IllegalAccessException | InstantiationException |
                 InvocationTargetException e) {
            throw new RuntimeException(e);
        }
    }
}