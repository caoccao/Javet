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
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TestV8ValueDataView extends BaseTestJavetRuntime {

    @Test
    public void testCreateDataViewIgnoresGlobalConstructor() throws JavetException {
        v8Runtime.getExecutor("Object.defineProperty(globalThis, 'DataView', {\n" +
                "  get() { throw new Error('Unexpected access to the DataView constructor.'); }\n" +
                "});").executeVoid();
        for (String bufferType : new String[]{"ArrayBuffer", "SharedArrayBuffer"}) {
            try (V8ValueArrayBuffer buffer = v8Runtime.getExecutor("new " + bufferType + "(8)").execute();
                 V8ValueDataView dataView = v8Runtime.createV8ValueDataView(buffer);
                 V8ValueArrayBuffer backingBuffer = dataView.getBuffer()) {
                assertTrue(buffer.strictEquals(backingBuffer));
                assertEquals(0, dataView.getByteOffset());
                assertEquals(8, dataView.getByteLength());
                dataView.setInt8(7, (byte) 42);
                assertEquals(42, buffer.getByteBuffer().get(7));
            }
        }
    }

    @Test
    public void testCreateDataViewTracksBufferLength() throws JavetException {
        v8Runtime.getExecutor("globalThis.DataView = undefined;").executeVoid();
        try (V8ValueArrayBuffer buffer = v8Runtime.getExecutor(
                "new ArrayBuffer(4, { maxByteLength: 8 })").execute();
             V8ValueDataView dataView = v8Runtime.createV8ValueDataView(buffer)) {
            buffer.invokeVoid("resize", 2);
            assertEquals(2, dataView.getByteLength());
            buffer.invokeVoid("resize", 8);
            assertEquals(8, dataView.getByteLength());
        }
        try (V8ValueSharedArrayBuffer buffer = v8Runtime.getExecutor(
                "new SharedArrayBuffer(4, { maxByteLength: 8 })").execute();
             V8ValueDataView dataView = v8Runtime.createV8ValueDataView(buffer)) {
            buffer.invokeVoid("grow", 8);
            assertEquals(8, dataView.getByteLength());
            dataView.setInt8(7, (byte) 42);
            assertEquals(42, dataView.getInt8(7));
        }
    }

    @Test
    public void testCreateDataViewWithDetachedBuffer() throws JavetException {
        try (V8ValueArrayBuffer buffer = v8Runtime.createV8ValueArrayBuffer(4)) {
            buffer.invokeVoid("transfer");
            JavetExecutionException exception = assertThrows(JavetExecutionException.class,
                    () -> v8Runtime.createV8ValueDataView(buffer));
            assertEquals("TypeError: Cannot perform DataView constructor on a detached ArrayBuffer",
                    exception.getScriptingError().getDetailedMessage());
        }
    }

    @Test
    public void testCreateDataViewWithInvalidArguments() throws JavetException {
        assertThrows(NullPointerException.class, () -> v8Runtime.createV8ValueDataView(null));
        V8ValueArrayBuffer closedBuffer = v8Runtime.createV8ValueArrayBuffer(4);
        closedBuffer.close();
        assertEquals(JavetError.RuntimeAlreadyClosed, assertThrows(JavetException.class,
                () -> v8Runtime.createV8ValueDataView(closedBuffer)).getError());
        try (V8Runtime otherRuntime = v8Host.createV8Runtime();
             V8ValueArrayBuffer buffer = otherRuntime.createV8ValueArrayBuffer(4)) {
            assertThrows(IllegalArgumentException.class, () -> v8Runtime.createV8ValueDataView(buffer));
        }
    }

    @Test
    public void testCreateEmptyDataView() throws JavetException {
        try (V8Scope v8Scope = v8Runtime.getV8Scope()) {
            V8ValueDataView dataView = v8Scope.createV8ValueDataView(v8Scope.createV8ValueArrayBuffer(0));
            assertEquals(0, dataView.getByteLength());
            assertEquals(0, dataView.getByteOffset());
        }
    }

    @Test
    public void testFromV8() throws JavetException {
        final int byteLength = 16;
        try (V8ValueArrayBuffer v8ValueArrayBuffer = v8Runtime.getExecutor(
                "const a = new ArrayBuffer(" + byteLength + "); a;").execute()) {
            assertEquals("{}", v8ValueArrayBuffer.toJsonString());
            assertEquals("[object ArrayBuffer]", v8ValueArrayBuffer.toString());
            assertEquals(byteLength, v8ValueArrayBuffer.getByteLength());
            for (int i = 0; i < byteLength; i++) {
                v8ValueArrayBuffer.getByteBuffer().put(i, (byte) i);
            }
        }
        try (V8ValueDataView v8ValueDataView = v8Runtime.getExecutor(
                "const b = new DataView(a); b;").execute()) {
            assertEquals("{}", v8ValueDataView.toJsonString());
            assertEquals("[object DataView]", v8ValueDataView.toString());
            assertEquals(byteLength, v8ValueDataView.getByteLength());
            for (int i = 0; i < byteLength; i++) {
                assertEquals(i, v8ValueDataView.getInt8(i));
            }
        }
    }

    @Test
    public void testGetBufferIgnoresJavaScriptGetter() throws JavetException {
        try (V8ValueDataView v8ValueDataView = v8Runtime.getExecutor(
                "const dataView = new DataView(new SharedArrayBuffer(8), 3, 2);\n" +
                "Object.defineProperty(dataView, 'buffer', {\n" +
                "  get() { throw new Error('Unexpected access to dataView.buffer.'); }\n" +
                "});").execute();
             V8ValueArrayBuffer v8ValueArrayBuffer = v8ValueDataView.getBuffer()) {
            assertEquals(V8ValueType.SharedArrayBuffer, v8ValueArrayBuffer.getType());
            assertEquals(8, v8ValueArrayBuffer.getByteBuffer().capacity());
            v8ValueDataView.setInt8(0, (byte) 42);
            assertEquals(42, v8ValueArrayBuffer.getByteBuffer().get(3));
            v8ValueArrayBuffer.getByteBuffer().put(4, (byte) 7);
            assertEquals(7, v8ValueDataView.getInt8(1));
        }
    }

    @Test
    public void testToV8() throws JavetException {
        final int byteLength = 16;
        try (V8ValueArrayBuffer v8ValueArrayBuffer = v8Runtime.createV8ValueArrayBuffer(byteLength)) {
            try (V8ValueDataView v8ValueDataView = v8Runtime.createV8ValueDataView(v8ValueArrayBuffer)) {
                assertEquals("{}", v8ValueDataView.toJsonString());
                assertEquals("[object DataView]", v8ValueDataView.toString());
                assertEquals(byteLength, v8ValueDataView.getByteLength());
                for (int i = 0; i < byteLength; i++) {
                    v8ValueDataView.setInt8(i, (byte) i);
                }
            }
            byte[] bytes = new byte[byteLength];
            v8ValueArrayBuffer.getByteBuffer().get(bytes);
            for (int i = 0; i < byteLength; i++) {
                assertEquals(i, bytes[i]);
            }
        }
    }
}
