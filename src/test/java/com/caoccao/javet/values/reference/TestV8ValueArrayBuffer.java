/*
 * Copyright (c) 2021-2027. caoccao.com Sam Cao
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.caoccao.javet.values.reference;

import com.caoccao.javet.BaseTestJavetRuntime;
import com.caoccao.javet.exceptions.JavetError;
import com.caoccao.javet.exceptions.JavetException;
import com.caoccao.javet.interop.V8Runtime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.nio.ByteBuffer;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

public class TestV8ValueArrayBuffer extends BaseTestJavetRuntime {

    @Test
    public void testByteBufferToV8() throws JavetException {
        final int byteLength = 16;
        byte[] bytes = new byte[byteLength];
        IntStream.range(0, byteLength).forEach(i -> bytes[i] = (byte) i);
        ByteBuffer byteBuffer = ByteBuffer.allocateDirect(byteLength);
        assertTrue(byteBuffer.isDirect());
        byteBuffer.put(bytes);
        try (V8ValueArrayBuffer v8ValueArrayBuffer = v8Runtime.createV8ValueArrayBuffer(byteBuffer)) {
            assertEquals("{}", v8ValueArrayBuffer.toJsonString());
            assertEquals("[object ArrayBuffer]", v8ValueArrayBuffer.toString());
            assertEquals(byteLength, v8ValueArrayBuffer.getByteLength());
            v8Runtime.getGlobalObject().set("a", v8ValueArrayBuffer);
            v8Runtime.getExecutor("const b = new Int8Array(a);").executeVoid();
            for (int i = 0; i < byteLength; i++) {
                assertEquals(i, v8Runtime.getExecutor("b[" + i + "];").executeInteger());
            }
        }
    }

    @Test
    public void testCopyArrayBufferBytes() throws JavetException {
        try (V8ValueArrayBuffer sourceV8ValueArrayBuffer = v8Runtime.createV8ValueArrayBuffer(5);
             V8ValueArrayBuffer targetV8ValueArrayBuffer = v8Runtime.createV8ValueArrayBuffer(6)) {
            assertTrue(sourceV8ValueArrayBuffer.fromBytes(new byte[]{1, 2, 3, 4, 5}));
            ByteBuffer targetByteBuffer = targetV8ValueArrayBuffer.getByteBuffer();
            targetByteBuffer.position(1);
            targetByteBuffer.limit(2);
            assertEquals(2, sourceV8ValueArrayBuffer.copyArrayBufferBytes(1, 2, targetV8ValueArrayBuffer, 3));
            assertEquals(5, sourceV8ValueArrayBuffer.getByteBuffer().position());
            assertEquals(1, targetByteBuffer.position());
            assertEquals(2, targetByteBuffer.limit());
            targetByteBuffer.clear();
            assertArrayEquals(new byte[]{0, 0, 0, 2, 3, 0}, targetV8ValueArrayBuffer.toBytes());
        }
    }

    @Test
    public void testCopyArrayBufferBytesClampsToBothBuffers() throws JavetException {
        try (V8ValueSharedArrayBuffer sourceV8ValueArrayBuffer =
                     v8Runtime.getExecutor("new SharedArrayBuffer(5)").execute();
             V8ValueSharedArrayBuffer targetV8ValueArrayBuffer =
                     v8Runtime.getExecutor("new SharedArrayBuffer(4)").execute()) {
            assertTrue(sourceV8ValueArrayBuffer.fromBytes(new byte[]{1, 2, 3, 4, 5}));
            assertEquals(2, sourceV8ValueArrayBuffer.copyArrayBufferBytes(
                    3, Integer.MAX_VALUE, targetV8ValueArrayBuffer, 0));
            assertEquals(2, sourceV8ValueArrayBuffer.copyArrayBufferBytes(
                    0, Integer.MAX_VALUE, targetV8ValueArrayBuffer, 2));
            assertEquals(0, sourceV8ValueArrayBuffer.copyArrayBufferBytes(0, 0, targetV8ValueArrayBuffer, 0));
            assertEquals(0, sourceV8ValueArrayBuffer.copyArrayBufferBytes(5, 1, targetV8ValueArrayBuffer, 0));
            assertEquals(0, sourceV8ValueArrayBuffer.copyArrayBufferBytes(
                    0, 1, targetV8ValueArrayBuffer, Integer.MAX_VALUE));
            assertArrayEquals(new byte[]{4, 5, 1, 2}, targetV8ValueArrayBuffer.toBytes());
        }
    }

    @Test
    public void testCopyArrayBufferBytesForMixedBuffers() throws JavetException {
        try (V8ValueArrayBuffer v8ValueArrayBuffer = v8Runtime.getExecutor(
                "new Uint8Array([1, 2, 3, 4]).buffer").execute();
             V8ValueSharedArrayBuffer v8ValueSharedArrayBuffer =
                     v8Runtime.getExecutor("new SharedArrayBuffer(4)").execute()) {
            if (isNode()) {
                assertEquals(JavetError.NotSupported, assertThrows(JavetException.class,
                        () -> v8ValueArrayBuffer.copyArrayBufferBytes(0, 4, v8ValueSharedArrayBuffer, 0)).getError());
                assertEquals(JavetError.NotSupported, assertThrows(JavetException.class,
                        () -> v8ValueSharedArrayBuffer.copyArrayBufferBytes(0, 4, v8ValueArrayBuffer, 0)).getError());
                assertArrayEquals(new byte[4], v8ValueSharedArrayBuffer.toBytes());
                assertArrayEquals(new byte[]{1, 2, 3, 4}, v8ValueArrayBuffer.toBytes());
            } else {
                assertEquals(3, v8ValueArrayBuffer.copyArrayBufferBytes(1, 3, v8ValueSharedArrayBuffer, 0));
                assertEquals(3, v8ValueSharedArrayBuffer.copyArrayBufferBytes(0, 3, v8ValueArrayBuffer, 0));
                assertArrayEquals(new byte[]{2, 3, 4, 0}, v8ValueSharedArrayBuffer.toBytes());
                assertArrayEquals(new byte[]{2, 3, 4, 4}, v8ValueArrayBuffer.toBytes());
            }
        }
    }

    @Test
    public void testCopyArrayBufferBytesForOverlappingRanges() throws JavetException {
        for (String bufferType : new String[]{"ArrayBuffer", "SharedArrayBuffer"}) {
            try (V8ValueArrayBuffer v8ValueArrayBuffer = v8Runtime.getExecutor("new " + bufferType + "(5)").execute()) {
                assertTrue(v8ValueArrayBuffer.fromBytes(new byte[]{1, 2, 3, 4, 5}));
                assertEquals(4, v8ValueArrayBuffer.copyArrayBufferBytes(0, 4, v8ValueArrayBuffer, 1));
                v8ValueArrayBuffer.getByteBuffer().rewind();
                assertArrayEquals(new byte[]{1, 1, 2, 3, 4}, v8ValueArrayBuffer.toBytes());
                assertEquals(4, v8ValueArrayBuffer.copyArrayBufferBytes(1, 4, v8ValueArrayBuffer, 0));
                v8ValueArrayBuffer.getByteBuffer().rewind();
                assertArrayEquals(new byte[]{1, 2, 3, 4, 4}, v8ValueArrayBuffer.toBytes());
            }
        }
    }

    @Test
    public void testCopyArrayBufferBytesForResizableAndDetachedBuffers() throws JavetException {
        try (V8ValueArrayBuffer sourceV8ValueArrayBuffer = v8Runtime.getExecutor(
                "const sourceBuffer = new ArrayBuffer(4, { maxByteLength: 8 });\n" +
                "new Uint8Array(sourceBuffer).set([1, 2, 3, 4]); sourceBuffer;").execute();
             V8ValueArrayBuffer targetV8ValueArrayBuffer = v8Runtime.createV8ValueArrayBuffer(4)) {
            v8Runtime.getExecutor("sourceBuffer.resize(2);").executeVoid();
            assertEquals(2, sourceV8ValueArrayBuffer.copyArrayBufferBytes(0, 4, targetV8ValueArrayBuffer, 0));
            v8Runtime.getExecutor("sourceBuffer.transfer();").executeVoid();
            assertEquals(0, sourceV8ValueArrayBuffer.copyArrayBufferBytes(0, 4, targetV8ValueArrayBuffer, 0));
            assertEquals(0, targetV8ValueArrayBuffer.copyArrayBufferBytes(0, 4, sourceV8ValueArrayBuffer, 0));
            assertArrayEquals(new byte[]{1, 2, 0, 0}, targetV8ValueArrayBuffer.toBytes());
        }
    }

    @Test
    public void testCopyArrayBufferBytesWithDifferentRuntimes() throws JavetException {
        try (V8Runtime targetV8Runtime = v8Host.createV8Runtime();
             V8ValueArrayBuffer sourceV8ValueArrayBuffer = v8Runtime.createV8ValueArrayBuffer(4);
             V8ValueArrayBuffer targetV8ValueArrayBuffer = targetV8Runtime.createV8ValueArrayBuffer(4)) {
            assertThrows(IllegalArgumentException.class,
                    () -> sourceV8ValueArrayBuffer.copyArrayBufferBytes(0, 4, targetV8ValueArrayBuffer, 0));
        }
    }

    @Test
    public void testCopyArrayBufferBytesWithInvalidArguments() throws JavetException {
        try (V8ValueArrayBuffer v8ValueArrayBuffer = v8Runtime.createV8ValueArrayBuffer(4)) {
            assertThrows(IllegalArgumentException.class,
                    () -> v8ValueArrayBuffer.copyArrayBufferBytes(-1, 1, v8ValueArrayBuffer, 0));
            assertThrows(IllegalArgumentException.class,
                    () -> v8ValueArrayBuffer.copyArrayBufferBytes(0, -1, v8ValueArrayBuffer, 0));
            assertThrows(IllegalArgumentException.class,
                    () -> v8ValueArrayBuffer.copyArrayBufferBytes(0, 1, v8ValueArrayBuffer, -1));
            assertThrows(NullPointerException.class, () -> v8ValueArrayBuffer.copyArrayBufferBytes(0, 1, null, 0));
            V8ValueArrayBuffer closedV8ValueArrayBuffer = v8Runtime.createV8ValueArrayBuffer(4);
            closedV8ValueArrayBuffer.close();
            assertEquals(JavetError.RuntimeAlreadyClosed, assertThrows(JavetException.class,
                    () -> v8ValueArrayBuffer.copyArrayBufferBytes(0, 1, closedV8ValueArrayBuffer, 0)).getError());
        }
    }

    @Test
    public void testLengthFromV8() throws JavetException {
        final int byteLength = 16;
        try (V8ValueArrayBuffer v8ValueArrayBuffer =
                     v8Runtime.getExecutor("const a = new ArrayBuffer(" + byteLength + "); a;").execute()) {
            assertEquals("{}", v8ValueArrayBuffer.toJsonString());
            assertEquals("[object ArrayBuffer]", v8ValueArrayBuffer.toString());
            assertEquals(byteLength, v8ValueArrayBuffer.getByteLength());
            for (int i = 0; i < byteLength; i++) {
                v8ValueArrayBuffer.getByteBuffer().put(i, (byte) i);
            }
            v8Runtime.getExecutor("const b = new Int8Array(a);").executeVoid();
            for (int i = 0; i < byteLength; i++) {
                assertEquals(i, v8Runtime.getExecutor("b[" + i + "];").executeInteger());
            }
        }
    }

    @Test
    public void testLengthToV8() throws JavetException {
        final int byteLength = 16;
        try (V8ValueArrayBuffer v8ValueArrayBuffer = v8Runtime.createV8ValueArrayBuffer(byteLength)) {
            assertEquals("{}", v8ValueArrayBuffer.toJsonString());
            assertEquals("[object ArrayBuffer]", v8ValueArrayBuffer.toString());
            assertEquals(byteLength, v8ValueArrayBuffer.getByteLength());
            for (int i = 0; i < byteLength; i++) {
                v8ValueArrayBuffer.getByteBuffer().put(i, (byte) i);
            }
            v8Runtime.getGlobalObject().set("a", v8ValueArrayBuffer);
            v8Runtime.getExecutor("const b = new Int8Array(a);").executeVoid();
            for (int i = 0; i < byteLength; i++) {
                assertEquals(i, v8Runtime.getExecutor("b[" + i + "];").executeInteger());
            }
        }
    }

    @Test
    public void testStateAfterClose() throws JavetException {
        V8ValueArrayBuffer buffer = v8Runtime.createV8ValueArrayBuffer(4);
        buffer.close();
        for (Executable query : new Executable[]{
                buffer::getByteLength, buffer::getMaxByteLength, buffer::isDetachable,
                buffer::isDetached, buffer::isImmutable, buffer::isResizableByUserJavaScript}) {
            assertEquals(JavetError.RuntimeAlreadyClosed, assertThrows(JavetException.class, query).getError());
        }
    }

    @Test
    public void testStateAfterResizeAndTransfer() throws JavetException {
        try (V8ValueArrayBuffer buffer = v8Runtime.getExecutor(
                "new ArrayBuffer(4, { maxByteLength: 8 })").execute()) {
            assertTrue(buffer.isDetachable());
            assertTrue(buffer.isResizableByUserJavaScript());
            assertEquals(4, buffer.getByteLength());
            assertEquals(8L, buffer.getMaxByteLength());
            buffer.invokeVoid("resize", 0);
            assertEquals(0, buffer.getByteLength());
            assertEquals(8L, buffer.getMaxByteLength());
            assertFalse(buffer.isDetached());
            buffer.invokeVoid("resize", 8);
            assertEquals(8, buffer.getByteLength());
            assertTrue(buffer.isResizableByUserJavaScript());
            buffer.invokeVoid("transfer");
            assertTrue(buffer.isDetached());
            assertTrue(buffer.isResizableByUserJavaScript());
            assertEquals(0, buffer.getByteLength());
            assertEquals(0L, buffer.getMaxByteLength());
        }
    }

    @Test
    public void testStateForFixedLengthBuffers() throws JavetException {
        try (V8ValueArrayBuffer buffer = v8Runtime.createV8ValueArrayBuffer(4);
             V8ValueSharedArrayBuffer sharedBuffer = v8Runtime.getExecutor("new SharedArrayBuffer(4)").execute()) {
            assertFalse(buffer.isShared());
            assertTrue(buffer.isDetachable());
            assertTrue(sharedBuffer.isShared());
            assertFalse(sharedBuffer.isDetachable());
            for (V8ValueArrayBuffer fixedBuffer : new V8ValueArrayBuffer[]{buffer, sharedBuffer}) {
                assertEquals(4, fixedBuffer.getByteLength());
                assertEquals(4L, fixedBuffer.getMaxByteLength());
                assertFalse(fixedBuffer.isDetached());
                assertFalse(fixedBuffer.isImmutable());
                assertFalse(fixedBuffer.isResizableByUserJavaScript());
            }
        }
    }

    @Test
    public void testStateForGrowableSharedArrayBuffer() throws JavetException {
        try (V8ValueSharedArrayBuffer buffer = v8Runtime.getExecutor(
                "new SharedArrayBuffer(4, { maxByteLength: 8 })").execute()) {
            assertTrue(buffer.isShared());
            assertFalse(buffer.isDetachable());
            assertFalse(buffer.isDetached());
            assertTrue(buffer.isResizableByUserJavaScript());
            assertEquals(4, buffer.getByteLength());
            assertEquals(8L, buffer.getMaxByteLength());
            buffer.invokeVoid("grow", 8);
            assertEquals(8, buffer.getByteLength());
            assertEquals(8L, buffer.getMaxByteLength());
            assertTrue(buffer.isResizableByUserJavaScript());
        }
    }

    @Test
    public void testStateForImmutableArrayBuffer() throws JavetException {
        assumeTrue(v8Runtime.getExecutor(
                "typeof ArrayBuffer.prototype.transferToImmutable === 'function'").executeBoolean());
        try (V8ValueArrayBuffer buffer = v8Runtime.getExecutor("new ArrayBuffer(4).transferToImmutable()").execute()) {
            assertTrue(buffer.isImmutable());
            assertFalse(buffer.isDetachable());
            assertFalse(buffer.isDetached());
            assertFalse(buffer.isResizableByUserJavaScript());
        }
    }

    @Test
    public void testStateForWebAssemblyMemory() throws JavetException {
        final int pageSize = 65536;
        try (V8ValueArrayBuffer buffer = v8Runtime.getExecutor(
                "new WebAssembly.Memory({ initial: 1 }).buffer").execute()) {
            assertFalse(buffer.isDetachable());
            assertFalse(buffer.isDetached());
        }
        try (V8ValueSharedArrayBuffer fixedBuffer = v8Runtime.getExecutor(
                "const memory = new WebAssembly.Memory({ initial: 1, maximum: 2, shared: true });\n" +
                "memory.buffer;").execute();
             V8ValueSharedArrayBuffer growableBuffer = v8Runtime.getExecutor("memory.toResizableBuffer()").execute()) {
            assertFalse(fixedBuffer.isResizableByUserJavaScript());
            assertTrue(growableBuffer.isResizableByUserJavaScript());
            v8Runtime.getExecutor("memory.grow(1)").executeVoid();
            assertEquals(pageSize, fixedBuffer.getByteLength());
            assertEquals(2 * pageSize, growableBuffer.getByteLength());
            assertEquals(2L * pageSize, growableBuffer.getMaxByteLength());
        }
    }

    @Test
    public void testStateIgnoresShadowedProperties() throws JavetException {
        for (String bufferType : new String[]{"ArrayBuffer", "SharedArrayBuffer"}) {
            try (V8ValueArrayBuffer buffer = v8Runtime.getExecutor(
                    "(() => {\n" +
                    "  const buffer = new " + bufferType + "(4, { maxByteLength: 8 });\n" +
                    "  const keys = ['byteLength', 'maxByteLength', 'detached', 'immutable', 'resizable', 'growable'];\n" +
                    "  for (const key of keys) {\n" +
                    "    Object.defineProperty(buffer, key, { get() { throw new Error(key); } });\n" +
                    "  }\n" +
                    "  return buffer;\n" +
                    "})()").execute()) {
                assertEquals(4, buffer.getByteLength());
                assertEquals(8L, buffer.getMaxByteLength());
                assertFalse(buffer.isDetached());
                assertFalse(buffer.isImmutable());
                assertTrue(buffer.isResizableByUserJavaScript());
            }
        }
    }
}
