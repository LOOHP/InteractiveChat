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
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTabComplete;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTabComplete.CommandMatch;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTabComplete.CommandRange;
import com.loohp.interactivechat.nms.NMS;
import com.loohp.interactivechat.objectholders.CommandSuggestion;
import com.loohp.interactivechat.platform.packetevents.PacketEventsComponents;
import com.loohp.interactivechat.platform.packetevents.PacketEventsComponents.ComponentProperty;
import com.loohp.interactivechat.platform.packets.PlatformPlayServerTabCompletePacket;
import com.mojang.brigadier.Message;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;

import java.util.ArrayList;
import java.util.List;

public class PacketEventsPlayServerTabCompletePacket extends PlatformPlayServerTabCompletePacket<PacketWrapper<?>> {

    public static final ComponentProperty<CommandMatch> TOOLTIP = new ComponentProperty<>(CommandMatch.class, "Tooltip");

    public PacketEventsPlayServerTabCompletePacket(PacketWrapper<?> handle) {
        super(handle);
    }

    @Override
    public PacketEventsPlayServerTabCompletePacket shallowClone() {
        WrapperPlayServerTabComplete tabComplete = (WrapperPlayServerTabComplete) handle;
        return new PacketEventsPlayServerTabCompletePacket(new WrapperPlayServerTabComplete(tabComplete.getTransactionId().orElse(null), tabComplete.getCommandRange().orElseThrow(IllegalStateException::new), tabComplete.getCommandMatches()));
    }

    @Override
    public CommandSuggestion<?> getCommandSuggestions() {
        WrapperPlayServerTabComplete tabComplete = (WrapperPlayServerTabComplete) handle;
        CommandRange commandRange = tabComplete.getCommandRange().orElseThrow(IllegalStateException::new);
        StringRange range = StringRange.between(commandRange.getBegin(), commandRange.getEnd());
        List<Suggestion> suggestions = new ArrayList<>(tabComplete.getCommandMatches().size());
        for (CommandMatch match : tabComplete.getCommandMatches()) {
            Object tooltip = TOOLTIP.getNative(match);
            suggestions.add(new Suggestion(range, match.getText(), tooltip == null ? null : (Message) NMS.getInstance().deserializeChatComponent(PacketEventsComponents.toJson(tooltip))));
        }
        return CommandSuggestion.of(tabComplete.getTransactionId().orElse(-1), new Suggestions(range, suggestions));
    }

    @Override
    public void setPacket(PlatformPlayServerTabCompletePacket<?> packet) {
        WrapperPlayServerTabComplete other = (WrapperPlayServerTabComplete) packet.getHandle();
        WrapperPlayServerTabComplete tabComplete = (WrapperPlayServerTabComplete) handle;
        tabComplete.setTransactionId(other.getTransactionId().orElse(null));
        tabComplete.setCommandRange(other.getCommandRange().orElse(null));
        tabComplete.setCommandMatches(other.getCommandMatches());
    }

}
