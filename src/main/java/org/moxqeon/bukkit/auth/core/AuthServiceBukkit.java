package org.moxqeon.bukkit.auth.core;

import com.google.common.base.Preconditions;
import com.google.gson.JsonObject;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.moxqeon.auth.AuthMC;
import org.moxqeon.auth.api.IAuthResult;
import org.moxqeon.auth.api.IAuthService;
import org.moxqeon.auth.core.AuthResult;
import org.moxqeon.auth.module.bridge.AuthSync;
import org.moxqeon.bukkit.api.Constructor;
import org.moxqeon.bukkit.api.context.PlayerContext;
import org.moxqeon.bukkit.api.lang.Language;
import org.moxqeon.bukkit.auth.AuthBukkit;
import org.moxqeon.bukkit.auth.event.PlayerVerifyEvent;
import org.moxqeon.module.bridge.Bridge;
import org.moxqeon.util.HttpUtil;

import java.net.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/**
 * Bukkit 端认证服务实现，基于微软设备代码流程（Device Code Flow）完成玩家账号绑定与验证。
 *
 * <p>核心职责：
 * <ul>
 *   <li>向微软 OAuth 端点请求用户代码（{@code /devicecode}）并存储于玩家 PersistentDataContainer；</li>
 *   <li>异步轮询令牌端点（{@code /token}），获取 access_token 后调用 Graph API {@code /me} 读取邮箱；</li>
 *   <li>将邮箱与已绑定邮箱比对，触发 {@link PlayerVerifyEvent}；</li>
 *   <li>验证成功后通过桥接通道向代理端发送 {@link AuthSync}。</li>
 * </ul>
 *
 * <p>所有认证状态均持久化在玩家的 {@link PersistentDataContainer} 中，使用以下键：
 * {@link #AUTH_KEY}、{@link #MAIL_KEY}、{@link #USER_CODE_KEY}、{@link #DEVICE_CODE_KEY}、
 * {@link #FETCHING_KEY}、{@link #IP_ADDRESS_KEY}、{@link #LAST_QUIT_TIME_KEY}。
 *
 * @see IAuthService
 * @see AuthSync
 * @see PlayerVerifyEvent
 */
public final class AuthServiceBukkit implements IAuthService, Supplier<AuthBukkit> {
    /** PersistentDataContainer 键：玩家是否已认证 */
    public static final NamespacedKey AUTH_KEY = Constructor.namespacedKey(AuthBukkit.NAMESPACE, "authenticated");
    /** PersistentDataContainer 键：已绑定的微软邮箱 */
    public static final NamespacedKey MAIL_KEY = Constructor.namespacedKey(AuthBukkit.NAMESPACE, "mail");
    /** PersistentDataContainer 键：当前用户代码 */
    public static final NamespacedKey USER_CODE_KEY = Constructor.namespacedKey(AuthBukkit.NAMESPACE, "user_code");
    /** PersistentDataContainer 键：当前设备代码 */
    public static final NamespacedKey DEVICE_CODE_KEY = Constructor.namespacedKey(AuthBukkit.NAMESPACE, "device_code");
    /** PersistentDataContainer 键：是否正在请求用户代码 */
    public static final NamespacedKey FETCHING_KEY = Constructor.namespacedKey(AuthBukkit.NAMESPACE, "fetching");
    /** PersistentDataContainer 键：上次认证成功时的 IP */
    public static final NamespacedKey IP_ADDRESS_KEY = Constructor.namespacedKey(AuthBukkit.NAMESPACE, "ip_address");
    /** PersistentDataContainer 键：上次退出时间戳（毫秒） */
    public static final NamespacedKey LAST_QUIT_TIME_KEY = Constructor.namespacedKey(AuthBukkit.NAMESPACE, "last_quit_time");
    private final AuthBukkit api;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Proxy proxy;
    private final Map<String, String> formDataHeader = new HashMap<>();
    private final Map<String, String> userCodeFormData = new HashMap<>();
    private final Map<String, String> tokenFormData = new HashMap<>();

