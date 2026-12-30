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
import com.caoccao.javet.enums.*;
import com.caoccao.javet.exceptions.*;
import com.caoccao.javet.interfaces.IEnumBitset;
import com.caoccao.javet.interfaces.IJavetClosable;
import com.caoccao.javet.interfaces.IJavetLogger;
import com.caoccao.javet.interop.callback.*;
import com.caoccao.javet.interop.converters.IJavetConverter;
import com.caoccao.javet.interop.converters.JavetObjectConverter;
import com.caoccao.javet.interop.executors.IV8Executor;
import com.caoccao.javet.interop.executors.V8FileExecutor;
import com.caoccao.javet.interop.executors.V8PathExecutor;
import com.caoccao.javet.interop.executors.V8StringExecutor;
import com.caoccao.javet.interop.monitoring.V8HeapSpaceStatistics;
import com.caoccao.javet.interop.monitoring.V8HeapStatistics;
import com.caoccao.javet.interop.monitoring.V8SharedMemoryStatistics;
import com.caoccao.javet.interop.monitoring.V8StatisticsFuture;
import com.caoccao.javet.interop.options.RuntimeOptions;
import com.caoccao.javet.utils.*;
import com.caoccao.javet.values.IV8ValueNonProxyable;
import com.caoccao.javet.values.V8Value;
import com.caoccao.javet.values.primitive.*;
import com.caoccao.javet.values.reference.*;
import com.caoccao.javet.values.reference.builtin.V8ValueBuiltInSymbol;
import com.caoccao.javet.values.virtual.V8VirtualValue;

import java.io.File;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.time.ZonedDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.ReentrantLock;

import static com.caoccao.javet.exceptions.JavetError.PARAMETER_FEATURE;

/**
 * The representation of a V8 isolate (and V8 context).
 * <p>
 * Javet simplifies the V8 runtime model to 1 runtime - 1 isolate - 1 context,
 * though in V8 1 isolate can host multiple contexts.
 * <p>
 * V8 runtime exposes many useful methods and callbacks that allow low level
 * interaction with the V8 isolate or context.
 *
 * @since 0.7.0
 */
@SuppressWarnings("unchecked")
public class V8Runtime implements IJavetClosable, IV8Creatable, IV8Convertible {
    /**
     * The array buffers must belong to the same V8 runtime.
     *
     * @since 6.0.6
     */
    protected static final String ERROR_ARRAY_BUFFERS_MUST_BELONG_TO_THE_SAME_V8_RUNTIME =
            "Array buffers must belong to the same V8 runtime.";
    /**
     * The array buffer must belong to this V8 runtime.
     *
     * @since 6.0.6
     */
    protected static final String ERROR_ARRAY_BUFFER_MUST_BELONG_TO_THIS_V8_RUNTIME =
            "Array buffer must belong to this V8 runtime.";
    /**
     * The array buffer offsets and byte count must be non-negative.
     *
     * @since 6.0.6
     */
    protected static final String ERROR_ARRAY_BUFFER_OFFSETS_AND_BYTE_COUNT_MUST_BE_NON_NEGATIVE =
            "Array buffer offsets and byte count must be non-negative.";
    /**
     * The constant ERROR_BYTE_BUFFER_MUST_BE_DIRECT.
     *
     * @since 2.2.0
     */
    protected static final String ERROR_BYTE_BUFFER_MUST_BE_DIRECT = "Byte buffer must be direct.";
    /**
     * The constant ERROR_HANDLE_MUST_BE_VALID.
     *
     * @since 2.2.0
     */
    protected static final String ERROR_HANDLE_MUST_BE_VALID = "Handle must be valid.";
    /**
     * The property key must belong to this V8 runtime.
     *
     * @since 6.0.6
     */
    protected static final String ERROR_PROPERTY_KEY_MUST_BELONG_TO_THIS_V8_RUNTIME =
            "Property key must belong to this V8 runtime.";
    /**
     * The constant ERROR_SYMBOL_DESCRIPTION_CANNOT_BE_EMPTY.
     *
     * @since 2.2.0
     */
    protected static final String ERROR_SYMBOL_DESCRIPTION_CANNOT_BE_EMPTY = "Symbol description cannot be empty.";
    /**
     * The constant ERROR_THE_KEY_VALUE_PAIR_MUST_MATCH.
     *
     * @since 2.2.0
     */
    protected static final String ERROR_THE_KEY_VALUE_PAIR_MUST_MATCH = "The key value pair must match.";
    /**
     * The constant ERROR_THE_PROPERTY_NAME_MUST_BE_EITHER_STRING_OR_SYMBOL.
     *
     * @since 2.2.0
     */
    protected static final String ERROR_THE_PROPERTY_NAME_MUST_BE_EITHER_STRING_OR_SYMBOL =
            "The property name must be either string or symbol.";
    /**
     * The constant ERROR_VALUE_CANNOT_BE_A_V_8_CONTEXT.
     *
     * @since 3.0.4
     */
    protected static final String ERROR_VALUE_CANNOT_BE_A_V_8_CONTEXT = "Value cannot be a V8 context.";
    /**
     * The constant ERROR_VALUE_CANNOT_BE_A_V_8_MODULE.
     *
     * @since 3.0.4
     */
    protected static final String ERROR_VALUE_CANNOT_BE_A_V_8_MODULE = "Value cannot be a V8 module.";
    /**
     * The constant ERROR_VALUE_CANNOT_BE_A_V_8_SCRIPT.
     *
     * @since 3.0.4
     */
    protected static final String ERROR_VALUE_CANNOT_BE_A_V_8_SCRIPT = "Value cannot be a V8 script.";
    /**
     * The Default converter.
     *
     * @since 0.8.5
     */
    static final IJavetConverter DEFAULT_CONVERTER = new JavetObjectConverter();
    /**
     * The Invalid handle.
     *
     * @since 0.7.0
     */
    static final long INVALID_HANDLE = 0L;
    /**
     * The V8 value boolean false index.
     *
     * @since 0.7.4
     */
    static final int V8_VALUE_BOOLEAN_FALSE_INDEX = 0;
    /**
     * The V8 value boolean true index.
     *
     * @since 0.7.4
     */
    static final int V8_VALUE_BOOLEAN_TRUE_INDEX = 1;
    /**
     * The V8 value number lower bound.
     *
     * @since 0.7.4
     */
    static final int V8_VALUE_NUMBER_LOWER_BOUND = -128; // Inclusive
    /**
     * The V8 value number upper bound.
     *
     * @since 0.7.4
     */
    static final int V8_VALUE_NUMBER_UPPER_BOUND = 128; // Exclusive
    /**
     * The Callback context lock.
     *
     * @since 0.9.12
     */
    final Object callbackContextLock;
    /**
     * The Callback context map.
     * <p>
     * V8 may not make final callback when V8 context is being recycled.
     * That may result in memory leak.
     * Callback context map is designed for closing that memory leak issue.
     *
     * @since 0.8.3
     */
    final Map<Long, JavetCallbackContext> callbackContextMap;
    /**
     * The GC epilogue callbacks.
     *
     * @since 1.0.3
     */
    final List<IJavetGCCallback> gcEpilogueCallbacks;
    /**
     * The GC prologue callbacks.
     *
     * @since 1.0.3
     */
    final List<IJavetGCCallback> gcPrologueCallbacks;
    /**
     * The JS runtime type.
     *
     * @since 4.0.0
     */
    final JSRuntimeType jsRuntimeType;
    /**
     * The microtasks completed callbacks.
     *
     * @since 6.0.1
     */
    final List<IJavetMicrotasksCompletedCallback> microtasksCompletedCallbacks;
    /**
     * The Primitive flags is for passing the calling succession in JNI calls.
     * Its length is 1. True: success. False: failure.
     *
     * @since 2.2.0
     */
    final boolean[] primitiveFlags;
    /**
     * The Reference lock.
     *
     * @since 0.9.12
     */
    final Object referenceLock;
    /**
     * The Reference map.
     *
     * @since 0.7.0
     */
    final Map<Long, IV8ValueReference> referenceMap;
    /**
     * The Runtime options.
     *
     * @since 1.0.0
     */
    final RuntimeOptions<?> runtimeOptions;
    /**
     * The V8 host.
     *
     * @since 0.7.0
     */
    final V8Host v8Host;
    /**
     * The V8 inspector map. The key is the session ID.
     *
     * @since 6.0.4
     */
    final Map<Integer, V8Inspector> v8InspectorMap;
    /**
     * The V8 internal.
     *
     * @since 1.0.2
     */
    final V8Internal v8Internal;
    /**
     * The V8 module lock.
     *
     * @since 0.9.12
     */
    final Object v8ModuleLock;
    /**
     * The V8 module map.
     *
     * @since 0.9.12
     */
    final Map<String, IV8Module> v8ModuleMap;
    /**
     * The Cached V8 value booleans.
     *
     * @since 0.7.4
     */
    V8ValueBoolean[] cachedV8ValueBooleans;
    /**
     * The Cached V8 value integers.
     *
     * @since 0.7.4
     */
    V8ValueInteger[] cachedV8ValueIntegers;
    /**
     * The Cached V8 value longs.
     *
     * @since 0.7.4
     */
    V8ValueLong[] cachedV8ValueLongs;
    /**
     * The Cached V8 value null.
     *
     * @since 0.7.4
     */
    V8ValueNull cachedV8ValueNull;
    /**
     * The Cached V8 value undefined.
     *
     * @since 0.7.4
     */
    V8ValueUndefined cachedV8ValueUndefined;
    /**
     * The Close lock.
     * <p>
     * It is held while the native isolate is accessed by another thread, reset or closed.
     * It is a {@link ReentrantLock} so that the guard daemon can skip a runtime that is being reset or closed.
     *
     * @since 3.1.3
     */
    ReentrantLock closeLock;
    /**
     * The Converter.
     *
     * @since 0.7.0
     */
    IJavetConverter converter;
    /**
     * The GC scheduled.
     *
     * @since 0.8.3
     */
    boolean gcScheduled;
    /**
     * The Handle.
     *
     * @since 0.7.0
     */
    long handle;
    /**
     * The Logger.
     *
     * @since 0.7.0
     */
    IJavetLogger logger;
    /**
     * The Near heap limit callback.
     *
     * @since 4.1.6
     */
    IJavetNearHeapLimitCallback nearHeapLimitCallback;
    /**
     * The Pooled.
     *
     * @since 0.7.0
     */
    boolean pooled;
    /**
     * The Promise reject callback.
     *
     * @since 0.8.3
     */
    IJavetPromiseRejectCallback promiseRejectCallback;
    /**
     * The V8 module resolver.
     *
     * @since 0.9.3
     */
    IV8ModuleResolver v8ModuleResolver;
    /**
     * The V8 native.
     *
     * @since 0.7.0
     */
    IV8Native v8Native;

    /**
     * Instantiates a new V8 runtime.
     *
     * @param v8Host         the V8 host
     * @param handle         the handle
     * @param pooled         the pooled
     * @param v8Native       the V8 native
     * @param jsRuntimeType  the js runtime type
     * @param runtimeOptions the runtime options
     * @since 0.7.0
     */
    V8Runtime(
            V8Host v8Host,
            long handle,
            boolean pooled,
            IV8Native v8Native,
            JSRuntimeType jsRuntimeType,
            RuntimeOptions<?> runtimeOptions) {
        assert handle != INVALID_HANDLE : ERROR_HANDLE_MUST_BE_VALID;
        callbackContextLock = new Object();
        callbackContextMap = new HashMap<>();
        closeLock = new ReentrantLock();
        converter = DEFAULT_CONVERTER;
        gcEpilogueCallbacks = new CopyOnWriteArrayList<>();
        gcPrologueCallbacks = new CopyOnWriteArrayList<>();
        gcScheduled = false;
        this.runtimeOptions = Objects.requireNonNull(runtimeOptions);
        this.handle = handle;
        logger = new JavetDefaultLogger(getClass().getName());
        microtasksCompletedCallbacks = new CopyOnWriteArrayList<>();
        this.pooled = pooled;
        primitiveFlags = new boolean[1];
        promiseRejectCallback = new JavetPromiseRejectCallback(logger);
        referenceLock = new Object();
        referenceMap = new HashMap<>();
        this.v8Host = Objects.requireNonNull(v8Host);
        this.v8Native = Objects.requireNonNull(v8Native);
        this.jsRuntimeType = Objects.requireNonNull(jsRuntimeType);
        v8InspectorMap = new ConcurrentHashMap<>();
        v8ModuleLock = new Object();
        v8ModuleMap = new HashMap<>();
        v8ModuleResolver = null;
        v8Internal = new V8Internal(this);
        initializeV8ValueCache();
    }

    /**
     * Add GC epilogue callback.
     *
     * @param iJavetGCCallback the javet GC callback
     * @since 1.0.3
     */
    public void addGCEpilogueCallback(IJavetGCCallback iJavetGCCallback) {
        if (!isClosed()) {
            synchronized (gcEpilogueCallbacks) {
                boolean registered = !gcEpilogueCallbacks.isEmpty();
                gcEpilogueCallbacks.add(Objects.requireNonNull(iJavetGCCallback));
                if (!registered) {
                    v8Native.registerGCEpilogueCallback(handle);
                }
            }
        }
    }

    /**
     * Add GC prologue callback.
     *
     * @param iJavetGCCallback the javet GC callback
     * @since 1.0.3
     */
    public void addGCPrologueCallback(IJavetGCCallback iJavetGCCallback) {
        if (!isClosed()) {
            synchronized (gcPrologueCallbacks) {
                boolean registered = !gcPrologueCallbacks.isEmpty();
                gcPrologueCallbacks.add(Objects.requireNonNull(iJavetGCCallback));
                if (!registered) {
                    v8Native.registerGCPrologueCallback(handle);
                }
            }
        }
    }

    /**
     * Add microtasks completed callback.
     * <p>
     * Registering a callback makes V8 skip the fast path that bails out of an empty microtask
     * queue, so the callback is invoked on every checkpoint. Under
     * {@link V8MicrotasksPolicy#Auto} that is every call against this runtime that lowers the
     * JavaScript call depth to zero, hence the callback is supposed to be cheap.
     *
     * @param iJavetMicrotasksCompletedCallback the javet microtasks completed callback
     * @since 6.0.1
     */
    public void addMicrotasksCompletedCallback(
            IJavetMicrotasksCompletedCallback iJavetMicrotasksCompletedCallback) {
        if (!isClosed()) {
            synchronized (microtasksCompletedCallbacks) {
                boolean registered = !microtasksCompletedCallbacks.isEmpty();
                microtasksCompletedCallbacks.add(Objects.requireNonNull(iJavetMicrotasksCompletedCallback));
                if (!registered) {
                    v8Native.registerMicrotasksCompletedCallback(handle);
                }
            }
        }
    }

    /**
     * Add reference.
     *
     * @param iV8ValueReference the V8 value reference
     * @since 1.0.3
     */
    void addReference(IV8ValueReference iV8ValueReference) {
        synchronized (referenceLock) {
            referenceMap.put(iV8ValueReference.getHandle(), iV8ValueReference);
        }
    }

    /**
     * Add V8 module.
     * <p>
     * If another module with the same resource name is cached, it is replaced and force closed.
     *
     * @param iV8Module the V8 module
     * @throws JavetException the javet exception
     * @since 0.9.1
     */
    public void addV8Module(IV8Module iV8Module) throws JavetException {
        String resourceName = Objects.requireNonNull(iV8Module.getResourceName());
        if (StringUtils.isNotEmpty(resourceName)) {
            final IV8Module replacedV8Module;
            synchronized (v8ModuleLock) {
                replacedV8Module = v8ModuleMap.put(resourceName, iV8Module);
            }
            // Closing a module takes the reference lock, so it happens after the module lock is released.
            if (replacedV8Module != null && replacedV8Module != iV8Module) {
                replacedV8Module.close(true);
            }
        }
    }

    /**
     * Allow eval().
     * <p>
     * It applies to the current context only. {@link #resetContext()} and {@link #resetIsolate()}
     * create a new context with the default policy, so call it again after a reset if it is still needed.
     *
     * @param allow true : allow eval(), false : disallow eval()
     * @since 0.8.0
     */
    public void allowEval(boolean allow) {
        if (!isClosed()) {
            v8Native.allowCodeGenerationFromStrings(handle, allow);
        }
    }

    /**
     * Copies bytes between V8 array buffers.
     *
     * @param sourceV8ValueArrayBuffer the source array buffer
     * @param sourceStart              the starting byte offset in the source
     * @param bytesToCopy              the maximum number of bytes to copy
     * @param targetV8ValueArrayBuffer the target array buffer
     * @param targetStart              the starting byte offset in the target
     * @return the number of bytes copied
     * @throws JavetException if either buffer is closed or the copy is not supported
     * @since 6.0.6
     */
    int arrayBufferCopyBytes(
            V8ValueArrayBuffer sourceV8ValueArrayBuffer, int sourceStart, int bytesToCopy,
            V8ValueArrayBuffer targetV8ValueArrayBuffer, int targetStart) throws JavetException {
        if (sourceV8ValueArrayBuffer.checkV8Runtime() != this || targetV8ValueArrayBuffer.checkV8Runtime() != this) {
            throw new IllegalArgumentException(ERROR_ARRAY_BUFFERS_MUST_BELONG_TO_THE_SAME_V8_RUNTIME);
        }
        if (sourceStart < 0 || bytesToCopy < 0 || targetStart < 0) {
            throw new IllegalArgumentException(ERROR_ARRAY_BUFFER_OFFSETS_AND_BYTE_COUNT_MUST_BE_NON_NEGATIVE);
        }
        if (jsRuntimeType.isNode() && sourceV8ValueArrayBuffer.getType() != targetV8ValueArrayBuffer.getType()) {
            throw new JavetException(JavetError.NotSupported, SimpleMap.of(
                    PARAMETER_FEATURE, "Copying between ArrayBuffer and SharedArrayBuffer in Node.js mode"));
        }
        return v8Native.arrayBufferCopyBytes(
                handle, sourceV8ValueArrayBuffer.getHandle(), sourceStart, bytesToCopy,
                targetV8ValueArrayBuffer.getHandle(), targetStart);
    }

