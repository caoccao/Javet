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

import com.caoccao.javet.enums.V8ValueType;
import com.caoccao.javet.exceptions.JavetException;
import com.caoccao.javet.interop.V8Runtime;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;

/**
 * The type V8 value ArrayBuffer, representing a JavaScript ArrayBuffer object.
 * <p>
 * The {@code from*()} and {@code to*()} methods copy the whole ArrayBuffer through the byte buffer
 * returned by {@link #getByteBuffer()} as is. They do no extra work on the position, the limit
 * or the byte order of the byte buffer. Managing the byte buffer is the caller's responsibility.
 * <ul>
 * <li>All of them start at the current position of the byte buffer. They expect the position to be 0
 * and the limit to be the capacity.</li>
 * <li>{@link #fromBytes(byte[])} and {@link #toBytes()} advance the position to the capacity.
 * Rewind the byte buffer before calling any {@code from*()} or {@code to*()} method again
 * on the same instance.</li>
 * <li>The other {@code from*()} and {@code to*()} methods don't advance the position,
 * but set the byte order of the byte buffer to {@link #getByteOrder()}.</li>
 * </ul>
 * <p>
 * E.g.:
 * <pre>
 * byte[] bytes = v8ValueArrayBuffer.toBytes();
 * // ...
 * v8ValueArrayBuffer.getByteBuffer().rewind();
 * v8ValueArrayBuffer.fromBytes(bytes);
 * </pre>
 */
public class V8ValueArrayBuffer extends V8ValueObject {
    /**
     * The constant BYTE_LENGTH_1 for 1-byte shift (short).
     */
    protected static final int BYTE_LENGTH_1 = 1;
    /**
     * The constant BYTE_LENGTH_2 for 2-byte shift (int/float).
     */
    protected static final int BYTE_LENGTH_2 = 2;
    /**
     * The constant BYTE_LENGTH_3 for 3-byte shift (long/double).
     */
    protected static final int BYTE_LENGTH_3 = 3;
    /**
     * The constant PROPERTY_BYTE_LENGTH.
     */
    protected static final String PROPERTY_BYTE_LENGTH = "byteLength";
    /**
     * The byte buffer backing this ArrayBuffer.
     */
    protected ByteBuffer byteBuffer;
    /**
     * The byte order used for multi-byte conversions.
     */
    protected ByteOrder byteOrder;

    V8ValueArrayBuffer(V8Runtime v8Runtime, long handle, ByteBuffer byteBuffer) throws JavetException {
        super(v8Runtime, handle);
        this.byteBuffer = byteBuffer;
        byteOrder = ByteOrder.nativeOrder();
    }

    /**
     * Copies up to {@code bytesToCopy} bytes directly from this buffer to the target.
     * Overlapping ranges are supported. The copy stops at the end of either buffer
     * and ignores the positions and limits of both Java byte buffers, leaving them unchanged.
     * <p>
     * In Node.js mode, both buffers must be ArrayBuffers or both must be SharedArrayBuffers.
     * Standalone V8 also supports copying between the two kinds.
     *
     * @param sourceStart              the starting byte offset in this buffer
     * @param bytesToCopy              the maximum number of bytes to copy
     * @param targetV8ValueArrayBuffer the target buffer in the same V8 runtime
     * @param targetStart              the starting byte offset in the target buffer
     * @return the number of bytes copied, or zero if either buffer is detached or the target is immutable
     * @throws IllegalArgumentException if an offset or the byte count is negative, or the runtimes differ
     * @throws JavetException           if either buffer is closed or the copy is not supported
     * @throws NullPointerException     if the target buffer is null
     * @since 6.0.6
     */
    public int copyArrayBufferBytes(
            int sourceStart, int bytesToCopy, V8ValueArrayBuffer targetV8ValueArrayBuffer, int targetStart)
            throws JavetException {
        return checkV8Runtime().getV8Internal().arrayBufferCopyBytes(
                this, sourceStart, bytesToCopy, Objects.requireNonNull(targetV8ValueArrayBuffer), targetStart);
    }

