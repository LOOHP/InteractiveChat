/*
 * This file is part of InteractiveChat4.
 *
 * Copyright (C) 2020 - 2025. LoohpJames <jamesloohp@gmail.com>
 * Copyright (C) 2020 - 2025. Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package com.loohp.interactivechat.platform.packetevents;

import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.event.ProtocolPacketEvent;
import com.github.retrooper.packetevents.protocol.chat.ChatType;
import com.github.retrooper.packetevents.protocol.chat.ChatTypes;
import com.github.retrooper.packetevents.protocol.chat.LastSeenMessages;
import com.github.retrooper.packetevents.protocol.chat.filter.FilterMask;
import com.github.retrooper.packetevents.protocol.chat.message.ChatMessage;
import com.github.retrooper.packetevents.protocol.chat.message.ChatMessageLegacy;
import com.github.retrooper.packetevents.protocol.chat.message.ChatMessage_v1_16;
import com.github.retrooper.packetevents.protocol.chat.message.ChatMessage_v1_19;
import com.github.retrooper.packetevents.protocol.chat.message.ChatMessage_v1_19_1;
import com.github.retrooper.packetevents.protocol.chat.message.ChatMessage_v1_19_3;
import com.github.retrooper.packetevents.protocol.chat.message.ChatMessage_v1_21_5;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.packettype.PacketTypeCommon;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerActionBar;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChatMessage;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChatPreview;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDisguisedChat;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetTitleSubtitle;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetTitleText;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSystemChatMessage;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTitle;
import com.loohp.interactivechat.InteractiveChat;
import com.loohp.interactivechat.listeners.packet.MessagePacketHandler;
import com.loohp.interactivechat.objectholders.ICPlayerFactory;
import com.loohp.interactivechat.platform.packetevents.PacketEventsComponents.ComponentProperty;
import com.loohp.interactivechat.platform.packetevents.packets.PacketEventsPlayServerUnifiedChatMessagePacket;
import com.loohp.interactivechat.utils.ChatComponentType;
import com.loohp.interactivechat.utils.ComponentStyling;
import com.loohp.interactivechat.utils.InteractiveChatComponentSerializer;
import com.loohp.interactivechat.utils.MCVersion;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

import static com.loohp.interactivechat.listeners.packet.MessagePacketHandler.DeterminedSenderFinder;
import static com.loohp.interactivechat.listeners.packet.MessagePacketHandler.PacketAccessorResult;
import static com.loohp.interactivechat.listeners.packet.MessagePacketHandler.PacketWriterResult;
import static com.loohp.interactivechat.listeners.packet.MessagePacketHandler.UUID_NIL;
import static com.loohp.interactivechat.platform.packetevents.PacketEventsComponents.COMPONENT_CLASS;
import static com.loohp.interactivechat.platform.packetevents.PacketEventsComponents.findConstructor;
import static com.loohp.interactivechat.platform.packetevents.PacketEventsComponents.newInstance;

/**
 * Reads, writes and copies every packet that shows a message to a player.
 * Packet types that do not exist on the running version never reach the handlers, so all of them are always registered.
 */
@SuppressWarnings("deprecation")
public class PacketEventsOutMessagePacketHelper {

    protected static final Map<PacketTypeCommon, Handler<?>> PACKET_HANDLERS = new HashMap<>();

    static {
        initializeMessagePacketHandlers();
    }

