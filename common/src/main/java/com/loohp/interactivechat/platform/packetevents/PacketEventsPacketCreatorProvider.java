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

import com.github.retrooper.packetevents.protocol.chat.ChatCompletionAction;
import com.github.retrooper.packetevents.protocol.chat.ChatType;
import com.github.retrooper.packetevents.protocol.chat.ChatTypes;
import com.github.retrooper.packetevents.protocol.chat.message.ChatMessage;
import com.github.retrooper.packetevents.protocol.chat.message.ChatMessageLegacy;
import com.github.retrooper.packetevents.protocol.chat.message.ChatMessage_v1_16;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChatMessage;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerCustomChatCompletions;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSystemChatMessage;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTabComplete;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTabComplete.CommandMatch;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTabComplete.CommandRange;
import com.loohp.interactivechat.InteractiveChat;
import com.loohp.interactivechat.nms.NMS;
import com.loohp.interactivechat.objectholders.CustomTabCompletionAction;
import com.loohp.interactivechat.platform.PlatformPacketCreatorProvider;
import com.loohp.interactivechat.platform.packetevents.packets.PacketEventsPlayServerCustomChatCompletionPacket;
import com.loohp.interactivechat.platform.packetevents.packets.PacketEventsPlayServerSystemChatPacket;
import com.loohp.interactivechat.platform.packetevents.packets.PacketEventsPlayServerTabCompletePacket;
import com.loohp.interactivechat.utils.InteractiveChatComponentSerializer;
import com.loohp.interactivechat.utils.MCVersion;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import net.kyori.adventure.text.Component;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.loohp.interactivechat.platform.packetevents.PacketEventsComponents.COMPONENT_CLASS;

public class PacketEventsPacketCreatorProvider implements PlatformPacketCreatorProvider<PacketWrapper<?>> {

    private static final Constructor<WrapperPlayServerSystemChatMessage> SYSTEM_CHAT = PacketEventsComponents.findConstructor(WrapperPlayServerSystemChatMessage.class, boolean.class, COMPONENT_CLASS);
    private static final Constructor<ChatMessage_v1_16> CHAT_1_16 = PacketEventsComponents.findConstructor(ChatMessage_v1_16.class, COMPONENT_CLASS, ChatType.class, UUID.class);
    private static final Constructor<ChatMessageLegacy> CHAT_LEGACY = PacketEventsComponents.findConstructor(ChatMessageLegacy.class, COMPONENT_CLASS, ChatType.class);

    @Override
    public PacketEventsPlayServerTabCompletePacket createPlayServerTabCompletePacket(int id, Object suggestions) {
        Suggestions brigadierSuggestions = (Suggestions) suggestions;
        List<CommandMatch> matches = new ArrayList<>(brigadierSuggestions.getList().size());
        for (Suggestion suggestion : brigadierSuggestions.getList()) {
            CommandMatch match = new CommandMatch(suggestion.getText());
            if (suggestion.getTooltip() != null) {
                PacketEventsPlayServerTabCompletePacket.TOOLTIP.setJson(match, NMS.getInstance().serializeChatComponent(suggestion.getTooltip(), null));
            }
            matches.add(match);
        }
        CommandRange range = new CommandRange(brigadierSuggestions.getRange().getStart(), brigadierSuggestions.getRange().getEnd());
        return new PacketEventsPlayServerTabCompletePacket(new WrapperPlayServerTabComplete(id, range, matches));
    }

    @Override
    public PacketEventsPlayServerCustomChatCompletionPacket createPlayServerCustomChatCompletionPacket(CustomTabCompletionAction action, List<String> list) {
        return new PacketEventsPlayServerCustomChatCompletionPacket(new WrapperPlayServerCustomChatCompletions(ChatCompletionAction.valueOf(action.name()), list));
    }

    @Override
    public PacketEventsPlayServerSystemChatPacket createPlayServerSystemChatPacket(UUID uuid, Component component) {
        Object nativeComponent = PacketEventsComponents.fromJson(InteractiveChatComponentSerializer.gson().serialize(component));
        if (InteractiveChat.version.isNewerOrEqualTo(MCVersion.V1_19)) {
            return new PacketEventsPlayServerSystemChatPacket(PacketEventsComponents.newInstance(SYSTEM_CHAT, false, nativeComponent));
        }
        ChatMessage message;
        if (InteractiveChat.version.isNewerOrEqualTo(MCVersion.V1_16)) {
            message = PacketEventsComponents.newInstance(CHAT_1_16, nativeComponent, ChatTypes.SYSTEM, uuid);
        } else {
            message = PacketEventsComponents.newInstance(CHAT_LEGACY, nativeComponent, ChatTypes.SYSTEM);
        }
        return new PacketEventsPlayServerSystemChatPacket(new WrapperPlayServerChatMessage(message));
    }

}
