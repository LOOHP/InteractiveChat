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

import com.github.retrooper.packetevents.util.adventure.AdventureSerializer;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerActionBar;
import com.loohp.interactivechat.utils.InteractiveChatComponentSerializer;
import net.kyori.adventure.text.Component;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Bridges the components of PacketEvents and InteractiveChat.
 * <p>
 * PacketEvents uses the adventure library of the server, while the one InteractiveChat uses is relocated when the jar
 * is shaded. Relocation also rewrites the signatures of the PacketEvents methods called from here, so any method that
 * takes or returns a component must be called through this class, otherwise it fails with a NoSuchMethodError.
 */
public final class PacketEventsComponents {

    /**
     * The adventure component class used by PacketEvents.
     */
    public static final Class<?> COMPONENT_CLASS = findMethod(WrapperPlayServerActionBar.class, "getActionBarText").getReturnType();

    private static final Method AS_JSON = findMethod(AdventureSerializer.class, "asJson", COMPONENT_CLASS);
    private static final Method FROM_JSON = findMethod(AdventureSerializer.class, "fromJson", String.class);

    private PacketEventsComponents() {
    }

    public static String toJson(Object nativeComponent) {
        return (String) invoke(AS_JSON, AdventureSerializer.serializer(), nativeComponent);
    }

    public static Object fromJson(String json) {
        return invoke(FROM_JSON, AdventureSerializer.serializer(), json);
    }

    public static <T> Constructor<T> findConstructor(Class<T> owner, Class<?>... parameterTypes) {
        try {
            return owner.getConstructor(parameterTypes);
        } catch (NoSuchMethodException e) {
            throw unsupported(e);
        }
    }

    public static <T> T newInstance(Constructor<T> constructor, Object... args) {
        try {
            return constructor.newInstance(args);
        } catch (InvocationTargetException e) {
            throw new RuntimeException("PacketEvents failed to create " + constructor.getDeclaringClass().getName(), e.getCause());
        } catch (ReflectiveOperationException e) {
            throw unsupported(e);
        }
    }

    private static Method findMethod(Class<?> owner, String name, Class<?>... parameterTypes) {
        try {
            return owner.getMethod(name, parameterTypes);
        } catch (NoSuchMethodException e) {
            throw unsupported(e);
        }
    }

    private static Object invoke(Method method, Object target, Object... args) {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw new RuntimeException("PacketEvents failed to run " + method, e.getCause());
        } catch (IllegalAccessException e) {
            throw unsupported(e);
        }
    }

    private static IllegalStateException unsupported(ReflectiveOperationException e) {
        return new IllegalStateException("This version of PacketEvents is not supported by InteractiveChat", e);
    }

    /**
     * A component held by a PacketEvents object, reached through its getter and setter.
     */
    public static final class ComponentProperty<T> {

        private final Method getter;
        private final Method setter;

        public ComponentProperty(Class<T> owner, String name) {
            this.getter = findMethod(owner, "get" + name);
            this.setter = findMethod(owner, "set" + name, COMPONENT_CLASS);
        }

        /**
         * @return the component as PacketEvents holds it, or null if there is none
         */
        public Object getNative(T target) {
            Object value = invoke(getter, target);
            return value instanceof Optional ? ((Optional<?>) value).orElse(null) : value;
        }

        public void setNative(T target, Object nativeComponent) {
            invoke(setter, target, nativeComponent);
        }

        public Component get(T target) {
            Object nativeComponent = getNative(target);
            return nativeComponent == null ? null : InteractiveChatComponentSerializer.gson().deserialize(toJson(nativeComponent));
        }

        public void setJson(T target, String json) {
            setNative(target, fromJson(json));
        }

    }

}
