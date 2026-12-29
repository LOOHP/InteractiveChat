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

import com.github.retrooper.packetevents.event.ProtocolPacketEvent;
import com.github.retrooper.packetevents.protocol.ConnectionState;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.loohp.interactivechat.platform.PlatformPacketEvent;
import com.loohp.interactivechat.platform.packets.PlatformPacket;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.function.Supplier;

public class PacketEventsPacketEvent<PlatformPacketTyped extends PlatformPacket<PacketWrapper<?>>> implements PlatformPacketEvent<ProtocolPacketEvent, PacketWrapper<?>, PlatformPacketTyped> {

    private final ProtocolPacketEvent handle;
    private final Supplier<PlatformPacketTyped> reader;
    private PlatformPacketTyped packet;

    public PacketEventsPacketEvent(ProtocolPacketEvent handle, Supplier<PlatformPacketTyped> reader) {
        this.handle = handle;
        this.reader = reader;
    }

    @Override
    public ProtocolPacketEvent getHandle() {
        return handle;
    }

    /**
     * The packet is read on the first call, which must happen while the event is being handled.
     */
    @Override
    public PlatformPacketTyped getPacket() {
        if (packet == null) {
            packet = reader.get();
        }
        return packet;
    }

    @Override
    public Player getPlayer() {
        return handle.getPlayer();
    }

    @Override
    public boolean isPlayerTemporary() {
        ConnectionState state = handle.getConnectionState();
        if (state == ConnectionState.PLAY) {
            // The first packets are sent before the player exists
            return handle.getPlayer() == null;
        }
        return state != ConnectionState.CONFIGURATION || getPlayerUniqueId() == null;
    }

    @Override
    public UUID getPlayerUniqueId() {
        return handle.getUser().getUUID();
    }

    @Override
    public Object getIdentityObject() {
        return handle.getAddress();
    }

    @Override
    public boolean isCancelled() {
        return handle.isCancelled();
    }

    @Override
    public void setCancelled(boolean cancelled) {
        handle.setCancelled(cancelled);
    }

    @Override
    public boolean isReadOnly() {
        return false;
    }

    @Override
    public void setReadOnly(boolean readOnly) {
        // PacketEvents has no read only events
    }

    @Override
    public boolean isFiltered() {
        // Packets that skip the listeners never get here
        return true;
    }

}
