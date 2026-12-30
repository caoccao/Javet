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

package com.caoccao.javet.interop;

import com.caoccao.javet.annotations.CheckReturnValue;
import com.caoccao.javet.enums.V8ValueErrorType;
import com.caoccao.javet.enums.V8ValueType;
import com.caoccao.javet.exceptions.JavetException;
import com.caoccao.javet.interop.callback.JavetCallbackContext;
import com.caoccao.javet.values.V8Value;
import com.caoccao.javet.values.primitive.*;
import com.caoccao.javet.values.reference.*;

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.time.ZonedDateTime;

/**
 * The interface V8 creatable.
 *
 * @since 0.7.0
 */
public interface IV8Creatable {
    /**
     * Create a V8 synthetic module.
     *
     * @param moduleName     the module name
     * @param iV8ValueObject the V8 value object to be exported
     * @return the V8 module
     * @throws JavetException the javet exception
     * @since 3.0.1
     */
    @CheckReturnValue
    V8Module createV8Module(String moduleName, IV8ValueObject iV8ValueObject) throws JavetException;

    /**
     * Create V8 value array.
     *
     * @return the V8 value array
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @CheckReturnValue
    V8ValueArray createV8ValueArray() throws JavetException;

    /**
     * Create V8 value array buffer from a given length.
     *
     * @param length the length
     * @return the V8 value array buffer
     * @throws JavetException the javet exception
     * @since 0.7.2
     */
    @CheckReturnValue
    V8ValueArrayBuffer createV8ValueArrayBuffer(int length) throws JavetException;

    /**
     * Create V8 value array buffer from a native byte buffer.
     *
     * @param byteBuffer the byte buffer
     * @return the V8 value array buffer
     * @throws JavetException the javet exception
     * @since 1.1.1
     */
    @CheckReturnValue
    V8ValueArrayBuffer createV8ValueArrayBuffer(ByteBuffer byteBuffer) throws JavetException;

    /**
     * Create V8 value big integer.
     *
     * @param bigInteger the big integer
     * @return the V8 value big integer
     * @throws JavetException the javet exception
     * @since 1.1.5
     */
    V8ValueBigInteger createV8ValueBigInteger(BigInteger bigInteger) throws JavetException;

    /**
     * Create V8 value big integer.
     *
     * @param bigIntegerValue the big integer value
     * @return the V8 value big integer
     * @throws JavetException the javet exception
     * @since 1.1.5
     */
    V8ValueBigInteger createV8ValueBigInteger(String bigIntegerValue) throws JavetException;

    /**
     * Create V8 value boolean.
     *
     * @param booleanValue the boolean value
     * @return the V8 value boolean
     * @throws JavetException the javet exception
     * @since 0.7.4
     */
    V8ValueBoolean createV8ValueBoolean(boolean booleanValue) throws JavetException;

    /**
     * Create V8 value boolean object.
     *
     * @param booleanValue the boolean value
     * @return the V8 value boolean object
     * @throws JavetException the javet exception
     * @since 3.0.4
     */
    V8ValueBooleanObject createV8ValueBooleanObject(boolean booleanValue) throws JavetException;

    /**
     * Create a DataView over the entire ArrayBuffer or SharedArrayBuffer without
     * looking up the global DataView constructor. The view tracks changes in buffer length.
     *
     * @param v8ValueArrayBuffer the backing buffer from this runtime
     * @return the V8 value data view
     * @throws IllegalArgumentException if the buffer belongs to a different runtime
     * @throws JavetException           if the buffer is closed or detached
     * @since 0.7.2
     */
    @CheckReturnValue
    V8ValueDataView createV8ValueDataView(V8ValueArrayBuffer v8ValueArrayBuffer) throws JavetException;

    /**
     * Create V8 value double.
     *
     * @param doubleValue the double value
     * @return the V8 value double
     * @throws JavetException the javet exception
     * @since 0.8.5
     */
    V8ValueDouble createV8ValueDouble(double doubleValue) throws JavetException;

    /**
     * Create V8 value double object.
     *
     * @param doubleValue the double value
     * @return the V8 value double object
     * @throws JavetException the javet exception
     * @since 3.0.4
     */
    V8ValueDoubleObject createV8ValueDoubleObject(double doubleValue) throws JavetException;

    /**
     * Create V8 value error by type and message.
     *
     * @param v8ValueErrorType the V8 value error type
     * @param message          the message
     * @return the V8 value error
     * @throws JavetException the javet exception
     * @since 3.0.4
     */
    @CheckReturnValue
    V8ValueError createV8ValueError(V8ValueErrorType v8ValueErrorType, String message) throws JavetException;

