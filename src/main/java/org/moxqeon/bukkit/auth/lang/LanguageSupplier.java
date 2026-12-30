package org.moxqeon.bukkit.auth.lang;

import com.google.common.base.Preconditions;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.moxqeon.auth.api.IAuthResult;
import org.moxqeon.bukkit.api.lang.Language;
import org.moxqeon.bukkit.auth.AuthBukkit;
import org.moxqeon.bukkit.auth.core.AuthServiceBukkit;
import org.moxqeon.bukkit.util.AdventureUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 语言组件供应商，为 {@code lang.yml} 中的特殊文本节点注册自定义渲染逻辑。
 *
 * <p>负责处理的占位符与交互：
 * <ul>
 *   <li>{@code {prefix}} — 替换为 {@link AuthBukkit#PREFIX} 前缀组件；</li>
 *   <li>{@code {link}} — 替换为可点击打开 {@code microsoft.com/link} 的链接组件；</li>
 *   <li>{@code Hint.UserCode} — 根据玩家是否已获取用户代码，注册点击复制与悬浮提示。</li>
 * </ul>
 *
 * @see AuthBukkit#PREFIX
 * @see AuthServiceBukkit#USER_CODE_KEY
 */
public final class LanguageSupplier {
    private final AuthBukkit authBukkit;

    /**
     * 构造语言组件供应商。
     *
     * @param authBukkit Bukkit 插件主类
     */
    public LanguageSupplier(@NotNull AuthBukkit authBukkit) {
        this.authBukkit = authBukkit;
    }

    /**
     * 注册所有特殊语言节点的自定义渲染逻辑。
     */
    public void supply() {
        Language.registerSpecial(authBukkit, new String[]{"Hint.Login", "Hint.Register"}, ((component, context) -> {
            List<Component> components = new ArrayList<>();
            for (Component child : AdventureUtil.recursive(component)) {
                if (child instanceof TextComponent textChild) {
                    switch (textChild.content()) {
                        case "{link}":
                            Component hover = Language.localize(authBukkit, "Hover.LoginButton", null);
                            components.add(Component.text("■").style(child.style()).clickEvent(ClickEvent.openUrl("https://www.microsoft.com/link")).hoverEvent(HoverEvent.showText(hover)));
                            continue;
                        case "{prefix}":
                            components.add(MiniMessage.miniMessage().deserialize(AuthBukkit.PREFIX));
                            continue;
                    }
                } components.add(child.children(List.of()));
            }
            return Component.join(JoinConfiguration.separator(Component.empty()), components);
        }));
        Language.registerSpecial(authBukkit, "Hint.UserCode", (component, context) -> {
            List<Component> components = new ArrayList<>();
            Player player = Bukkit.getPlayer(context.get("uuid", UUID.class));
            if (player == null) throw new RuntimeException();
            PersistentDataContainer container = player.getPersistentDataContainer();
            boolean userCodeReady = container.has(AuthServiceBukkit.USER_CODE_KEY, PersistentDataType.STRING);
            for (Component child : AdventureUtil.recursive(component)) {
                if (child instanceof TextComponent textChild) {
                    if (textChild.content().equals("{prefix}")) {
                        components.add(MiniMessage.miniMessage().deserialize(AuthBukkit.PREFIX));
                    } else {
                        Component hover;
                        if (userCodeReady) {
                            hover = Language.localize(authBukkit, "Hover.UserCode.Ready", null);
                            String userCode = Preconditions.checkNotNull(container.get(AuthServiceBukkit.USER_CODE_KEY, PersistentDataType.STRING));
                            components.add(Component.text(textChild.content()).style(child.style()).clickEvent(ClickEvent.copyToClipboard(userCode)).hoverEvent(HoverEvent.showText(hover)));
                        } else {
                            hover = Language.localize(authBukkit, "Hover.UserCode.NotReady", null);
                            components.add(Component.text(textChild.content()).style(child.style()).hoverEvent(HoverEvent.showText(hover)));
                        }
                    }
                } else {
                    components.add(child);
                }
            }
            return Component.join(JoinConfiguration.separator(Component.empty()), components);
        });
        Language.registerSpecial(authBukkit, new String[]{"Hint.BindSuccess", "Hint.LoginSuccess", "Hint.LoginFail", "Hint.EventWarning", "Hint.PassLogin"}, (component, context) -> {
            List<Component> components = new ArrayList<>();
            for (Component child : AdventureUtil.recursive(component)) {
                if (child instanceof TextComponent textChild) {
                    if (textChild.content().equals("{prefix}"))
                        components.add(MiniMessage.miniMessage().deserialize(AuthBukkit.PREFIX));
                    else components.add(child);
                } else components.add(child);
            }
            return Component.join(JoinConfiguration.separator(Component.empty()), components);
        });
    }
}