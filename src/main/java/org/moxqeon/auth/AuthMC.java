package org.moxqeon.auth;

import manifold.ext.props.rt.api.override;
import manifold.ext.props.rt.api.val;
import org.jetbrains.annotations.NotNull;
import org.moxqeon.auth.api.IAuthService;
import org.moxqeon.auth.core.AuthManager;
import org.moxqeon.bukkit.auth.AuthBukkit;
import org.moxqeon.bungee.auth.AuthBungee;
import org.moxqeon.platform.Platform;
import org.moxqeon.platform.PlatformPlugin;
import org.moxqeon.platform.PlatformPluginSupplier;
import org.moxqeon.util.FileUtil;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.logging.Logger;

/**
 * AuthMC 插件的跨平台核心入口，负责初始化数据目录、日志器与 {@link AuthManager}。
 *
 * <p>该类不直接绑定 Bukkit 或 BungeeCord，而是通过 {@link PlatformPluginSupplier}
 * 由各平台主类（{@code AuthBukkit} / {@code AuthBungee}）注入，实现统一的 API 访问入口。
 *
 * @see AuthManager
 * @see org.moxqeon.bukkit.auth.AuthBukkit
 * @see org.moxqeon.bungee.auth.AuthBungee
 */
public final class AuthMC implements PlatformPlugin {
    @override @val final File dataFolder;
    @override @val final Logger logger;
    @val final AuthManager authManager;

    /**
     * 构造跨平台核心，初始化数据目录、日志器与认证管理器。
     *
     * @param platform 当前运行平台
     */
    public AuthMC(@NotNull Platform platform) {
        this.dataFolder = new File(System.getProperty("user.dir"), FileUtil.SLASH + "plugins" + FileUtil.SLASH + "AuthMC");
        FileUtil.createDir(this.dataFolder);
        if (!getConfigFile().exists()) {
            FileUtil.writeResource(getConfigFile(), AuthMC.class.getClassLoader(), "config.yml", StandardCharsets.UTF_8);
        }
        this.logger = switch (platform) {
            case BUKKIT -> AuthBukkit.instance().getLogger();
            case BUNGEE -> AuthBungee.instance().getLogger();
        };
        this.logger.info("Plugin load complete");
        this.authManager = new AuthManager();
    }

    /**
     * 获取当前平台的插件供应器。
     *
     * @return 平台插件供应器
     */
    @NotNull public static PlatformPluginSupplier<AuthMC> getAccessor() {
        return switch (Platform.get()) {
            case BUKKIT -> AuthBukkit.instance();
            case BUNGEE -> AuthBungee.instance();
        };
    }

    /**
     * 获取跨平台核心单例。
     *
     * @return {@link AuthMC} 实例
     */
    @NotNull public static AuthMC instance() {
        return getAccessor().get();
    }
}