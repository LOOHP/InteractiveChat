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
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChatMessage;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSystemChatMessage;
import com.loohp.interactivechat.platform.packetevents.PacketEventsComponents;
import com.loohp.interactivechat.platform.packetevents.PacketEventsComponents.ComponentProperty;
import com.loohp.interactivechat.platform.packets.PlatformPlayServerSystemChatPacket;

import java.lang.reflect.Constructor;

public class PacketEventsPlayServerSystemChatPacket extends PlatformPlayServerSystemChatPacket<PacketWrapper<?>> {

    private static final ComponentProperty<WrapperPlayServerSystemChatMessage> MESSAGE = new ComponentProperty<>(WrapperPlayServerSystemChatMessage.class, "Message");
    private static final Constructor<WrapperPlayServerSystemChatMessage> CONSTRUCTOR = PacketEventsComponents.findConstructor(WrapperPlayServerSystemChatMessage.class, boolean.class, PacketEventsComponents.COMPONENT_CLASS);

    public PacketEventsPlayServerSystemChatPacket(PacketWrapper<?> handle) {
        super(handle);
    }

    @SuppressWarnings("deprecation")
    @Override
    public PacketEventsPlayServerSystemChatPacket shallowClone() {
        if (handle instanceof WrapperPlayServerSystemChatMessage) {
            WrapperPlayServerSystemChatMessage message = (WrapperPlayServerSystemChatMessage) handle;
            WrapperPlayServerSystemChatMessage copy = PacketEventsComponents.newInstance(CONSTRUCTOR, message.isOverlay(), MESSAGE.getNative(message));
            copy.setType(message.getType());
            return new PacketEventsPlayServerSystemChatPacket(copy);
        }
        return new PacketEventsPlayServerSystemChatPacket(new WrapperPlayServerChatMessage(((WrapperPlayServerChatMessage) handle).getMessage()));
    }

}
