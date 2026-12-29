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
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.event.ProtocolPacketEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.packettype.PacketTypeCommon;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.configuration.client.WrapperConfigClientSettings;
import com.github.retrooper.packetevents.wrapper.handshaking.client.WrapperHandshakingClientHandshake;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientChatCommand;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientChatCommandUnsigned;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientChatMessage;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientSettings;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerServerData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTabComplete;
import com.github.retrooper.packetevents.wrapper.status.server.WrapperStatusServerResponse;
import com.loohp.interactivechat.platform.PlatformPacketEventListener;
import com.loohp.interactivechat.platform.PlatformPacketListenerPriority;
import com.loohp.interactivechat.platform.PlatformPacketListenerProvider;
import com.loohp.interactivechat.platform.packetevents.packets.PacketEventsConfigurationClientClientInformationPacket;
import com.loohp.interactivechat.platform.packetevents.packets.PacketEventsHandshakeClientSetProtocolPacket;
import com.loohp.interactivechat.platform.packetevents.packets.PacketEventsPlayClientChatCommandPacket;
import com.loohp.interactivechat.platform.packetevents.packets.PacketEventsPlayClientChatPacket;
import com.loohp.interactivechat.platform.packetevents.packets.PacketEventsPlayServerServerDataPacket;
import com.loohp.interactivechat.platform.packetevents.packets.PacketEventsPlayServerTabCompletePacket;
import com.loohp.interactivechat.platform.packetevents.packets.PacketEventsPlayServerUnifiedChatMessagePacket;
import com.loohp.interactivechat.platform.packetevents.packets.PacketEventsStatusServerServerInfoPacket;
import com.loohp.interactivechat.platform.packets.PlatformConfigurationClientClientInformationPacket;
import com.loohp.interactivechat.platform.packets.PlatformHandshakeClientSetProtocolPacket;
import com.loohp.interactivechat.platform.packets.PlatformPacket;
import com.loohp.interactivechat.platform.packets.PlatformPlayClientChatCommandPacket;
import com.loohp.interactivechat.platform.packets.PlatformPlayClientChatPacket;
import com.loohp.interactivechat.platform.packets.PlatformPlayServerServerDataPacket;
import com.loohp.interactivechat.platform.packets.PlatformPlayServerTabCompletePacket;
import com.loohp.interactivechat.platform.packets.PlatformPlayServerUnifiedChatMessagePacket;
import com.loohp.interactivechat.platform.packets.PlatformStatusServerServerInfoPacket;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

public class PacketEventsPacketListenerProvider implements PlatformPacketListenerProvider<ProtocolPacketEvent, PacketWrapper<?>> {

    private static PacketListenerPriority c(PlatformPacketListenerPriority priority) {
        return PacketListenerPriority.valueOf(priority.name());
    }

    private final List<PacketListenerCommon> registeredListeners = new CopyOnWriteArrayList<>();

    /**
     * PacketEvents does not remove the listeners of a disabled plugin by itself.
     */
    public void unregisterAll() {
        for (PacketListenerCommon listener : registeredListeners) {
            PacketEvents.getAPI().getEventManager().unregisterListener(listener);
        }
        registeredListeners.clear();
    }

    private void register(PacketListener listener, PlatformPacketListenerPriority priority) {
        registeredListeners.add(PacketEvents.getAPI().getEventManager().registerListener(listener, c(priority)));
    }

    /**
     * @param reader gives the platform packet for the packet types that are listened to, and null for the others
     */
    private <P extends PlatformPacket<PacketWrapper<?>>> void listenReceiving(PlatformPacketListenerPriority priority, PlatformPacketEventListener<ProtocolPacketEvent, PacketWrapper<?>, P> listener, Function<PacketTypeCommon, Function<PacketReceiveEvent, P>> reader) {
        register(new PacketListener() {
            @Override
            public void onPacketReceive(PacketReceiveEvent event) {
                Function<PacketReceiveEvent, P> packetReader = reader.apply(event.getPacketType());
                if (packetReader != null) {
                    handleUnmodified(listener, event, new PacketEventsPacketEvent<>(event, () -> packetReader.apply(event)));
                }
            }
        }, priority);
    }

    private <P extends PlatformPacket<PacketWrapper<?>>> void listenSending(PacketTypeCommon type, PlatformPacketListenerPriority priority, PlatformPacketEventListener<ProtocolPacketEvent, PacketWrapper<?>, P> listener, Function<PacketSendEvent, P> reader) {
        register(new PacketListener() {
            @Override
            public void onPacketSend(PacketSendEvent event) {
                if (event.getPacketType() == type) {
                    listener.handle(new PacketEventsPacketEvent<>(event, () -> reader.apply(event)));
                }
            }
        }, priority);
    }

    /**
     * For listeners that only read or cancel the packet. PacketEvents encodes the packet again from the last wrapper
     * created for it, so the previous one is put back to pass the packet on as it was.
     */
    private static <P extends PlatformPacket<PacketWrapper<?>>> void handleUnmodified(PlatformPacketEventListener<ProtocolPacketEvent, PacketWrapper<?>, P> listener, ProtocolPacketEvent event, PacketEventsPacketEvent<P> platformEvent) {
        PacketWrapper<?> previousWrapper = event.getLastUsedWrapper();
        try {
            listener.handle(platformEvent);
        } finally {
            event.setLastUsedWrapper(previousWrapper);
        }
    }

