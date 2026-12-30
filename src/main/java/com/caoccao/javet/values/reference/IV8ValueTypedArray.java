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

import com.caoccao.javet.annotations.CheckReturnValue;
import com.caoccao.javet.exceptions.JavetException;

/**
 * Interface for V8 typed array values (e.g., Int8Array, Uint8Array, Float64Array).
 *
 * @since 0.7.2
 */
public interface IV8ValueTypedArray extends IV8ValueObject {
    /**
     * Copies the raw bytes covered by this typed array, starting at its byte offset.
     * Changes to the returned array do not affect the typed array.
     *
     * @return a new byte array, empty if the view is empty, detached or out of bounds
     * @throws JavetException if the view is too large for a Java byte array or the copy fails
     * @since 6.0.6
     */
    byte[] copyContents() throws JavetException;

    /**
     * Returns the entire backing buffer of this typed array directly from V8.
     * This bypasses the JavaScript {@code buffer} property, even for a subarray.
     *
     * @return the underlying {@link V8ValueArrayBuffer} or {@link V8ValueSharedArrayBuffer}
     * @throws JavetException if the buffer cannot be retrieved or is too large for a Java byte buffer
     * @since 0.7.2
     */
    @CheckReturnValue
    V8ValueArrayBuffer getBuffer() throws JavetException;

    /**
     * Returns the byte length of this typed array.
     *
     * @return the byte length
     * @throws JavetException the javet exception
     * @since 0.7.2
     */
    int getByteLength() throws JavetException;

    /**
     * Returns the byte offset of this typed array within its underlying buffer.
     *
     * @return the byte offset
     * @throws JavetException the javet exception
     * @since 0.7.2
     */
    int getByteOffset() throws JavetException;

    /**
     * Returns the number of elements in this typed array.
     *
     * @return the element count
     * @throws JavetException the javet exception
     * @since 0.7.2
     */
    int getLength() throws JavetException;

    /**
     * Returns the size in bytes of each element in this typed array.
     *
     * @return the element size in bytes
     * @since 0.7.2
     */
    int getSizeInBytes();

    /**
     * Returns whether this typed array is valid.
     *
     * @return {@code true} if this typed array is valid, {@code false} otherwise
     * @since 0.7.2
     */
    boolean isValid();
}