    /**
     * Copies the given byte array into this ArrayBuffer.
     * <p>
     * It advances the position of the byte buffer to the capacity.
     * Rewinding the byte buffer before the next copy is the caller's responsibility.
     *
     * @param bytes the byte array to copy from
     * @return true if the bytes were successfully copied, false otherwise
     */
    public boolean fromBytes(byte[] bytes) {
        if (bytes != null && bytes.length > 0 && bytes.length == byteBuffer.capacity()) {
            byteBuffer.put(bytes);
            return true;
        }
        return false;
    }

    /**
     * Copies the given double array into this ArrayBuffer.
     *
     * @param doubles the double array to copy from
     * @return true if the doubles were successfully copied, false otherwise
     */
    public boolean fromDoubles(double[] doubles) {
        if (doubles != null && doubles.length > 0 && doubles.length == byteBuffer.capacity() >> BYTE_LENGTH_3) {
            byteBuffer.order(byteOrder).asDoubleBuffer().put(doubles);
            return true;
        }
        return false;
    }

    /**
     * Copies the given float array into this ArrayBuffer.
     *
     * @param floats the float array to copy from
     * @return true if the floats were successfully copied, false otherwise
     */
    public boolean fromFloats(float[] floats) {
        if (floats != null && floats.length > 0 && floats.length == byteBuffer.capacity() >> BYTE_LENGTH_2) {
            byteBuffer.order(byteOrder).asFloatBuffer().put(floats);
            return true;
        }
        return false;
    }

    /**
     * Copies the given integer array into this ArrayBuffer.
     *
     * @param integers the integer array to copy from
     * @return true if the integers were successfully copied, false otherwise
     */
    public boolean fromIntegers(int[] integers) {
        if (integers != null && integers.length > 0 && integers.length == byteBuffer.capacity() >> BYTE_LENGTH_2) {
            byteBuffer.order(byteOrder).asIntBuffer().put(integers);
            return true;
        }
        return false;
    }

    /**
     * Copies the given long array into this ArrayBuffer.
     *
     * @param longs the long array to copy from
     * @return true if the longs were successfully copied, false otherwise
     */
    public boolean fromLongs(long[] longs) {
        if (longs != null && longs.length > 0 && longs.length == byteBuffer.capacity() >> BYTE_LENGTH_3) {
            byteBuffer.order(byteOrder).asLongBuffer().put(longs);
            return true;
        }
        return false;
    }

    /**
     * Copies the given short array into this ArrayBuffer.
     *
     * @param shorts the short array to copy from
     * @return true if the shorts were successfully copied, false otherwise
     */
    public boolean fromShorts(short[] shorts) {
        if (shorts != null && shorts.length > 0 && shorts.length == byteBuffer.capacity() >> BYTE_LENGTH_1) {
            byteBuffer.order(byteOrder).asShortBuffer().put(shorts);
            return true;
        }
        return false;
    }

    /**
     * Gets the underlying byte buffer. Its capacity is fixed when this wrapper is created.
     * After a resize, retrieve a fresh wrapper before accessing the bytes. After detachment,
     * the byte buffer and the methods that read or write it must no longer be used.
     *
     * @return the byte buffer
     */
    public ByteBuffer getByteBuffer() {
        return byteBuffer;
    }

    /**
     * Gets the current byte length directly from V8, including changes made by JavaScript.
     *
     * @return the byte length, or zero if detached
     * @throws JavetException if the buffer is closed or the length exceeds {@link Integer#MAX_VALUE}
     */
    public int getByteLength() throws JavetException {
        return checkV8Runtime().getV8Internal().arrayBufferGetByteLength(this);
    }

    /**
     * Gets the byte order used for multi-byte conversions.
     *
     * @return the byte order
     */
    public ByteOrder getByteOrder() {
        return byteOrder;
    }

    /**
     * Gets the maximum byte length of this buffer. For a fixed-length buffer,
     * this equals its current byte length.
     *
     * @return the maximum byte length, or zero if detached
     * @throws JavetException if the buffer is closed
     * @since 6.0.6
     */
    public long getMaxByteLength() throws JavetException {
        return checkV8Runtime().getV8Internal().arrayBufferGetMaxByteLength(this);
    }

    @Override
    public V8ValueType getType() {
        return V8ValueType.ArrayBuffer;
    }