    @Override
    public void listenToHandshakeClientSetProtocol(Plugin plugin, PlatformPacketListenerPriority priority, PlatformPacketEventListener<ProtocolPacketEvent, PacketWrapper<?>, PlatformHandshakeClientSetProtocolPacket<PacketWrapper<?>>> listener) {
        listenReceiving(priority, listener, type -> type == PacketType.Handshaking.Client.HANDSHAKE ? event -> new PacketEventsHandshakeClientSetProtocolPacket(new WrapperHandshakingClientHandshake(event)) : null);
    }

    @Override
    public void listenToStatusServerServerInfo(Plugin plugin, PlatformPacketListenerPriority priority, PlatformPacketEventListener<ProtocolPacketEvent, PacketWrapper<?>, PlatformStatusServerServerInfoPacket<PacketWrapper<?>>> listener) {
        listenSending(PacketType.Status.Server.RESPONSE, priority, listener, event -> new PacketEventsStatusServerServerInfoPacket(new WrapperStatusServerResponse(event)));
    }

    @Override
    public void listenToConfigurationClientClientInformation(Plugin plugin, PlatformPacketListenerPriority priority, PlatformPacketEventListener<ProtocolPacketEvent, PacketWrapper<?>, PlatformConfigurationClientClientInformationPacket<PacketWrapper<?>>> listener) {
        listenReceiving(priority, listener, type -> {
            if (type == PacketType.Configuration.Client.CLIENT_SETTINGS) {
                return event -> new PacketEventsConfigurationClientClientInformationPacket(new WrapperConfigClientSettings(event));
            } else if (type == PacketType.Play.Client.CLIENT_SETTINGS) {
                return event -> new PacketEventsConfigurationClientClientInformationPacket(new WrapperPlayClientSettings(event));
            }
            return null;
        });
    }

    @Override
    public void listenToPlayServerTabComplete(Plugin plugin, PlatformPacketListenerPriority priority, PlatformPacketEventListener<ProtocolPacketEvent, PacketWrapper<?>, PlatformPlayServerTabCompletePacket<PacketWrapper<?>>> listener) {
        listenSending(PacketType.Play.Server.TAB_COMPLETE, priority, listener, event -> new PacketEventsPlayServerTabCompletePacket(new WrapperPlayServerTabComplete(event)));
    }

    @Override
    public void listenToPlayClientChat(Plugin plugin, PlatformPacketListenerPriority priority, PlatformPacketEventListener<ProtocolPacketEvent, PacketWrapper<?>, PlatformPlayClientChatPacket<PacketWrapper<?>>> listener) {
        listenReceiving(priority, listener, type -> type == PacketType.Play.Client.CHAT_MESSAGE ? event -> new PacketEventsPlayClientChatPacket(new WrapperPlayClientChatMessage(event)) : null);
    }

    @Override
    public void listenToPlayChatCommand(Plugin plugin, PlatformPacketListenerPriority priority, PlatformPacketEventListener<ProtocolPacketEvent, PacketWrapper<?>, PlatformPlayClientChatCommandPacket<PacketWrapper<?>>> listener) {
        listenReceiving(priority, listener, type -> {
            if (type == PacketType.Play.Client.CHAT_COMMAND) {
                return event -> new PacketEventsPlayClientChatCommandPacket(new WrapperPlayClientChatCommand(event));
            } else if (type == PacketType.Play.Client.CHAT_COMMAND_UNSIGNED) {
                return event -> new PacketEventsPlayClientChatCommandPacket(new WrapperPlayClientChatCommandUnsigned(event));
            }
            return null;
        });
    }

    @Override
    public void listenToPlayServerServerData(Plugin plugin, PlatformPacketListenerPriority priority, PlatformPacketEventListener<ProtocolPacketEvent, PacketWrapper<?>, PlatformPlayServerServerDataPacket<PacketWrapper<?>>> listener) {
        listenSending(PacketType.Play.Server.SERVER_DATA, priority, listener, event -> new PacketEventsPlayServerServerDataPacket(new WrapperPlayServerServerData(event)));
    }

    @Override
    public void listenToPlayServerUnifiedChatMessage(Plugin plugin, PlatformPacketListenerPriority priority, PlatformPacketEventListener<ProtocolPacketEvent, PacketWrapper<?>, PlatformPlayServerUnifiedChatMessagePacket<PacketWrapper<?>>> listener) {
        register(new PacketListener() {
            @Override
            public void onPacketSend(PacketSendEvent event) {
                PacketEventsOutMessagePacketHelper.Handler<?> handler = PacketEventsOutMessagePacketHelper.PACKET_HANDLERS.get(event.getPacketType());
                if (handler != null) {
                    // A message is only modified after its event is cancelled, and sent again later
                    handleUnmodified(listener, event, new PacketEventsPacketEvent<>(event, () -> handler.read(event)));
                }
            }
        }, priority);
    }

}