    private static void initializeMessagePacketHandlers() {
        ComponentProperty<WrapperPlayServerDisguisedChat> disguisedMessage = new ComponentProperty<>(WrapperPlayServerDisguisedChat.class, "Message");
        Constructor<WrapperPlayServerDisguisedChat> disguisedConstructor = findConstructor(WrapperPlayServerDisguisedChat.class, COMPONENT_CLASS, ChatType.Bound.class);
        PACKET_HANDLERS.put(PacketType.Play.Server.DISGUISED_CHAT, new Handler<>(
                WrapperPlayServerDisguisedChat::new,
                packet -> newInstance(disguisedConstructor, disguisedMessage.getNative(packet), packet.getChatFormatting()),
                packet -> InteractiveChat.chatListener,
                MessagePacketHandler.undeterminedSender(),
                disguisedMessage::get,
                (packet, component, sender) -> write(disguisedMessage, packet, component, sender)
        ));

        PACKET_HANDLERS.put(PacketType.Play.Server.CHAT_MESSAGE, new Handler<>(
                WrapperPlayServerChatMessage::new,
                packet -> new WrapperPlayServerChatMessage(ChatMessages.copy(packet.getMessage())),
                packet -> {
                    if (InteractiveChat.version.isNewerOrEqualTo(MCVersion.V1_19_3)) {
                        return InteractiveChat.chatListener;
                    }
                    return listenerFor(packet.getMessage().getType() == ChatTypes.GAME_INFO);
                },
                event -> {
                    if (InteractiveChat.version.isNewerOrEqualTo(MCVersion.V1_19_3)) {
                        ChatMessage message = ((WrapperPlayServerChatMessage) event.getLastUsedWrapper()).getMessage();
                        UUID uuid = ((ChatMessage_v1_16) message).getSenderUUID();
                        if (uuid != null) {
                            return ICPlayerFactory.getICPlayer(uuid);
                        }
                    }
                    return null;
                },
                packet -> ChatMessages.getContent(packet.getMessage()),
                (packet, component, sender) -> ChatMessages.setContent(packet.getMessage(), component, sender)
        ));

        ComponentProperty<WrapperPlayServerChatPreview> previewMessage = new ComponentProperty<>(WrapperPlayServerChatPreview.class, "Message");
        Constructor<WrapperPlayServerChatPreview> previewConstructor = findConstructor(WrapperPlayServerChatPreview.class, int.class, COMPONENT_CLASS);
        PACKET_HANDLERS.put(PacketType.Play.Server.CHAT_PREVIEW_PACKET, new Handler<>(
                WrapperPlayServerChatPreview::new,
                packet -> newInstance(previewConstructor, packet.getQueryId(), previewMessage.getNative(packet)),
                packet -> InteractiveChat.chatListener,
                event -> ICPlayerFactory.getICPlayer((Player) event.getPlayer()),
                previewMessage::get,
                (packet, component, sender) -> write(previewMessage, packet, InteractiveChat.chatPreviewRemoveClickAndHover ? ComponentStyling.stripEvents(component) : component, orNil(sender)),
                true
        ));

        ComponentProperty<WrapperPlayServerSystemChatMessage> systemMessage = new ComponentProperty<>(WrapperPlayServerSystemChatMessage.class, "Message");
        Constructor<WrapperPlayServerSystemChatMessage> systemConstructor = findConstructor(WrapperPlayServerSystemChatMessage.class, boolean.class, COMPONENT_CLASS);
        PACKET_HANDLERS.put(PacketType.Play.Server.SYSTEM_CHAT_MESSAGE, new Handler<>(
                WrapperPlayServerSystemChatMessage::new,
                packet -> {
                    WrapperPlayServerSystemChatMessage copy = newInstance(systemConstructor, packet.isOverlay(), systemMessage.getNative(packet));
                    copy.setType(packet.getType());
                    return copy;
                },
                packet -> listenerFor(packet.isOverlay() || packet.getType() == ChatTypes.GAME_INFO),
                MessagePacketHandler.undeterminedSender(),
                systemMessage::get,
                (packet, component, sender) -> write(systemMessage, packet, component, InteractiveChat.version.isNewerOrEqualTo(MCVersion.V1_19_3) ? sender : orNil(sender))
        ));

        registerTitle(PacketType.Play.Server.SET_TITLE_TEXT, WrapperPlayServerSetTitleText.class, "Title", WrapperPlayServerSetTitleText::new);
        registerTitle(PacketType.Play.Server.SET_TITLE_SUBTITLE, WrapperPlayServerSetTitleSubtitle.class, "Subtitle", WrapperPlayServerSetTitleSubtitle::new);
        registerTitle(PacketType.Play.Server.ACTION_BAR, WrapperPlayServerActionBar.class, "ActionBarText", WrapperPlayServerActionBar::new);

        // The single title packet used before 1.17
        ComponentProperty<WrapperPlayServerTitle> title = new ComponentProperty<>(WrapperPlayServerTitle.class, "Title");
        ComponentProperty<WrapperPlayServerTitle> subtitle = new ComponentProperty<>(WrapperPlayServerTitle.class, "Subtitle");
        ComponentProperty<WrapperPlayServerTitle> actionBar = new ComponentProperty<>(WrapperPlayServerTitle.class, "ActionBar");
        Constructor<WrapperPlayServerTitle> titleConstructor = findConstructor(WrapperPlayServerTitle.class, WrapperPlayServerTitle.TitleAction.class, COMPONENT_CLASS, COMPONENT_CLASS, COMPONENT_CLASS, int.class, int.class, int.class);
        Function<WrapperPlayServerTitle, ComponentProperty<WrapperPlayServerTitle>> shownText = packet -> {
            switch (packet.getAction()) {
                case SET_TITLE:
                    return title;
                case SET_SUBTITLE:
                    return subtitle;
                case SET_ACTION_BAR:
                    return actionBar;
                default:
                    return null;
            }
        };
        PACKET_HANDLERS.put(PacketType.Play.Server.TITLE, new Handler<>(
                WrapperPlayServerTitle::new,
                packet -> newInstance(titleConstructor, packet.getAction(), title.getNative(packet), subtitle.getNative(packet), actionBar.getNative(packet), packet.getFadeInTicks(), packet.getStayTicks(), packet.getFadeOutTicks()),
                packet -> InteractiveChat.titleListener && shownText.apply(packet) != null,
                MessagePacketHandler.undeterminedSender(),
                packet -> shownText.apply(packet).get(packet),
                (packet, component, sender) -> write(shownText.apply(packet), packet, component, orNil(sender))
        ));
    }

