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
import com.caoccao.javet.enums.V8ValueType;
import com.caoccao.javet.exceptions.JavetError;
import com.caoccao.javet.exceptions.JavetException;
import com.caoccao.javet.exceptions.JavetExecutionException;
import com.caoccao.javet.interop.V8Runtime;
import com.caoccao.javet.interop.V8Scope;
import com.caoccao.javet.utils.Float16;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.nio.ByteBuffer;
import java.util.Random;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TestV8ValueTypedArray extends BaseTestJavetRuntime {

    @Test
    public void testByte() throws JavetException {
        final int length = 16;
        final int size = 1;
        V8ValueType[] types = new V8ValueType[]{
                V8ValueType.Int8Array,
                V8ValueType.Uint8Array,
                V8ValueType.Uint8ClampedArray,
        };
        byte[] bytes = new byte[length];
        new Random().nextBytes(bytes);
        IntStream.range(0, length).forEach(i -> bytes[i] = (byte) (bytes[i] & 0x7F));
        for (final V8ValueType type : types) {
            try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                    "const a = new " + type.getName() + "(" + length + "); a;").execute()) {
                assertEquals(length, v8ValueTypedArray.getLength());
                assertEquals(size, v8ValueTypedArray.getSizeInBytes());
                assertEquals(length, v8ValueTypedArray.getByteLength());
                assertEquals(0, v8ValueTypedArray.getByteOffset());
                assertEquals(type, v8ValueTypedArray.getType());
                try (V8ValueArrayBuffer v8ValueArrayBuffer = v8ValueTypedArray.getBuffer()) {
                    v8ValueArrayBuffer.fromBytes(bytes);
                }
                for (int j = 0; j < length; j++) {
                    assertEquals(bytes[j], v8Runtime.getExecutor("a[" + j + "];").executeInteger());
                }
            }
            try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.createV8ValueTypedArray(type, length)) {
                assertEquals(length, v8ValueTypedArray.getLength());
                assertEquals(size, v8ValueTypedArray.getSizeInBytes());
                assertEquals(length, v8ValueTypedArray.getByteLength());
                assertEquals(0, v8ValueTypedArray.getByteOffset());
                assertEquals(type, v8ValueTypedArray.getType());
                try (V8ValueArrayBuffer v8ValueArrayBuffer = v8ValueTypedArray.getBuffer()) {
                    v8ValueArrayBuffer.fromBytes(bytes);
                }
                v8Runtime.getGlobalObject().set("b", v8ValueTypedArray);
                for (int j = 0; j < length; j++) {
                    assertEquals(bytes[j], v8Runtime.getExecutor("b[" + j + "];").executeInteger());
                }
            }
            resetContext();
        }
    }

    @Test
    public void testCopyContentsCreatesIndependentByteArrays() throws JavetException {
        try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                "const sourceBytes = new Uint8Array([0, 127, 128, 255]); sourceBytes;").execute()) {
            byte[] copiedBytes = v8ValueTypedArray.copyContents();
            assertArrayEquals(new byte[]{0, 127, -128, -1}, copiedBytes);
            copiedBytes[0] = 42;
            assertEquals(0, v8Runtime.getExecutor("sourceBytes[0]").executeInteger());
            v8Runtime.getExecutor("sourceBytes[1] = 10;").executeVoid();
            final int initialReferenceCount = v8Runtime.getReferenceCount();
            final byte[] expectedBytes = new byte[]{0, 10, -128, -1};
            for (int copyIndex = 0; copyIndex < 100; copyIndex++) {
                assertArrayEquals(expectedBytes, v8ValueTypedArray.copyContents());
            }
            assertArrayEquals(new byte[]{42, 127, -128, -1}, copiedBytes);
            assertEquals(initialReferenceCount, v8Runtime.getReferenceCount());
        }
    }

    @Test
    public void testCopyContentsForAllTypedArrays() throws JavetException {
        V8ValueType[] types = new V8ValueType[]{
                V8ValueType.Int8Array, V8ValueType.Uint8Array, V8ValueType.Uint8ClampedArray,
                V8ValueType.Int16Array, V8ValueType.Uint16Array, V8ValueType.Float16Array,
                V8ValueType.Int32Array, V8ValueType.Uint32Array, V8ValueType.Float32Array,
                V8ValueType.BigInt64Array, V8ValueType.BigUint64Array, V8ValueType.Float64Array,
        };
        // Use the same eight bytes for every view, independent of the platform's byte order.
        v8Runtime.getExecutor("const sourceBytes = new Uint8Array(24);\n" +
                "sourceBytes.set([1, 2, 3, 4, 5, 6, 7, 8], 8);").executeVoid();
        for (final V8ValueType type : types) {
            final String typeName = type.getName();
            try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                    "new " + typeName + "(sourceBytes.buffer, 8, 8 / " + typeName + ".BYTES_PER_ELEMENT)").execute()) {
                assertArrayEquals(new byte[]{1, 2, 3, 4, 5, 6, 7, 8}, v8ValueTypedArray.copyContents(), typeName);
            }
        }
    }

    @Test
    public void testCopyContentsForEmptyAndDetachedViews() throws JavetException {
        try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor("new Uint8Array(4).subarray(2, 2)").execute()) {
            assertArrayEquals(new byte[0], v8ValueTypedArray.copyContents());
        }
        try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                "const sourceBytes = new Uint8Array([1, 2]); sourceBytes;").execute()) {
            v8Runtime.getExecutor("sourceBytes.buffer.transfer();").executeVoid();
            assertArrayEquals(new byte[0], v8ValueTypedArray.copyContents());
        }
    }

    @Test
    public void testCopyContentsForPooledNodeBuffer() throws JavetException {
        if (isNode()) {
            try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                    "Buffer.from([1, 2, 3, 4, 5]).subarray(1, 4)").execute()) {
                assertArrayEquals(new byte[]{2, 3, 4}, v8ValueTypedArray.copyContents());
            }
        }
    }

    @Test
    public void testCopyContentsForResizableArrayBuffer() throws JavetException {
        try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                "const resizableArrayBuffer = new ArrayBuffer(8, { maxByteLength: 16 });\n" +
                "new Uint8Array(resizableArrayBuffer, 4, 2).fill(7);").execute()) {
            assertArrayEquals(new byte[]{7, 7}, v8ValueTypedArray.copyContents());
            v8Runtime.getExecutor("resizableArrayBuffer.resize(4);").executeVoid();
            assertArrayEquals(new byte[0], v8ValueTypedArray.copyContents());
            v8Runtime.getExecutor("resizableArrayBuffer.resize(8);").executeVoid();
            assertArrayEquals(new byte[]{0, 0}, v8ValueTypedArray.copyContents());
        }
    }

    @Test
    public void testCopyContentsForSharedArrayBuffer() throws JavetException {
        try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                "const sharedBytes = new Uint8Array(new SharedArrayBuffer(4));\n" +
                "sharedBytes.set([1, 2, 3, 4]); sharedBytes.subarray(1, 3);").execute()) {
            assertArrayEquals(new byte[]{2, 3}, v8ValueTypedArray.copyContents());
        }
    }

    @Test
    public void testCopyContentsForSubarray() throws JavetException {
        try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                "new Uint8Array([1, 2, 3, 4, 5]).subarray(1, 3)").execute()) {
            assertArrayEquals(new byte[]{2, 3}, v8ValueTypedArray.copyContents());
            assertArrayEquals(new byte[]{1, 2, 3, 4, 5}, v8ValueTypedArray.toBytes());
        }
    }

    @Test
    public void testCreateEmptyTypedArray() throws JavetException {
        try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.createV8ValueTypedArray(V8ValueType.Float64Array, 0)) {
            assertEquals(V8ValueType.Float64Array, v8ValueTypedArray.getType());
            assertEquals(0, v8ValueTypedArray.getLength());
            assertEquals(0, v8ValueTypedArray.getByteLength());
            assertArrayEquals(new byte[0], v8ValueTypedArray.copyContents());
        }
    }

    @Test
    public void testCreateTypedArrayForAllTypesOverExistingBuffers() throws JavetException {
        V8ValueType[] types = new V8ValueType[]{
                V8ValueType.Int8Array, V8ValueType.Uint8Array, V8ValueType.Uint8ClampedArray,
                V8ValueType.Int16Array, V8ValueType.Uint16Array, V8ValueType.Float16Array,
                V8ValueType.Int32Array, V8ValueType.Uint32Array, V8ValueType.Float32Array,
                V8ValueType.BigInt64Array, V8ValueType.BigUint64Array, V8ValueType.Float64Array,
        };
        for (String bufferType : new String[]{"ArrayBuffer", "SharedArrayBuffer"}) {
            try (V8ValueArrayBuffer buffer = v8Runtime.getExecutor("new " + bufferType + "(24)").execute()) {
                for (V8ValueType type : types) {
                    final int size = v8Runtime.getExecutor(type.getName() + ".BYTES_PER_ELEMENT").executeInteger();
                    try (V8ValueTypedArray whole = v8Runtime.createV8ValueTypedArray(type, buffer);
                         V8ValueTypedArray tail = v8Runtime.createV8ValueTypedArray(type, buffer, 8);
                         V8ValueTypedArray view = v8Runtime.createV8ValueTypedArray(type, buffer, 8, 8 / size);
                         V8ValueArrayBuffer backingBuffer = view.getBuffer()) {
                        assertTrue(buffer.strictEquals(backingBuffer));
                        assertEquals(type, whole.getType());
                        assertEquals(24 / size, whole.getLength());
                        assertEquals(0, whole.getByteOffset());
                        assertEquals(type, tail.getType());
                        assertEquals(16 / size, tail.getLength());
                        assertEquals(8, tail.getByteOffset());
                        assertEquals(type, view.getType());
                        assertEquals(8 / size, view.getLength());
                        assertEquals(8, view.getByteOffset());
                        assertEquals(8, view.getByteLength());
                    }
                }
            }
        }
    }

    @Test
    public void testCreateTypedArrayIgnoresGlobalConstructor() throws JavetException {
        v8Runtime.getExecutor("Object.defineProperty(globalThis, 'Int8Array', {\n" +
                "  get() { throw new Error('Unexpected access to the Int8Array constructor.'); }\n" +
                "});").executeVoid();
        final byte[] bytes = new byte[]{-128, -1, 0, 127};
        try (V8ValueTypedArray v8ValueTypedArray =
                     v8Runtime.createV8ValueTypedArray(V8ValueType.Int8Array, bytes.length)) {
            assertEquals(V8ValueType.Int8Array, v8ValueTypedArray.getType());
            assertArrayEquals(new byte[bytes.length], v8ValueTypedArray.copyContents());
        }
        try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.toV8Value(bytes)) {
            assertEquals(V8ValueType.Int8Array, v8ValueTypedArray.getType());
            assertArrayEquals(bytes, v8ValueTypedArray.copyContents());
        }
    }

    @Test
    public void testCreateTypedArrayInScope() throws JavetException {
        try (V8ValueArrayBuffer buffer = v8Runtime.createV8ValueArrayBuffer(8)) {
            final int referenceCount = v8Runtime.getReferenceCount();
            try (V8Scope scope = v8Runtime.getV8Scope()) {
                assertArrayEquals(new byte[8], scope.createV8ValueTypedArray(V8ValueType.Int32Array, 2).copyContents());
                assertEquals(2, scope.createV8ValueTypedArray(V8ValueType.Int32Array, buffer).getLength());
                assertEquals(0, scope.createV8ValueTypedArray(V8ValueType.Int32Array, buffer, 8).getLength());
                assertEquals(0, scope.createV8ValueTypedArray(V8ValueType.Int32Array, buffer, 8, 0).getLength());
            }
            assertEquals(referenceCount, v8Runtime.getReferenceCount());
            assertEquals(8, buffer.getByteLength());
        }
        try (V8ValueArrayBuffer buffer = v8Runtime.createV8ValueArrayBuffer(0);
             V8ValueTypedArray view = v8Runtime.createV8ValueTypedArray(V8ValueType.Float64Array, buffer)) {
            assertEquals(0, view.getLength());
        }
    }

    @Test
    public void testCreateTypedArraySharesExistingBuffer() throws JavetException {
        v8Runtime.getExecutor("Object.defineProperty(globalThis, 'Uint8Array', {\n" +
                "  get() { throw new Error('Unexpected constructor lookup'); }\n" +
                "});").executeVoid();
        for (String bufferType : new String[]{"ArrayBuffer", "SharedArrayBuffer"}) {
            try (V8ValueArrayBuffer buffer = v8Runtime.getExecutor("new " + bufferType + "(6)").execute()) {
                ByteBuffer bytes = buffer.getByteBuffer();
                bytes.put(3, (byte) 42);
                bytes.position(1);
                bytes.limit(2);
                try (V8ValueTypedArray view = v8Runtime.createV8ValueTypedArray(V8ValueType.Uint8Array, buffer, 3, 2)) {
                    assertEquals(1, bytes.position());
                    assertEquals(2, bytes.limit());
                    assertArrayEquals(new byte[]{42, 0}, view.copyContents());
                    assertTrue(view.set(1, 7));
                    bytes.clear();
                    assertEquals(7, bytes.get(4));
                    bytes.put(3, (byte) 11);
                    assertEquals(11, view.getInteger(0));
                }
            }
        }
    }

    @Test
    public void testCreateTypedArrayTracksBufferLength() throws JavetException {
        v8Runtime.getExecutor("Object.defineProperty(globalThis, 'Uint16Array', {\n" +
                "  get() { throw new Error('Unexpected constructor lookup'); }\n" +
                "});").executeVoid();
        for (String bufferType : new String[]{"ArrayBuffer", "SharedArrayBuffer"}) {
            try (V8ValueArrayBuffer buffer = v8Runtime.getExecutor(
                    "new " + bufferType + "(5, { maxByteLength: 12 })").execute();
                 V8ValueTypedArray whole = v8Runtime.createV8ValueTypedArray(V8ValueType.Uint16Array, buffer);
                 V8ValueTypedArray tail = v8Runtime.createV8ValueTypedArray(V8ValueType.Uint16Array, buffer, 2);
                 V8ValueTypedArray tracking = v8Runtime.createV8ValueTypedArray(V8ValueType.Uint16Array, buffer, 2, -2);
                 V8ValueTypedArray fixed = v8Runtime.createV8ValueTypedArray(V8ValueType.Uint16Array, buffer, 2, 1);
                 V8ValueTypedArray empty = v8Runtime.createV8ValueTypedArray(V8ValueType.Uint16Array, buffer, 2, 0)) {
                assertEquals(2, whole.getLength());
                assertEquals(1, tail.getLength());
                assertEquals(1, tracking.getLength());
                assertEquals(1, fixed.getLength());
                assertEquals(0, empty.getLength());
                JavetExecutionException exception = assertThrows(JavetExecutionException.class,
                        () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Uint16Array, buffer, 8, 1));
                assertEquals("RangeError: Invalid typed array length: 1",
                        exception.getScriptingError().getDetailedMessage());
                if (!buffer.isShared()) {
                    buffer.invokeVoid("resize", 1);
                    assertEquals(0, tail.getLength());
                    assertEquals(0, tracking.getLength());
                    assertEquals(0, fixed.getLength());
                }
                buffer.invokeVoid(buffer.isShared() ? "grow" : "resize", 10);
                assertEquals(5, whole.getLength());
                assertEquals(4, tail.getLength());
                assertEquals(4, tracking.getLength());
                assertEquals(1, fixed.getLength());
                assertEquals(0, empty.getLength());
                try (V8ValueTypedArray added =
                             v8Runtime.createV8ValueTypedArray(V8ValueType.Uint16Array, buffer, 8, 1)) {
                    assertTrue(added.set(0, 1234));
                    assertEquals(1234, tail.getInteger(3));
                }
            }
        }
    }

    @Test
    public void testCreateTypedArrayWithDetachedBuffer() throws JavetException {
        try (V8ValueArrayBuffer buffer = v8Runtime.createV8ValueArrayBuffer(4)) {
            buffer.invokeVoid("transfer");
            for (Executable create : new Executable[]{
                    () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Uint8Array, buffer),
                    () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Uint8Array, buffer, 0, 0)}) {
                JavetExecutionException exception = assertThrows(JavetExecutionException.class, create);
                assertEquals("TypeError: Cannot perform Construct on a detached ArrayBuffer",
                        exception.getScriptingError().getDetailedMessage());
            }
        }
    }

    @Test
    public void testCreateTypedArrayWithInvalidBuffer() throws JavetException {
        assertThrows(JavetExecutionException.class, () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Int8Array, null));
        assertThrows(NullPointerException.class,
                () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Int8Array, null, 1, 4));
        V8ValueArrayBuffer closedBuffer = v8Runtime.createV8ValueArrayBuffer(4);
        closedBuffer.close();
        assertEquals(JavetError.RuntimeAlreadyClosed, assertThrows(JavetException.class,
                () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Int8Array, closedBuffer)).getError());
        try (V8Runtime otherRuntime = v8Host.createV8Runtime();
             V8ValueArrayBuffer buffer = otherRuntime.createV8ValueArrayBuffer(4)) {
            assertThrows(IllegalArgumentException.class,
                    () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Int8Array, buffer, 0, 4));
        }
        try (V8ValueArrayBuffer buffer = v8Runtime.createV8ValueArrayBuffer(4)) {
            assertEquals(JavetError.NotSupported, assertThrows(JavetException.class,
                    () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Array, buffer)).getError());
        }
    }

    @Test
    public void testCreateTypedArrayWithInvalidBufferRange() throws JavetException {
        for (String bufferType : new String[]{"ArrayBuffer", "SharedArrayBuffer"}) {
            try (V8ValueArrayBuffer buffer = v8Runtime.getExecutor("new " + bufferType + "(9)").execute()) {
                for (Executable create : new Executable[]{
                        () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Int16Array, buffer),
                        () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Int8Array, buffer, -1),
                        () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Int8Array, buffer, 10),
                        () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Int32Array, buffer, 2, 1),
                        // The remaining five bytes cannot form a whole number of Int32 elements.
                        () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Int32Array, buffer, 4, -1),
                        () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Int32Array, buffer, 4, 2),
                        () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Uint8Array, buffer, Integer.MAX_VALUE, 0),
                        () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Float64Array, buffer, 0, Integer.MAX_VALUE)}) {
                    JavetExecutionException exception = assertThrows(JavetExecutionException.class, create);
                    assertTrue(exception.getScriptingError().getDetailedMessage().startsWith("RangeError:"));
                }
                try (V8ValueTypedArray view = v8Runtime.createV8ValueTypedArray(V8ValueType.Int32Array, buffer, 4, 1)) {
                    assertEquals(4, view.getByteLength());
                }
            }
        }
    }

    @Test
    public void testCreateTypedArrayWithInvalidLength() {
        for (final int length : new int[]{Integer.MIN_VALUE, -1, Integer.MAX_VALUE / Double.BYTES + 1}) {
            JavetExecutionException exception = assertThrows(
                    JavetExecutionException.class,
                    () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Float64Array, length));
            assertEquals("RangeError: Invalid typed array length: " + length,
                    exception.getScriptingError().getDetailedMessage());
        }
    }

    @Test
    public void testCreateTypedArrayWithNegativeLength() throws JavetException {
        for (String bufferType : new String[]{"ArrayBuffer", "SharedArrayBuffer"}) {
            try (V8ValueArrayBuffer buffer = v8Runtime.getExecutor("new " + bufferType + "(12)").execute()) {
                for (int length : new int[]{-1, -2, Integer.MIN_VALUE}) {
                    try (V8ValueTypedArray view =
                                 v8Runtime.createV8ValueTypedArray(V8ValueType.Int32Array, buffer, 4, length)) {
                        assertEquals(4, view.getByteOffset());
                        assertEquals(2, view.getLength());
                    }
                }
            }
        }
    }

    @Test
    public void testCreateTypedArrayWithUnsupportedType() {
        JavetException exception = assertThrows(
                JavetException.class,
                () -> v8Runtime.createV8ValueTypedArray(V8ValueType.Array, 4));
        assertEquals(JavetError.NotSupported, exception.getError());
    }

    @Test
    public void testDouble() throws JavetException {
        final int length = 16;
        final int size = 8;
        final V8ValueType type = V8ValueType.Float64Array;
        final int byteLength = length * size;
        final double[] doubles = new Random().doubles(length).toArray();
        try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                "const a = new " + type.getName() + "(" + length + "); a;").execute()) {
            assertEquals(length, v8ValueTypedArray.getLength());
            assertEquals(size, v8ValueTypedArray.getSizeInBytes());
            assertEquals(byteLength, v8ValueTypedArray.getByteLength());
            assertEquals(0, v8ValueTypedArray.getByteOffset());
            assertEquals(type, v8ValueTypedArray.getType());
            assertTrue(v8ValueTypedArray.fromDoubles(doubles));
            for (int i = 0; i < length; i++) {
                assertEquals(doubles[i], v8Runtime.getExecutor("a[" + i + "];").executeDouble(), 0.001D);
            }
        }
        try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.createV8ValueTypedArray(type, length)) {
            assertEquals(length, v8ValueTypedArray.getLength());
            assertEquals(size, v8ValueTypedArray.getSizeInBytes());
            assertEquals(byteLength, v8ValueTypedArray.getByteLength());
            assertEquals(0, v8ValueTypedArray.getByteOffset());
            assertEquals(type, v8ValueTypedArray.getType());
            assertTrue(v8ValueTypedArray.fromDoubles(doubles));
            v8Runtime.getGlobalObject().set("b", v8ValueTypedArray);
            for (int i = 0; i < length; i++) {
                assertEquals(doubles[i], v8Runtime.getExecutor("b[" + i + "];").executeDouble(), 0.001D);
            }
        }
    }

    @Test
    public void testFloat() throws JavetException {
        final int length = 16;
        final int size = 4;
        final V8ValueType type = V8ValueType.Float32Array;
        final int byteLength = length * size;
        final float[] floats = new float[length];
        Random random = new Random();
        IntStream.range(0, length).forEach(i -> floats[i] = random.nextFloat());
        try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                "const a = new " + type.getName() + "(" + length + "); a;").execute()) {
            assertEquals(length, v8ValueTypedArray.getLength());
            assertEquals(size, v8ValueTypedArray.getSizeInBytes());
            assertEquals(byteLength, v8ValueTypedArray.getByteLength());
            assertEquals(0, v8ValueTypedArray.getByteOffset());
            assertEquals(type, v8ValueTypedArray.getType());
            assertTrue(v8ValueTypedArray.fromFloats(floats));
            for (int i = 0; i < length; i++) {
                assertEquals(floats[i], v8Runtime.getExecutor("a[" + i + "];").executeDouble().floatValue(), 0.001F);
            }
        }
        try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.createV8ValueTypedArray(type, length)) {
            assertEquals(length, v8ValueTypedArray.getLength());
            assertEquals(size, v8ValueTypedArray.getSizeInBytes());
            assertEquals(byteLength, v8ValueTypedArray.getByteLength());
            assertEquals(0, v8ValueTypedArray.getByteOffset());
            assertEquals(type, v8ValueTypedArray.getType());
            assertTrue(v8ValueTypedArray.fromFloats(floats));
            v8Runtime.getGlobalObject().set("b", v8ValueTypedArray);
            for (int i = 0; i < length; i++) {
                assertEquals(floats[i], v8Runtime.getExecutor("b[" + i + "];").executeDouble().floatValue(), 0.001F);
            }
        }
    }

    @Test
    public void testFloat16Array() throws JavetException {
        final float[] floats = new float[]{0f, 1f, -1f, 12.345f, -12.345f};
        final short[] shorts = new short[floats.length + 2];
        final int size = 2;
        final int length = shorts.length;
        final int byteLength = length * size;
        final V8ValueType type = V8ValueType.Float16Array;
        for (int i = 0; i < length - 2; i++) {
            shorts[i] = Float16.toHalf(floats[i]);
        }
        shorts[length - 2] = Float16.MAX_VALUE;
        shorts[length - 1] = Float16.MIN_VALUE;
        try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                "const a = new " + type.getName() + "(" + length + "); a;").execute()) {
            assertEquals(length, v8ValueTypedArray.getLength());
            assertEquals(size, v8ValueTypedArray.getSizeInBytes());
            assertEquals(byteLength, v8ValueTypedArray.getByteLength());
            assertEquals(0, v8ValueTypedArray.getByteOffset());
            assertEquals(type, v8ValueTypedArray.getType());
            assertTrue(v8ValueTypedArray.fromShorts(shorts));
            for (int j = 0; j < length; j++) {
                assertEquals(
                        Float16.toFloat(shorts[j]),
                        v8Runtime.getExecutor("a[" + j + "];").executeDouble(),
                        0.001F);
            }
        }
        try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.createV8ValueTypedArray(type, length)) {
            assertEquals(length, v8ValueTypedArray.getLength());
            assertEquals(size, v8ValueTypedArray.getSizeInBytes());
            assertEquals(byteLength, v8ValueTypedArray.getByteLength());
            assertEquals(0, v8ValueTypedArray.getByteOffset());
            assertEquals(type, v8ValueTypedArray.getType());
            assertTrue(v8ValueTypedArray.fromShorts(shorts));
            v8Runtime.getGlobalObject().set("b", v8ValueTypedArray);
            for (int j = 0; j < length; j++) {
                assertEquals(
                        Float16.toFloat(shorts[j]),
                        v8Runtime.getExecutor("b[" + j + "];").executeDouble(),
                        0.001F);
            }
        }
        resetContext();
    }

    @Test
    public void testGetBufferForDetachedTypedArray() throws JavetException {
        try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                "const sourceBytes = new Uint8Array([1, 2]);\n" +
                "sourceBytes.buffer.transfer(); sourceBytes;").execute();
             V8ValueArrayBuffer v8ValueArrayBuffer = v8ValueTypedArray.getBuffer()) {
            assertEquals(V8ValueType.ArrayBuffer, v8ValueArrayBuffer.getType());
            assertEquals(0, v8ValueArrayBuffer.getByteBuffer().capacity());
        }
    }

    @Test
    public void testGetBufferForPooledNodeBuffer() throws JavetException {
        if (isNode()) {
            try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                    "const nodeBuffer = Buffer.from([1, 2, 3, 4]); nodeBuffer.subarray(1, 3);").execute();
                 V8ValueArrayBuffer v8ValueArrayBuffer = v8ValueTypedArray.getBuffer();
                 V8ValueArrayBuffer pooledArrayBuffer = v8Runtime.getExecutor("nodeBuffer.buffer").execute()) {
                assertTrue(v8ValueArrayBuffer.strictEquals(pooledArrayBuffer));
                assertEquals(2, v8ValueArrayBuffer.getByteBuffer().get(v8ValueTypedArray.getByteOffset()));
            }
        }
    }

    @Test
    public void testGetBufferIgnoresJavaScriptGetter() throws JavetException {
        try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                "const sourceBytes = new Uint8Array([1, 2, 3, 4]);\n" +
                "const subarray = sourceBytes.subarray(1, 3);\n" +
                "Object.defineProperty(subarray, 'buffer', {\n" +
                "  get() { throw new Error('Unexpected access to subarray.buffer.'); }\n" +
                "});").execute();
             V8ValueArrayBuffer v8ValueArrayBuffer = v8ValueTypedArray.getBuffer();
             V8ValueArrayBuffer sourceArrayBuffer = v8Runtime.getExecutor("sourceBytes.buffer").execute()) {
            assertTrue(v8ValueArrayBuffer.strictEquals(sourceArrayBuffer));
            assertArrayEquals(new byte[]{1, 2, 3, 4}, v8ValueArrayBuffer.toBytes());
            v8ValueArrayBuffer.getByteBuffer().put(1, (byte) 42);
            assertArrayEquals(new byte[]{42, 3}, v8ValueTypedArray.copyContents());
        }
    }

    @Test
    public void testInteger() throws JavetException {
        final int length = 16;
        final int size = 4;
        V8ValueType[] types = new V8ValueType[]{
                V8ValueType.Int32Array,
                V8ValueType.Uint32Array,
        };
        final int[] integers = new Random().ints(length).toArray();
        IntStream.range(0, length).forEach(i -> integers[i] = Math.abs(integers[i]));
        for (final V8ValueType type : types) {
            final int byteLength = length * size;
            try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                    "const a = new " + type.getName() + "(" + length + "); a;").execute()) {
                assertEquals(length, v8ValueTypedArray.getLength());
                assertEquals(size, v8ValueTypedArray.getSizeInBytes());
                assertEquals(byteLength, v8ValueTypedArray.getByteLength());
                assertEquals(0, v8ValueTypedArray.getByteOffset());
                assertEquals(type, v8ValueTypedArray.getType());
                assertTrue(v8ValueTypedArray.fromIntegers(integers));
                for (int j = 0; j < length; j++) {
                    assertEquals(integers[j], v8Runtime.getExecutor("a[" + j + "];").executeInteger());
                }
            }
            try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.createV8ValueTypedArray(type, length)) {
                assertEquals(length, v8ValueTypedArray.getLength());
                assertEquals(size, v8ValueTypedArray.getSizeInBytes());
                assertEquals(byteLength, v8ValueTypedArray.getByteLength());
                assertEquals(0, v8ValueTypedArray.getByteOffset());
                assertEquals(type, v8ValueTypedArray.getType());
                assertTrue(v8ValueTypedArray.fromIntegers(integers));
                v8Runtime.getGlobalObject().set("b", v8ValueTypedArray);
                for (int j = 0; j < length; j++) {
                    assertEquals(integers[j], v8Runtime.getExecutor("b[" + j + "];").executeInteger());
                }
            }
            resetContext();
        }
    }

    @Test
    public void testLong() throws JavetException {
        final int length = 16;
        final int size = 8;
        V8ValueType[] types = new V8ValueType[]{
                V8ValueType.BigInt64Array,
                V8ValueType.BigUint64Array,
        };
        final long[] longs = new Random().longs(length).toArray();
        IntStream.range(0, length).forEach(i -> longs[i] = Math.abs(longs[i]));
        for (final V8ValueType type : types) {
            final int byteLength = length * size;
            try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                    "const a = new " + type.getName() + "(" + length + "); a;").execute()) {
                assertEquals(length, v8ValueTypedArray.getLength());
                assertEquals(size, v8ValueTypedArray.getSizeInBytes());
                assertEquals(byteLength, v8ValueTypedArray.getByteLength());
                assertEquals(0, v8ValueTypedArray.getByteOffset());
                assertEquals(type, v8ValueTypedArray.getType());
                assertTrue(v8ValueTypedArray.fromLongs(longs));
                for (int j = 0; j < length; j++) {
                    assertEquals(longs[j], v8Runtime.getExecutor("a[" + j + "];").executeLong());
                }
            }
            try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.createV8ValueTypedArray(type, length)) {
                assertEquals(length, v8ValueTypedArray.getLength());
                assertEquals(size, v8ValueTypedArray.getSizeInBytes());
                assertEquals(byteLength, v8ValueTypedArray.getByteLength());
                assertEquals(0, v8ValueTypedArray.getByteOffset());
                assertEquals(type, v8ValueTypedArray.getType());
                assertTrue(v8ValueTypedArray.fromLongs(longs));
                v8Runtime.getGlobalObject().set("b", v8ValueTypedArray);
                for (int j = 0; j < length; j++) {
                    assertEquals(longs[j], v8Runtime.getExecutor("b[" + j + "];").executeLong());
                }
            }
            resetContext();
        }
    }

    @Test
    public void testShort() throws JavetException {
        final int length = 16;
        final int size = 2;
        V8ValueType[] types = new V8ValueType[]{
                V8ValueType.Int16Array,
                V8ValueType.Uint16Array,
                V8ValueType.Float16Array,
        };
        final short[] shorts = new short[length];
        Random random = new Random();
        IntStream.range(0, length).forEach(i -> shorts[i] = (short) (random.nextInt() & 0x7FFF));
        for (final V8ValueType type : types) {
            final int byteLength = length * size;
            try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.getExecutor(
                    "const a = new " + type.getName() + "(" + length + "); a;").execute()) {
                assertEquals(length, v8ValueTypedArray.getLength());
                assertEquals(size, v8ValueTypedArray.getSizeInBytes());
                assertEquals(byteLength, v8ValueTypedArray.getByteLength());
                assertEquals(0, v8ValueTypedArray.getByteOffset());
                assertEquals(type, v8ValueTypedArray.getType());
                assertTrue(v8ValueTypedArray.fromShorts(shorts));
                if (type != V8ValueType.Float16Array) {
                    for (int j = 0; j < length; j++) {
                        assertEquals(shorts[j], v8Runtime.getExecutor("a[" + j + "];").executeInteger());
                    }
                }
            }
            try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.createV8ValueTypedArray(type, length)) {
                assertEquals(length, v8ValueTypedArray.getLength());
                assertEquals(size, v8ValueTypedArray.getSizeInBytes());
                assertEquals(byteLength, v8ValueTypedArray.getByteLength());
                assertEquals(0, v8ValueTypedArray.getByteOffset());
                assertEquals(type, v8ValueTypedArray.getType());
                assertTrue(v8ValueTypedArray.fromShorts(shorts));
                v8Runtime.getGlobalObject().set("b", v8ValueTypedArray);
                if (type != V8ValueType.Float16Array) {
                    for (int j = 0; j < length; j++) {
                        assertEquals(shorts[j], v8Runtime.getExecutor("b[" + j + "];").executeInteger());
                    }
                }
            }
            resetContext();
        }
    }
}
