package org.moxqeon.bukkit.auth.event;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/**
 * 玩家免验证通过事件：当玩家满足 IP + 时间窗口免验证条件，或由代理端同步回已认证状态时触发。
 *
 * <p>该事件为只读的 {@link PlayerEvent}，供其他插件监听以执行登录成功后的自定义逻辑。
 *
 * @see PlayerVerifyEvent
 */
public final class PlayerPassVerifyEvent extends PlayerEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * 构造免验证通过事件。
     *
     * @param who 通过验证的玩家
     */
    public PlayerPassVerifyEvent(@NotNull Player who) {
        super(who);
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