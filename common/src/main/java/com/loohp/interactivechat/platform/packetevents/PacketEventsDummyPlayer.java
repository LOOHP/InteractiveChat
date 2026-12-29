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

import org.bukkit.entity.Player;

import java.lang.reflect.Proxy;
import java.util.UUID;

/**
 * A player that only has a name and a UUID.
 */
final class PacketEventsDummyPlayer {

    private PacketEventsDummyPlayer() {
    }

    static Player newInstance(String name, UUID uuid) {
        return (Player) Proxy.newProxyInstance(PacketEventsDummyPlayer.class.getClassLoader(), new Class<?>[] {Player.class}, (proxy, method, args) -> {
            switch (method.getName()) {
                case "getName":
                    return name;
                case "getUniqueId":
                    return uuid;
                case "equals":
                    return proxy == args[0];
                case "hashCode":
                    return uuid.hashCode();
                case "toString":
                    return "DummyPlayer{name=" + name + ", uuid=" + uuid + "}";
                default:
                    throw new UnsupportedOperationException("This operation is unsupported for DummyPlayer");
            }
        });
    }

}
