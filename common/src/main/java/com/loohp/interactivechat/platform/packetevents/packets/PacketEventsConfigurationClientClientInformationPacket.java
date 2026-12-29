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
import com.github.retrooper.packetevents.wrapper.configuration.client.WrapperConfigClientSettings;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientSettings;
import com.loohp.interactivechat.platform.packets.PlatformConfigurationClientClientInformationPacket;

public class PacketEventsConfigurationClientClientInformationPacket extends PlatformConfigurationClientClientInformationPacket<PacketWrapper<?>> {

    public PacketEventsConfigurationClientClientInformationPacket(PacketWrapper<?> handle) {
        super(handle);
    }

    @Override
    public PacketEventsConfigurationClientClientInformationPacket shallowClone() {
        if (handle instanceof WrapperConfigClientSettings) {
            WrapperConfigClientSettings settings = (WrapperConfigClientSettings) handle;
            return new PacketEventsConfigurationClientClientInformationPacket(new WrapperConfigClientSettings(settings.getLocale(), settings.getViewDistance(), settings.getChatVisibility(), settings.isChatColors(), settings.getSkinMask(), settings.getMainHand(), settings.isTextFilteringEnabled(), settings.isServerListingAllowed(), settings.getParticleStatus()));
        }
        WrapperPlayClientSettings settings = (WrapperPlayClientSettings) handle;
        return new PacketEventsConfigurationClientClientInformationPacket(new WrapperPlayClientSettings(settings.getLocale(), settings.getViewDistance(), settings.getChatVisibility(), settings.isChatColors(), settings.getSkinMask(), settings.getMainHand(), settings.isTextFilteringEnabled(), settings.isServerListingAllowed(), settings.getParticleStatus()));
    }

    @Override
    public boolean getColorSettings() {
        if (handle instanceof WrapperConfigClientSettings) {
            return ((WrapperConfigClientSettings) handle).isChatColors();
        }
        return ((WrapperPlayClientSettings) handle).isChatColors();
    }

}