    private static <W extends PacketWrapper<?>> void registerTitle(PacketTypeCommon type, Class<W> wrapperClass, String propertyName, Function<PacketSendEvent, W> wrapper) {
        ComponentProperty<W> text = new ComponentProperty<>(wrapperClass, propertyName);
        Constructor<W> constructor = findConstructor(wrapperClass, COMPONENT_CLASS);
        PACKET_HANDLERS.put(type, new Handler<>(
                wrapper,
                packet -> newInstance(constructor, text.getNative(packet)),
                packet -> InteractiveChat.titleListener,
                MessagePacketHandler.undeterminedSender(),
                text::get,
                (packet, component, sender) -> write(text, packet, component, orNil(sender))
        ));
    }

    private static boolean listenerFor(boolean actionBar) {
        return actionBar ? InteractiveChat.titleListener : InteractiveChat.chatListener;
    }

    private static UUID orNil(UUID sender) {
        return sender == null ? UUID_NIL : sender;
    }

    private static <T> PacketWriterResult write(ComponentProperty<T> property, T target, Component component, UUID sender) {
        String json = InteractiveChat.version.isLegacyRGB() ? InteractiveChatComponentSerializer.legacyGson().serialize(component) : InteractiveChatComponentSerializer.gson().serialize(component);
        boolean longerThanMaxLength = InteractiveChat.sendOriginalIfTooLong && json.length() > InteractiveChat.packetStringMaxLength;
        property.setJson(target, json);
        return new PacketWriterResult(longerThanMaxLength, json.length(), sender);
    }

    /**
     * The player chat message, which PacketEvents represents by a different class for each protocol change.
     */
    private static final class ChatMessages {