    /**
     * 构造 Bukkit 认证服务，读取代理配置并启动异步轮询任务。
     *
     * @param api Bukkit 插件主类
     */
    public AuthServiceBukkit(@NotNull AuthBukkit api) {
        api.getLogger().info("Starting auth service...");
        this.api = api;
        this.proxy = api.getConfig().getBoolean("Proxy.Enabled", false) ? HttpUtil.toProxy(Preconditions.checkNotNull(api.getConfig().getString("Proxy.Address"))) : null;

        formDataHeader.put("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:134.0) Gecko/20100101 Firefox/134.0");
        formDataHeader.put("Content-Type", "application/x-www-form-urlencoded");

        userCodeFormData.put("client_id", api.getConfig().getString("Microsoft.ClientId"));
        userCodeFormData.put("tenant", "consumers");
        userCodeFormData.put("scope", "User.Read");

        tokenFormData.put("grant_type", "device_code");
        tokenFormData.put("client_id", api.getConfig().getString("Microsoft.ClientId"));
        tokenFormData.put("scope", "XboxLive.signin User.Read");

        Bukkit.getScheduler().runTaskTimerAsynchronously(api, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (getAuthResult(player).isAuthenticated) continue;
                PersistentDataContainer container = player.getPersistentDataContainer();
                if (container.has(USER_CODE_KEY, PersistentDataType.STRING)) {
                    Component hintUserCode = Language.localize(api, "Hint.UserCode", new PlayerContext(api, "Hint.UserCode", player));
                    player.sendMessage(hintUserCode);
                    Component hintLogin = Language.localize(api, "Hint.Login", null);
                    player.sendMessage(hintLogin);
                    String deviceCode = container.get(DEVICE_CODE_KEY, PersistentDataType.STRING);
                    if (deviceCode == null) continue;
                    tokenFormData.put("device_code", deviceCode);
                    JsonObject tokenObj = HttpUtil.postJsonResponse("https://login.microsoftonline.com/consumers/oauth2/v2.0/token", proxy, formDataHeader, HttpUtil.encodeFormData(tokenFormData).getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
                    if (tokenObj == null) continue;
                    if (tokenObj.has("error")) continue;
                    String tokenMS = tokenObj.get("access_token").getAsString();
                    Map<String, String> authorizationHeader = new HashMap<>();
                    authorizationHeader.put("Authorization", tokenMS);
                    JsonObject responseObj = HttpUtil.getJsonResponse("https://graph.microsoft.com/v1.0/me", proxy, authorizationHeader, StandardCharsets.UTF_8);
                    if (responseObj == null) continue;
                    String mail = responseObj.has("mail") ? responseObj.get("mail").getAsString() : responseObj.get("userPrincipalName").getAsString();
                    tryBind(player, mail);
                    if (verify(player, mail)) {
                        Bridge bridge = api.getBridge();
                        if (bridge != null) {
                            AuthBukkit.instance().getLogger().info("Sending AuthSync to BungeeCord: ${player.getName()}");
                            bridge.sendPack("proxy", new AuthSync(player.getUniqueId(), true).toBridgePack());
                        }
                    }
                }
            }
        }, 0, 100);
        api.getLogger().info("Auth service started successfully.");
    }

    @NotNull @Override public AuthBukkit get() {
        return api;
    }

    /**
     * 异步向微软设备代码端点请求用户代码，并写入玩家的 PersistentDataContainer。
     *
     * @param player 目标玩家
     */
    public void fetchUserCode(@NotNull Player player) {
        AuthMC.instance().logger.info("Fetching user code for player: ${player.getName()}");
        PersistentDataContainer container = player.getPersistentDataContainer();
        container.set(FETCHING_KEY, PersistentDataType.BOOLEAN, true);
        executor.submit(() -> {
            JsonObject codeObj = HttpUtil.postJsonResponse("https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode", proxy, formDataHeader, HttpUtil.encodeFormData(userCodeFormData).getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8, e -> fetchUserCode(player));
            if (codeObj != null) {
                container.set(USER_CODE_KEY, PersistentDataType.STRING, codeObj.get("user_code").getAsString());
                container.set(DEVICE_CODE_KEY, PersistentDataType.STRING, codeObj.get("device_code").getAsString());
                container.set(FETCHING_KEY, PersistentDataType.BOOLEAN, false);
            }
        });
    }

    /**
     * 读取玩家已绑定的微软邮箱。
     *
     * @param player 目标玩家
     * @return 已绑定的邮箱，未绑定时返回 {@code null}
     */
    @Nullable public String getMail(@NotNull Player player) {
        return player.getPersistentDataContainer().get(MAIL_KEY, PersistentDataType.STRING);
    }

    /**
     * 若玩家尚未绑定邮箱，则将本次获取的邮箱写入其 PersistentDataContainer。
     *
     * @param player 目标玩家
     * @param mail   本次验证获取的微软邮箱
     */
    public void tryBind(@NotNull Player player, @NotNull String mail) {
        if (getMail(player) == null) {
            player.getPersistentDataContainer().set(MAIL_KEY, PersistentDataType.STRING, mail);
            player.sendMessage(Language.localize(api, "Hint.BindSuccess", null));
        }
    }

    /**
     * 将本次获取的邮箱与玩家已绑定邮箱比对，并触发 {@link PlayerVerifyEvent}。
     *
     * @param player 目标玩家
     * @param mail   本次验证获取的微软邮箱
     * @return 邮箱匹配且认证通过返回 {@code true}
     */
    public boolean verify(@NotNull Player player, @NotNull String mail) {
        api.getLogger().info("try verifying mail: " + mail);
        PersistentDataContainer container = player.getPersistentDataContainer();
        if (mail.equals(container.get(MAIL_KEY, PersistentDataType.STRING))) {
            container.set(AUTH_KEY, PersistentDataType.BOOLEAN, true);
            container.remove(USER_CODE_KEY);
            Bukkit.getScheduler().runTask(api, () -> new PlayerVerifyEvent(player, true, false).callEvent());
            container.set(IP_ADDRESS_KEY, PersistentDataType.STRING, player.getAddress().getHostString());
            return true;
        } else {
            Bukkit.getScheduler().runTask(api, () -> new PlayerVerifyEvent(player, false, false).callEvent());
            return false;
        }
    }

    /**
     * 从玩家的 PersistentDataContainer 读取当前认证结果。
     *
     * @param player 目标玩家
     * @return 该玩家的认证结果
     */
    @NotNull public AuthResult getAuthResult(@NotNull Player player) {
        PersistentDataContainer container = player.getPersistentDataContainer();
        if (container.has(AUTH_KEY, PersistentDataType.BOOLEAN)) {
            return new AuthResult(player.getUniqueId(), container.get(AUTH_KEY, PersistentDataType.BOOLEAN));
        } else {
            return new AuthResult(player.getUniqueId());
        }
    }

    @NotNull
    @Override public IAuthResult getAuthResult(@NotNull UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        if (player == null) return new AuthResult(uuid);
        return getAuthResult(player);
    }
}