    /**
     * Checks whether V8 marks this buffer as detachable. Use {@link #isDetached()}
     * to check whether detachment has already occurred.
     *
     * @return true if detachable, always false for shared or immutable buffers
     * @throws JavetException if the buffer is closed
     * @since 6.0.6
     */
    public boolean isDetachable() throws JavetException {
        return checkV8Runtime().getV8Internal().arrayBufferIsDetachable(this);
    }

    /**
     * Checks whether this buffer has been detached from its backing store.
     *
     * @return true if detached, always false for shared buffers
     * @throws JavetException if the buffer is closed
     * @since 6.0.6
     */
    public boolean isDetached() throws JavetException {
        return checkV8Runtime().getV8Internal().arrayBufferIsDetached(this);
    }

    /**
     * Checks whether the bytes of this buffer are immutable.
     *
     * @return true if immutable, always false for shared buffers
     * @throws JavetException if the buffer is closed
     * @since 6.0.6
     */
    public boolean isImmutable() throws JavetException {
        return checkV8Runtime().getV8Internal().arrayBufferIsImmutable(this);
    }

    /**
     * Checks whether this buffer was created as a resizable ArrayBuffer or a growable
     * SharedArrayBuffer. A resizable ArrayBuffer retains this flag after detachment.
     *
     * @return true if the buffer is resizable or growable
     * @throws JavetException if the buffer is closed
     * @since 6.0.6
     */
    public boolean isResizableByUserJavaScript() throws JavetException {
        return checkV8Runtime().getV8Internal().arrayBufferIsResizableByUserJavaScript(this);
    }

    /**
     * Checks whether this buffer is shared.
     *
     * @return true for a SharedArrayBuffer
     * @since 6.0.6
     */
    public boolean isShared() {
        return getType() == V8ValueType.SharedArrayBuffer;
    }

    /**
     * Sets the byte order used for multi-byte conversions.
     *
     * @param byteOrder the byte order
     */
    public void setByteOrder(ByteOrder byteOrder) {
        Objects.requireNonNull(byteOrder);
        this.byteOrder = byteOrder;
    }

    /**
     * Converts the ArrayBuffer contents to a byte array.
     * <p>
     * It advances the position of the byte buffer to the capacity.
     * Rewinding the byte buffer before the next copy is the caller's responsibility.
     *
     * @return the byte array
     */
    public byte[] toBytes() {
        byte[] bytes = new byte[byteBuffer.capacity()];
        byteBuffer.get(bytes);
        return bytes;
    }

    /**
     * Converts the ArrayBuffer contents to a double array.
     *
     * @return the double array
     */
    public double[] toDoubles() {
        double[] doubles = new double[byteBuffer.capacity() >> BYTE_LENGTH_3];
        byteBuffer.order(byteOrder).asDoubleBuffer().get(doubles);
        return doubles;
    }

    /**
     * Converts the ArrayBuffer contents to a float array.
     *
     * @return the float array
     */
    public float[] toFloats() {
        float[] floats = new float[byteBuffer.capacity() >> BYTE_LENGTH_2];
        byteBuffer.order(byteOrder).asFloatBuffer().get(floats);
        return floats;
    }

    /**
     * Converts the ArrayBuffer contents to an integer array.
     *
     * @return the integer array
     */
    public int[] toIntegers() {
        int[] integers = new int[byteBuffer.capacity() >> BYTE_LENGTH_2];
        byteBuffer.order(byteOrder).asIntBuffer().get(integers);
        return integers;
    }

    /**
     * Converts the ArrayBuffer contents to a long array.
     *
     * @return the long array
     */
    public long[] toLongs() {
        long[] longs = new long[byteBuffer.capacity() >> BYTE_LENGTH_3];
        byteBuffer.order(byteOrder).asLongBuffer().get(longs);
        return longs;
    }

    /**
     * Converts the ArrayBuffer contents to a short array.
     *
     * @return the short array
     */
    public short[] toShorts() {
        short[] shorts = new short[byteBuffer.capacity() >> BYTE_LENGTH_1];
        byteBuffer.order(byteOrder).asShortBuffer().get(shorts);
        return shorts;
    }
}
