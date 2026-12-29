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

import com.github.retrooper.packetevents.protocol.chat.SignedCommandArgument;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientChatCommand;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientChatCommandUnsigned;
import com.loohp.interactivechat.platform.packets.PlatformPlayClientChatCommandPacket;

import java.util.List;

public class PacketEventsPlayClientChatCommandPacket extends PlatformPlayClientChatCommandPacket<PacketWrapper<?>> {

    public PacketEventsPlayClientChatCommandPacket(PacketWrapper<?> handle) {
        super(handle);
    }

    @Override
    public PacketEventsPlayClientChatCommandPacket shallowClone() {
        if (handle instanceof WrapperPlayClientChatCommandUnsigned) {
            return new PacketEventsPlayClientChatCommandPacket(new WrapperPlayClientChatCommandUnsigned(getCommand()));
        }
        WrapperPlayClientChatCommand command = (WrapperPlayClientChatCommand) handle;
        if (command.getLastSeenMessages() == null) {
            return new PacketEventsPlayClientChatCommandPacket(new WrapperPlayClientChatCommand(command.getCommand(), command.getMessageSignData(), command.getSignedArguments(), command.getLegacyLastSeenMessages()));
        }
        return new PacketEventsPlayClientChatCommandPacket(new WrapperPlayClientChatCommand(command.getCommand(), command.getMessageSignData(), command.getSignedArguments(), command.getLastSeenMessages()));
    }

    @Override
    public boolean hasArgumentSignatureEntries() {
        if (handle instanceof WrapperPlayClientChatCommand) {
            List<SignedCommandArgument> arguments = ((WrapperPlayClientChatCommand) handle).getSignedArguments();
            return arguments != null && !arguments.isEmpty();
        }
        return false;
    }

    @Override
    public String getCommand() {
        if (handle instanceof WrapperPlayClientChatCommand) {
            return ((WrapperPlayClientChatCommand) handle).getCommand();
        }
        return ((WrapperPlayClientChatCommandUnsigned) handle).getCommand();
    }

}
