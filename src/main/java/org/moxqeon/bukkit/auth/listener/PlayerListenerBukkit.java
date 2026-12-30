package org.moxqeon.bukkit.auth.listener;

import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.*;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.moxqeon.auth.AuthMC;
import org.moxqeon.auth.module.bridge.AuthRequest;
import org.moxqeon.bukkit.api.lang.Language;
import org.moxqeon.bukkit.auth.AuthBukkit;
import org.moxqeon.bukkit.auth.core.AuthServiceBukkit;
import org.moxqeon.bukkit.auth.event.PlayerPassVerifyEvent;
import org.moxqeon.bukkit.auth.event.PlayerVerifyEvent;
import org.moxqeon.bukkit.module.bridge.BridgeBukkit;

/**
 * Bukkit 端玩家事件监听器，处理未验证玩家的行为限制与登录流程。
 *
 * <p>监听的事件及职责：
 * <ul>
 *   <li>{@link PlayerJoinEvent} — 加入时按 IP + 时间窗口判定免验证，否则请求用户代码；</li>
 *   <li>{@link PlayerMoveEvent} — 未验证玩家移动时原地拉回（仅改变朝向）；</li>
 *   <li>{@link PlayerInteractEvent} — 未验证玩家交互被取消并提示；</li>
 *   <li>{@link EntityDamageEvent} — 未验证玩家受伤被取消；</li>
 *   <li>{@link PlayerVerifyEvent} / {@link PlayerPassVerifyEvent} — 发送登录结果消息；</li>
 *   <li>{@link PlayerCommandPreprocessEvent} / {@link AsyncChatEvent} — 未验证玩家命令与聊天被拦截；</li>
 *   <li>{@link PlayerToggleFlightEvent} — 未验证玩家飞行被取消；</li>
 *   <li>{@link PlayerQuitEvent} — 记录退出时间供下次免验证判定（独立模式下）。</li>
 * </ul>
 *
 * @see AuthServiceBukkit
 * @see AuthRequest
 */
public final class PlayerListenerBukkit implements Listener {
    private final AuthBukkit api;

    /**
     * 构造 Bukkit 端玩家监听器。
     *
     * @param api Bukkit 插件主类
     */
    public PlayerListenerBukkit(@NotNull AuthBukkit api) {
        this.api = api;
    }

    @SuppressWarnings("DataFlowIssue") @EventHandler private void onPlayerJoin(PlayerJoinEvent event) {
        AuthMC.instance().logger.info("Player joined: ${event.getPlayer().getName()}");
        Player player = event.getPlayer();
        PersistentDataContainer container = player.getPersistentDataContainer();
        BridgeBukkit bridge = api.getBridge();
        if (bridge == null) {
            if (container.has(AuthServiceBukkit.IP_ADDRESS_KEY, PersistentDataType.STRING)) {
                String lastIP = container.get(AuthServiceBukkit.IP_ADDRESS_KEY, PersistentDataType.STRING);
                Long lastQuitTime = container.get(AuthServiceBukkit.LAST_QUIT_TIME_KEY, PersistentDataType.LONG);
                boolean ipChecked = false;
                boolean loginTimeChecked = false;
                if (api.getConfig().getBoolean("Login.CheckIP") && lastIP != null && lastIP.equals(player.getAddress().getHostString()))
                    ipChecked = true;
                if (lastQuitTime != null && System.currentTimeMillis() - lastQuitTime < api.getConfig().getInt("Login.CheckLoginTime") * 1000L)
                    loginTimeChecked = true;
                if (ipChecked && loginTimeChecked) {
                    new PlayerPassVerifyEvent(player).callEvent();
                    return;
                }
            }
        } else {
            bridge.sendPack("proxy", new AuthRequest(player.getUniqueId()).toBridgePack());
        }
        AuthBukkit.instance().getLogger().info("Auto log in fail for player: ${player.getName()}");
        container.set(AuthServiceBukkit.AUTH_KEY, PersistentDataType.BOOLEAN, false);
        container.remove(AuthServiceBukkit.USER_CODE_KEY);
        container.remove(AuthServiceBukkit.DEVICE_CODE_KEY);
        AuthServiceBukkit authService = api.get().authManager.getAuthService();
        authService.fetchUserCode(player);
    }

    @EventHandler private void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        AuthServiceBukkit authService = api.get().authManager.getAuthService();
        if (event.hasChangedPosition() && !authService.getAuthResult(player).isAuthenticated)
            player.teleport(event.getFrom().setDirection(event.getTo().getDirection()), PlayerTeleportEvent.TeleportCause.PLUGIN);
    }

    @EventHandler(priority = EventPriority.HIGHEST) private void onPlayerInteract(PlayerInteractEvent event) {
        AuthServiceBukkit authService = api.get().authManager.getAuthService();
        if (authService.getAuthResult(event.getPlayer()).isAuthenticated) return;
        event.setCancelled(true);
        event.getPlayer().sendMessage(Language.localize(api, "Hint.EventWarning", null));
    }

    @EventHandler private void onPlayerDamage(EntityDamageEvent event) {
        AuthServiceBukkit authService = api.get().authManager.getAuthService();
        if (event.getEntity() instanceof final Player player)
            if (!authService.getAuthResult(player).isAuthenticated) event.setCancelled(true);
    }

    @EventHandler private void onPlayerVerify(PlayerVerifyEvent event) {
        Player player = event.getPlayer();
        AuthBukkit.instance().getLogger().info("Player verified: ${player.getName()}, success: ${event.isSuccess}");
        if (event.isSuccess) {
            player.sendMessage(Language.localize(api, "Hint.LoginSuccess", null));
            player.setFallDistance(0);
        } else player.sendMessage(Language.localize(api, "Hint.LoginFail", null));
    }

    @EventHandler private void onPlayerPassVerify(PlayerPassVerifyEvent event) {
        Player player = event.getPlayer();
        AuthBukkit.instance().getLogger().info("Player passed : ${player.getName()}");
        player.sendMessage(Language.localize(api, "Hint.PassLogin", null));
    }

    @EventHandler private void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        AuthServiceBukkit authService = api.get().authManager.getAuthService();
        if (authService.getAuthResult(event.getPlayer()).isAuthenticated) return;
        event.setCancelled(true);
        event.getPlayer().sendMessage(Language.localize(api, "Hint.EventWarning", null));
    }

    @EventHandler(priority = EventPriority.HIGHEST) private void onPlayerChat(AsyncChatEvent event) {
        AuthServiceBukkit authService = api.get().authManager.getAuthService();
        if (authService.getAuthResult(event.getPlayer()).isAuthenticated) return;
        event.setCancelled(true);
        event.getPlayer().sendMessage(Language.localize(api, "Hint.EventWarning", null));
    }

    @EventHandler private void onToggleFlight(PlayerToggleFlightEvent event) {
        AuthServiceBukkit authService = api.get().authManager.getAuthService();
        if (authService.getAuthResult(event.getPlayer()).isAuthenticated) return;
        event.setCancelled(true);
        event.getPlayer().sendMessage(Language.localize(api, "Hint.EventWarning", null));
    }

    @EventHandler private void onPlayerQuit(PlayerQuitEvent event) {
        if (api.getBridge() != null) return;
        Player player = event.getPlayer();
        AuthServiceBukkit authService = api.get().authManager.getAuthService();
        if (authService.getAuthResult(player).isAuthenticated) {
            player.getPersistentDataContainer().set(AuthServiceBukkit.LAST_QUIT_TIME_KEY, PersistentDataType.LONG, System.currentTimeMillis());
        }
    }
}