    /**
     * Gets the current byte length of an array buffer.
     *
     * @param v8ValueArrayBuffer the array buffer
     * @return the current byte length, or zero if detached
     * @throws JavetException if the length exceeds the Java integer range
     * @since 6.0.6
     */
    @SuppressWarnings("RedundantThrows")
    int arrayBufferGetByteLength(V8ValueArrayBuffer v8ValueArrayBuffer) throws JavetException {
        return v8Native.arrayBufferGetByteLength(handle, v8ValueArrayBuffer.getHandle());
    }

    /**
     * Gets the maximum byte length of an array buffer.
     *
     * @param v8ValueArrayBuffer the array buffer
     * @return the maximum byte length, or zero if detached
     * @since 6.0.6
     */
    long arrayBufferGetMaxByteLength(V8ValueArrayBuffer v8ValueArrayBuffer) {
        return v8Native.arrayBufferGetMaxByteLength(handle, v8ValueArrayBuffer.getHandle());
    }

    /**
     * Checks whether an array buffer is detachable.
     *
     * @param v8ValueArrayBuffer the array buffer
     * @return true if detachable
     * @since 6.0.6
     */
    boolean arrayBufferIsDetachable(V8ValueArrayBuffer v8ValueArrayBuffer) {
        return v8Native.arrayBufferIsDetachable(handle, v8ValueArrayBuffer.getHandle());
    }

    /**
     * Checks whether an array buffer has been detached.
     *
     * @param v8ValueArrayBuffer the array buffer
     * @return true if detached
     * @since 6.0.6
     */
    boolean arrayBufferIsDetached(V8ValueArrayBuffer v8ValueArrayBuffer) {
        return v8Native.arrayBufferIsDetached(handle, v8ValueArrayBuffer.getHandle());
    }

    /**
     * Checks whether the contents of an array buffer are immutable.
     *
     * @param v8ValueArrayBuffer the array buffer
     * @return true if immutable
     * @since 6.0.6
     */
    boolean arrayBufferIsImmutable(V8ValueArrayBuffer v8ValueArrayBuffer) {
        return v8Native.arrayBufferIsImmutable(handle, v8ValueArrayBuffer.getHandle());
    }

    /**
     * Checks whether an array buffer is resizable or growable by JavaScript.
     *
     * @param v8ValueArrayBuffer the array buffer
     * @return true if resizable or growable
     * @since 6.0.6
     */
    boolean arrayBufferIsResizableByUserJavaScript(V8ValueArrayBuffer v8ValueArrayBuffer) {
        return v8Native.arrayBufferIsResizableByUserJavaScript(handle, v8ValueArrayBuffer.getHandle());
    }

    /**
     * Gets the backing buffer of a typed array or DataView.
     *
     * @param iV8ValueObject the typed array or DataView
     * @return the underlying ArrayBuffer or SharedArrayBuffer
     * @throws JavetException if the buffer cannot be retrieved
     * @since 6.0.6
     */
    @CheckReturnValue
    @SuppressWarnings("RedundantThrows")
    V8ValueArrayBuffer arrayBufferViewGetBuffer(IV8ValueObject iV8ValueObject) throws JavetException {
        return (V8ValueArrayBuffer) v8Native.arrayBufferViewGetBuffer(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId());
    }

    /**
     * Gets length from an array.
     *
     * @param iV8ValueArray the V8 value array
     * @return the length
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("RedundantThrows")
    int arrayGetLength(IV8ValueArray iV8ValueArray) throws JavetException {
        return v8Native.arrayGetLength(handle, iV8ValueArray.getHandle(), iV8ValueArray.getType().getId());
    }

    /**
     * Gets length from a typed array.
     *
     * @param iV8ValueTypedArray the V8 value typed array
     * @return the length
     * @throws JavetException the javet exception
     * @since 0.8.4
     */
    @SuppressWarnings("RedundantThrows")
    int arrayGetLength(IV8ValueTypedArray iV8ValueTypedArray) throws JavetException {
        return v8Native.arrayGetLength(handle, iV8ValueTypedArray.getHandle(), iV8ValueTypedArray.getType().getId());
    }

    /**
     * Await tells the V8 runtime to pump the message loop in a non-blocking manner.
     *
     * @return true : there are more tasks, false : there are no more tasks
     * @since 0.8.0
     */
    public boolean await() {
        return await(V8AwaitMode.RunTillNoMoreTasks);
    }

    /**
     * Await tells the V8 runtime to pump the message loop in a non-blocking manner.
     * <p>
     * In the Node.js mode, the V8 await mode takes effect.
     * In the V8 mode, the V8 await mode takes no effect and the return is always false.
     * There is no event loop in the V8 mode, so the pending microtasks are drained instead,
     * the same way {@link #performMicrotaskCheckpoint()} does.
     *
     * @param v8AwaitMode the V8 await mode
     * @return true : there are more tasks, false : there are no more tasks
     * @since 2.0.4
     */
    public boolean await(V8AwaitMode v8AwaitMode) {
        if (!isClosed()) {
            return v8Native.await(handle, Objects.requireNonNull(v8AwaitMode).getId());
        }
        return false;
    }

    /**
     * Get the given range of items from the array.
     *
     * @param iV8ValueArray the V8 value array
     * @param v8Values      the V8 values
     * @param startIndex    the start index
     * @param endIndex      the end index
     * @return the actual item count
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    int batchArrayGet(
            IV8ValueArray iV8ValueArray, V8Value[] v8Values, int startIndex, int endIndex)
            throws JavetException {
        return v8Native.batchArrayGet(
                handle, iV8ValueArray.getHandle(), iV8ValueArray.getType().getId(),
                v8Values, startIndex, endIndex);
    }

    /**
     * Batch get a range of values by keys.
     *
     * @param iV8ValueObject the V8 value object
     * @param v8ValueKeys    the V8 value keys
     * @param v8ValueValues  the V8 value values
     * @param length         the length
     * @return the actual item count
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    int batchObjectGet(
            IV8ValueObject iV8ValueObject, V8Value[] v8ValueKeys, V8Value[] v8ValueValues, int length)
            throws JavetException {
        return v8Native.batchObjectGet(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                v8ValueKeys, V8ValueUtils.getV8ValueTypeIds(v8ValueKeys), v8ValueValues, length);
    }

    /**
     * From boolean object to boolean.
     *
     * @param v8ValueBooleanObject the V8 value boolean object
     * @return the V8 value boolean
     * @since 3.0.4
     */
    V8ValueBoolean booleanObjectValueOf(V8ValueBooleanObject v8ValueBooleanObject) {
        return (V8ValueBoolean) v8Native.booleanObjectValueOf(
                handle,
                Objects.requireNonNull(v8ValueBooleanObject).getHandle(),
                v8ValueBooleanObject.getType().getId());
    }

    /**
     * Resume execution capability in the given isolate, whose execution
     * was previously forcefully terminated using terminateExecution().
     *
     * @since 5.0.2
     */
    public void cancelTerminateExecution() {
        if (!isClosed()) {
            v8Native.cancelTerminateExecution(handle);
        }
    }

    /**
     * Set a reference to a strong reference.
     *
     * @param iV8ValueReference the V8 value reference
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("RedundantThrows")
    void clearWeak(IV8ValueReference iV8ValueReference) throws JavetException {
        v8Native.clearWeak(handle, iV8ValueReference.getHandle(), iV8ValueReference.getType().getId());
    }

    /**
     * Clone a V8 value.
     *
     * @param <T>               the type parameter
     * @param iV8ValueReference the V8 value reference
     * @param referenceCopy     the reference copy
     * @return the cloned V8 value
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    <T extends V8Value> T cloneV8Value(
            IV8ValueReference iV8ValueReference,
            boolean referenceCopy)
            throws JavetException {
        return (T) v8Native.cloneV8Value(
                handle, iV8ValueReference.getHandle(), iV8ValueReference.getType().getId(), referenceCopy);
    }

    @Override
    public void close() throws JavetException {
        close(!pooled);
    }

    /**
     * Close by a force close flag.
     *
     * @param forceClose the force close
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    public void close(boolean forceClose) throws JavetException {
        if (!isClosed() && forceClose) {
            removeAllReferences();
            removeV8Inspectors();
            closeLock.lock();
            try {
                v8Host.closeV8Runtime(this);
                handle = INVALID_HANDLE;
                v8Native = null;
            } finally {
                closeLock.unlock();
            }
        }
    }

    /**
     * Compile a V8 module and add that V8 module to the internal V8 module map.
     *
     * @param scriptString   the script string
     * @param cachedData     the cached data
     * @param v8ScriptOrigin the V8 script origin
     * @param resultRequired the result required
     * @return the compiled V8 module or null
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    @CheckReturnValue
    public V8Module compileV8Module(
            String scriptString, byte[] cachedData, V8ScriptOrigin v8ScriptOrigin, boolean resultRequired)
            throws JavetException {
        if (!isClosed()) {
            v8ScriptOrigin.setModule(true);
            if (StringUtils.isEmpty(v8ScriptOrigin.getResourceName())) {
                throw new JavetException(JavetError.ModuleNameEmpty);
            }
            Object result = v8Native.moduleCompile(
                    handle, scriptString, cachedData, resultRequired, v8ScriptOrigin.getResourceName(),
                    v8ScriptOrigin.getResourceLineOffset(), v8ScriptOrigin.getResourceColumnOffset(),
                    v8ScriptOrigin.getScriptId(), v8ScriptOrigin.isWasm(), v8ScriptOrigin.isModule());
            V8Module v8Module = null;
            if (resultRequired && result instanceof V8Module) {
                v8Module = (V8Module) result;
                addV8Module(v8Module);
            }
            return v8Module;
        }
        return null;
    }

    /**
     * Compile a V8 script.
     *
     * @param scriptString   the script string
     * @param cachedData     the cached data
     * @param v8ScriptOrigin the V8 script origin
     * @param resultRequired the result required
     * @return the V8 script
     * @throws JavetException the javet exception
     * @since 0.9.13
     */
    @CheckReturnValue
    @SuppressWarnings("RedundantThrows")
    public V8Script compileV8Script(
            String scriptString, byte[] cachedData, V8ScriptOrigin v8ScriptOrigin, boolean resultRequired)
            throws JavetException {
        if (!isClosed()) {
            v8ScriptOrigin.setModule(false);
            return (V8Script) v8Native.scriptCompile(
                    handle, scriptString, cachedData, resultRequired, v8ScriptOrigin.getResourceName(),
                    v8ScriptOrigin.getResourceLineOffset(), v8ScriptOrigin.getResourceColumnOffset(),
                    v8ScriptOrigin.getScriptId(), v8ScriptOrigin.isWasm(), v8ScriptOrigin.isModule());
        }
        return null;
    }

    /**
     * Compile V8 value function.
     *
     * @param scriptString      the script string
     * @param cachedData        the cached data
     * @param v8ScriptOrigin    the V8 script origin
     * @param arguments         the arguments
     * @param contextExtensions the context extensions
     * @return the V8 value function
     * @throws JavetException the javet exception
     * @since 2.0.3
     */
    @CheckReturnValue
    @SuppressWarnings("RedundantThrows")
    public V8ValueFunction compileV8ValueFunction(
            String scriptString, byte[] cachedData, V8ScriptOrigin v8ScriptOrigin,
            String[] arguments, V8ValueObject[] contextExtensions)
            throws JavetException {
        if (!isClosed()) {
            return (V8ValueFunction) v8Native.functionCompile(
                    handle, scriptString, cachedData, v8ScriptOrigin.getResourceName(),
                    v8ScriptOrigin.getResourceLineOffset(), v8ScriptOrigin.getResourceColumnOffset(),
                    v8ScriptOrigin.getScriptId(), v8ScriptOrigin.isWasm(),
                    arguments, contextExtensions, V8ValueUtils.getV8ValueTypeIds(contextExtensions));
        }
        return null;
    }

    /**
     * Contains a V8 module by resource name.
     *
     * @param resourceName the resource name
     * @return true : yes, false : no
     * @since 0.8.1
     */
    public boolean containsV8Module(String resourceName) {
        synchronized (v8ModuleLock) {
            return v8ModuleMap.containsKey(resourceName);
        }
    }

    /**
     * Gets element by index.
     *
     * @param <T>        the type parameter
     * @param iV8Context the V8 context
     * @param index      the index
     * @return the t
     * @throws JavetException the javet exception
     */
    @CheckReturnValue
    @SuppressWarnings("RedundantThrows")
    <T extends V8Value> T contextGet(IV8Context iV8Context, int index) throws JavetException {
        return (T) v8Native.contextGet(handle, iV8Context.getHandle(), iV8Context.getType().getId(), index);
    }

    /**
     * Gets the context element length.
     *
     * @param iV8Context the V8 context
     * @return the element length
     * @throws JavetException the javet exception
     * @since 2.0.1
     */
    @SuppressWarnings("RedundantThrows")
    int contextGetLength(IV8Context iV8Context) throws JavetException {
        return v8Native.contextGetLength(handle, iV8Context.getHandle(), iV8Context.getType().getId());
    }

    /**
     * Tests the given context type.
     *
     * @param iV8Context    the V8 context
     * @param contextTypeId the context type id
     * @return true : yes, false : no
     * @throws JavetException the javet exception
     */
    @SuppressWarnings("RedundantThrows")
    boolean contextIsContextType(IV8Context iV8Context, int contextTypeId) throws JavetException {
        return v8Native.contextIsContextType(
                handle, iV8Context.getHandle(), iV8Context.getType().getId(), contextTypeId);
    }

    /**
     * Sets the content element length.
     *
     * @param iV8Context the V8 context
     * @param length     the element length
     * @return true : success, false: failure
     * @throws JavetException the javet exception
     * @since 2.0.1
     */
    @SuppressWarnings("RedundantThrows")
    boolean contextSetLength(IV8Context iV8Context, int length) throws JavetException {
        return v8Native.contextSetLength(handle, iV8Context.getHandle(), iV8Context.getType().getId(), length);
    }

    /**
     * Create snapshot in byte array.
     * <p>
     * In V8 mode, the runtime remains usable after the snapshot is created.
     * In Node.js mode, the snapshot creation is a destructive operation that
     * consumes the environment and context. The runtime must be closed after
     * the snapshot is created and must not be used for further script execution.
     * <p>
     * In V8 mode, a snapshot can be created from a runtime that was itself
     * restored from a snapshot (chained snapshots). In Node.js mode, this is
     * not supported: a runtime restored from a snapshot cannot create a new snapshot.
     *
     * @return the byte array
     * @throws JavetException the javet exception
     * @see <a href="https://v8.dev/blog/custom-startup-snapshots">Custom startup snapshots</a>
     * @since 3.0.3
     */
    public byte[] createSnapshot() throws JavetException {
        if (!isClosed()) {
            if (!runtimeOptions.isCreateSnapshotEnabled()) {
                throw new JavetException(JavetError.RuntimeCreateSnapshotDisabled);
            }
            final int callbackContextCount = getCallbackContextCount();
            final int referenceCount = getReferenceCount();
            final int v8ModuleCount = getV8ModuleCount();
            if (callbackContextCount > 0 || referenceCount > 0 || v8ModuleCount > 0) {
                throw new JavetException(JavetError.RuntimeCreateSnapshotBlocked, SimpleMap.of(
                        JavetError.PARAMETER_CALLBACK_CONTEXT_COUNT, callbackContextCount,
                        JavetError.PARAMETER_REFERENCE_COUNT, referenceCount,
                        JavetError.PARAMETER_V8_MODULE_COUNT, v8ModuleCount));
            }
            return v8Native.snapshotCreate(handle);
        }
        return null;
    }

    /**
     * Creates a V8 inspector session.
     * <p>
     * Each call creates a new session with its own CDP channel. Multiple sessions
     * can coexist on the same runtime, allowing multiple DevTools clients to connect
     * simultaneously. Each session receives its own responses and notifications
     * independently.
     * <p>
     * The returned {@link V8Inspector} implements {@link IJavetClosable}. Call
     * {@link V8Inspector#close()} when the session is no longer needed. Sessions
     * are also closed automatically when the V8 runtime is closed or its isolate
     * is reset, so create new sessions after {@link #resetIsolate()}.
     *
     * @param name the session name
     * @return the V8 inspector, or null if the runtime is closed
     * @since 5.0.5
     */
    public V8Inspector createV8Inspector(String name) {
        return createV8Inspector(name, false);
    }

    /**
     * Creates a V8 inspector session, optionally waiting for a debugger to attach.
     * <p>
     * When {@code waitForDebugger} is {@code true}, the inspector session is
     * connected with {@code kWaitingForDebugger}. V8 will call the
     * {@link IV8InspectorListener#runIfWaitingForDebugger(int)} callback once
     * all sessions have sent {@code Runtime.runIfWaitingForDebugger}. Use
     * {@link V8Inspector#waitForDebugger()} to block execution until that signal.
     *
     * @param name            the session name
     * @param waitForDebugger whether the session should wait for the debugger
     * @return the V8 inspector, or null if the runtime is closed
     * @see #createV8Inspector(String)
     * @since 5.0.5
     */
    public V8Inspector createV8Inspector(String name, boolean waitForDebugger) {
        if (!isClosed()) {
            V8Inspector v8Inspector = new V8Inspector(this, name, v8Native, waitForDebugger);
            v8InspectorMap.put(v8Inspector.getSessionId(), v8Inspector);
            return v8Inspector;
        }
        return null;
    }

    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    @Override
    public V8Module createV8Module(String moduleName, IV8ValueObject iV8ValueObject) throws JavetException {
        if (!isClosed()) {
            if (StringUtils.isEmpty(moduleName)) {
                throw new JavetException(JavetError.ModuleNameEmpty);
            }
            Objects.requireNonNull(iV8ValueObject);
            V8Module v8Module = (V8Module) v8Native.moduleCreate(
                    handle, moduleName, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId());
            if (v8Module != null) {
                addV8Module(v8Module);
            }
            return v8Module;
        }
        return null;
    }

    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    @Override
    public V8ValueArray createV8ValueArray() throws JavetException {
        if (!isClosed()) {
            return (V8ValueArray) v8Native.arrayCreate(handle);
        }
        return null;
    }

    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    @Override
    public V8ValueArrayBuffer createV8ValueArrayBuffer(int length) throws JavetException {
        if (!isClosed()) {
            return (V8ValueArrayBuffer) v8Native.arrayBufferCreate(handle, length);
        }
        return null;
    }

    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    @Override
    public V8ValueArrayBuffer createV8ValueArrayBuffer(ByteBuffer byteBuffer) throws JavetException {
        if (!isClosed()) {
            Objects.requireNonNull(byteBuffer);
            if (!byteBuffer.isDirect()) {
                throw new IllegalArgumentException(ERROR_BYTE_BUFFER_MUST_BE_DIRECT);
            }
            return (V8ValueArrayBuffer) v8Native.arrayBufferCreate(handle, byteBuffer);
        }
        return null;
    }

