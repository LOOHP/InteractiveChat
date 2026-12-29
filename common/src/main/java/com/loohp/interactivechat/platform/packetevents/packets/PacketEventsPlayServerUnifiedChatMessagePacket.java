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

package com.loohp.interactivechat.platform.packetevents.packets;

import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.loohp.interactivechat.listeners.packet.MessagePacketHandler;
import com.loohp.interactivechat.platform.packets.PlatformPlayServerUnifiedChatMessagePacket;
import com.loohp.interactivechat.utils.ChatComponentType;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.function.UnaryOperator;

import static com.loohp.interactivechat.listeners.packet.MessagePacketHandler.PacketAccessorResult;

public class PacketEventsPlayServerUnifiedChatMessagePacket extends PlatformPlayServerUnifiedChatMessagePacket<PacketWrapper<?>> {

    private final UnaryOperator<PacketWrapper<?>> copier;

    public PacketEventsPlayServerUnifiedChatMessagePacket(PacketWrapper<?> handle, MessagePacketHandler<?, PacketWrapper<?>> messagePacketHandler, UnaryOperator<PacketWrapper<?>> copier) {
        super(handle, messagePacketHandler);
        this.copier = copier;
    }

    @Override
    public PacketEventsPlayServerUnifiedChatMessagePacket shallowClone() {
        return new PacketEventsPlayServerUnifiedChatMessagePacket(copier.apply(handle), messagePacketHandler, copier);
    }

    @Override
    public PacketAccessorResult read(Player player) {
        return messagePacketHandler.getAccessor().apply(handle, player);
    }

    @Override
    public void write(Component component, ChatComponentType type, int field, UUID sender) {
        messagePacketHandler.getWriter().apply(handle, component, type, field, sender);
    }

}
