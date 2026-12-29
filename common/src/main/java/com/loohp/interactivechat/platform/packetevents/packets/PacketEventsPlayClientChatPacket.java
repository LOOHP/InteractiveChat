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
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientChatMessage;
import com.loohp.interactivechat.platform.packets.PlatformPlayClientChatPacket;

public class PacketEventsPlayClientChatPacket extends PlatformPlayClientChatPacket<PacketWrapper<?>> {

    public PacketEventsPlayClientChatPacket(PacketWrapper<?> handle) {
        super(handle);
    }

    @Override
    public PacketEventsPlayClientChatPacket shallowClone() {
        WrapperPlayClientChatMessage message = (WrapperPlayClientChatMessage) handle;
        if (message.getLastSeenMessages() == null) {
            return new PacketEventsPlayClientChatPacket(new WrapperPlayClientChatMessage(message.getMessage(), message.getMessageSignData().orElse(null), message.getLegacyLastSeenMessages()));
        }
        return new PacketEventsPlayClientChatPacket(new WrapperPlayClientChatMessage(message.getMessage(), message.getMessageSignData().orElse(null), message.getLastSeenMessages()));
    }

    @Override
    public String getMessage() {
        return ((WrapperPlayClientChatMessage) handle).getMessage();
    }

}