    @Override
    public V8ValueBigInteger createV8ValueBigInteger(BigInteger bigInteger) throws JavetException {
        return new V8ValueBigInteger(this, bigInteger);
    }

    @Override
    public V8ValueBigInteger createV8ValueBigInteger(String bigIntegerValue) throws JavetException {
        return new V8ValueBigInteger(this, bigIntegerValue);
    }

    @Override
    @SuppressWarnings("RedundantThrows")
    public V8ValueBoolean createV8ValueBoolean(boolean booleanValue) throws JavetException {
        if (!isClosed()) {
            return cachedV8ValueBooleans[booleanValue ? V8_VALUE_BOOLEAN_TRUE_INDEX : V8_VALUE_BOOLEAN_FALSE_INDEX];
        }
        return null;
    }

    @Override
    public V8ValueBooleanObject createV8ValueBooleanObject(boolean booleanValue) throws JavetException {
        if (!isClosed()) {
            return (V8ValueBooleanObject) v8Native.booleanObjectCreate(handle, booleanValue);
        }
        return null;
    }

    @CheckReturnValue
    @Override
    public V8ValueDataView createV8ValueDataView(V8ValueArrayBuffer v8ValueArrayBuffer) throws JavetException {
        if (Objects.requireNonNull(v8ValueArrayBuffer).checkV8Runtime() != this) {
            throw new IllegalArgumentException(ERROR_ARRAY_BUFFER_MUST_BELONG_TO_THIS_V8_RUNTIME);
        }
        return (V8ValueDataView) v8Native.dataViewCreate(handle, v8ValueArrayBuffer.getHandle());
    }

    @Override
    public V8ValueDouble createV8ValueDouble(double doubleValue) throws JavetException {
        if (!isClosed()) {
            return new V8ValueDouble(this, doubleValue);
        }
        return null;
    }

    @Override
    public V8ValueDoubleObject createV8ValueDoubleObject(double doubleValue) throws JavetException {
        if (!isClosed()) {
            return (V8ValueDoubleObject) v8Native.doubleObjectCreate(handle, doubleValue);
        }
        return null;
    }

    @CheckReturnValue
    @Override
    public V8ValueError createV8ValueError(V8ValueErrorType v8ValueErrorType, String message) throws JavetException {
        if (!isClosed()) {
            return (V8ValueError) v8Native.errorCreate(
                    handle, Objects.requireNonNull(v8ValueErrorType).getId(), Objects.requireNonNull(message));
        }
        return null;
    }

    @CheckReturnValue
    @Override
    public V8ValueFunction createV8ValueFunction(JavetCallbackContext javetCallbackContext) throws JavetException {
        if (!isClosed()) {
            V8ValueFunction v8ValueFunction = (V8ValueFunction) v8Native.functionCreate(
                    handle, Objects.requireNonNull(javetCallbackContext));
            synchronized (callbackContextLock) {
                callbackContextMap.put(javetCallbackContext.getHandle(), javetCallbackContext);
            }
            return v8ValueFunction;
        }
        return null;
    }

    @CheckReturnValue
    @Override
    public V8ValueFunction createV8ValueFunction(String codeString) throws JavetException {
        return getExecutor(codeString).execute();
    }

    @Override
    public V8ValueInteger createV8ValueInteger(int integerValue) throws JavetException {
        if (!isClosed()) {
            if (integerValue >= V8_VALUE_NUMBER_LOWER_BOUND && integerValue < V8_VALUE_NUMBER_UPPER_BOUND) {
                return cachedV8ValueIntegers[integerValue - V8_VALUE_NUMBER_LOWER_BOUND];
            }
            return new V8ValueInteger(this, integerValue);
        }
        return null;
    }

    @Override
    public V8ValueIntegerObject createV8ValueIntegerObject(int intValue) throws JavetException {
        if (!isClosed()) {
            // V8 NumberObject is always mapped to double. An internal conversion is required.
            return ((V8ValueDoubleObject) v8Native.integerObjectCreate(handle, intValue)).toIntegerObject();
        }
        return null;
    }

    @Override
    public V8ValueLong createV8ValueLong(long longValue) throws JavetException {
        if (!isClosed()) {
            if (longValue >= V8_VALUE_NUMBER_LOWER_BOUND && longValue < V8_VALUE_NUMBER_UPPER_BOUND) {
                return cachedV8ValueLongs[(int) longValue - V8_VALUE_NUMBER_LOWER_BOUND];
            }
            return new V8ValueLong(this, longValue);
        }
        return null;
    }

    @Override
    public V8ValueLongObject createV8ValueLongObject(long longValue) throws JavetException {
        if (!isClosed()) {
            return (V8ValueLongObject) v8Native.longObjectCreate(handle, longValue);
        }
        return null;
    }

    @CheckReturnValue
    @SuppressWarnings("RedundantThrows")
    @Override
    public V8ValueMap createV8ValueMap() throws JavetException {
        if (!isClosed()) {
            return (V8ValueMap) v8Native.mapCreate(handle);
        }
        return null;
    }

    @Override
    public V8ValueNull createV8ValueNull() {
        if (!isClosed()) {
            return cachedV8ValueNull;
        }
        return null;
    }

    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    @Override
    public V8ValueObject createV8ValueObject() throws JavetException {
        if (!isClosed()) {
            return (V8ValueObject) v8Native.objectCreate(handle);
        }
        return null;
    }

    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    @Override
    public V8ValuePromise createV8ValuePromise() throws JavetException {
        if (!isClosed()) {
            return (V8ValuePromise) v8Native.promiseCreate(handle);
        }
        return null;
    }

    @CheckReturnValue
    @Override
    public V8ValueProxy createV8ValueProxy(V8Value v8Value) throws JavetException {
        if (!isClosed()) {
            if (v8Value instanceof IV8ValueNonProxyable) {
                throw new JavetException(
                        JavetError.NotSupported,
                        SimpleMap.of(PARAMETER_FEATURE, v8Value.toString()));
            }
            return (V8ValueProxy) v8Native.proxyCreate(handle, v8Value, V8ValueUtils.getV8ValueTypeId(v8Value));
        }
        return null;
    }

    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    @Override
    public V8ValueSet createV8ValueSet() throws JavetException {
        if (!isClosed()) {
            return (V8ValueSet) v8Native.setCreate(handle);
        }
        return null;
    }

    @Override
    public V8ValueString createV8ValueString(String str) throws JavetException {
        return new V8ValueString(this, str);
    }

    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    @Override
    public V8ValueStringObject createV8ValueStringObject(String str) throws JavetException {
        if (!isClosed()) {
            return (V8ValueStringObject) v8Native.stringObjectCreate(handle, str);
        }
        return null;
    }

    @Override
    @CheckReturnValue
    public V8ValueSymbol createV8ValueSymbol(String description, boolean global) throws JavetException {
        if (!isClosed()) {
            assert !StringUtils.isEmpty(description) : ERROR_SYMBOL_DESCRIPTION_CANNOT_BE_EMPTY;
            if (global) {
                try (V8ValueBuiltInSymbol v8ValueBuiltInSymbol = getGlobalObject().getBuiltInSymbol()) {
                    return v8ValueBuiltInSymbol._for(description);
                }
            } else {
                return (V8ValueSymbol) v8Native.symbolCreate(handle, description);
            }
        }
        return null;
    }

    @Override
    @CheckReturnValue
    public V8ValueTypedArray createV8ValueTypedArray(
            V8ValueType type, V8ValueArrayBuffer v8ValueArrayBuffer, int byteOffset, int length) throws JavetException {
        final long v8ValueArrayBufferHandle;
        if (v8ValueArrayBuffer == null && byteOffset == 0) {
            v8ValueArrayBufferHandle = INVALID_HANDLE;
        } else {
            if (Objects.requireNonNull(v8ValueArrayBuffer).checkV8Runtime() != this) {
                throw new IllegalArgumentException(ERROR_ARRAY_BUFFER_MUST_BELONG_TO_THIS_V8_RUNTIME);
            }
            v8ValueArrayBufferHandle = v8ValueArrayBuffer.getHandle();
        }
        switch (type) {
            case Int8Array:
            case Uint8Array:
            case Uint8ClampedArray:
            case Int16Array:
            case Uint16Array:
            case Int32Array:
            case Uint32Array:
            case Float16Array:
            case Float32Array:
            case Float64Array:
            case BigInt64Array:
            case BigUint64Array:
                if (isClosed()) {
                    return null;
                }
                V8ValueTypedArray v8ValueTypedArray = (V8ValueTypedArray) v8Native.typedArrayCreate(
                        handle, v8ValueArrayBufferHandle, type.getId(), byteOffset, length);
                if (v8ValueTypedArray == null) {
                    String message = V8ErrorTemplate.rangeErrorInvalidTypedArrayLength(length);
                    String detailedMessage = V8ValueErrorType.RangeError.getName() + ": " + message;
                    throw new JavetExecutionException(new JavetScriptingError(message, detailedMessage, null), null);
                }
                return v8ValueTypedArray;
            default:
                throw new JavetException(JavetError.NotSupported, SimpleMap.of(PARAMETER_FEATURE, type.getName()));
        }
    }

    @Override
    public V8ValueUndefined createV8ValueUndefined() {
        if (!isClosed()) {
            return cachedV8ValueUndefined;
        }
        return null;
    }

    @Override
    public V8ValueZonedDateTime createV8ValueZonedDateTime(long jsTimestamp) throws JavetException {
        return new V8ValueZonedDateTime(this, jsTimestamp);
    }

    @Override
    public V8ValueZonedDateTime createV8ValueZonedDateTime(ZonedDateTime zonedDateTime) throws JavetException {
        return new V8ValueZonedDateTime(this, zonedDateTime);
    }

    /**
     * From double object to either double or integer.
     *
     * @param v8ValueDoubleObject the V8 value double object
     * @return the V8 value number
     * @since 3.0.4
     */
    V8ValueNumber<?> doubleObjectValueOf(V8ValueDoubleObject v8ValueDoubleObject) {
        return (V8ValueNumber<?>) v8Native.doubleObjectValueOf(
                handle, Objects.requireNonNull(v8ValueDoubleObject).getHandle(), v8ValueDoubleObject.getType().getId());
    }

    /**
     * Equals tells whether 2 references are reference equal or not.
     *
     * @param iV8ValueReference1 the V8 value reference 1
     * @param iV8ValueReference2 the V8 value reference 2
     * @return true : yes, false : no
     * @throws JavetException the javet exception
     * @since 0.7.2
     */
    @SuppressWarnings("RedundantThrows")
    boolean equals(IV8ValueReference iV8ValueReference1, IV8ValueReference iV8ValueReference2)
            throws JavetException {
        return v8Native.equals(
                handle, iV8ValueReference1.getHandle(), iV8ValueReference1.getType().getId(),
                iV8ValueReference2.getHandle(), iV8ValueReference2.getType().getId());
    }

    /**
     * Execute a script or module.
     *
     * @param <T>            the type parameter
     * @param scriptString   the script string
     * @param cachedData     the cached data
     * @param v8ScriptOrigin the V8 script origin
     * @param resultRequired the result required
     * @return the result
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @CheckReturnValue
    public <T extends V8Value> T execute(
            String scriptString, byte[] cachedData, V8ScriptOrigin v8ScriptOrigin, boolean resultRequired)
            throws JavetException {
        if (!isClosed()) {
            if (v8ScriptOrigin.isModule()) {
                return (T) v8Native.moduleExecute(
                        handle, scriptString, cachedData, resultRequired, v8ScriptOrigin.getResourceName(),
                        v8ScriptOrigin.getResourceLineOffset(), v8ScriptOrigin.getResourceColumnOffset(),
                        v8ScriptOrigin.getScriptId(), v8ScriptOrigin.isWasm());
            } else {
                return (T) v8Native.scriptExecute(
                        handle, scriptString, cachedData, resultRequired, v8ScriptOrigin.getResourceName(),
                        v8ScriptOrigin.getResourceLineOffset(), v8ScriptOrigin.getResourceColumnOffset(),
                        v8ScriptOrigin.getScriptId(), v8ScriptOrigin.isWasm());
            }
        }
        return null;
    }

    /**
     * Call a function.
     * <p>
     * It is similar to JavaScript built-in functions apply() or call().
     *
     * @param <T>            the type parameter
     * @param iV8ValueObject the V8 value object
     * @param receiver       the receiver
     * @param returnResult   the return result
     * @param v8Values       the V8 values
     * @return the result
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    <T extends V8Value> T functionCall(
            IV8ValueObject iV8ValueObject, V8Value receiver, boolean returnResult,
            V8Value... v8Values)
            throws JavetException {
        return (T) v8Native.functionCall(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                receiver, V8ValueUtils.getV8ValueTypeId(receiver), returnResult,
                v8Values, V8ValueUtils.getV8ValueTypeIds(v8Values));
    }

    /**
     * Call a function as a constructor.
     *
     * @param <T>            the type parameter
     * @param iV8ValueObject the V8 value object
     * @param v8Values       the V8 values
     * @return the result
     * @throws JavetException the javet exception
     * @since 0.7.2
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    <T extends V8Value> T functionCallAsConstructor(
            IV8ValueObject iV8ValueObject, V8Value... v8Values) throws JavetException {
        return (T) v8Native.functionCallAsConstructor(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                v8Values, V8ValueUtils.getV8ValueTypeIds(v8Values));
    }

    /**
     * Can discard compiled byte code of a function.
     *
     * @param iV8ValueFunction the V8 value function
     * @return true : yes, false : no
     * @since 2.0.1
     */
    boolean functionCanDiscardCompiled(IV8ValueFunction iV8ValueFunction) {
        return v8Native.functionCanDiscardCompiled(
                handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId());
    }

    /**
     * Copies the scope info from source function to target function.
     *
     * @param targetIV8ValueFunction the target V8 value function
     * @param sourceIV8ValueFunction the source V8 value function
     * @return true : copied, false : not copied
     * @throws JavetException the javet exception
     * @since 2.0.1
     */
    @SuppressWarnings("RedundantThrows")
    boolean functionCopyScopeInfoFrom(
            IV8ValueFunction targetIV8ValueFunction,
            IV8ValueFunction sourceIV8ValueFunction) throws JavetException {
        return v8Native.functionCopyScopeInfoFrom(handle,
                targetIV8ValueFunction.getHandle(), targetIV8ValueFunction.getType().getId(),
                sourceIV8ValueFunction.getHandle(), sourceIV8ValueFunction.getType().getId());
    }

    /**
     * Discard compiled byte code of a function.
     *
     * @param iV8ValueFunction the V8 value function
     * @return true : discarded, false : not discarded
     * @since 2.0.1
     */
    boolean functionDiscardCompiled(IV8ValueFunction iV8ValueFunction) {
        return v8Native.functionDiscardCompiled(
                handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId());
    }

    /**
     * Gets arguments from a function.
     *
     * @param iV8ValueFunction the V8 value function
     * @return the arguments
     * @throws JavetException the javet exception
     * @since 2.0.3
     */
    @SuppressWarnings("RedundantThrows")
    String[] functionGetArguments(IV8ValueFunction iV8ValueFunction) throws JavetException {
        return v8Native.functionGetArguments(
                handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId());
    }

    /**
     * Get cached data from a function.
     *
     * @param iV8ValueFunction the V8 value function
     * @return the cached data
     * @throws JavetException the javet exception
     * @since 2.0.3
     */
    @SuppressWarnings("RedundantThrows")
    byte[] functionGetCachedData(IV8ValueFunction iV8ValueFunction) throws JavetException {
        return v8Native.functionGetCachedData(
                handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId());
    }

    /**
     * Gets the V8 context.
     *
     * @param iV8ValueFunction the V8 value function
     * @return the V8 context
     * @throws JavetException the javet exception
     * @since 2.0.1
     */
    @CheckReturnValue
    @SuppressWarnings("RedundantThrows")
    V8Context functionGetContext(IV8ValueFunction iV8ValueFunction) throws JavetException {
        return (V8Context) v8Native.functionGetContext(
                handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId());
    }

    /**
     * Gets internal properties from a function.
     * <p>
     * This is experimental only.
     *
     * @param iV8ValueFunction the V8 value function
     * @return the internal properties
     * @throws JavetException the javet exception
     * @since 0.8.8
     */
    @CheckReturnValue
    @SuppressWarnings("RedundantThrows")
    IV8ValueArray functionGetInternalProperties(IV8ValueFunction iV8ValueFunction) throws JavetException {
        return (V8ValueArray) v8Native.functionGetInternalProperties(
                handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId());
    }

    /**
     * Gets the JS function type from a function.
     *
     * @param iV8ValueFunction the V8 value function
     * @return the JS function type
     * @since 0.8.8
     */
    JSFunctionType functionGetJSFunctionType(IV8ValueFunction iV8ValueFunction) {
        return JSFunctionType.parse(v8Native.functionGetJSFunctionType(
                handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId()));
    }

    /**
     * Gets js scope type.
     *
     * @param iV8ValueFunction the V8 value function
     * @return the js scope type
     * @since 0.8.8
     */
    JSScopeType functionGetJSScopeType(IV8ValueFunction iV8ValueFunction) {
        return JSScopeType.parse(
                v8Native.functionGetJSScopeType(
                        handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId()));
    }

    /**
     * Gets scope infos from a V8 value function.
     *
     * @param iV8ValueFunction the V8 value function
     * @param options          the options
     * @return the V8 value array
     * @throws JavetException the javet exception
     */
    @SuppressWarnings("RedundantThrows")
    IV8ValueArray functionGetScopeInfos(
            IV8ValueFunction iV8ValueFunction,
            IV8ValueFunction.GetScopeInfosOptions options)
            throws JavetException {
        return (IV8ValueArray) v8Native.functionGetScopeInfos(
                handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId(),
                options.isIncludeGlobalVariables(), options.isIncludeScopeTypeGlobal());
    }

