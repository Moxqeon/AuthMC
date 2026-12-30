package org.moxqeon.bukkit.auth.event;

import manifold.ext.props.rt.api.val;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;
import org.moxqeon.bukkit.auth.core.AuthServiceBukkit;

/**
 * 玩家验证完成事件：当后端服务端完成微软账号邮箱校验后触发，携带验证结果与来源标记。
 *
 * <p>属性：
 * <ul>
 *   <li>{@link #isSuccess} — 邮箱校验是否通过；</li>
 *   <li>{@link #isFromProxy} — 该结果是否来源于代理端同步。</li>
 * </ul>
 *
 * @see PlayerPassVerifyEvent
 * @see AuthServiceBukkit#verify
 */
public final class PlayerVerifyEvent extends PlayerEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    @val boolean isSuccess;
    @val boolean isFromProxy;

    /**
     * 构造验证完成事件。
     *
     * @param who        被验证的玩家
     * @param isSuccess  验证是否通过
     * @param isFromProxy 结果是否来源于代理端同步
     */
    public PlayerVerifyEvent(@NotNull Player who, boolean isSuccess, boolean isFromProxy) {
        super(who);
        this.isSuccess = isSuccess;
        this.isFromProxy = isFromProxy;
    }

    @NotNull
    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * 获取事件处理器注册表（Bukkit 要求的静态方法）。
     *
     * @return 事件处理器列表
     */
    @NotNull
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}