    /**
     * Create V8 value function.
     *
     * @param javetCallbackContext the javet callback context
     * @return the V8 value function
     * @throws JavetException the javet exception
     * @since 0.7.1
     */
    @CheckReturnValue
    V8ValueFunction createV8ValueFunction(JavetCallbackContext javetCallbackContext) throws JavetException;

    /**
     * Create V8 value function.
     *
     * @param codeString the code string
     * @return the V8 value function
     * @throws JavetException the javet exception
     * @since 0.9.8
     */
    @CheckReturnValue
    V8ValueFunction createV8ValueFunction(String codeString) throws JavetException;

    /**
     * Create V8 value integer.
     *
     * @param integerValue the integer value
     * @return the V8 value integer
     * @throws JavetException the javet exception
     * @since 0.7.4
     */
    V8ValueInteger createV8ValueInteger(int integerValue) throws JavetException;

    /**
     * Create V8 value int object.
     *
     * @param intValue the int value
     * @return the V8 value integer object
     * @throws JavetException the javet exception
     * @since 3.0.4
     */
    V8ValueIntegerObject createV8ValueIntegerObject(int intValue) throws JavetException;

    /**
     * Create V8 value long.
     *
     * @param longValue the long value
     * @return the V8 value long
     * @throws JavetException the javet exception
     * @since 0.7.4
     */
    V8ValueLong createV8ValueLong(long longValue) throws JavetException;

    /**
     * Create V8 value long object.
     *
     * @param longValue the long value
     * @return the V8 value long object
     * @throws JavetException the javet exception
     * @since 3.0.4
     */
    V8ValueLongObject createV8ValueLongObject(long longValue) throws JavetException;

    /**
     * Create V8 value map.
     *
     * @return the V8 value map
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @CheckReturnValue
    V8ValueMap createV8ValueMap() throws JavetException;

    /**
     * Create V8 value null.
     *
     * @return the V8 value null
     * @since 0.7.2
     */
    V8ValueNull createV8ValueNull();

    /**
     * Create V8 value object.
     *
     * @return the V8 value object
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @CheckReturnValue
    V8ValueObject createV8ValueObject() throws JavetException;

    /**
     * Create V8 value promise.
     *
     * @return the V8 value promise
     * @throws JavetException the javet exception
     * @since 0.9.8
     */
    @CheckReturnValue
    V8ValuePromise createV8ValuePromise() throws JavetException;

    /**
     * Create V8 value proxy.
     *
     * @return the V8 value proxy
     * @throws JavetException the javet exception
     * @since 0.9.6
     */
    @CheckReturnValue
    default V8ValueProxy createV8ValueProxy() throws JavetException {
        return createV8ValueProxy(null);
    }

    /**
     * Create V8 value proxy.
     *
     * @param v8Value the V8 value
     * @return the V8 value proxy
     * @throws JavetException the javet exception
     * @since 0.9.6
     */
    @CheckReturnValue
    V8ValueProxy createV8ValueProxy(V8Value v8Value) throws JavetException;

    /**
     * Create V8 value set.
     *
     * @return the V8 value set
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @CheckReturnValue
    V8ValueSet createV8ValueSet() throws JavetException;

    /**
     * Create V8 value string.
     *
     * @param str the str
     * @return the V8 value string
     * @throws JavetException the javet exception
     * @since 0.8.5
     */
    V8ValueString createV8ValueString(String str) throws JavetException;

    /**
     * Create V8 value string object from string.
     *
     * @param str the str
     * @return the V8 value string object
     * @throws JavetException the javet exception
     * @since 3.0.4
     */
    V8ValueStringObject createV8ValueStringObject(String str) throws JavetException;

    /**
     * Create V8 value symbol.
     *
     * @param description the description
     * @return the V8 value symbol
     * @throws JavetException the javet exception
     * @since 0.9.11
     */
    @CheckReturnValue
    default V8ValueSymbol createV8ValueSymbol(String description) throws JavetException {
        return createV8ValueSymbol(description, false);
    }

    /**
     * Create V8 value symbol.
     *
     * @param description the description
     * @param global      the global
     * @return the V8 value symbol
     * @throws JavetException the javet exception
     * @since 0.9.11
     */
    @CheckReturnValue
    V8ValueSymbol createV8ValueSymbol(String description, boolean global) throws JavetException;