        private static final ComponentProperty<ChatMessage> CONTENT = new ComponentProperty<>(ChatMessage.class, "ChatContent");
        private static final ComponentProperty<ChatMessage_v1_19> UNSIGNED_1_19 = new ComponentProperty<>(ChatMessage_v1_19.class, "UnsignedChatContent");
        private static final ComponentProperty<ChatMessage_v1_19> DISPLAY_NAME_1_19 = new ComponentProperty<>(ChatMessage_v1_19.class, "SenderDisplayName");
        private static final ComponentProperty<ChatMessage_v1_19> TEAM_NAME_1_19 = new ComponentProperty<>(ChatMessage_v1_19.class, "TeamName");
        private static final ComponentProperty<ChatMessage_v1_19_1> UNSIGNED_1_19_1 = new ComponentProperty<>(ChatMessage_v1_19_1.class, "UnsignedChatContent");
        private static final ComponentProperty<ChatMessage_v1_19_3> UNSIGNED_1_19_3 = new ComponentProperty<>(ChatMessage_v1_19_3.class, "UnsignedChatContent");

        private static final Constructor<ChatMessageLegacy> LEGACY = findConstructor(ChatMessageLegacy.class, COMPONENT_CLASS, ChatType.class);
        private static final Constructor<ChatMessage_v1_16> V1_16 = findConstructor(ChatMessage_v1_16.class, COMPONENT_CLASS, ChatType.class, UUID.class);
        private static final Constructor<ChatMessage_v1_19> V1_19 = findConstructor(ChatMessage_v1_19.class, COMPONENT_CLASS, COMPONENT_CLASS, ChatType.class, UUID.class, COMPONENT_CLASS, COMPONENT_CLASS, Instant.class, long.class, byte[].class);
        private static final Constructor<ChatMessage_v1_19_1> V1_19_1 = findConstructor(ChatMessage_v1_19_1.class, String.class, COMPONENT_CLASS, COMPONENT_CLASS, UUID.class, ChatType.Bound.class, byte[].class, byte[].class, Instant.class, long.class, LastSeenMessages.class, FilterMask.class);
        private static final Constructor<ChatMessage_v1_19_3> V1_19_3 = findConstructor(ChatMessage_v1_19_3.class, UUID.class, int.class, byte[].class, String.class, Instant.class, long.class, LastSeenMessages.Packed.class, COMPONENT_CLASS, FilterMask.class, ChatType.Bound.class);
        private static final Constructor<ChatMessage_v1_21_5> V1_21_5 = findConstructor(ChatMessage_v1_21_5.class, int.class, UUID.class, int.class, byte[].class, String.class, Instant.class, long.class, LastSeenMessages.Packed.class, COMPONENT_CLASS, FilterMask.class, ChatType.Bound.class);

        private static Component getContent(ChatMessage message) {
            Component unsigned = null;
            if (message instanceof ChatMessage_v1_19_3) {
                unsigned = UNSIGNED_1_19_3.get((ChatMessage_v1_19_3) message);
            } else if (message instanceof ChatMessage_v1_19_1) {
                unsigned = UNSIGNED_1_19_1.get((ChatMessage_v1_19_1) message);
            } else if (message instanceof ChatMessage_v1_19) {
                unsigned = UNSIGNED_1_19.get((ChatMessage_v1_19) message);
            }
            return unsigned == null ? CONTENT.get(message) : unsigned;
        }

        /**
         * Signed content can not be changed, so the new one is set as the unsigned content where it exists.
         */
        private static PacketWriterResult setContent(ChatMessage message, Component component, UUID sender) {
            if (message instanceof ChatMessage_v1_19_3) {
                if (sender != null) {
                    ((ChatMessage_v1_19_3) message).setSenderUUID(sender);
                }
                return write(UNSIGNED_1_19_3, (ChatMessage_v1_19_3) message, component, sender);
            } else if (message instanceof ChatMessage_v1_19_1) {
                // The sender is a part of what was signed
                return write(UNSIGNED_1_19_1, (ChatMessage_v1_19_1) message, component, sender);
            }
            UUID newSender = orNil(sender);
            if (message instanceof ChatMessage_v1_16) {
                ((ChatMessage_v1_16) message).setSenderUUID(newSender);
            }
            if (message instanceof ChatMessage_v1_19) {
                return write(UNSIGNED_1_19, (ChatMessage_v1_19) message, component, newSender);
            }
            return write(CONTENT, message, component, newSender);
        }

