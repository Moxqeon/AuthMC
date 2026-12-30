package org.moxqeon.bungee.auth;

import com.google.common.base.Preconditions;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.config.Configuration;
import net.md_5.bungee.config.ConfigurationProvider;
import net.md_5.bungee.config.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.moxqeon.MoxLib;
import org.moxqeon.auth.AuthMC;
import org.moxqeon.bungee.MoxBungee;
import org.moxqeon.bungee.auth.command.AuthCommandBungee;
import org.moxqeon.bungee.auth.core.AuthServiceBungee;
import org.moxqeon.bungee.auth.core.BridgeHandlerBungee;
import org.moxqeon.bungee.auth.listener.PlayerListenerBungee;
import org.moxqeon.bungee.module.bridge.BridgeBungee;
import org.moxqeon.platform.Platform;
import org.moxqeon.platform.PlatformPluginSupplier;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * AuthMC 的 BungeeCord/Waterfall 代理端插件主类。
 *
 * <p>负责初始化配置、注册 {@code auth} 桥接通道、代理端命令与玩家监听器，
 * 并将认证状态集中维护在 {@link AuthServiceBungee} 的内存映射中。
 *
 * @see AuthMC
 * @see BridgeHandlerBungee
 * @see PlayerListenerBungee
 */
public final class AuthBungee extends Plugin implements PlatformPluginSupplier<AuthMC> {
    private static AuthBungee instance;

    /**
     * 获取代理端插件主类单例实例。
     *
     * @return 已启用的 {@link AuthBungee} 实例
     */
    public static AuthBungee instance() {
        return Preconditions.checkNotNull(instance);
    }

    private AuthMC api;
    private final File configFile = getDataFolder().subFile("config.yml");
    private final YamlConfiguration yaml = ConfigurationProvider.getProvider(YamlConfiguration.class).castAs(YamlConfiguration.class);
    private Configuration config = null;
    private BridgeBungee bridge;

    /**
     * BungeeCord 插件主类构造器（由代理端实例化）。
     */
    public AuthBungee() {
    }

    @Override public void onEnable() {
        Preconditions.checkState(instance == null, "Plugin shouldn't be enabled multiple times");
        instance = this;
        api = new AuthMC(Platform.get());
        if (!configFile.exists())
            configFile.writeResource(MoxLib.class.getClassLoader(), "config.yml", StandardCharsets.UTF_8);
        try {
            config = yaml.load(configFile);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        bridge = MoxBungee.instance().get().bridgeManager.getBridge();
        bridge.registerChannel("auth", new BridgeHandlerBungee(this));
        ProxyServer proxyServer = ProxyServer.getInstance();
        proxyServer.getPluginManager().registerCommand(this, new AuthCommandBungee());
        proxyServer.getPluginManager().registerListener(this, new PlayerListenerBungee(this));

    }

    @Override public void onDisable() {
        Preconditions.checkState(instance != null, "Plugin is not enabled");
        instance = null;
        try {
            yaml.save(config, configFile);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }


    @Override public AuthMC get() {
        return api;
    }

    /**
     * 获取代理端桥接通道。
     *
     * @return 桥接通道实例
     */
    public BridgeBungee getBridge() {
        return bridge;
    }

    /**
     * 获取代理端加载的 {@code config.yml} 配置。
     *
     * @return 配置对象
     */
    @NotNull public Configuration getConfig() {
        return config;
    }
}