    /**
     * Gets the script metadata of a V8 function.
     *
     * @param iV8ValueFunction the V8 value function
     * @return the script metadata, or null if unavailable
     * @throws JavetException if a V8 error occurs
     * @since 6.0.6
     */
    @SuppressWarnings("RedundantThrows")
    IV8ValueFunction.ScriptMetadata functionGetScriptMetadata(IV8ValueFunction iV8ValueFunction) throws JavetException {
        return (IV8ValueFunction.ScriptMetadata) v8Native.functionGetScriptMetadata(
                handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId());
    }

    /**
     * Gets script source from a function.
     *
     * @param iV8ValueFunction the V8 value function
     * @return the script source
     * @throws JavetException the javet exception
     * @since 2.0.1
     */
    @SuppressWarnings("RedundantThrows")
    IV8ValueFunction.ScriptSource functionGetScriptSource(IV8ValueFunction iV8ValueFunction) throws JavetException {
        return (IV8ValueFunction.ScriptSource) v8Native.functionGetScriptSource(
                handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId());
    }

    /**
     * Gets source code from a function.
     *
     * @param iV8ValueFunction the V8 value function
     * @return the source code
     * @throws JavetException the javet exception
     * @since 0.8.8
     */
    @SuppressWarnings("RedundantThrows")
    String functionGetSourceCode(IV8ValueFunction iV8ValueFunction) throws JavetException {
        return v8Native.functionGetSourceCode(handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId());
    }

    /**
     * Is the function compiled.
     *
     * @param iV8ValueFunction the V8 value function
     * @return true : yes, false : no
     * @since 2.0.1
     */
    boolean functionIsCompiled(IV8ValueFunction iV8ValueFunction) {
        return v8Native.functionIsCompiled(
                handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId());
    }

    /**
     * Is the function wrapped.
     *
     * @param iV8ValueFunction the V8 value function
     * @return true : yes, false : no
     * @since 2.0.3
     */
    boolean functionIsWrapped(IV8ValueFunction iV8ValueFunction) {
        return v8Native.functionIsWrapped(
                handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId());
    }

    /**
     * Sets the V8 context.
     *
     * @param iV8ValueFunction the V8 value function
     * @param v8Context        the V8 context
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.0.1
     */
    @SuppressWarnings("RedundantThrows")
    boolean functionSetContext(
            IV8ValueFunction iV8ValueFunction, V8Context v8Context) throws JavetException {
        return v8Native.functionSetContext(
                handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId(),
                v8Context, v8Context.getType().getId());
    }

    /**
     * Sets the script source.
     *
     * @param iV8ValueFunction the V8 value function
     * @param scriptSource     the script source
     * @param cloneScript      the clone script
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.0.1
     */
    @SuppressWarnings("RedundantThrows")
    boolean functionSetScriptSource(
            IV8ValueFunction iV8ValueFunction,
            IV8ValueFunction.ScriptSource scriptSource,
            boolean cloneScript)
            throws JavetException {
        return v8Native.functionSetScriptSource(
                handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId(), scriptSource, cloneScript);
    }

    /**
     * Sets source code of a function.
     *
     * @param iV8ValueFunction the V8 value function
     * @param sourceCode       the source code
     * @param cloneScript      the clone script
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 0.8.8
     */
    @SuppressWarnings("RedundantThrows")
    boolean functionSetSourceCode(
            IV8ValueFunction iV8ValueFunction, String sourceCode, boolean cloneScript)
            throws JavetException {
        return v8Native.functionSetSourceCode(
                handle, iV8ValueFunction.getHandle(), iV8ValueFunction.getType().getId(), sourceCode, cloneScript);
    }

    /**
     * Gets a callback context by a handle.
     *
     * @param handle the handle
     * @return the callback context
     * @since 0.9.12
     */
    public JavetCallbackContext getCallbackContext(long handle) {
        synchronized (callbackContextLock) {
            return callbackContextMap.get(handle);
        }
    }

    /**
     * Gets callback context count.
     *
     * @return the callback context count
     * @since 0.9.12
     */
    public int getCallbackContextCount() {
        return callbackContextMap.size();
    }

    /**
     * Gets close lock.
     *
     * @return the close lock
     * @since 3.1.3
     */
    ReentrantLock getCloseLock() {
        return closeLock;
    }

    /**
     * Gets converter.
     *
     * @return the converter
     * @since 0.8.5
     */
    public IJavetConverter getConverter() {
        return converter;
    }

    /**
     * Gets an executor by {@link File}.
     *
     * @param scriptFile the script file
     * @return the executor
     * @throws JavetException the javet exception
     * @since 0.8.4
     */
    public IV8Executor getExecutor(File scriptFile) throws JavetException {
        return new V8FileExecutor(this, scriptFile);
    }

    /**
     * Gets an executor by {@link Path}.
     *
     * @param scriptPath the script path
     * @return the executor
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    public IV8Executor getExecutor(Path scriptPath) throws JavetException {
        return new V8PathExecutor(this, scriptPath);
    }

    /**
     * Gets an executor by a script string.
     *
     * @param scriptString the script string
     * @return the executor
     * @since 0.8.0
     */
    public IV8Executor getExecutor(String scriptString) {
        return new V8StringExecutor(this, scriptString);
    }

    /**
     * Gets executor by a script string and cached data.
     *
     * @param scriptString the script string
     * @param cachedData   the cached data
     * @return the executor
     * @since 2.0.3
     */
    public IV8Executor getExecutor(String scriptString, byte[] cachedData) {
        return new V8StringExecutor(this, scriptString, cachedData);
    }

    /**
     * Gets the global object. By default, it is <code>globalThis</code>.
     *
     * @return the global object
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    public V8ValueGlobalObject getGlobalObject() throws JavetException {
        if (!isClosed()) {
            return (V8ValueGlobalObject) v8Native.getGlobalObject(handle);
        }
        return null;
    }

    /**
     * Gets guard.
     *
     * @return the guard
     * @since 3.1.3
     */
    @CheckReturnValue
    public V8Guard getGuard() {
        return new V8Guard(this);
    }

    /**
     * Gets guard.
     *
     * @param timoutMillis the timout millis
     * @return the guard
     * @since 3.1.3
     */
    @CheckReturnValue
    public V8Guard getGuard(long timoutMillis) {
        return new V8Guard(this, timoutMillis);
    }

    /**
     * Gets guard.
     *
     * @param timoutMillis     the timout millis
     * @param debugModeEnabled the debug mode enabled
     * @return the guard
     * @since 3.1.3
     */
    @CheckReturnValue
    public V8Guard getGuard(long timoutMillis, boolean debugModeEnabled) {
        return new V8Guard(this, timoutMillis, debugModeEnabled);
    }

    /**
     * Gets the internal handle that represents the current V8 runtime in JNI.
     *
     * @return the handle
     * @since 0.7.0
     */
    public long getHandle() {
        return handle;
    }

    /**
     * Gets the JS runtime type.
     *
     * @return the JS runtime type
     * @since 0.9.1
     */
    public JSRuntimeType getJSRuntimeType() {
        return jsRuntimeType;
    }

    /**
     * Gets the internal logger.
     *
     * @return the logger
     * @since 0.9.1
     */
    public IJavetLogger getLogger() {
        return logger;
    }

    /**
     * Gets the microtasks policy of the V8 isolate.
     * <p>
     * The policy controls when the pending promise jobs are drained.
     * It is {@link V8MicrotasksPolicy#Auto} by default in the V8 mode and
     * {@link V8MicrotasksPolicy#Explicit} in the Node.js mode.
     *
     * @return the V8 microtasks policy
     * @since 6.0.1
     */
    public V8MicrotasksPolicy getMicrotasksPolicy() {
        if (!isClosed()) {
            return V8MicrotasksPolicy.parse(v8Native.getMicrotasksPolicy(handle));
        }
        return V8MicrotasksPolicy.Auto;
    }

    /**
     * Gets the microtasks scope depth of the V8 isolate.
     * <p>
     * The depth is the number of nested <code>v8::MicrotasksScope</code> objects that are set
     * to run the microtasks. Javet never creates one, so the depth stays 0 unless the
     * microtasks are being run from a scope that V8 itself has pushed.
     *
     * @return the microtasks scope depth
     * @since 6.0.1
     */
    public int getMicrotasksScopeDepth() {
        if (!isClosed()) {
            return v8Native.getMicrotasksScopeDepth(handle);
        }
        return 0;
    }

    /**
     * Gets near heap limit callback.
     *
     * @return the near heap limit callback
     * @since 4.1.6
     */
    public IJavetNearHeapLimitCallback getNearHeapLimitCallback() {
        return nearHeapLimitCallback;
    }

    /**
     * Gets the priority of the V8 isolate.
     * <p>
     * The priority indicates the importance of the isolate's content to the user.
     *
     * @return the V8 priority
     * @since 5.0.3
     */
    public V8Priority getPriority() {
        if (!isClosed()) {
            return V8Priority.parse(v8Native.getPriority(handle));
        }
        return V8Priority.UserBlocking;
    }

    /**
     * Gets promise reject callback.
     *
     * @return the promise reject callback
     * @since 0.8.3
     */
    public IJavetPromiseRejectCallback getPromiseRejectCallback() {
        return promiseRejectCallback;
    }

    /**
     * Gets the internal reference count.
     *
     * @return the reference count
     * @since 0.7.0
     */
    public int getReferenceCount() {
        return referenceMap.size();
    }

    /**
     * Gets the runtime options.
     *
     * @return the runtime options
     * @since 1.0.0
     */
    public RuntimeOptions<?> getRuntimeOptions() {
        return runtimeOptions;
    }

    /**
     * Gets V8 heap space statistics by an allocation space via completable future.
     * It is an async call that will be completed if there is no race condition.
     * It is cancelled if it is not completed in 60 seconds.
     *
     * @param v8AllocationSpace the V8 allocation space
     * @return the V8 heap space statistics in a complete future
     * @since 1.0.4
     */
    public CompletableFuture<V8HeapSpaceStatistics> getV8HeapSpaceStatistics(V8AllocationSpace v8AllocationSpace) {
        if (!isClosed()) {
            V8StatisticsFuture<V8HeapSpaceStatistics> v8StatisticsFuture = (V8StatisticsFuture<V8HeapSpaceStatistics>)
                    v8Native.getV8HeapSpaceStatistics(handle, Objects.requireNonNull(v8AllocationSpace));
            if (!v8StatisticsFuture.isDone()) {
                v8Host.offerV8StatisticsFuture(v8StatisticsFuture);
            }
            return v8StatisticsFuture;
        }
        return CompletableFuture.completedFuture(null);
    }

    /**
     * Gets V8 heap statistics via completable future.
     * It is an async call that will be completed if there is no race condition.
     * It is cancelled if it is not completed in 60 seconds.
     *
     * @return the V8 heap statistics in a complete future
     * @since 1.0.0
     */
    public CompletableFuture<V8HeapStatistics> getV8HeapStatistics() {
        if (!isClosed()) {
            V8StatisticsFuture<V8HeapStatistics> v8StatisticsFuture = (V8StatisticsFuture<V8HeapStatistics>)
                    v8Native.getV8HeapStatistics(handle);
            if (!v8StatisticsFuture.isDone()) {
                v8Host.offerV8StatisticsFuture(v8StatisticsFuture);
            }
            return v8StatisticsFuture;
        }
        return CompletableFuture.completedFuture(null);
    }

    /**
     * Gets V8 host.
     *
     * @return the V8 host
     * @since 3.1.3
     */
    V8Host getV8Host() {
        return v8Host;
    }

    /**
     * Gets V8 internal.
     *
     * @return the V8 internal
     * @since 1.0.2
     */
    public V8Internal getV8Internal() {
        return v8Internal;
    }

    /**
     * Gets V8 locker.
     * <p>
     * The V8 locker is for maximizing the performance by explicitly acquire and release
     * the lock. It should not be called in regular case because V8 runtime is thread-safe.
     *
     * @return the V8 locker
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    @CheckReturnValue
    public V8Locker getV8Locker() throws JavetException {
        if (!isClosed()) {
            return new V8Locker(this, v8Native);
        }
        return null;
    }

    /**
     * Gets V8 module by the resource name and module referrer.
     * <p>
     * It is the callback function that handles the callback from JNI.
     * The return V8 module tells V8 how to resolve an ESM request.
     *
     * @param resourceName     the resource name
     * @param v8ModuleReferrer the V8 module referrer
     * @return the V8 module
     * @throws JavetException the javet exception
     * @since 0.9.3
     */
    @CheckReturnValue
    IV8Module getV8Module(String resourceName, IV8Module v8ModuleReferrer) throws JavetException {
        IV8Module iV8Module = null;
        String absoluteResourceName = v8ModuleResolver == null
                ? resourceName
                : v8ModuleResolver.getAbsoluteResourceName(this, resourceName, v8ModuleReferrer);
        if (!StringUtils.isEmpty(absoluteResourceName)) {
            synchronized (v8ModuleLock) {
                iV8Module = v8ModuleMap.get(absoluteResourceName);
            }
            if (iV8Module == null && v8ModuleResolver != null) {
                iV8Module = v8ModuleResolver.resolve(this, resourceName, v8ModuleReferrer);
            }
        }
        return iV8Module;
    }

    /**
     * Gets V8 module count.
     *
     * @return the V8 module count
     * @since 0.8.1
     */
    public int getV8ModuleCount() {
        return v8ModuleMap.size();
    }

    /**
     * Gets V8 module resolver.
     *
     * @return the V8 module resolver
     * @since 0.9.3
     */
    public IV8ModuleResolver getV8ModuleResolver() {
        return v8ModuleResolver;
    }

    /**
     * Gets V8 scope.
     *
     * @return the V8 scope
     * @since 0.9.14
     */
    public V8Scope getV8Scope() {
        return new V8Scope(this);
    }

    /**
     * Gets V8 shared memory statistics via completable future.
     * It is an async call that will be completed if there is no race condition.
     * It is cancelled if it is not completed in 60 seconds.
     * In multi-cage pointer compression builds these statistics are read from
     * this runtime's IsolateGroup, so the native call enters the isolate
     * scope before invoking the underlying V8 API.
     *
     * @return the V8 shared memory statistics in a complete future
     * @since 1.0.0
     */
    public CompletableFuture<V8SharedMemoryStatistics> getV8SharedMemoryStatistics() {
        if (!isClosed()) {
            V8StatisticsFuture<V8SharedMemoryStatistics> v8StatisticsFuture = (V8StatisticsFuture<V8SharedMemoryStatistics>)
                    v8Native.getV8SharedMemoryStatistics(handle);
            if (!v8StatisticsFuture.isDone()) {
                v8Host.offerV8StatisticsFuture(v8StatisticsFuture);
            }
            return v8StatisticsFuture;
        }
        return CompletableFuture.completedFuture(null);
    }

    /**
     * Gets the V8 version.
     *
     * @return the version
     * @since 0.8.2
     */
    public String getVersion() {
        return v8Native.getVersion();
    }

    /**
     * Has pending exception.
     *
     * @return true : yes, false : no
     * @throws JavetException the javet exception
     * @since 1.0.4
     */
    @SuppressWarnings("RedundantThrows")
    public boolean hasException() throws JavetException {
        if (!isClosed()) {
            return v8Native.hasException(handle);
        }
        return false;
    }

    /**
     * Has internal type.
     *
     * @param iV8ValueObject the V8 value object
     * @param internalType   the internal type
     * @return true : yes, false : no
     * @since 0.9.13
     */
    boolean hasInternalType(IV8ValueObject iV8ValueObject, V8ValueInternalType internalType) {
        return v8Native.hasInternalType(
                handle, iV8ValueObject.getHandle(), Objects.requireNonNull(internalType).getId());
    }

    /**
     * Has pending message.
     *
     * @return true : yes, false : no
     * @throws JavetException the javet exception
     * @since 1.0.4
     */
    @SuppressWarnings("RedundantThrows")
    public boolean hasPendingMessage() throws JavetException {
        if (!isClosed()) {
            return v8Native.hasPendingMessage(handle);
        }
        return false;
    }

    /**
     * Initialize V8 value cache.
     *
     * @since 0.7.4
     */
    void initializeV8ValueCache() {
        try {
            cachedV8ValueNull = new V8ValueNull(this);
            cachedV8ValueUndefined = new V8ValueUndefined(this);
            cachedV8ValueBooleans = new V8ValueBoolean[]{
                    new V8ValueBoolean(this, false),
                    new V8ValueBoolean(this, true)};
            cachedV8ValueIntegers = new V8ValueInteger[V8_VALUE_NUMBER_UPPER_BOUND - V8_VALUE_NUMBER_LOWER_BOUND];
            cachedV8ValueLongs = new V8ValueLong[V8_VALUE_NUMBER_UPPER_BOUND - V8_VALUE_NUMBER_LOWER_BOUND];
            for (int i = V8_VALUE_NUMBER_LOWER_BOUND; i < V8_VALUE_NUMBER_UPPER_BOUND; ++i) {
                try {
                    cachedV8ValueIntegers[i - V8_VALUE_NUMBER_LOWER_BOUND] = new V8ValueInteger(this, i);
                    cachedV8ValueLongs[i - V8_VALUE_NUMBER_LOWER_BOUND] = new V8ValueLong(this, i);
                } catch (JavetException e) {
                    logger.logError(e, e.getMessage());
                }
            }
        } catch (JavetException e) {
            logger.logError(e, e.getMessage());
        }
    }

    /**
     * From integer object to integer.
     *
     * @param v8ValueIntegerObject the V8 value integer object
     * @return the V8 value integer
     * @throws JavetException the javet exception
     * @since 3.0.4
     */
    V8ValueInteger integerObjectValueOf(V8ValueIntegerObject v8ValueIntegerObject) throws JavetException {
        return (V8ValueInteger) v8Native.integerObjectValueOf(
                handle, Objects.requireNonNull(v8ValueIntegerObject).getHandle(), v8ValueIntegerObject.getType().getId());
    }

