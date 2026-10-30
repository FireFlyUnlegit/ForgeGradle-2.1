/*
 * A Gradle plugin for the creation of Minecraft mods and MinecraftForge plugins.
 * Copyright (C) 2013 Minecraft Forge
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301
 * USA
 */
package net.minecraftforge.gradle.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.SortedMap;
import java.util.jar.JarInputStream;
import java.util.jar.JarOutputStream;

import com.google.common.io.ByteStreams;

/**
 * Reflective wrapper around {@code java.util.jar.Pack200}.
 * <p>
 * Pack200 was deprecated in Java 11 and removed in Java 14, but the binary patch files this plugin produces and
 * consumes are still Pack200 encoded and have to stay compatible with Java 8 runtimes. Accessing the API through
 * reflection keeps the project compiling on newer JDKs, while a Java 8 JVM still packs and unpacks exactly as before.
 */
public final class Pack200Util {
    private static final String PACK200_CLASS = "java.util.jar.Pack200";
    private static final String PACKER_CLASS = PACK200_CLASS + "$Packer";
    private static final String UNPACKER_CLASS = PACK200_CLASS + "$Unpacker";

    private Pack200Util() {
    }

    /**
     * @return true when the running JVM still ships the Pack200 API (Java 13 and older)
     */
    public static boolean isAvailable() {
        try {
            Class.forName(PACK200_CLASS);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /**
     * Packs the given jar stream into the given output stream, using the same properties the task used to set.
     */
    public static void pack(JarInputStream in, OutputStream out) throws IOException {
        Object packer = newInstance("newPacker", "Packer");
        try {
            Class<?> packerClass = Class.forName(PACKER_CLASS);

            @SuppressWarnings("unchecked")
            SortedMap<String, String> props = (SortedMap<String, String>) packerClass.getMethod("properties").invoke(packer);
            props.put(field(packerClass, "EFFORT"), "9");
            props.put(field(packerClass, "KEEP_FILE_ORDER"), field(packerClass, "TRUE"));
            props.put(field(packerClass, "UNKNOWN_ATTRIBUTE"), field(packerClass, "PASS"));

            // Pack200 is chatty on stderr, and the original code silenced it for the duration of the pack call
            PrintStream err = System.err;
            try {
                System.setErr(new PrintStream(ByteStreams.nullOutputStream()));
                packerClass.getMethod("pack", JarInputStream.class, OutputStream.class).invoke(packer, in, out);
            } finally {
                System.setErr(err);
            }
        } catch (InvocationTargetException e) {
            throw rethrow(e);
        } catch (ReflectiveOperationException e) {
            throw new IOException("Unable to invoke the Pack200 packer", e);
        }
    }

    /**
     * Unpacks the given Pack200 stream into the given jar stream.
     */
    public static void unpack(InputStream in, JarOutputStream out) throws IOException {
        Object unpacker = newInstance("newUnpacker", "Unpacker");
        try {
            Class<?> unpackerClass = Class.forName(UNPACKER_CLASS);
            unpackerClass.getMethod("unpack", InputStream.class, JarOutputStream.class).invoke(unpacker, in, out);
        } catch (InvocationTargetException e) {
            throw rethrow(e);
        } catch (ReflectiveOperationException e) {
            throw new IOException("Unable to invoke the Pack200 unpacker", e);
        }
    }

    private static Object newInstance(String factoryMethod, String typeName) throws IOException {
        Class<?> pack200;
        try {
            pack200 = Class.forName(PACK200_CLASS);
        } catch (ClassNotFoundException e) {
            throw new UnsupportedOperationException("Pack200 is not available on this JVM: java.util.jar.Pack200 was removed in Java 14. Run this task with a Java 8 JVM.", e);
        }

        try {
            return pack200.getMethod(factoryMethod).invoke(null);
        } catch (InvocationTargetException e) {
            throw rethrow(e);
        } catch (ReflectiveOperationException e) {
            throw new IOException("Unable to create the Pack200 " + typeName, e);
        }
    }

    private static String field(Class<?> type, String name) throws ReflectiveOperationException {
        return (String) type.getField(name).get(null);
    }

    private static IOException rethrow(InvocationTargetException e) throws IOException {
        Throwable cause = e.getCause();
        if (cause instanceof IOException) {
            return (IOException) cause;
        }
        if (cause instanceof RuntimeException) {
            throw (RuntimeException) cause;
        }
        if (cause instanceof Error) {
            throw (Error) cause;
        }
        return new IOException(cause);
    }
}
