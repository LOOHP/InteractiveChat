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
import com.github.retrooper.packetevents.wrapper.status.server.WrapperStatusServerResponse;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.loohp.interactivechat.platform.packets.PlatformStatusServerServerInfoPacket;

public class PacketEventsStatusServerServerInfoPacket extends PlatformStatusServerServerInfoPacket<PacketWrapper<?>> {

    private static final Gson GSON = new Gson();

    public PacketEventsStatusServerServerInfoPacket(PacketWrapper<?> handle) {
        super(handle);
    }

    @Override
    public PacketEventsStatusServerServerInfoPacket shallowClone() {
        return new PacketEventsStatusServerServerInfoPacket(new WrapperStatusServerResponse(((WrapperStatusServerResponse) handle).getComponentJson()));
    }

    // The gson classes of PacketEvents are not the relocated ones used here, so the response is passed as a string

    private JsonObject getResponse() {
        return GSON.fromJson(((WrapperStatusServerResponse) handle).getComponentJson(), JsonObject.class);
    }

    @Override
    public String getMotd() {
        JsonElement motd = getResponse().get("description");
        return motd == null ? null : GSON.toJson(motd);
    }

    @Override
    public void setMotd(String message) {
        JsonObject response = getResponse();
        response.addProperty("description", message);
        ((WrapperStatusServerResponse) handle).setComponentJson(GSON.toJson(response));
    }

}
