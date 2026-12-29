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

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.ProtocolPacketEvent;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.loohp.interactivechat.InteractiveChat;
import com.loohp.interactivechat.platform.ProtocolPlatform;
import com.loohp.interactivechat.platform.packets.PlatformPacket;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.UUID;

/**
 * Protocol platform backed by PacketEvents.
 * Based on <a href="https://github.com/TerraByteDev/InteractiveChat-PacketEvents">InteractiveChat-PacketEvents</a> (GPLv3).
 */
public class PacketEventsPlatform implements ProtocolPlatform<ProtocolPacketEvent, PacketWrapper<?>> {

    private final PacketEventsPacketListenerProvider listenerProvider;
    private final PacketEventsPacketCreatorProvider creatorProvider;

    public PacketEventsPlatform() {
        this.listenerProvider = new PacketEventsPacketListenerProvider();
        this.creatorProvider = new PacketEventsPacketCreatorProvider();
    }

    @Override
    public boolean hasChatSigning() {
        return PacketEvents.getAPI().getServerManager().getVersion().isNewerThanOrEquals(ServerVersion.V_1_19_1);
    }

    @Override
    public int getProtocolVersion(Player player) {
        return PacketEvents.getAPI().getPlayerManager().getClientVersion(player).getProtocolVersion();
    }

    @Override
    public Player newTemporaryPlayer(String name, UUID uuid) {
        return PacketEventsDummyPlayer.newInstance(name, uuid);
    }

    @Override
    public void sendServerPacket(Player player, PlatformPacket<?> packet, boolean filtered) {
        Object handle = packet.getHandle();
        if (!(handle instanceof PacketWrapper)) {
            throw new IllegalArgumentException("packet belongs to another platform " + handle.getClass());
        }
        PacketWrapper<?> wrapper = (PacketWrapper<?>) handle;
        // A wrapper read from an event still points to the buffer of that event, which may already be reused by netty.
        synchronized (wrapper.bufferLock) {
            wrapper.buffer = null;
        }
        if (filtered) {
            PacketEvents.getAPI().getPlayerManager().sendPacket(player, wrapper);
        } else {
            PacketEvents.getAPI().getPlayerManager().sendPacketSilently(player, wrapper);
        }
    }

    @Override
    public PacketEventsPacketListenerProvider getPlatformPacketListenerProvider() {
        return listenerProvider;
    }

    @Override
    public PacketEventsPacketCreatorProvider getPlatformPacketCreatorProvider() {
        return creatorProvider;
    }

    @Override
    public Plugin getRegisteredPlugin() {
        return InteractiveChat.plugin;
    }

    @Override
    public Plugin getProtocolPlatformPlugin() {
        return (Plugin) PacketEvents.getAPI().getPlugin();
    }

    @Override
    public void shutdown() {
        listenerProvider.unregisterAll();
    }

}