        private static ChatMessage copy(ChatMessage message) {
            if (message instanceof ChatMessage_v1_21_5) {
                ChatMessage_v1_21_5 m = (ChatMessage_v1_21_5) message;
                return newInstance(V1_21_5, m.getGlobalIndex(), m.getSenderUUID(), m.getIndex(), m.getSignature(), m.getPlainContent(), m.getTimestamp(), m.getSalt(), m.getLastSeenMessagesPacked(), UNSIGNED_1_19_3.getNative(m), m.getFilterMask(), m.getChatFormatting());
            } else if (message instanceof ChatMessage_v1_19_3) {
                ChatMessage_v1_19_3 m = (ChatMessage_v1_19_3) message;
                return newInstance(V1_19_3, m.getSenderUUID(), m.getIndex(), m.getSignature(), m.getPlainContent(), m.getTimestamp(), m.getSalt(), m.getLastSeenMessagesPacked(), UNSIGNED_1_19_3.getNative(m), m.getFilterMask(), m.getChatFormatting());
            } else if (message instanceof ChatMessage_v1_19_1) {
                ChatMessage_v1_19_1 m = (ChatMessage_v1_19_1) message;
                return newInstance(V1_19_1, m.getPlainContent(), CONTENT.getNative(m), UNSIGNED_1_19_1.getNative(m), m.getSenderUUID(), m.getChatFormatting(), m.getPreviousSignature(), m.getSignature(), m.getTimestamp(), m.getSalt(), m.getLastSeenMessages(), m.getFilterMask());
            } else if (message instanceof ChatMessage_v1_19) {
                ChatMessage_v1_19 m = (ChatMessage_v1_19) message;
                return newInstance(V1_19, CONTENT.getNative(m), UNSIGNED_1_19.getNative(m), m.getType(), m.getSenderUUID(), DISPLAY_NAME_1_19.getNative(m), TEAM_NAME_1_19.getNative(m), m.getTimestamp(), m.getSalt(), m.getSignature());
            } else if (message instanceof ChatMessage_v1_16) {
                return newInstance(V1_16, CONTENT.getNative(message), message.getType(), ((ChatMessage_v1_16) message).getSenderUUID());
            }
            return newInstance(LEGACY, CONTENT.getNative(message), message.getType());
        }

    }

    @FunctionalInterface
    private interface ComponentWriter<W> {

        PacketWriterResult write(W packet, Component component, UUID sender);

    }

    public static class Handler<W extends PacketWrapper<?>> {

        private final Function<PacketSendEvent, W> wrapper;
        private final UnaryOperator<PacketWrapper<?>> copier;
        private final MessagePacketHandler<ProtocolPacketEvent, PacketWrapper<?>> messageHandler;

        private Handler(Function<PacketSendEvent, W> wrapper, UnaryOperator<W> copier, Predicate<W> filter, DeterminedSenderFinder<ProtocolPacketEvent> senderFinder, Function<W, Component> reader, ComponentWriter<W> writer) {
            this(wrapper, copier, filter, senderFinder, reader, writer, false);
        }

        /**
         * The filter and the sender finder run after the packet is read, so the last used wrapper is always the one of this handler.
         */
        @SuppressWarnings("unchecked")
        private Handler(Function<PacketSendEvent, W> wrapper, UnaryOperator<W> copier, Predicate<W> filter, DeterminedSenderFinder<ProtocolPacketEvent> senderFinder, Function<W, Component> reader, ComponentWriter<W> writer, boolean preview) {
            this.wrapper = wrapper;
            this.copier = packet -> copier.apply((W) packet);
            this.messageHandler = new MessagePacketHandler<>(
                    event -> filter.test((W) event.getLastUsedWrapper()),
                    senderFinder,
                    (packet, player) -> new PacketAccessorResult(reader.apply((W) packet), ChatComponentType.NativeAdventureComponent, 0, preview),
                    (packet, component, type, field, sender) -> writer.write((W) packet, component, sender)
            );
        }

        PacketEventsPlayServerUnifiedChatMessagePacket read(PacketSendEvent event) {
            return new PacketEventsPlayServerUnifiedChatMessagePacket(wrapper.apply(event), messageHandler, copier);
        }

    }

}
