package org.moxqeon.bukkit.auth;

import com.google.common.base.Preconditions;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.moxqeon.auth.AuthMC;
import org.moxqeon.auth.core.AuthManager;
import org.moxqeon.bukkit.MoxBukkit;
import org.moxqeon.bukkit.api.lang.Language;
import org.moxqeon.bukkit.auth.command.AuthCommandBukkitExecutor;
import org.moxqeon.bukkit.auth.core.BridgeHandlerBukkit;
import org.moxqeon.bukkit.auth.lang.LanguageSupplier;
import org.moxqeon.bukkit.auth.listener.PlayerListenerBukkit;
import org.moxqeon.bukkit.auth.listener.SkriptListener;
import org.moxqeon.bukkit.module.bridge.BridgeBukkit;
import org.moxqeon.platform.Platform;
import org.moxqeon.platform.PlatformPluginSupplier;

/**
 * AuthMC 的 Bukkit/Paper 端插件主类，负责初始化事件监听、语言系统、Skript Hook
 * 以及与 BungeeCord 代理端之间的桥接通道。
 *
 * <p>在 {@link #onEnable()} 中完成：
 * <ul>
 *   <li>创建 {@link AuthMC} 核心实例与 {@link AuthManager}；</li>
 *   <li>注册 {@link PlayerListenerBukkit} 处理玩家事件；</li>
 *   <li>检测到 Skript 时注册 {@link SkriptListener}；</li>
 *   <li>通过 {@link LanguageSupplier} 注册自定义语言占位符；</li>
 *   <li>检测到代理桥接通道时注册 {@link BridgeHandlerBukkit}。</li>
 * </ul>
 *
 * @see AuthMC
 * @see PlayerListenerBukkit
 * @see BridgeHandlerBukkit
 */
public final class AuthBukkit extends JavaPlugin implements PlatformPluginSupplier<AuthMC> {
    /** 跨端桥接与 PersistentDataContainer 使用的命名空间 */
    public static final String NAMESPACE = "auth";
    /** 玩家消息前缀（MiniMessage 格式） */
    public static final String PREFIX = "<aqua>[<yellow>AuthMC<aqua>] ";

    private static AuthBukkit instance;

    /**
     * 获取插件主类单例实例。
     *
     * @return 已启用的 {@link AuthBukkit} 实例
     */
    public static AuthBukkit instance() {
        return Preconditions.checkNotNull(instance);
    }

    private AuthMC api;
    private BridgeBukkit bridge;

    /**
     * Bukkit 插件主类构造器（由 Bukkit 服务器实例化）。
     */
    public AuthBukkit() {
    }

    @Override
    public void onEnable() {
        Preconditions.checkState(instance == null, "Plugin shouldn't be enabled multiple times");
        instance = this;
        api = new AuthMC(Platform.get());
        Bukkit.getPluginManager().registerEvents(new PlayerListenerBukkit(this), this);
        if (Bukkit.getPluginManager().getPlugin("Skript") != null) {
            getLogger().info("Skript detected, enabling hook...");
            try {
                Bukkit.getPluginManager().registerEvents(new SkriptListener(this), this);
            } catch (Exception ignored) {
            }
        }
        Language.register(this);
        new LanguageSupplier(this).supply();
        bridge = MoxBukkit.instance().get().bridgeManager.getBridge();
        if (bridge != null) {
            getLogger().info("BungeeCord enabled, enabling bridge...");
            getLogger().info("Registering channel ...");
            bridge.registerChannel("auth", new BridgeHandlerBukkit(this));
            getLogger().info("Bridge enabled successfully.");
        }
        getCommand("auth").setExecutor(new AuthCommandBukkitExecutor());
    }

    @Override
    public void onDisable() {
        Preconditions.checkState((instance != null), "Plugin is not enabled");
        instance = null;
        Language.unregister(this);
    }

    @Override public AuthMC get() {
        return api;
    }

    /**
     * 获取已注册的 BungeeCord 桥接通道。
     *
     * @return 桥接通道实例，未启用代理桥接时为 {@code null}
     */
    public BridgeBukkit getBridge() {
        return bridge;
    }
}