    /**
     * Returns whether battery saver mode is enabled.
     * <p>
     * In battery saver mode the runtime optimizes to reduce total CPU cycles spent.
     * Battery saver mode is opt-in by the embedder and can be toggled at runtime.
     *
     * @return true if battery saver mode is enabled, false otherwise
     * @since 5.0.3
     */
    public boolean isBatterySaverModeEnabled() {
        if (!isClosed()) {
            return v8Native.isBatterySaverModeEnabled(handle);
        }
        return false;
    }

    @Override
    public boolean isClosed() {
        return handle == INVALID_HANDLE;
    }

    /**
     * Returns whether the V8 runtime is dead or not.
     *
     * @return true : dead, false : alive
     * @since 0.7.2
     */
    public boolean isDead() {
        if (!isClosed()) {
            return v8Native.isDead(handle);
        }
        return true;
    }

    /**
     * Returns whether efficiency mode is enabled.
     * <p>
     * Efficiency mode is used when the runtime should optimize for efficiency
     * rather than latency. This is typically enabled when the isolate is in
     * background mode rather than user-blocking foreground operations.
     *
     * @return true if efficiency mode is enabled, false otherwise
     * @since 5.0.3
     */
    public boolean isEfficiencyModeEnabled() {
        if (!isClosed()) {
            return v8Native.isEfficiencyModeEnabled(handle);
        }
        return false;
    }

    /**
     * Check if V8 is terminating JavaScript execution.
     *
     * @return true if JavaScript execution is currently terminating
     * @since 5.0.2
     */
    public boolean isExecutionTerminating() {
        if (!isClosed()) {
            return v8Native.isExecutionTerminating(handle);
        }
        return false;
    }

    /**
     * Returns whether the GC is scheduled or not.
     *
     * @return true : scheduled, false: not scheduled
     * @since 0.8.3
     */
    public boolean isGCScheduled() {
        return gcScheduled;
    }

    /**
     * Returns whether the V8 runtime is in use or not.
     * <p>
     * It is thread-safe. It waits while the runtime is being reset or closed by another thread.
     *
     * @return the boolean
     * @since 0.7.2
     */
    public boolean isInUse() {
        // The native isolate may be disposed or replaced by a reset or a close on another thread.
        closeLock.lock();
        try {
            if (!isClosed()) {
                return v8Native.isInUse(handle);
            }
        } finally {
            closeLock.unlock();
        }
        return false;
    }

    /**
     * Returns whether memory saver mode is enabled.
     * <p>
     * Memory saver mode optimizes the runtime to reduce memory consumption.
     * This can be enabled through embedder configuration or V8 flags.
     *
     * @return true if memory saver mode is enabled, false otherwise
     * @since 5.0.3
     */
    public boolean isMemorySaverModeEnabled() {
        if (!isClosed()) {
            return v8Native.isMemorySaverModeEnabled(handle);
        }
        return false;
    }

    /**
     * Returns whether the V8 runtime is managed by a pool or not.
     *
     * @return true : yes, false : no
     * @since 0.7.0
     */
    public boolean isPooled() {
        return pooled;
    }

    /**
     * Returns whether the V8 isolate is running microtasks or not.
     * <p>
     * It is true while a microtask checkpoint is draining the queue, so a Java callback can
     * tell whether it has been invoked from a promise job or from a regular call. It is also
     * true inside {@link com.caoccao.javet.interop.callback.IJavetMicrotasksCompletedCallback}
     * because V8 fires that callback before leaving the checkpoint.
     *
     * @return true : the microtasks are being run, false : the microtasks are not being run
     * @since 6.0.1
     */
    public boolean isRunningMicrotasks() {
        if (!isClosed()) {
            return v8Native.isRunningMicrotasks(handle);
        }
        return false;
    }

    /**
     * Returns whether the reference is weak or not.
     *
     * @param iV8ValueReference the V8 value reference
     * @return true : weak, false : strong
     * @since 0.7.0
     */
    boolean isWeak(IV8ValueReference iV8ValueReference) {
        return v8Native.isWeak(handle, iV8ValueReference.getHandle(), iV8ValueReference.getType().getId());
    }

    /**
     * From long object to long.
     *
     * @param v8ValueLongObject the V8 value long object
     * @return the V8 value long
     * @throws JavetException the javet exception
     * @since 3.0.4
     */
    V8ValueLong longObjectValueOf(V8ValueLongObject v8ValueLongObject) throws JavetException {
        return (V8ValueLong) v8Native.longObjectValueOf(
                handle,
                Objects.requireNonNull(v8ValueLongObject).getHandle(),
                v8ValueLongObject.getType().getId());
    }

    /**
     * Send low memory notification to current V8 isolate.
     *
     * @since 0.8.3
     */
    public void lowMemoryNotification() {
        if (!isClosed()) {
            v8Native.lowMemoryNotification(handle);
        }
    }

    /**
     * Convert map to array.
     *
     * @param iV8ValueMap the V8 value map
     * @return the V8 value array
     * @throws JavetException the javet exception
     * @since 3.0.4
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    V8ValueArray mapAsArray(IV8ValueMap iV8ValueMap) throws JavetException {
        return (V8ValueArray) v8Native.mapAsArray(handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId());
    }

    /**
     * Clear the map.
     *
     * @param iV8ValueMap the V8 value map
     * @since 3.0.4
     */
    void mapClear(IV8ValueMap iV8ValueMap) {
        v8Native.mapClear(handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId());
    }

    /**
     * Delete a key from a map.
     *
     * @param iV8ValueMap the V8 value map
     * @param key         the key
     * @return true : deleted, false : key is not found
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean mapDelete(IV8ValueMap iV8ValueMap, V8Value key) throws JavetException {
        return v8Native.mapDelete(
                handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId(), key, V8ValueUtils.getV8ValueTypeId(key));
    }

    /**
     * Get a property from a map by a key.
     *
     * @param <T>         the type parameter
     * @param iV8ValueMap the v 8 value map
     * @param key         the property key
     * @return the property value
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    <T extends V8Value> T mapGet(IV8ValueMap iV8ValueMap, V8Value key) throws JavetException {
        return (T) v8Native.mapGet(
                handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId(), key, V8ValueUtils.getV8ValueTypeId(key));
    }

    /**
     * Get Boolean from a map by key
     *
     * @param iV8ValueMap the V8 value map
     * @param key         the key
     * @return the boolean
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    Boolean mapGetBoolean(
            IV8ValueMap iV8ValueMap, V8Value key)
            throws JavetException {
        primitiveFlags[0] = true;
        boolean value = v8Native.mapGetBoolean(
                handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), primitiveFlags);
        return primitiveFlags[0] ? value : null;
    }

    /**
     * Get Double from a map by key
     *
     * @param iV8ValueMap the V8 value map
     * @param key         the key
     * @return the double
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    Double mapGetDouble(
            IV8ValueMap iV8ValueMap, V8Value key)
            throws JavetException {
        primitiveFlags[0] = true;
        double value = v8Native.mapGetDouble(
                handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), primitiveFlags);
        return primitiveFlags[0] ? value : null;
    }

    /**
     * Get Integer from a map by key
     *
     * @param iV8ValueMap the V8 value map
     * @param key         the key
     * @return the int
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    Integer mapGetInteger(
            IV8ValueMap iV8ValueMap, V8Value key)
            throws JavetException {
        primitiveFlags[0] = true;
        int value = v8Native.mapGetInteger(
                handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), primitiveFlags);
        return primitiveFlags[0] ? value : null;
    }

    /**
     * Get Long from a map by key
     *
     * @param iV8ValueMap the V8 value map
     * @param key         the key
     * @return the long
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    Long mapGetLong(
            IV8ValueMap iV8ValueMap, V8Value key)
            throws JavetException {
        primitiveFlags[0] = true;
        long value = v8Native.mapGetLong(
                handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), primitiveFlags);
        return primitiveFlags[0] ? value : null;
    }

    /**
     * Gets size from a map.
     *
     * @param iV8ValueMap the V8 value map
     * @return the size
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("RedundantThrows")
    int mapGetSize(IV8ValueMap iV8ValueMap) throws JavetException {
        return v8Native.mapGetSize(handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId());
    }

    /**
     * Get String from a map by key
     *
     * @param iV8ValueMap the V8 value map
     * @param key         the key
     * @return the String
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    String mapGetString(
            IV8ValueMap iV8ValueMap, V8Value key)
            throws JavetException {
        return v8Native.mapGetString(
                handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId(), key, V8ValueUtils.getV8ValueTypeId(key));
    }

    /**
     * Has a property in a map.
     *
     * @param iV8ValueMap the V8 value map
     * @param value       the value
     * @return true : yes, false : no
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean mapHas(IV8ValueMap iV8ValueMap, V8Value value) throws JavetException {
        return v8Native.mapHas(
                handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId(), value, V8ValueUtils.getV8ValueTypeId(value));
    }

    /**
     * Sets a property of a map by a key
     *
     * @param iV8ValueMap the V8 value map
     * @param v8Values    the V8 values
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean mapSet(IV8ValueMap iV8ValueMap, V8Value... v8Values) throws JavetException {
        assert v8Values.length > 0 && v8Values.length % 2 == 0 : ERROR_THE_KEY_VALUE_PAIR_MUST_MATCH;
        return v8Native.mapSet(
                handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId(),
                v8Values, V8ValueUtils.getV8ValueTypeIds(v8Values));
    }

    /**
     * Sets a property of a map to a boolean value by a key
     *
     * @param iV8ValueMap the V8 value map
     * @param key         the key
     * @param value       the value
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean mapSetBoolean(
            IV8ValueMap iV8ValueMap, V8Value key, boolean value)
            throws JavetException {
        return v8Native.mapSetBoolean(
                handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), value);
    }

    /**
     * Sets a property of a map to a double value by a key
     *
     * @param iV8ValueMap the V8 value map
     * @param key         the key
     * @param value       the value
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean mapSetDouble(
            IV8ValueMap iV8ValueMap, V8Value key, double value)
            throws JavetException {
        return v8Native.mapSetDouble(
                handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), value);
    }

    /**
     * Sets a property of a map to an int value by a key
     *
     * @param iV8ValueMap the V8 value map
     * @param key         the key
     * @param value       the value
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean mapSetInteger(
            IV8ValueMap iV8ValueMap, V8Value key, int value)
            throws JavetException {
        return v8Native.mapSetInteger(
                handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), value);
    }

    /**
     * Sets a property of a map to a long value by a key
     *
     * @param iV8ValueMap the V8 value map
     * @param key         the key
     * @param value       the value
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean mapSetLong(
            IV8ValueMap iV8ValueMap, V8Value key, long value)
            throws JavetException {
        return v8Native.mapSetLong(
                handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), value);
    }

    /**
     * Sets a property of a map to null by a key
     *
     * @param iV8ValueMap the V8 value map
     * @param key         the key
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean mapSetNull(IV8ValueMap iV8ValueMap, V8Value key) throws JavetException {
        return v8Native.mapSetNull(
                handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId(), key, V8ValueUtils.getV8ValueTypeId(key));
    }

    /**
     * Sets a property of a map to a string value by a key
     *
     * @param iV8ValueMap the V8 value map
     * @param key         the key
     * @param value       the value
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean mapSetString(
            IV8ValueMap iV8ValueMap, V8Value key, String value)
            throws JavetException {
        return v8Native.mapSetString(
                handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), value);
    }

    /**
     * Sets a property of a map to undefined by a key
     *
     * @param iV8ValueMap the V8 value map
     * @param key         the key
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean mapSetUndefined(IV8ValueMap iV8ValueMap, V8Value key) throws JavetException {
        return v8Native.mapSetUndefined(
                handle, iV8ValueMap.getHandle(), iV8ValueMap.getType().getId(), key, V8ValueUtils.getV8ValueTypeId(key));
    }

    /**
     * Evaluate a module.
     *
     * @param <T>            the type parameter
     * @param iV8Module      the V8 module
     * @param resultRequired the result required
     * @return the result
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    <T extends V8Value> T moduleEvaluate(
            IV8Module iV8Module, boolean resultRequired) throws JavetException {
        return (T) v8Native.moduleEvaluate(
                handle, iV8Module.getHandle(), iV8Module.getType().getId(), resultRequired);
    }

    /**
     * Get cached data from a module.
     *
     * @param iV8Module the V8 module
     * @return the cached data
     * @throws JavetException the javet exception
     * @since 2.0.3
     */
    @SuppressWarnings("RedundantThrows")
    byte[] moduleGetCachedData(IV8Module iV8Module) throws JavetException {
        return v8Native.moduleGetCachedData(
                handle, iV8Module.getHandle(), iV8Module.getType().getId());
    }

    /**
     * Gets an error from a module.
     *
     * @param iV8Module the V8 module
     * @return the V8 value error
     * @throws JavetException the javet exception
     * @since 0.9.12
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    V8ValueError moduleGetException(IV8Module iV8Module) throws JavetException {
        return (V8ValueError) v8Native.moduleGetException(
                handle, iV8Module.getHandle(), iV8Module.getType().getId());
    }

    /**
     * Gets an idendity hash from a module
     *
     * @param iV8Module the V8 module
     * @return the identity hash
     * @throws JavetException the javet exception
     */
    @SuppressWarnings("RedundantThrows")
    int moduleGetIdentityHash(IV8Module iV8Module) throws JavetException {
        return v8Native.moduleGetIdentityHash(handle, iV8Module.getHandle(), iV8Module.getType().getId());
    }

    /**
     * Gets the static requests of a V8 module.
     *
     * @param iV8Module the V8 module
     * @return the module requests
     * @since 6.0.6
     */
    IV8Module.ModuleRequest[] moduleGetModuleRequests(IV8Module iV8Module) {
        return (IV8Module.ModuleRequest[]) v8Native.moduleGetModuleRequests(
                handle, iV8Module.getHandle(), iV8Module.getType().getId());
    }

    /**
     * Gets the namespace from a module.
     *
     * @param iV8Module the V8 module
     * @return the namespace
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    V8Value moduleGetNamespace(IV8Module iV8Module) throws JavetException {
        return (V8Value) v8Native.moduleGetNamespace(
                handle, iV8Module.getHandle(), iV8Module.getType().getId());
    }

    /**
     * Gets the resource name from a module.
     *
     * @param iV8Module the V8 module
     * @return the resource name
     * @throws JavetException the javet exception
     * @since 3.1.0
     */
    String moduleGetResourceName(IV8Module iV8Module) throws JavetException {
        return v8Native.moduleGetResourceName(handle, iV8Module.getHandle(), iV8Module.getType().getId());
    }

    /**
     * Gets the script ID from a module.
     *
     * @param iV8Module the V8 module
     * @return the script ID
     * @throws JavetException the javet exception
     * @since 0.8.4
     */
    @SuppressWarnings("RedundantThrows")
    int moduleGetScriptId(IV8Module iV8Module) throws JavetException {
        return v8Native.moduleGetScriptId(handle, iV8Module.getHandle(), iV8Module.getType().getId());
    }

    /**
     * Gets the status from a module.
     *
     * @param iV8Module the V8 module
     * @return the status
     * @throws JavetException the javet exception
     * @since 0.8.4
     */
    @SuppressWarnings("RedundantThrows")
    int moduleGetStatus(IV8Module iV8Module) throws JavetException {
        return v8Native.moduleGetStatus(handle, iV8Module.getHandle(), iV8Module.getType().getId());
    }

    /**
     * Instantiate a module.
     * <p>
     * It may return an exception or false if the module state is invalid.
     *
     * @param iV8Module the V8 module
     * @return true : success, false : false
     * @throws JavetException the javet exception
     * @since 0.8.4
     */
    @SuppressWarnings("RedundantThrows")
    boolean moduleInstantiate(IV8Module iV8Module) throws JavetException {
        return v8Native.moduleInstantiate(handle, iV8Module.getHandle(), iV8Module.getType().getId());
    }

    /**
     * Checks whether the instantiated module graph contains top-level await.
     *
     * @param iV8Module the V8 module
     * @return true if the module graph is asynchronous
     * @since 6.0.6
     */
    boolean moduleIsGraphAsync(IV8Module iV8Module) {
        return v8Native.moduleIsGraphAsync(handle, iV8Module.getHandle(), iV8Module.getType().getId());
    }

    /**
     * Is source text module.
     *
     * @param iV8Module the V8 module
     * @return true : yes, false : no
     * @since 3.0.1
     */
    boolean moduleIsSourceTextModule(IV8Module iV8Module) {
        return v8Native.moduleIsSourceTextModule(handle, iV8Module.getHandle(), iV8Module.getType().getId());
    }

    /**
     * Is synthetic module.
     *
     * @param iV8Module the V8 module
     * @return true : yes, false : no
     * @since 3.0.1
     */
    boolean moduleIsSyntheticModule(IV8Module iV8Module) {
        return v8Native.moduleIsSyntheticModule(handle, iV8Module.getHandle(), iV8Module.getType().getId());
    }

    /**
     * Delete a key from an object.
     *
     * @param iV8ValueObject the V8 value object
     * @param key            the key
     * @return true : deleted, false : key is not found
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectDelete(IV8ValueObject iV8ValueObject, V8Value key) throws JavetException {
        return v8Native.objectDelete(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(), key, V8ValueUtils.getV8ValueTypeId(key));
    }

    /**
     * Delete a private property from an object.
     *
     * @param iV8ValueObject the V8 value object
     * @param propertyName   the property name
     * @return true : deleted, false : key is not found
     * @throws JavetException the javet exception
     * @since 0.9.12
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectDeletePrivateProperty(IV8ValueObject iV8ValueObject, String propertyName) throws JavetException {
        return v8Native.objectDeletePrivateProperty(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(), propertyName);
    }

    /**
     * Get a property from an object by a property key.
     *
     * @param <T>            the type parameter
     * @param iV8ValueObject the V8 value object
     * @param key            the property key
     * @return the property value
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    <T extends V8Value> T objectGet(IV8ValueObject iV8ValueObject, V8Value key) throws JavetException {
        return (T) v8Native.objectGet(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(), key, V8ValueUtils.getV8ValueTypeId(key));
    }

    /**
     * Get Boolean from an object by key
     *
     * @param iV8ValueObject the V8 value object
     * @param key            the key
     * @return the boolean
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    Boolean objectGetBoolean(
            IV8ValueObject iV8ValueObject, V8Value key)
            throws JavetException {
        primitiveFlags[0] = true;
        boolean value = v8Native.objectGetBoolean(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), primitiveFlags);
        return primitiveFlags[0] ? value : null;
    }

    /**
     * Get Double from an object by key
     *
     * @param iV8ValueObject the V8 value object
     * @param key            the key
     * @return the double
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    Double objectGetDouble(
            IV8ValueObject iV8ValueObject, V8Value key)
            throws JavetException {
        primitiveFlags[0] = true;
        double value = v8Native.objectGetDouble(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), primitiveFlags);
        return primitiveFlags[0] ? value : null;
    }

    /**
     * Gets the internal identity hash by a reference object.
     *
     * @param iV8ValueReference the V8 value reference
     * @return the identity hash
     * @throws JavetException the javet exception
     * @since 0.9.1
     */
    @SuppressWarnings("RedundantThrows")
    int objectGetIdentityHash(IV8ValueReference iV8ValueReference) throws JavetException {
        return v8Native.objectGetIdentityHash(
                handle, iV8ValueReference.getHandle(), iV8ValueReference.getType().getId());
    }

