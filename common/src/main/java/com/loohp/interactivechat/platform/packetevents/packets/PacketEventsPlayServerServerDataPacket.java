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
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerServerData;
import com.loohp.interactivechat.platform.packetevents.PacketEventsComponents;
import com.loohp.interactivechat.platform.packetevents.PacketEventsComponents.ComponentProperty;
import com.loohp.interactivechat.platform.packets.PlatformPlayServerServerDataPacket;

import java.lang.reflect.Constructor;

public class PacketEventsPlayServerServerDataPacket extends PlatformPlayServerServerDataPacket<PacketWrapper<?>> {

    private static final ComponentProperty<WrapperPlayServerServerData> MOTD = new ComponentProperty<>(WrapperPlayServerServerData.class, "MOTD");
    private static final Constructor<WrapperPlayServerServerData> CONSTRUCTOR = PacketEventsComponents.findConstructor(WrapperPlayServerServerData.class, PacketEventsComponents.COMPONENT_CLASS, String.class, boolean.class, boolean.class);

    public PacketEventsPlayServerServerDataPacket(PacketWrapper<?> handle) {
        super(handle);
    }

    @Override
    public PacketEventsPlayServerServerDataPacket shallowClone() {
        WrapperPlayServerServerData data = (WrapperPlayServerServerData) handle;
        return new PacketEventsPlayServerServerDataPacket(PacketEventsComponents.newInstance(CONSTRUCTOR, MOTD.getNative(data), data.getIcon().orElse(null), data.isPreviewsChat(), data.isEnforceSecureChat()));
    }

    @Override
    public void setServerUnsignedStatus(boolean status) {
        ((WrapperPlayServerServerData) handle).setEnforceSecureChat(status);
    }

}