    /**
     * Create a zero-initialized typed array directly in V8 without calling
     * the JavaScript constructor on the global object. The byte length must
     * fit in a Java {@code int} so the buffer can be exposed as a {@link ByteBuffer}.
     *
     * @param type   the typed array type
     * @param length the number of elements, zero or greater
     * @return the V8 value typed array
     * @throws JavetException if the type is unsupported, the length is invalid or allocation fails
     * @since 0.8.4
     */
    @CheckReturnValue
    default V8ValueTypedArray createV8ValueTypedArray(V8ValueType type, int length) throws JavetException {
        return createV8ValueTypedArray(type, null, 0, length);
    }

    /**
     * Create a typed array over the entire ArrayBuffer or SharedArrayBuffer without copying.
     * The view tracks changes in buffer length.
     *
     * @param type               the typed array type
     * @param v8ValueArrayBuffer the backing buffer from this runtime
     * @return the typed array view
     * @throws IllegalArgumentException if the buffer belongs to a different runtime
     * @throws JavetException           if the type is unsupported, the buffer is null, closed or detached,
     *                                  or a fixed buffer's byte length is not a multiple of the element size
     * @since 6.0.6
     */
    @CheckReturnValue
    default V8ValueTypedArray createV8ValueTypedArray(V8ValueType type, V8ValueArrayBuffer v8ValueArrayBuffer)
            throws JavetException {
        return createV8ValueTypedArray(type, v8ValueArrayBuffer, 0);
    }

    /**
     * Create a typed array from the given byte offset to the end of an ArrayBuffer or
     * SharedArrayBuffer without copying. For resizable or growable buffers, the view
     * tracks the number of complete elements available from the offset.
     *
     * @param type               the typed array type
     * @param v8ValueArrayBuffer the backing buffer from this runtime
     * @param byteOffset         the starting byte offset, aligned to the element size
     * @return the typed array view
     * @throws IllegalArgumentException if the buffer belongs to a different runtime
     * @throws JavetException           if the type is unsupported, the buffer is closed or detached,
     *                                  the offset or remaining byte length is invalid, or the buffer
     *                                  is null at offset zero
     * @throws NullPointerException     if the buffer is null and the byte offset is nonzero
     * @since 6.0.6
     */
    @CheckReturnValue
    default V8ValueTypedArray createV8ValueTypedArray(
            V8ValueType type, V8ValueArrayBuffer v8ValueArrayBuffer, int byteOffset) throws JavetException {
        return createV8ValueTypedArray(type, v8ValueArrayBuffer, byteOffset, -1);
    }

    /**
     * Create a typed array over a new zero-initialized buffer or an existing
     * ArrayBuffer or SharedArrayBuffer. A fixed-length view must fit in the current buffer.
     *
     * @param type               the typed array type
     * @param v8ValueArrayBuffer the backing buffer from this runtime, or null to allocate a new buffer
     * @param byteOffset         the aligned byte offset, or zero for a new buffer
     * @param length             the number of elements, or any negative value to omit the length
     *                           for an existing buffer
     * @return the typed array view
     * @throws IllegalArgumentException if the buffer belongs to a different runtime
     * @throws JavetException           if the type is unsupported, the buffer is closed or detached,
     *                                  or the offset or length is invalid
     * @throws NullPointerException     if the buffer is null and the byte offset is nonzero
     * @since 6.0.6
     */
    @CheckReturnValue
    V8ValueTypedArray createV8ValueTypedArray(
            V8ValueType type, V8ValueArrayBuffer v8ValueArrayBuffer, int byteOffset, int length) throws JavetException;

    /**
     * Create V8 value undefined.
     *
     * @return the V8 value undefined
     * @since 0.7.2
     */
    V8ValueUndefined createV8ValueUndefined();

    /**
     * Create V8 value zoned date time.
     *
     * @param jsTimestamp the js timestamp
     * @return the V8 value zoned date time
     * @throws JavetException the javet exception
     * @since 0.8.5
     */
    V8ValueZonedDateTime createV8ValueZonedDateTime(long jsTimestamp) throws JavetException;

    /**
     * Create V8 value zoned date time.
     *
     * @param zonedDateTime the zoned date time
     * @return the V8 value zoned date time
     * @throws JavetException the javet exception
     * @since 0.8.5
     */
    V8ValueZonedDateTime createV8ValueZonedDateTime(ZonedDateTime zonedDateTime) throws JavetException;
}