    /**
     * Get Integer from an object by key
     *
     * @param iV8ValueObject the V8 value object
     * @param key            the key
     * @return the int
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    Integer objectGetInteger(
            IV8ValueObject iV8ValueObject, V8Value key)
            throws JavetException {
        primitiveFlags[0] = true;
        int value = v8Native.objectGetInteger(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), primitiveFlags);
        return primitiveFlags[0] ? value : null;
    }

    /**
     * Get Long from an object by key
     *
     * @param iV8ValueObject the V8 value object
     * @param key            the key
     * @return the long
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    Long objectGetLong(
            IV8ValueObject iV8ValueObject, V8Value key)
            throws JavetException {
        primitiveFlags[0] = true;
        long value = v8Native.objectGetLong(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), primitiveFlags);
        return primitiveFlags[0] ? value : null;
    }

    /**
     * Gets own property names from an object.
     *
     * @param iV8ValueObject the V8 value object
     * @return the own property names
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    IV8ValueArray objectGetOwnPropertyNames(
            IV8ValueObject iV8ValueObject) throws JavetException {
        return (V8ValueArray) v8Native.objectGetOwnPropertyNames(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId());
    }

    /**
     * Gets a private property from an object by a property name.
     *
     * @param <T>            the type parameter
     * @param iV8ValueObject the V8 value object
     * @param propertyName   the property name
     * @return the private property
     * @throws JavetException the javet exception
     * @since 0.9.12
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    <T extends V8Value> T objectGetPrivateProperty(IV8ValueObject iV8ValueObject, String propertyName)
            throws JavetException {
        return (T) v8Native.objectGetPrivateProperty(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(), propertyName);
    }

    /**
     * Gets a property from an object by a property key.
     *
     * @param <T>            the type parameter
     * @param iV8ValueObject the V8 value object
     * @param key            the property key
     * @return the property
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    <T extends V8Value> T objectGetProperty(IV8ValueObject iV8ValueObject, V8Value key) throws JavetException {
        return (T) v8Native.objectGetProperty(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(), key, V8ValueUtils.getV8ValueTypeId(key));
    }

    /**
     * Gets the attributes of an own or inherited property.
     *
     * @param iV8ValueObject the V8 value object
     * @param key            the property key
     * @return the property attributes, or {@code null} if the property is absent
     * @throws JavetException if a V8 error occurs
     * @since 6.0.6
     */
    EnumSet<V8PropertyAttribute> objectGetPropertyAttributes(IV8ValueObject iV8ValueObject, V8Value key)
            throws JavetException {
        if (key instanceof V8ValueReference && ((V8ValueReference) key).checkV8Runtime() != this) {
            throw new IllegalArgumentException(ERROR_PROPERTY_KEY_MUST_BELONG_TO_THIS_V8_RUNTIME);
        }
        int attributes = v8Native.objectGetPropertyAttributes(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key));
        return attributes < 0 ? null : IEnumBitset.getEnumSet(
                attributes, V8PropertyAttribute.class, V8PropertyAttribute.None);
    }

    /**
     * Gets property names from an object.
     *
     * @param iV8ValueObject the V8 value object
     * @return the property names
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    IV8ValueArray objectGetPropertyNames(IV8ValueObject iV8ValueObject) throws JavetException {
        return (V8ValueArray) v8Native.objectGetPropertyNames(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId());
    }

    /**
     * Gets prototype from an object.
     *
     * @param <T>            the type parameter
     * @param iV8ValueObject the V8 value object
     * @return the prototype
     * @throws JavetException the javet exception
     * @since 0.9.4
     */
    @CheckReturnValue
    @SuppressWarnings("RedundantThrows")
    <T extends IV8ValueObject> T objectGetPrototype(IV8ValueObject iV8ValueObject) throws JavetException {
        return (T) v8Native.objectGetPrototype(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId());
    }

    /**
     * Get String from an object by key
     *
     * @param iV8ValueObject the V8 value object
     * @param key            the key
     * @return the String
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    String objectGetString(
            IV8ValueObject iV8ValueObject, V8Value key)
            throws JavetException {
        return v8Native.objectGetString(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(), key, V8ValueUtils.getV8ValueTypeId(key));
    }

    /**
     * Has a property in an object.
     *
     * @param iV8ValueObject the V8 value object
     * @param propertyKey    the property key
     * @return true : yes, false : no
     * @throws JavetException the javet exception
     * @since 0.7.2
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectHas(IV8ValueObject iV8ValueObject, V8Value propertyKey) throws JavetException {
        return v8Native.objectHas(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                propertyKey, V8ValueUtils.getV8ValueTypeId(propertyKey));
    }

    /**
     * Has own property in an object by a property key.
     *
     * @param iV8ValueObject the V8 value object
     * @param key            the property key
     * @return true : yes, false : no
     * @throws JavetException the javet exception
     * @since 0.7.2
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectHasOwnProperty(IV8ValueObject iV8ValueObject, V8Value key) throws JavetException {
        return v8Native.objectHasOwnProperty(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(), key, V8ValueUtils.getV8ValueTypeId(key));
    }

    /**
     * Has private property in an object by a property name.
     *
     * @param iV8ValueObject the V8 value object
     * @param propertyName   the property name
     * @return true : yes, false : no
     * @throws JavetException the javet exception
     * @since 0.9.12
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectHasPrivateProperty(IV8ValueObject iV8ValueObject, String propertyName) throws JavetException {
        return v8Native.objectHasPrivateProperty(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(), propertyName);
    }

    /**
     * Invoke a function by a function name.
     *
     * @param <T>            the type parameter
     * @param iV8ValueObject the V8 value object
     * @param functionName   the function name
     * @param returnResult   the return result
     * @param v8Values       the V8 values
     * @return the result
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    <T extends V8Value> T objectInvoke(
            IV8ValueObject iV8ValueObject, String functionName, boolean returnResult, V8Value... v8Values)
            throws JavetException {
        Object result = v8Native.objectInvoke(
                handle,
                iV8ValueObject.getHandle(),
                iV8ValueObject.getType().getId(),
                functionName,
                returnResult,
                v8Values,
                V8ValueUtils.getV8ValueTypeIds(v8Values));
        if (result == null) {
            String message = MessageFormat.format(
                    "{0}: {1}",
                    V8ValueErrorType.TypeError.getName(),
                    V8ErrorTemplate.typeErrorValueIsNotAFunction(functionName));
            throw new JavetExecutionException(new JavetScriptingError(message, message, null), null);
        }
        return (T) result;
    }

    /**
     * Object is frozen.
     *
     * @param iV8ValueObject the V8 value object
     * @return true : yes, false: no
     * @since 3.1.3
     */
    public boolean objectIsFrozen(IV8ValueObject iV8ValueObject) {
        if (!isClosed()) {
            return v8Native.objectIsFrozen(handle, Objects.requireNonNull(iV8ValueObject).getHandle());
        }
        return false;
    }

    /**
     * Object is sealed.
     *
     * @param iV8ValueObject the V8 value object
     * @return true : yes, false: no
     * @since 3.1.3
     */
    public boolean objectIsSealed(IV8ValueObject iV8ValueObject) {
        if (!isClosed()) {
            return v8Native.objectIsSealed(handle, Objects.requireNonNull(iV8ValueObject).getHandle());
        }
        return false;
    }

    /**
     * Sets a property of an object by a key
     *
     * @param iV8ValueObject the V8 value object
     * @param v8Values       the V8 values
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectSet(IV8ValueObject iV8ValueObject, V8Value... v8Values) throws JavetException {
        assert v8Values.length > 0 && v8Values.length % 2 == 0 : ERROR_THE_KEY_VALUE_PAIR_MUST_MATCH;
        return v8Native.objectSet(
                handle,
                Objects.requireNonNull(iV8ValueObject).getHandle(),
                iV8ValueObject.getType().getId(),
                v8Values,
                V8ValueUtils.getV8ValueTypeIds(v8Values));
    }

    /**
     * Sets accessor (getter / setter) by a property name.
     *
     * @param iV8ValueObject             the V8 value object
     * @param propertyName               the property name
     * @param javetCallbackContextGetter the javet callback context getter
     * @param javetCallbackContextSetter the javet callback context setter
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 0.8.9
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectSetAccessor(
            IV8ValueObject iV8ValueObject,
            V8Value propertyName,
            JavetCallbackContext javetCallbackContextGetter,
            JavetCallbackContext javetCallbackContextSetter) throws JavetException {
        assert (propertyName instanceof V8ValueString || propertyName instanceof V8ValueSymbol)
                : ERROR_THE_PROPERTY_NAME_MUST_BE_EITHER_STRING_OR_SYMBOL;
        boolean isAccessorSet = v8Native.objectSetAccessor(
                handle,
                iV8ValueObject.getHandle(),
                iV8ValueObject.getType().getId(),
                propertyName,
                V8ValueUtils.getV8ValueTypeId(propertyName),
                javetCallbackContextGetter,
                javetCallbackContextSetter);
        synchronized (callbackContextLock) {
            if (javetCallbackContextGetter != null && javetCallbackContextGetter.isValid()) {
                callbackContextMap.put(javetCallbackContextGetter.getHandle(), javetCallbackContextGetter);
            }
            if (javetCallbackContextSetter != null && javetCallbackContextSetter.isValid()) {
                callbackContextMap.put(javetCallbackContextSetter.getHandle(), javetCallbackContextSetter);
            }
        }
        return isAccessorSet;
    }

    /**
     * Sets a property of an object to a boolean value by a key
     *
     * @param iV8ValueObject the V8 value object
     * @param key            the key
     * @param value          the value
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectSetBoolean(
            IV8ValueObject iV8ValueObject, V8Value key, boolean value)
            throws JavetException {
        return v8Native.objectSetBoolean(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), value);
    }

    /**
     * Sets a property of an object to a double value by a key
     *
     * @param iV8ValueObject the V8 value object
     * @param key            the key
     * @param value          the value
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectSetDouble(
            IV8ValueObject iV8ValueObject, V8Value key, double value)
            throws JavetException {
        return v8Native.objectSetDouble(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), value);
    }

    /**
     * Sets a property of an object to an int value by a key
     *
     * @param iV8ValueObject the V8 value object
     * @param key            the key
     * @param value          the value
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectSetInteger(
            IV8ValueObject iV8ValueObject, V8Value key, int value)
            throws JavetException {
        return v8Native.objectSetInteger(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), value);
    }

    /**
     * Sets a property of an object to a long value by a key
     *
     * @param iV8ValueObject the V8 value object
     * @param key            the key
     * @param value          the value
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectSetLong(
            IV8ValueObject iV8ValueObject, V8Value key, long value)
            throws JavetException {
        return v8Native.objectSetLong(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), value);
    }

    /**
     * Sets a property of an object to null by a key
     *
     * @param iV8ValueObject the V8 value object
     * @param key            the key
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectSetNull(IV8ValueObject iV8ValueObject, V8Value key) throws JavetException {
        return v8Native.objectSetNull(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(), key, V8ValueUtils.getV8ValueTypeId(key));
    }

    /**
     * Sets a private property.
     *
     * @param iV8ValueObject the V8 value object
     * @param propertyName   the property name
     * @param propertyValue  the property value
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 0.9.12
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectSetPrivateProperty(
            IV8ValueObject iV8ValueObject, String propertyName, V8Value propertyValue)
            throws JavetException {
        return v8Native.objectSetPrivateProperty(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                propertyName, propertyValue, V8ValueUtils.getV8ValueTypeId(propertyValue));
    }

    /**
     * Sets property.
     *
     * @param iV8ValueObject the V8 value object
     * @param key            the key
     * @param value          the value
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectSetProperty(IV8ValueObject iV8ValueObject, V8Value key, V8Value value) throws JavetException {
        return v8Native.objectSetProperty(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), value, V8ValueUtils.getV8ValueTypeId(value));
    }

    /**
     * Sets prototype.
     *
     * @param iV8ValueObject          the V8 value object
     * @param iV8ValueObjectPrototype the V8 value object prototype
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 0.9.4
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectSetPrototype(
            IV8ValueObject iV8ValueObject, IV8ValueObject iV8ValueObjectPrototype)
            throws JavetException {
        return v8Native.objectSetPrototype(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                iV8ValueObjectPrototype.getHandle());
    }

    /**
     * Sets a property of an object to a string value by a key
     *
     * @param iV8ValueObject the V8 value object
     * @param key            the key
     * @param value          the value
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectSetString(
            IV8ValueObject iV8ValueObject, V8Value key, String value)
            throws JavetException {
        return v8Native.objectSetString(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key), value);
    }

    /**
     * Sets a property of an object to undefined by a key
     *
     * @param iV8ValueObject the V8 value object
     * @param key            the key
     * @return true : success, false : failure
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean objectSetUndefined(IV8ValueObject iV8ValueObject, V8Value key) throws JavetException {
        return v8Native.objectSetUndefined(
                handle, iV8ValueObject.getHandle(), iV8ValueObject.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key));
    }

    /**
     * Gets a proto string from a reference.
     *
     * @param iV8ValueReference the V8 value reference
     * @return the proto string
     * @throws JavetException the javet exception
     * @since 0.8.4
     */
    @SuppressWarnings("RedundantThrows")
    String objectToProtoString(IV8ValueReference iV8ValueReference) throws JavetException {
        return v8Native.objectToProtoString(handle, iV8ValueReference.getHandle(), iV8ValueReference.getType().getId());
    }

    /**
     * Perform a microtask checkpoint, draining the pending promise jobs.
     * <p>
     * It is required under {@link V8MicrotasksPolicy#Explicit} where nothing drains the queue
     * automatically. It is also meaningful under {@link V8MicrotasksPolicy#Auto} because V8
     * only drains the queue when the JavaScript call depth drops to zero out of a call that
     * fires the call completed callback, which <code>Promise.then()</code> and
     * <code>Promise.catch()</code> do not.
     * <p>
     * It is a no-op when the microtask queue is empty.
     * Any exception thrown by a microtask is swallowed by V8.
     *
     * @since 6.0.1
     */
    public void performMicrotaskCheckpoint() {
        if (!isClosed()) {
            v8Native.performMicrotaskCheckpoint(handle);
        }
    }

    /**
     * Call Promise.catch().
     *
     * @param <T>             the type parameter
     * @param iV8ValuePromise the V8 value promise
     * @param functionHandle  the function handle
     * @return the V8 value promise
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    <T extends V8ValuePromise> T promiseCatch(
            IV8ValuePromise iV8ValuePromise, IV8ValueFunction functionHandle) throws JavetException {
        return (T) v8Native.promiseCatch(
                handle, iV8ValuePromise.getHandle(), iV8ValuePromise.getType().getId(), functionHandle.getHandle());
    }

    /**
     * Gets a promise from a promise resolver.
     *
     * @param iV8ValuePromise the V8 value promise
     * @return the V8 value promise
     * @throws JavetException the javet exception
     * @since 0.9.8
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    V8ValuePromise promiseGetPromise(IV8ValuePromise iV8ValuePromise) throws JavetException {
        return (V8ValuePromise) v8Native.promiseGetPromise(
                handle, iV8ValuePromise.getHandle(), iV8ValuePromise.getType().getId());
    }

    /**
     * Gets the result from a promise.
     *
     * @param <T>             the type parameter
     * @param iV8ValuePromise the V8 value promise
     * @return the result
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    <T extends V8Value> T promiseGetResult(IV8ValuePromise iV8ValuePromise) throws JavetException {
        return (T) v8Native.promiseGetResult(
                handle, iV8ValuePromise.getHandle(), iV8ValuePromise.getType().getId());
    }

    /**
     * Gets the state from a promise.
     *
     * @param iV8ValuePromise the V8 value promise
     * @return the state
     * @since 0.8.4
     */
    int promiseGetState(IV8ValuePromise iV8ValuePromise) {
        return v8Native.promiseGetState(handle, iV8ValuePromise.getHandle(), iV8ValuePromise.getType().getId());
    }

    /**
     * Returns whether a promise has a handler or not.
     *
     * @param iV8ValuePromise the V8 value promise
     * @return true : yes, false : false
     * @since 0.8.4
     */
    boolean promiseHasHandler(IV8ValuePromise iV8ValuePromise) {
        return v8Native.promiseHasHandler(handle, iV8ValuePromise.getHandle(), iV8ValuePromise.getType().getId());
    }

    /**
     * Mark a promise as handled.
     *
     * @param iV8ValuePromise the V8 value promise
     * @since 0.8.4
     */
    void promiseMarkAsHandled(IV8ValuePromise iV8ValuePromise) {
        v8Native.promiseMarkAsHandled(handle, iV8ValuePromise.getHandle(), iV8ValuePromise.getType().getId());
    }

    /**
     * Rejects a promise by a value.
     *
     * @param v8ValuePromise the V8 value promise
     * @param v8Value        the V8 value
     * @return true : rejected, false : not rejected
     * @since 0.8.4
     */
    boolean promiseReject(V8ValuePromise v8ValuePromise, V8Value v8Value) {
        return v8Native.promiseReject(
                handle, v8ValuePromise.getHandle(), v8ValuePromise.getType().getId(),
                v8Value, V8ValueUtils.getV8ValueTypeId(v8Value));
    }

    /**
     * Call Promise.resolve() by a value.
     *
     * @param v8ValuePromise the V8 value promise
     * @param v8Value        the V8 value
     * @return true : resolved, false : not resolved
     * @since 0.9.8
     */
    boolean promiseResolve(V8ValuePromise v8ValuePromise, V8Value v8Value) {
        return v8Native.promiseResolve(
                handle, v8ValuePromise.getHandle(), v8ValuePromise.getType().getId(),
                v8Value, V8ValueUtils.getV8ValueTypeId(v8Value));
    }

    /**
     * Call Promise.then() by a function fulfilled handle and a function rejected handle.
     *
     * @param <T>                     the type parameter
     * @param iV8ValuePromise         the V8 value promise
     * @param functionFulfilledHandle the function fulfilled handle
     * @param functionRejectedHandle  the function rejected handle
     * @return the result promise
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    <T extends V8ValuePromise> T promiseThen(
            IV8ValuePromise iV8ValuePromise, IV8ValueFunction functionFulfilledHandle,
            IV8ValueFunction functionRejectedHandle) throws JavetException {
        return (T) v8Native.promiseThen(
                handle, iV8ValuePromise.getHandle(), iV8ValuePromise.getType().getId(),
                functionFulfilledHandle.getHandle(),
                functionRejectedHandle == null ? 0L : functionRejectedHandle.getHandle());
    }

    /**
     * Gets a handler from a proxy
     *
     * @param iV8ValueProxy the V8 value proxy
     * @return the handler
     * @throws JavetException the javet exception
     * @since 0.9.6
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    V8ValueObject proxyGetHandler(IV8ValueProxy iV8ValueProxy) throws JavetException {
        return (V8ValueObject) v8Native.proxyGetHandler(
                handle, iV8ValueProxy.getHandle(), iV8ValueProxy.getType().getId());
    }

    /**
     * Gets the target from a proxy.
     *
     * @param iV8ValueProxy the V8 value proxy
     * @return the target
     * @throws JavetException the javet exception
     * @since 0.9.6
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    V8ValueObject proxyGetTarget(IV8ValueProxy iV8ValueProxy) throws JavetException {
        return (V8ValueObject) v8Native.proxyGetTarget(
                handle, iV8ValueProxy.getHandle(), iV8ValueProxy.getType().getId());
    }

    /**
     * Returns whether a proxy is revoked or not.
     *
     * @param iV8ValueProxy the V8 value proxy
     * @return true : revoked, false : not revoked
     * @throws JavetException the javet exception
     * @since 0.9.6
     */
    @SuppressWarnings("RedundantThrows")
    boolean proxyIsRevoked(IV8ValueProxy iV8ValueProxy) throws JavetException {
        return v8Native.proxyIsRevoked(handle, iV8ValueProxy.getHandle(), iV8ValueProxy.getType().getId());
    }

    /**
     * Revokes a proxy.
     *
     * @param iV8ValueProxy the V8 value proxy
     * @throws JavetException the javet exception
     * @since 0.9.6
     */
    @SuppressWarnings("RedundantThrows")
    void proxyRevoke(IV8ValueProxy iV8ValueProxy) throws JavetException {
        v8Native.proxyRevoke(handle, iV8ValueProxy.getHandle(), iV8ValueProxy.getType().getId());
    }

    /**
     * Receives the GC epilogue callback from JNI.
     *
     * @param v8GCTypeValue          the V8 GC type value
     * @param v8GCCallbackFlagsValue the V8 GC callback flags value
     * @since 1.0.3
     */
    void receiveGCEpilogueCallback(int v8GCTypeValue, int v8GCCallbackFlagsValue) {
        final EnumSet<V8GCType> enumSetV8GCType = IEnumBitset.getEnumSet(v8GCTypeValue, V8GCType.class);
        final EnumSet<V8GCCallbackFlags> enumSetV8GCCallbackFlags = IEnumBitset.getEnumSet(
                v8GCCallbackFlagsValue, V8GCCallbackFlags.class, V8GCCallbackFlags.NoGCCallbackFlags);
        for (IJavetGCCallback iJavetGCCallback : gcEpilogueCallbacks) {
            iJavetGCCallback.callback(enumSetV8GCType, enumSetV8GCCallbackFlags);
        }
    }

    /**
     * Receives the GC prologue callback from JNI.
     *
     * @param v8GCTypeValue          the V8 GC type value
     * @param v8GCCallbackFlagsValue the V8 GC callback flags value
     * @since 1.0.3
     */
    void receiveGCPrologueCallback(int v8GCTypeValue, int v8GCCallbackFlagsValue) {
        final EnumSet<V8GCType> enumSetV8GCType = IEnumBitset.getEnumSet(v8GCTypeValue, V8GCType.class);
        final EnumSet<V8GCCallbackFlags> enumSetV8GCCallbackFlags = IEnumBitset.getEnumSet(
                v8GCCallbackFlagsValue, V8GCCallbackFlags.class, V8GCCallbackFlags.NoGCCallbackFlags);
        for (IJavetGCCallback iJavetGCCallback : gcPrologueCallbacks) {
            iJavetGCCallback.callback(enumSetV8GCType, enumSetV8GCCallbackFlags);
        }
    }

    /**
     * Receives the microtasks completed callback from JNI.
     *
     * @since 6.0.1
     */
    void receiveMicrotasksCompletedCallback() {
        for (IJavetMicrotasksCompletedCallback iJavetMicrotasksCompletedCallback : microtasksCompletedCallbacks) {
            iJavetMicrotasksCompletedCallback.callback();
        }
    }

    /**
     * Receives the near heap limit callback from JNI.
     *
     * @param currentHeapLimit the current heap limit in bytes
     * @param initialHeapLimit the initial heap limit in bytes
     * @return the new heap limit in bytes
     * @since 4.1.6
     */
    long receiveNearHeapLimitCallback(long currentHeapLimit, long initialHeapLimit) {
        IJavetNearHeapLimitCallback callback = nearHeapLimitCallback;
        try {
            if (callback != null) {
                return callback.callback(currentHeapLimit, initialHeapLimit);
            }
        } catch (Throwable t) {
            logger.logError(t, "Failed to process near heap limit callback.");
        }
        return currentHeapLimit;
    }

    /**
     * Receives the promise reject callback from JNI.
     *
     * @param event   the event
     * @param promise the promise
     * @param value   the value
     * @since 0.9.1
     */
    void receivePromiseRejectCallback(int event, V8ValuePromise promise, V8Value value) {
        try {
            promiseRejectCallback.callback(JavetPromiseRejectEvent.parse(event), promise, value);
        } catch (Throwable t) {
            logger.logError(t, "Failed to process promise reject callback {0}.", event);
        } finally {
            JavetResourceUtils.safeClose(promise, value);
        }
    }

    /**
     * Remove all callbacks, including the GC callbacks, the microtasks completed callbacks
     * and the near heap limit callback.
     * <p>
     * The native callbacks are unregistered from the current isolate before the Java callbacks are cleared,
     * so that the callbacks added later are registered to the native isolate again.
     *
     * @since 6.0.4
     */
    void removeAllCallbacks() {
        synchronized (gcEpilogueCallbacks) {
            if (!gcEpilogueCallbacks.isEmpty()) {
                v8Native.unregisterGCEpilogueCallback(handle);
                gcEpilogueCallbacks.clear();
            }
        }
        synchronized (gcPrologueCallbacks) {
            if (!gcPrologueCallbacks.isEmpty()) {
                v8Native.unregisterGCPrologueCallback(handle);
                gcPrologueCallbacks.clear();
            }
        }
        synchronized (microtasksCompletedCallbacks) {
            if (!microtasksCompletedCallbacks.isEmpty()) {
                v8Native.unregisterMicrotasksCompletedCallback(handle);
                microtasksCompletedCallbacks.clear();
            }
        }
        setNearHeapLimitCallback(null);
    }

    /**
     * Remove all references.
     *
     * @throws JavetException the javet exception
     * @since 0.8.3
     */
    void removeAllReferences() throws JavetException {
        removeReferences();
        removeCallbackContexts();
        removeV8Modules();
    }

    /**
     * Remove a callback context by a handle.
     *
     * @param handle the handle
     * @since 0.8.3
     */
    public void removeCallbackContext(long handle) {
        synchronized (callbackContextLock) {
            callbackContextMap.remove(handle);
        }
    }

    /**
     * Remove callback contexts.
     *
     * @since 0.8.3
     */
    void removeCallbackContexts() {
        synchronized (callbackContextLock) {
            if (!callbackContextMap.isEmpty()) {
                logger.logWarn("{0} V8 callback context object(s) not recycled.",
                        Integer.toString(callbackContextMap.size()));
                callbackContextMap.clear();
            }
        }
    }

    /**
     * Remove a GC epilogue callback.
     *
     * @param iJavetGCCallback the javet GC callback
     * @since 1.0.3
     */
    public void removeGCEpilogueCallback(IJavetGCCallback iJavetGCCallback) {
        if (!isClosed()) {
            synchronized (gcEpilogueCallbacks) {
                gcEpilogueCallbacks.remove(Objects.requireNonNull(iJavetGCCallback));
                if (gcEpilogueCallbacks.isEmpty()) {
                    v8Native.unregisterGCEpilogueCallback(handle);
                }
            }
        }
    }

    /**
     * Remove a GC prologue callback.
     *
     * @param iJavetGCCallback the javet GC callback
     * @since 1.0.3
     */
    public void removeGCPrologueCallback(IJavetGCCallback iJavetGCCallback) {
        if (!isClosed()) {
            synchronized (gcPrologueCallbacks) {
                gcPrologueCallbacks.remove(Objects.requireNonNull(iJavetGCCallback));
                if (gcPrologueCallbacks.isEmpty()) {
                    v8Native.unregisterGCPrologueCallback(handle);
                }
            }
        }
    }

    /**
     * Remove a JNI global ref by a handle.
     *
     * @param handle the handle
     * @since 0.8.0
     */
    void removeJNIGlobalRef(long handle) {
        if (!isClosed()) {
            v8Native.removeJNIGlobalRef(handle);
        }
    }

    /**
     * Remove a microtasks completed callback.
     *
     * @param iJavetMicrotasksCompletedCallback the javet microtasks completed callback
     * @since 6.0.1
     */
    public void removeMicrotasksCompletedCallback(
            IJavetMicrotasksCompletedCallback iJavetMicrotasksCompletedCallback) {
        if (!isClosed()) {
            synchronized (microtasksCompletedCallbacks) {
                microtasksCompletedCallbacks.remove(Objects.requireNonNull(iJavetMicrotasksCompletedCallback));
                if (microtasksCompletedCallbacks.isEmpty()) {
                    v8Native.unregisterMicrotasksCompletedCallback(handle);
                }
            }
        }
    }

    /**
     * Remove reference.
     *
     * @param iV8ValueReference the V8 value reference
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("RedundantThrows")
    void removeReference(IV8ValueReference iV8ValueReference) throws JavetException {
        final long referenceHandle = iV8ValueReference.getHandle();
        synchronized (referenceLock) {
            if (referenceMap.remove(referenceHandle) != null) {
                final int referenceType = iV8ValueReference.getType().getId();
                if (referenceType == V8ValueType.Module.getId()) {
                    removeV8Module((IV8Module) iV8ValueReference);
                }
                v8Native.removeReferenceHandle(handle, referenceHandle, referenceType);
            }
        }
        if (gcScheduled) {
            lowMemoryNotification();
            gcScheduled = false;
        }
    }

    /**
     * Remove all references.
     *
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    void removeReferences() throws JavetException {
        synchronized (referenceLock) {
            if (!referenceMap.isEmpty()) {
                final int referenceCount = getReferenceCount();
                final int v8ModuleCount = getV8ModuleCount();
                int weakReferenceCount = 0;
                for (IV8ValueReference iV8ValueReference : new ArrayList<>(referenceMap.values())) {
                    if (iV8ValueReference instanceof IV8ValueObject) {
                        IV8ValueObject iV8ValueObject = (IV8ValueObject) iV8ValueReference;
                        if (iV8ValueObject.isWeak()) {
                            ++weakReferenceCount;
                        }
                    }
                    iV8ValueReference.close(true);
                }
                if (v8ModuleCount + weakReferenceCount < referenceCount) {
                    logger.logWarn("{0} V8 object(s) not recycled, {1} weak, {2} module(s).",
                            Integer.toString(referenceCount),
                            Integer.toString(weakReferenceCount),
                            Integer.toString(v8ModuleCount));
                } else {
                    logger.logDebug("{0} V8 object(s) not recycled, {1} weak, {2} module(s).",
                            Integer.toString(referenceCount),
                            Integer.toString(weakReferenceCount),
                            Integer.toString(v8ModuleCount));
                }
                referenceMap.clear();
            }
        }
    }

    /**
     * Remove a V8 inspector.
     *
     * @param v8Inspector the V8 inspector
     * @since 6.0.4
     */
    void removeV8Inspector(V8Inspector v8Inspector) {
        v8InspectorMap.remove(v8Inspector.getSessionId(), v8Inspector);
    }

    /**
     * Close and remove all V8 inspectors.
     *
     * @throws JavetException the javet exception
     * @since 6.0.4
     */
    void removeV8Inspectors() throws JavetException {
        for (V8Inspector v8Inspector : v8InspectorMap.values()) {
            v8Inspector.close();
        }
        v8InspectorMap.clear();
    }

    /**
     * Remove a V8 module by a resource name and force close flag.
     * <p>
     * It removes whichever module is cached with the resource name.
     *
     * @param resourceName the resource name
     * @param forceClose   the force close
     * @throws JavetException the javet exception
     * @since 0.9.12
     */
    public void removeV8Module(String resourceName, boolean forceClose) throws JavetException {
        IV8Module iV8Module;
        synchronized (v8ModuleLock) {
            iV8Module = v8ModuleMap.remove(resourceName);
        }
        if (forceClose && iV8Module != null) {
            iV8Module.close(true);
        }
    }

    /**
     * Remove a V8 module by a resource name.
     *
     * @param resourceName the resource name
     * @throws JavetException the javet exception
     * @since 0.9.4
     */
    public void removeV8Module(String resourceName) throws JavetException {
        removeV8Module(resourceName, false);
    }

    /**
     * Remove a V8 module.
     * <p>
     * It removes the module only if the module itself is cached,
     * so another module cached with the same resource name is kept.
     *
     * @param iV8Module the V8 module
     * @throws JavetException the javet exception
     * @since 0.9.4
     */
    public void removeV8Module(IV8Module iV8Module) throws JavetException {
        removeV8Module(iV8Module, false);
    }

    /**
     * Remove a V8 module by a force close flag.
     * <p>
     * It removes the module only if the module itself is cached,
     * so another module cached with the same resource name is kept.
     * The module is force closed only if it is removed.
     *
     * @param iV8Module  the V8 module
     * @param forceClose the force close
     * @throws JavetException the javet exception
     * @since 0.9.4
     */
    public void removeV8Module(IV8Module iV8Module, boolean forceClose) throws JavetException {
        final String resourceName = iV8Module.getResourceName();
        boolean removed = false;
        synchronized (v8ModuleLock) {
            // The module only removes its own entry, because another module may have replaced it.
            if (v8ModuleMap.get(resourceName) == iV8Module) {
                v8ModuleMap.remove(resourceName);
                removed = true;
            }
        }
        if (forceClose && removed) {
            iV8Module.close(true);
        }
    }

    /**
     * Remove all V8 modules.
     *
     * @throws JavetException the javet exception
     * @since 0.9.3
     */
    public void removeV8Modules() throws JavetException {
        removeV8Modules(false);
    }

    /**
     * Remove all V8 modules by a force close flag.
     *
     * @param forceClose the force close
     * @throws JavetException the javet exception
     * @since 0.8.3
     */
    public void removeV8Modules(boolean forceClose) throws JavetException {
        final List<IV8Module> iV8Modules;
        synchronized (v8ModuleLock) {
            if (v8ModuleMap.isEmpty()) {
                return;
            }
            // Closing a module removes it from the map, so the modules are closed after the map is cleared.
            iV8Modules = new ArrayList<>(v8ModuleMap.values());
            v8ModuleMap.clear();
        }
        logger.logWarn("{0} V8 module(s) not recycled.", Integer.toString(iV8Modules.size()));
        for (IV8Module iV8Module : iV8Modules) {
            logger.logWarn("  V8 module: {0}", iV8Module.getResourceName());
            if (forceClose) {
                iV8Module.close(true);
            }
        }
    }

    /**
     * Report pending messages.
     *
     * @return true : reported, false : not reported
     * @throws JavetException the javet exception
     * @since 1.0.4
     */
    @SuppressWarnings("RedundantThrows")
    public boolean reportPendingMessages() throws JavetException {
        if (!isClosed()) {
            return v8Native.reportPendingMessages(handle);
        }
        return false;
    }

    /**
     * Requests GC for testing.
     * Note: --expose_gc must be set.
     *
     * @param fullGC true : Full GC, false : Minor GC
     * @since 0.8.0
     */
    public void requestGarbageCollectionForTesting(boolean fullGC) {
        if (!isClosed()) {
            v8Native.requestGarbageCollectionForTesting(handle, fullGC);
        }
    }

    /**
     * Resets the V8 context.
     * <p>
     * This is a light-weight and recommended reset.
     * In Node.js mode, runtimes configured for snapshot creation or restored
     * from a snapshot require a full isolate reset using the current runtime options.
     * <p>
     * All the callbacks, including the GC callbacks, the microtasks completed callbacks
     * and the near heap limit callback, are removed. Add them again after the reset if they are still needed.
     * <p>
     * If the replacement cannot be created, e.g. the snapshot blob in the runtime options
     * is invalid, the runtime is closed and {@link JavetError#RuntimeResetFailure} is thrown.
     *
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    public void resetContext() throws JavetException {
        // The isolate of a Node.js snapshot runtime is replaced, so other threads must not access it till the reset is done.
        closeLock.lock();
        try {
            if (!isClosed()) {
                removeAllReferences();
                // The inspector is replaced together with the isolate of a Node.js snapshot runtime.
                if (jsRuntimeType.isNode()
                        && (runtimeOptions.isCreateSnapshotEnabled() || runtimeOptions.getSnapshotBlob() != null)) {
                    removeV8Inspectors();
                }
                // The callbacks are removed even if the isolate is kept, so that every reset behaves the same.
                removeAllCallbacks();
                if (!v8Native.resetV8Context(handle, runtimeOptions)) {
                    // The native isolate and context are disposed, so the runtime cannot be used any more.
                    close(true);
                    throw new JavetException(JavetError.RuntimeResetFailure);
                }
            }
        } finally {
            closeLock.unlock();
        }
    }

    /**
     * Resets the V8 isolate.
     * <p>
     * This is a heavy reset. Please avoid using it in performance sensitive scenario.
     * <p>
     * All the callbacks, including the GC callbacks, the microtasks completed callbacks
     * and the near heap limit callback, are removed. Add them again after the reset if they are still needed.
     * <p>
     * If the replacement cannot be created, e.g. the snapshot blob in the runtime options
     * is invalid, the runtime is closed and {@link JavetError#RuntimeResetFailure} is thrown.
     *
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("UnusedReturnValue")
    public void resetIsolate() throws JavetException {
        // The isolate is replaced, so other threads must not access it till the reset is done.
        closeLock.lock();
        try {
            if (!isClosed()) {
                removeAllReferences();
                // The inspector is replaced together with the isolate.
                removeV8Inspectors();
                // The new isolate has no native callbacks, so the Java callbacks are removed as well.
                removeAllCallbacks();
                if (!v8Native.resetV8Isolate(handle, runtimeOptions)) {
                    // The native isolate and context are disposed, so the runtime cannot be used any more.
                    close(true);
                    throw new JavetException(JavetError.RuntimeResetFailure);
                }
            }
        } finally {
            closeLock.unlock();
        }
    }

    /**
     * Tests whether 2 objects are the same in value.
     *
     * @param iV8ValueObject1 the V8 value object 1
     * @param iV8ValueObject2 the V8 value object 2
     * @return true : same, false : not same
     * @since 0.8.4
     */
    boolean sameValue(IV8ValueObject iV8ValueObject1, IV8ValueObject iV8ValueObject2) {
        return v8Native.sameValue(handle, iV8ValueObject1.getHandle(), iV8ValueObject2.getHandle());
    }

    /**
     * Get cached data from a script.
     *
     * @param iV8Script the V8 script
     * @return the cached data
     * @throws JavetException the javet exception
     * @since 2.0.3
     */
    @SuppressWarnings("RedundantThrows")
    byte[] scriptGetCachedData(IV8Script iV8Script) throws JavetException {
        return v8Native.scriptGetCachedData(handle, iV8Script.getHandle(), iV8Script.getType().getId());
    }

    /**
     * Get resource name from a script.
     *
     * @param iV8Script the V8 script
     * @return the resource name
     * @throws JavetException the javet exception
     * @since 3.1.0
     */
    @SuppressWarnings("RedundantThrows")
    String scriptGetResourceName(IV8Script iV8Script) throws JavetException {
        return v8Native.scriptGetResourceName(handle, iV8Script.getHandle(), iV8Script.getType().getId());
    }

    /**
     * Run a script.
     *
     * @param <T>            the type parameter
     * @param iV8Script      the V8 script
     * @param resultRequired the result required
     * @return the result
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    <T extends V8Value> T scriptRun(
            IV8Script iV8Script, boolean resultRequired) throws JavetException {
        return (T) v8Native.scriptRun(
                handle, iV8Script.getHandle(), iV8Script.getType().getId(), resultRequired);
    }

    /**
     * Add a value to a set.
     *
     * @param iV8ValueSet the V8 value set
     * @param key         the key
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("RedundantThrows")
    void setAdd(IV8ValueSet iV8ValueSet, V8Value key) throws JavetException {
        v8Native.setAdd(
                handle, iV8ValueSet.getHandle(), iV8ValueSet.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key));
    }

    /**
     * Convert set to array.
     *
     * @param iV8ValueSet the V8 value set
     * @return the V8 value array
     * @throws JavetException the javet exception
     * @since 3.0.4
     */
    @SuppressWarnings("RedundantThrows")
    @CheckReturnValue
    V8ValueArray setAsArray(IV8ValueSet iV8ValueSet) throws JavetException {
        return (V8ValueArray) v8Native.setAsArray(handle, iV8ValueSet.getHandle(), iV8ValueSet.getType().getId());
    }

    /**
     * Sets battery saver mode enabled or disabled.
     * <p>
     * Battery saver mode optimizes V8 to reduce total CPU cycles spent.
     * This can be toggled at runtime by the embedder.
     *
     * @param enabled true to enable battery saver mode, false to disable
     * @since 5.0.3
     */
    public void setBatterySaverModeEnabled(boolean enabled) {
        if (!isClosed()) {
            v8Native.setBatterySaverModeEnabled(handle, enabled);
        }
    }

    /**
     * Clear the set.
     *
     * @param iV8ValueSet the V8 value set
     * @since 3.0.4
     */
    void setClear(IV8ValueSet iV8ValueSet) {
        v8Native.setClear(handle, iV8ValueSet.getHandle(), iV8ValueSet.getType().getId());
    }

    /**
     * Sets converter.
     *
     * @param converter the converter
     * @since 0.9.1
     */
    public void setConverter(IJavetConverter converter) {
        this.converter = Objects.requireNonNull(converter);
    }

    /**
     * Delete a key from a set.
     *
     * @param iV8ValueSet the V8 value set
     * @param key         the key
     * @return true : deleted, false : key is not found
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean setDelete(IV8ValueSet iV8ValueSet, V8Value key) throws JavetException {
        return v8Native.setDelete(
                handle, iV8ValueSet.getHandle(), iV8ValueSet.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key));
    }

    /**
     * Sets GC scheduled.
     *
     * @param gcScheduled the GC scheduled
     * @since 0.9.1
     */
    public void setGCScheduled(boolean gcScheduled) {
        this.gcScheduled = gcScheduled;
    }

    /**
     * Gets size from a set.
     *
     * @param iV8ValueSet the V8 value set
     * @return the size
     * @throws JavetException the javet exception
     * @since 0.7.0
     */
    @SuppressWarnings("RedundantThrows")
    int setGetSize(IV8ValueSet iV8ValueSet) throws JavetException {
        return v8Native.setGetSize(handle, iV8ValueSet.getHandle(), iV8ValueSet.getType().getId());
    }

    /**
     * Has a property in a set.
     *
     * @param iV8ValueSet the V8 value set
     * @param key         the key
     * @return true : yes, false : no
     * @throws JavetException the javet exception
     * @since 2.2.0
     */
    @SuppressWarnings("RedundantThrows")
    boolean setHas(IV8ValueSet iV8ValueSet, V8Value key) throws JavetException {
        return v8Native.setHas(
                handle, iV8ValueSet.getHandle(), iV8ValueSet.getType().getId(),
                key, V8ValueUtils.getV8ValueTypeId(key));
    }

    /**
     * Sets logger.
     *
     * @param logger the logger
     * @since 0.9.1
     */
    public void setLogger(IJavetLogger logger) {
        this.logger = Objects.requireNonNull(logger);
    }

    /**
     * Sets memory saver mode enabled or disabled.
     * <p>
     * Memory saver mode optimizes V8 to reduce memory consumption.
     * This can be enabled through embedder configuration or V8 flags.
     *
     * @param enabled true to enable memory saver mode, false to disable
     * @since 5.0.3
     */
    public void setMemorySaverModeEnabled(boolean enabled) {
        if (!isClosed()) {
            v8Native.setMemorySaverModeEnabled(handle, enabled);
        }
    }

    /**
     * Sets the microtasks policy of the V8 isolate.
     * <p>
     * Switching to {@link V8MicrotasksPolicy#Explicit} stops V8 from draining the microtask
     * queue on its own, so {@link #performMicrotaskCheckpoint()} (or {@link #await()}) has to
     * be called for the pending promise jobs to run.
     * <p>
     * {@link V8MicrotasksPolicy#Scoped} is not supported because Javet never creates a
     * <code>v8::MicrotasksScope</code>.
     *
     * @param microtasksPolicy the V8 microtasks policy
     * @throws JavetException the javet exception
     * @since 6.0.1
     */
    public void setMicrotasksPolicy(V8MicrotasksPolicy microtasksPolicy) throws JavetException {
        if (Objects.requireNonNull(microtasksPolicy) == V8MicrotasksPolicy.Scoped) {
            throw new JavetException(
                    JavetError.NotSupported,
                    SimpleMap.of(PARAMETER_FEATURE, "Microtasks policy " + microtasksPolicy.getName()));
        }
        if (!isClosed()) {
            v8Native.setMicrotasksPolicy(handle, microtasksPolicy.getId());
        }
    }

    /**
     * Sets near heap limit callback.
     *
     * @param nearHeapLimitCallback the near heap limit callback
     * @since 4.1.6
     */
    public void setNearHeapLimitCallback(IJavetNearHeapLimitCallback nearHeapLimitCallback) {
        if (!isClosed()) {
            if (this.nearHeapLimitCallback == null) {
                if (nearHeapLimitCallback != null) {
                    this.nearHeapLimitCallback = nearHeapLimitCallback;
                    v8Native.registerNearHeapLimitCallback(handle);
                }
            } else {
                if (this.nearHeapLimitCallback == nearHeapLimitCallback) {
                    // Do nothing if the same callback is set.
                } else if (nearHeapLimitCallback != null) {
                    // The native callback calls whichever callback is set, so it is not registered again.
                    // V8 aborts the process if the same native callback is registered twice.
                    this.nearHeapLimitCallback = nearHeapLimitCallback;
                } else {
                    long defaultHeapLimit = this.nearHeapLimitCallback.getDefaultHeapLimit();
                    v8Native.unregisterNearHeapLimitCallback(handle, defaultHeapLimit);
                    this.nearHeapLimitCallback = null;
                }
            }
        }
    }

    /**
     * Sets the priority of the V8 isolate.
     * <p>
     * The priority indicates the importance of the isolate's content to the user
     * and affects performance optimizations such as efficiency mode.
     *
     * @param priority the V8 priority
     * @since 5.0.3
     */
    public void setPriority(V8Priority priority) {
        if (!isClosed()) {
            v8Native.setPriority(handle, Objects.requireNonNull(priority).getId());
        }
    }

    /**
     * Sets promise reject callback.
     *
     * @param promiseRejectCallback the promise reject callback
     * @since 0.9.1
     */
    public void setPromiseRejectCallback(IJavetPromiseRejectCallback promiseRejectCallback) {
        this.promiseRejectCallback = Objects.requireNonNull(promiseRejectCallback);
    }

    /**
     * Sets V8 module resolver.
     *
     * @param v8ModuleResolver the V8 module resolver
     * @since 0.9.3
     */
    public void setV8ModuleResolver(IV8ModuleResolver v8ModuleResolver) {
        this.v8ModuleResolver = v8ModuleResolver;
    }

    /**
     * Sets a reference to weak.
     *
     * @param iV8ValueReference the V8 value reference
     * @since 0.8.4
     */
    void setWeak(IV8ValueReference iV8ValueReference) {
        v8Native.setWeak(handle, iV8ValueReference.getHandle(), iV8ValueReference.getType().getId(), iV8ValueReference);
    }

    /**
     * Tests whether 2 objects are strict equal.
     *
     * @param iV8ValueObject1 the V8 value object 1
     * @param iV8ValueObject2 the V8 value object 2
     * @return true : strict equal, false: not strict equal
     * @since 0.8.4
     */
    boolean strictEquals(IV8ValueObject iV8ValueObject1, IV8ValueObject iV8ValueObject2) {
        return v8Native.strictEquals(handle, iV8ValueObject1.getHandle(), iV8ValueObject2.getHandle());
    }

    /**
     * From string object to string.
     *
     * @param v8ValueStringObject the V8 value string object
     * @return the V8 value string
     * @since 3.0.4
     */
    V8ValueString stringObjectValueOf(V8ValueStringObject v8ValueStringObject) {
        return (V8ValueString) v8Native.stringObjectValueOf(
                handle, Objects.requireNonNull(v8ValueStringObject).getHandle(), v8ValueStringObject.getType().getId());
    }

    /**
     * Symbol description.
     *
     * @param v8ValueSymbol the V8 value symbol
     * @return the description
     * @since 3.0.4
     */
    String symbolDescription(V8ValueSymbol v8ValueSymbol) {
        return v8Native.symbolDescription(
                handle, Objects.requireNonNull(v8ValueSymbol).getHandle(), v8ValueSymbol.getType().getId());
    }

    /**
     * From symbol object to symbol.
     *
     * @param v8ValueSymbolObject the V8 value symbol object
     * @return the V8 value symbol
     * @since 3.0.4
     */
    V8ValueSymbol symbolObjectValueOf(V8ValueSymbolObject v8ValueSymbolObject) {
        return (V8ValueSymbol) v8Native.symbolObjectValueOf(
                handle, Objects.requireNonNull(v8ValueSymbolObject).getHandle(), v8ValueSymbolObject.getType().getId());
    }

    /**
     * From symbol to symbol object.
     *
     * @param v8ValueSymbol the V8 value symbol
     * @return the V8 value symbol object
     * @since 3.0.4
     */
    V8ValueSymbolObject symbolToObject(V8ValueSymbol v8ValueSymbol) {
        return (V8ValueSymbolObject) v8Native.symbolToObject(
                handle, Objects.requireNonNull(v8ValueSymbol).getHandle(), v8ValueSymbol.getType().getId());
    }

    /**
     * Terminate execution in the synchronous mode.
     *
     * @since 0.8.0
     */
    public void terminateExecution() {
        terminateExecution(V8RuntimeTerminationMode.Synchronous);
    }

    /**
     * Terminate execution in either the asynchronous mode or the synchronous mode.
     * <p>
     * Asynchronous mode: A new thread is created to terminate the execution.
     * Synchronous mode: Current thread is used to terminate the execution.
     * <p>
     * It forcefully terminates the current thread of JavaScript execution
     * in the given isolate.
     * <p>
     * It can be used by any thread even if that thread has not
     * acquired the V8 lock with a Locker object. It waits while the runtime
     * is being reset or closed by another thread.
     *
     * @param v8RuntimeTerminationMode the V8 runtime termination type
     * @since 4.1.6
     */
    public void terminateExecution(V8RuntimeTerminationMode v8RuntimeTerminationMode) {
        if (!isClosed()) {
            switch (Objects.requireNonNull(v8RuntimeTerminationMode)) {
                case Asynchronous:
                    Executors.newSingleThreadExecutor().execute(() -> {
                        // The runtime may have been closed before this thread runs.
                        closeLock.lock();
                        try {
                            if (!isClosed()) {
                                v8Native.terminateExecution(handle);
                            }
                        } finally {
                            closeLock.unlock();
                        }
                    });
                    break;
                case Synchronous:
                    // The native isolate may be disposed or replaced by a reset or a close on another thread.
                    closeLock.lock();
                    try {
                        if (!isClosed()) {
                            v8Native.terminateExecution(handle);
                        }
                    } finally {
                        closeLock.unlock();
                    }
                    break;
                default:
                    logger.logWarn("Unknown termination type: " + v8RuntimeTerminationMode.name());
                    break;
            }
        }
    }

    /**
     * Throw error.
     *
     * @param v8ValueErrorType the V8 value error type
     * @param message          the message
     * @return true : thrown, false : not thrown
     * @since 3.0.4
     */
    public boolean throwError(V8ValueErrorType v8ValueErrorType, String message) {
        if (!isClosed()) {
            return v8Native.throwError(
                    handle, Objects.requireNonNull(v8ValueErrorType).getId(), Objects.requireNonNull(message));
        }
        return false;
    }

    /**
     * Throw error.
     *
     * @param errorObject the error object
     * @return true : thrown, false : not thrown
     * @throws JavetException the javet exception
     * @since 3.0.4
     */
    public boolean throwError(Object errorObject) throws JavetException {
        try (V8VirtualValue v8VirtualValue = new V8VirtualValue(
                this, getConverter(), Objects.requireNonNull(errorObject))) {
            return throwError(v8VirtualValue.get());
        }
    }

    /**
     * Throw error.
     *
     * @param errorV8Value the error v 8 value
     * @return true : thrown, false : not thrown
     * @since 3.0.4
     */
    public boolean throwError(V8Value errorV8Value) {
        if (!isClosed()) {
            assert !(errorV8Value instanceof V8Context) : ERROR_VALUE_CANNOT_BE_A_V_8_CONTEXT;
            assert !(errorV8Value instanceof V8Module) : ERROR_VALUE_CANNOT_BE_A_V_8_MODULE;
            assert !(errorV8Value instanceof V8Script) : ERROR_VALUE_CANNOT_BE_A_V_8_SCRIPT;
            return v8Native.throwError(
                    handle, Objects.requireNonNull(errorV8Value), V8ValueUtils.getV8ValueTypeId(errorV8Value));
        }
        return false;
    }

    @Override
    public <T, V extends V8Value> T toObject(V v8Value) throws JavetException {
        return converter.toObject(v8Value);
    }

    /**
     * Call toString().
     *
     * @param iV8ValueReference the V8 value reference
     * @return the string
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    @SuppressWarnings("RedundantThrows")
    String toString(IV8ValueReference iV8ValueReference) throws JavetException {
        return v8Native.toString(handle, iV8ValueReference.getHandle(), iV8ValueReference.getType().getId());
    }

    @Override
    @CheckReturnValue
    public <T, V extends V8Value> V toV8Value(T object) throws JavetException {
        return converter.toV8Value(this, object);
    }

    /**
     * Copies the raw bytes covered by a V8 typed array.
     *
     * @param iV8ValueTypedArray the V8 typed array
     * @return the copied bytes
     * @throws JavetException if the copy fails
     * @since 6.0.6
     */
    @SuppressWarnings("RedundantThrows")
    byte[] typedArrayCopyContents(IV8ValueTypedArray iV8ValueTypedArray) throws JavetException {
        return v8Native.typedArrayCopyContents(handle, iV8ValueTypedArray.getHandle(), iV8ValueTypedArray.getType().getId());
    }
}
