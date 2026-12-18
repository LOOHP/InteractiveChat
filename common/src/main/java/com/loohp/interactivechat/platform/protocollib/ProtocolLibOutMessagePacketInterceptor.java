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

package com.loohp.interactivechat.platform.protocollib;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.reflect.FuzzyReflection;
import com.comphenix.protocol.utility.MinecraftFields;
import com.comphenix.protocol.utility.MinecraftReflection;
import com.google.common.collect.MapMaker;
import com.loohp.interactivechat.InteractiveChat;
import com.loohp.interactivechat.listeners.packet.MessagePacketHandler;
import com.loohp.interactivechat.platform.PlatformPacketEventListener;
import com.loohp.interactivechat.platform.packets.PlatformPlayServerUnifiedChatMessagePacket;
import com.loohp.interactivechat.platform.protocollib.packets.ProtocolLibPlayServerUnifiedChatMessagePacket;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.ChannelPromise;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.server.PluginDisableEvent;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Passes outgoing chat packets that ProtocolLib did not post to its listeners to the chat message listeners.
 * <p>
 * ProtocolLib only sees a packet when the server hands it to the event loop in a task that captures the packet, or
 * writes it with nothing else marked as processed on that thread. Servers that batch their writes into their own tasks
 * (such as some Folia forks) make ProtocolLib skip those packets, so the placeholders tagged in chat were never replaced.
 * This handler sits behind ProtocolLib in the pipeline and handles every chat packet the listeners have not seen yet.
 */
public class ProtocolLibOutMessagePacketInterceptor implements Listener {

    private static final String HANDLER_NAME = "interactivechat_out_message";
    private static final String PACKET_HANDLER_NAME = "packet_handler";

    // packets the listeners already saw, or that were sent without filtering, compared by identity
    private static final Set<Object> HANDLED_PACKETS = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());

    private static final Map<Class<?>, Optional<PacketType>> PACKET_TYPES = new ConcurrentHashMap<>();
    private static final List<PlatformPacketEventListener<PacketEvent, PacketContainer, PlatformPlayServerUnifiedChatMessagePacket<PacketContainer>>> LISTENERS = new CopyOnWriteArrayList<>();

    private static volatile Field channelField;
    private static boolean registered = false;

    public static void markHandled(Object packetHandle) {
        if (packetHandle != null) {
            HANDLED_PACKETS.add(packetHandle);
        }
    }

    public static synchronized void register(PlatformPacketEventListener<PacketEvent, PacketContainer, PlatformPlayServerUnifiedChatMessagePacket<PacketContainer>> listener) {
        LISTENERS.add(listener);
        if (registered) {
            return;
        }
        registered = true;
        Bukkit.getPluginManager().registerEvents(new ProtocolLibOutMessagePacketInterceptor(), InteractiveChat.plugin);
        for (Player player : Bukkit.getOnlinePlayers()) {
            inject(player);
        }
    }

    public static synchronized void unregisterAll() {
        if (!registered) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            Channel channel = getChannel(player);
            if (channel != null) {
                ChannelPipeline pipeline = channel.pipeline();
                if (pipeline.get(HANDLER_NAME) != null) {
                    try {
                        pipeline.remove(HANDLER_NAME);
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        LISTENERS.clear();
        registered = false;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        inject(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDisable(PluginDisableEvent event) {
        if (event.getPlugin() == InteractiveChat.plugin) {
            unregisterAll();
        }
    }

    private static void inject(Player player) {
        try {
            Channel channel = getChannel(player);
            if (channel == null) {
                return;
            }
            ChannelPipeline pipeline = channel.pipeline();
            if (pipeline.get(HANDLER_NAME) != null || pipeline.get(PACKET_HANDLER_NAME) == null) {
                return;
            }
            pipeline.addBefore(PACKET_HANDLER_NAME, HANDLER_NAME, new Handler(player));
        } catch (Exception e) {
            // the channel may close or change while injecting; ProtocolLib listeners still work for this player
            if (player.isOnline()) {
                e.printStackTrace();
            }
        }
    }

    private static Channel getChannel(Player player) {
        Object networkManager = MinecraftFields.getNetworkManager(player);
        if (networkManager == null) {
            return null;
        }
        try {
            Field field = channelField;
            if (field == null) {
                field = FuzzyReflection.fromClass(networkManager.getClass(), true).getFieldByType("channel", Channel.class);
                field.setAccessible(true);
                channelField = field;
            }
            return (Channel) field.get(networkManager);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static PacketType getPacketType(Class<?> packetClass) {
        return PACKET_TYPES.computeIfAbsent(packetClass, clazz -> {
            try {
                return Optional.of(PacketType.fromClass(clazz));
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
        }).orElse(null);
    }

    private static final class Handler extends ChannelOutboundHandlerAdapter {

        private final Player player;

        private Handler(Player player) {
            this.player = player;
        }

        @Override
        public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
            if (!MinecraftReflection.isPacketClass(msg)) {
                super.write(ctx, msg, promise);
                return;
            }
            PacketType type = getPacketType(msg.getClass());
            MessagePacketHandler<PacketEvent, PacketContainer> handler = type == null ? null : ProtocolLibOutMessagePacketHelper.PACKET_HANDLERS.get(type);
            if (handler == null || HANDLED_PACKETS.remove(msg) || LISTENERS.isEmpty()) {
                super.write(ctx, msg, promise);
                return;
            }

            PacketEvent event = PacketEvent.fromServer(this, PacketContainer.fromPacket(msg), player);
            for (PlatformPacketEventListener<PacketEvent, PacketContainer, PlatformPlayServerUnifiedChatMessagePacket<PacketContainer>> listener : LISTENERS) {
                try {
                    listener.handle(new ProtocolLibPacketEvent<>(event, packet -> new ProtocolLibPlayServerUnifiedChatMessagePacket(packet, handler)));
                } catch (Throwable e) {
                    e.printStackTrace();
                }
            }

            if (event.isCancelled()) {
                if (!promise.isVoid()) {
                    promise.trySuccess();
                }
                return;
            }
            Object packet = event.getPacket().getHandle();
            super.write(ctx, packet == null ? msg : packet, promise);
        }
    }

}
