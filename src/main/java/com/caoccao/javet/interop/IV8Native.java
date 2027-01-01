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

import java.nio.ByteBuffer;

/**
 * The interface V8 native.
 *
 * @since 0.8.0
 */
public interface IV8Native {

    /**
     * Allow or disallow eval() and new Function() in the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param allow           whether to allow code generation from strings
     * @since 0.8.0
     */
    void allowCodeGenerationFromStrings(long v8RuntimeHandle, boolean allow);

    /**
     * Copy bytes between V8 array buffers.
     *
     * @param v8RuntimeHandle     the V8 runtime handle
     * @param sourceV8ValueHandle the source array buffer handle
     * @param sourceStart         the starting byte offset in the source
     * @param bytesToCopy         the maximum number of bytes to copy
     * @param targetV8ValueHandle the target array buffer handle
     * @param targetStart         the starting byte offset in the target
     * @return the number of bytes copied
     * @since 6.0.6
     */
    int arrayBufferCopyBytes(
            long v8RuntimeHandle, long sourceV8ValueHandle, int sourceStart, int bytesToCopy,
            long targetV8ValueHandle, int targetStart);

    /**
     * Create a new ArrayBuffer with the given length.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param length          the length of the array buffer
     * @return the result
     * @since 2.2.0
     */
    Object arrayBufferCreate(long v8RuntimeHandle, int length);

    /**
     * Create a new ArrayBuffer backed by the given ByteBuffer.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param byteBuffer      the byte buffer
     * @return the result
     * @since 2.2.0
     */
    Object arrayBufferCreate(long v8RuntimeHandle, ByteBuffer byteBuffer);

    /**
     * Get the current byte length of an array buffer.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the array buffer handle
     * @return the current byte length, or zero if detached
     * @since 6.0.6
     */
    int arrayBufferGetByteLength(long v8RuntimeHandle, long v8ValueHandle);

    /**
     * Get the maximum byte length of an array buffer.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the array buffer handle
     * @return the maximum byte length, or zero if detached
     * @since 6.0.6
     */
    long arrayBufferGetMaxByteLength(long v8RuntimeHandle, long v8ValueHandle);

    /**
     * Check whether an array buffer is detachable.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the array buffer handle
     * @return true if detachable
     * @since 6.0.6
     */
    boolean arrayBufferIsDetachable(long v8RuntimeHandle, long v8ValueHandle);

    /**
     * Check whether an array buffer has been detached.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the array buffer handle
     * @return true if detached
     * @since 6.0.6
     */
    boolean arrayBufferIsDetached(long v8RuntimeHandle, long v8ValueHandle);

    /**
     * Check whether the contents of an array buffer are immutable.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the array buffer handle
     * @return true if immutable
     * @since 6.0.6
     */
    boolean arrayBufferIsImmutable(long v8RuntimeHandle, long v8ValueHandle);

    /**
     * Check whether an array buffer is resizable or growable by JavaScript.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the array buffer handle
     * @return true if resizable or growable
     * @since 6.0.6
     */
    boolean arrayBufferIsResizableByUserJavaScript(long v8RuntimeHandle, long v8ValueHandle);

    /**
     * Get the backing buffer of a typed array or DataView.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the underlying ArrayBuffer or SharedArrayBuffer
     * @since 6.0.6
     */
    Object arrayBufferViewGetBuffer(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Create a new empty Array.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return the result
     * @since 2.2.0
     */
    Object arrayCreate(long v8RuntimeHandle);

    /**
     * Get the length of an Array.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the length
     * @since 2.2.0
     */
    int arrayGetLength(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Pump the message loop with the given await mode.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8AwaitMode     the V8 await mode
     * @return true if successful
     * @since 2.0.4
     */
    boolean await(long v8RuntimeHandle, int v8AwaitMode);

    /**
     * Batch get elements from an Array within the given index range.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param v8Values        the V8 values array
     * @param startIndex      the start index
     * @param endIndex        the end index
     * @return the number of items processed
     * @since 2.2.0
     */
    int batchArrayGet(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object[] v8Values, int startIndex, int endIndex);

    /**
     * Batch get properties from an Object by keys.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param v8ValueKeys     the V8 value keys
     * @param v8ValueKeyTypes the V8 value key types
     * @param v8ValueValues   the V8 value values
     * @param length          the length
     * @return the number of items processed
     * @since 5.0.10
     */
    int batchObjectGet(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object[] v8ValueKeys, int[] v8ValueKeyTypes, Object[] v8ValueValues, int length);

    /**
     * Create a Boolean object wrapper.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param booleanValue    the boolean value
     * @return the result
     * @since 3.0.4
     */
    Object booleanObjectCreate(long v8RuntimeHandle, boolean booleanValue);

    /**
     * Get the primitive value of a Boolean object.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 3.0.4
     */
    Object booleanObjectValueOf(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Cancel a pending terminate execution request.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @since 5.0.2
     */
    void cancelTerminateExecution(long v8RuntimeHandle);

    /**
     * Clear internal statistics.
     * @since 0.8.3
     */
    void clearInternalStatistic();

    /**
     * Clear the weak reference for a V8 value.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @since 0.8.0
     */
    void clearWeak(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Clone a V8 value, optionally as a reference copy.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param referenceCopy   whether to create a reference copy
     * @return the result
     * @since 2.0.2
     */
    Object cloneV8Value(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, boolean referenceCopy);

    /**
     * Close and dispose a V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return true if the runtime is closed, false if it is already closing or closed
     * @since 5.0.10
     */
    boolean closeV8Runtime(long v8RuntimeHandle);

    /**
     * Get a value from a Context at the given index.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param index           the index
     * @return the result
     * @since 2.0.1
     */
    Object contextGet(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, int index);

    /**
     * Get the length of a Context.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the length
     * @since 2.0.1
     */
    int contextGetLength(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Check if a Context matches the given context type.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param contextTypeId   the context type ID
     * @return true if the context matches the type
     * @since 2.0.1
     */
    boolean contextIsContextType(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, int contextTypeId);

    /**
     * Set the length of a Context.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param length          the length
     * @return true if successful
     * @since 2.0.1
     */
    boolean contextSetLength(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, int length);

    /**
     * Create a V8 inspector session.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8Inspector     the V8 inspector object
     * @param name            the name
     * @param waitForDebugger whether to wait for debugger
     * @return the inspector session ID
     * @since 5.0.5
     */
    int createV8Inspector(long v8RuntimeHandle, Object v8Inspector, String name, boolean waitForDebugger);

    /**
     * Create a new V8 runtime with the given options.
     *
     * @param runtimeOptions the runtime options
     * @return the V8 runtime handle, or 0 if the runtime cannot be created
     * @since 1.0.0
     */
    long createV8Runtime(Object runtimeOptions);

    /**
     * Create a DataView over the entire ArrayBuffer or SharedArrayBuffer.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the array buffer handle
     * @return the DataView
     * @since 6.0.6
     */
    Object dataViewCreate(long v8RuntimeHandle, long v8ValueHandle);

    /**
     * Create a Number object wrapper from a double.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param doubleValue     the double value
     * @return the result
     * @since 3.0.4
     */
    Object doubleObjectCreate(long v8RuntimeHandle, double doubleValue);

    /**
     * Get the primitive value of a Number object created from a double.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 3.0.4
     */
    Object doubleObjectValueOf(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Check if two V8 values are equal (==).
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle1  the first V8 value handle
     * @param v8ValueType1    the first V8 value type
     * @param v8ValueHandle2  the second V8 value handle
     * @param v8ValueType2    the second V8 value type
     * @return true if the values are equal
     * @since 5.0.10
     */
    boolean equals(
            long v8RuntimeHandle, long v8ValueHandle1, int v8ValueType1,
            long v8ValueHandle2, int v8ValueType2);

    /**
     * Create a new Error object with the given type and message.
     *
     * @param v8RuntimeHandle    the V8 runtime handle
     * @param v8ValueErrorTypeId the V8 value error type ID
     * @param message            the message
     * @return the result
     * @since 3.0.4
     */
    Object errorCreate(long v8RuntimeHandle, int v8ValueErrorTypeId, String message);

    /**
     * Call a Function with the given receiver and arguments.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param receiver        the receiver object
     * @param receiverType    the receiver type
     * @param returnResult    whether to return the result
     * @param values          the argument values
     * @param valueTypes      the value types
     * @return the result
     * @since 5.0.10
     */
    Object functionCall(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object receiver, int receiverType, boolean returnResult, Object[] values, int[] valueTypes);

    /**
     * Call a Function as a constructor with the given arguments.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param values          the argument values
     * @param valueTypes      the value types
     * @return the result
     * @since 5.0.10
     */
    Object functionCallAsConstructor(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object[] values, int[] valueTypes);

    /**
     * Check if a Function's compiled code can be discarded.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return true if the compiled code can be discarded
     * @since 2.0.1
     */
    boolean functionCanDiscardCompiled(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Compile a Function from source code with optional cached data.
     *
     * @param v8RuntimeHandle       the V8 runtime handle
     * @param script                the script source code
     * @param cachedData            the cached data
     * @param resourceName          the resource name
     * @param resourceLineOffset    the resource line offset
     * @param resourceColumnOffset  the resource column offset
     * @param scriptId              the script ID
     * @param wasm                  whether the script is WebAssembly
     * @param arguments             the argument names
     * @param contextExtensions     the context extensions
     * @param contextExtensionTypes the context extension types
     * @return the result
     * @since 5.0.10
     */
    Object functionCompile(
            long v8RuntimeHandle, String script, byte[] cachedData,
            String resourceName, int resourceLineOffset, int resourceColumnOffset,
            int scriptId, boolean wasm,
            String[] arguments, Object[] contextExtensions, int[] contextExtensionTypes);

    /**
     * Copy scope info from a source Function to a target Function.
     *
     * @param v8RuntimeHandle     the V8 runtime handle
     * @param targetV8ValueHandle the target V8 value handle
     * @param targetV8ValueType   the target V8 value type
     * @param sourceV8ValueHandle the source V8 value handle
     * @param sourceV8ValueType   the source V8 value type
     * @return true if successful
     * @since 2.0.1
     */
    boolean functionCopyScopeInfoFrom(
            long v8RuntimeHandle,
            long targetV8ValueHandle, int targetV8ValueType,
            long sourceV8ValueHandle, int sourceV8ValueType);

    /**
     * Create a new Function from a callback context.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param callbackContext the callback context
     * @return the result
     * @since 2.2.0
     */
    Object functionCreate(long v8RuntimeHandle, Object callbackContext);

    /**
     * Discard the compiled code of a Function.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return true if successful
     * @since 2.0.1
     */
    boolean functionDiscardCompiled(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the argument names of a Function.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the argument names
     * @since 2.0.3
     */
    String[] functionGetArguments(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the cached compiled data of a Function.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the cached data
     * @since 2.2.0
     */
    byte[] functionGetCachedData(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the context of a Function.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 2.0.1
     */
    Object functionGetContext(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the internal properties of a Function.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 2.2.0
     */
    Object functionGetInternalProperties(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the JS function type of a Function.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the JS function type
     * @since 2.2.0
     */
    int functionGetJSFunctionType(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the JS scope type of a Function.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the JS scope type
     * @since 2.2.0
     */
    int functionGetJSScopeType(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the scope info objects of a Function.
     *
     * @param v8RuntimeHandle        the V8 runtime handle
     * @param v8ValueHandle          the V8 value handle
     * @param v8ValueType            the V8 value type
     * @param includeGlobalVariables whether to include global variables
     * @param includeScopeTypeGlobal whether to include global scope type
     * @return the result
     * @since 2.0.2
     */
    Object functionGetScopeInfos(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            boolean includeGlobalVariables, boolean includeScopeTypeGlobal);

    /**
     * Get the script metadata of a Function.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the script metadata, or null if unavailable
     * @since 6.0.6
     */
    Object functionGetScriptMetadata(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the script source object of a Function.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 2.0.1
     */
    Object functionGetScriptSource(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the source code string of a Function.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the source code string
     * @since 2.0.1
     */
    String functionGetSourceCode(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Check if a Function is compiled.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return true if the function is compiled
     * @since 2.0.1
     */
    boolean functionIsCompiled(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Check if a Function is wrapped.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return true if the function is wrapped
     * @since 2.0.3
     */
    boolean functionIsWrapped(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Set the context of a Function.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param v8Context       the V8 context
     * @param v8ContextType   the V8 context type
     * @return true if successful
     * @since 5.0.10
     */
    boolean functionSetContext(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object v8Context, int v8ContextType);

    /**
     * Set the script source object of a Function.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param scriptSource    the script source object
     * @param cloneScript     whether to clone the script
     * @return true if successful
     * @since 2.0.1
     */
    boolean functionSetScriptSource(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object scriptSource, boolean cloneScript);

    /**
     * Set the source code string of a Function.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param sourceCode      the source code string
     * @param cloneScript     whether to clone the script
     * @return true if successful
     * @since 2.0.1
     */
    boolean functionSetSourceCode(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, String sourceCode, boolean cloneScript);

    /**
     * Get the global object of the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return the result
     * @since 0.8.0
     */
    Object getGlobalObject(long v8RuntimeHandle);

    /**
     * Get internal statistics.
     *
     * @return the statistics
     * @since 0.8.3
     */
    long[] getInternalStatistic();

    /**
     * Get the microtasks policy of the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return the microtasks policy
     * @since 6.0.1
     */
    int getMicrotasksPolicy(long v8RuntimeHandle);

    /**
     * Get the microtasks scope depth of the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return the microtasks scope depth
     * @since 6.0.1
     */
    int getMicrotasksScopeDepth(long v8RuntimeHandle);

    /**
     * Get the priority of the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return the priority
     * @since 5.0.3
     */
    int getPriority(long v8RuntimeHandle);

    /**
     * Get V8 heap space statistics for the given allocation space.
     *
     * @param v8RuntimeHandle   the V8 runtime handle
     * @param v8AllocationSpace the V8 allocation space
     * @return the result
     * @since 3.1.4
     */
    Object getV8HeapSpaceStatistics(long v8RuntimeHandle, Object v8AllocationSpace);

    /**
     * Get V8 heap statistics.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return the result
     * @since 1.0.2
     */
    Object getV8HeapStatistics(long v8RuntimeHandle);

    /**
     * Get V8 shared memory statistics. In multi-cage pointer compression builds,
     * the underlying V8 API reads from the IsolateGroup that owns the caller's
     * isolate, so a valid runtime handle must be supplied.
     *
     * @param v8RuntimeHandle the V8 runtime handle whose isolate group to query
     * @return the result
     * @since 5.0.8
     */
    Object getV8SharedMemoryStatistics(long v8RuntimeHandle);

    /**
     * Get the V8 engine version string.
     *
     * @return the version string
     * @since 0.8.0
     */
    String getVersion();

    /**
     * Check if the V8 runtime has a pending exception.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return true if there is a pending exception
     * @since 4.0.0
     */
    boolean hasException(long v8RuntimeHandle);

    /**
     * Check if a V8 value has the given internal type.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param internalTypeId  the internal type ID
     * @return true if the value has the given internal type
     * @since 0.9.13
     */
    boolean hasInternalType(long v8RuntimeHandle, long v8ValueHandle, int internalTypeId);

    /**
     * Check if the V8 runtime has a pending message.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return true if there is a pending message
     * @since 1.0.4
     */
    boolean hasPendingMessage(long v8RuntimeHandle);

    /**
     * Create a Number object wrapper from an integer.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param intValue        the integer value
     * @return the result
     * @since 3.0.4
     */
    Object integerObjectCreate(long v8RuntimeHandle, int intValue);

    /**
     * Get the primitive value of a Number object created from an integer.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 3.0.4
     */
    Object integerObjectValueOf(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Check if battery saver mode is enabled for the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return true if battery saver mode is enabled
     * @since 5.0.3
     */
    boolean isBatterySaverModeEnabled(long v8RuntimeHandle);

    /**
     * Check if the V8 runtime is dead.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return true if the runtime is dead
     * @since 0.8.0
     */
    boolean isDead(long v8RuntimeHandle);

    /**
     * Check if efficiency mode is enabled for the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return true if efficiency mode is enabled
     * @since 5.0.3
     */
    boolean isEfficiencyModeEnabled(long v8RuntimeHandle);

    /**
     * Check if JavaScript execution is being terminated.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return true if execution is being terminated
     * @since 5.0.2
     */
    boolean isExecutionTerminating(long v8RuntimeHandle);

    /**
     * Check if V8 internationalization support is enabled.
     *
     * @return true if internationalization is enabled
     * @since 4.0.0
     */
    boolean isI18nEnabled();

    /**
     * Check if the V8 runtime is currently in use.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return true if the runtime is in use
     * @since 0.8.0
     */
    boolean isInUse(long v8RuntimeHandle);

    /**
     * Check if memory saver mode is enabled for the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return true if memory saver mode is enabled
     * @since 5.0.3
     */
    boolean isMemorySaverModeEnabled(long v8RuntimeHandle);

    /**
     * Check if the V8 runtime is running microtasks.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return true if the microtasks are being run
     * @since 6.0.1
     */
    boolean isRunningMicrotasks(long v8RuntimeHandle);

    /**
     * Check if a V8 value is a weak reference.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return true if the value is a weak reference
     * @since 0.8.0
     */
    boolean isWeak(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Lock the V8 runtime to the current thread.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return true if successful
     * @since 0.8.5
     */
    boolean lockV8Runtime(long v8RuntimeHandle);

    /**
     * Create a BigInt object wrapper from a long.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param longValue       the long value
     * @return the result
     * @since 3.0.4
     */
    Object longObjectCreate(long v8RuntimeHandle, long longValue);

    /**
     * Get the primitive value of a BigInt object.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 3.0.4
     */
    Object longObjectValueOf(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Notify V8 of low memory conditions to trigger garbage collection.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @since 0.8.3
     */
    void lowMemoryNotification(long v8RuntimeHandle);

    /**
     * Convert a Map to an array of key-value pairs.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 3.0.4
     */
    Object mapAsArray(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Remove all entries from a Map.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @since 3.0.4
     */
    void mapClear(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Create a new empty Map.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return the result
     * @since 2.2.0
     */
    Object mapCreate(long v8RuntimeHandle);

    /**
     * Delete an entry from a Map by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @return true if successful
     * @since 5.0.10
     */
    boolean mapDelete(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object key, int keyType);

    /**
     * Get a value from a Map by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @return the result
     * @since 5.0.10
     */
    Object mapGet(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object key, int keyType);

    /**
     * Get a boolean value from a Map by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param primitiveFlags  the primitive flags
     * @return the boolean value
     * @since 5.0.10
     */
    boolean mapGetBoolean(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, boolean[] primitiveFlags);

    /**
     * Get a double value from a Map by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param primitiveFlags  the primitive flags
     * @return the double value
     * @since 5.0.10
     */
    double mapGetDouble(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, boolean[] primitiveFlags);

    /**
     * Get an integer value from a Map by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param primitiveFlags  the primitive flags
     * @return the integer value
     * @since 5.0.10
     */
    int mapGetInteger(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, boolean[] primitiveFlags);

    /**
     * Get a long value from a Map by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param primitiveFlags  the primitive flags
     * @return the long value
     * @since 5.0.10
     */
    long mapGetLong(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, boolean[] primitiveFlags);

    /**
     * Get the number of entries in a Map.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the size
     * @since 2.2.0
     */
    int mapGetSize(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get a string value from a Map by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @return the string value
     * @since 5.0.10
     */
    String mapGetString(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object key, int keyType);

    /**
     * Check if a Map contains the given key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param value           the value
     * @param valueType       the value type
     * @return true if the key or value exists
     * @since 5.0.10
     */
    boolean mapHas(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object value, int valueType);

    /**
     * Set multiple key-value pairs in a Map.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param keysAndValues   the keys and values array
     * @param valueTypes      the value types
     * @return true if successful
     * @since 5.0.10
     */
    boolean mapSet(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object[] keysAndValues, int[] valueTypes);

    /**
     * Set a boolean value in a Map by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param value           the value
     * @return true if successful
     * @since 5.0.10
     */
    boolean mapSetBoolean(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, boolean value);

    /**
     * Set a double value in a Map by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param value           the value
     * @return true if successful
     * @since 5.0.10
     */
    boolean mapSetDouble(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, double value);

    /**
     * Set an integer value in a Map by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param value           the value
     * @return true if successful
     * @since 5.0.10
     */
    boolean mapSetInteger(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, int value);

    /**
     * Set a long value in a Map by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param value           the value
     * @return true if successful
     * @since 5.0.10
     */
    boolean mapSetLong(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, long value);

    /**
     * Set a null value in a Map by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @return true if successful
     * @since 5.0.10
     */
    boolean mapSetNull(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object key, int keyType);

    /**
     * Set a string value in a Map by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param value           the value
     * @return true if successful
     * @since 5.0.10
     */
    boolean mapSetString(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, String value);

    /**
     * Set an undefined value in a Map by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @return true if successful
     * @since 5.0.10
     */
    boolean mapSetUndefined(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object key, int keyType);

    /**
     * Compile a Module from source code with optional cached data.
     *
     * @param v8RuntimeHandle      the V8 runtime handle
     * @param script               the script source code
     * @param cachedData           the cached data
     * @param returnResult         whether to return the result
     * @param resourceName         the resource name
     * @param resourceLineOffset   the resource line offset
     * @param resourceColumnOffset the resource column offset
     * @param scriptId             the script ID
     * @param isWASM               whether the script is WebAssembly
     * @param isModule             whether the script is a module
     * @return the result
     * @since 2.2.0
     */
    Object moduleCompile(
            long v8RuntimeHandle, String script, byte[] cachedData, boolean returnResult,
            String resourceName, int resourceLineOffset, int resourceColumnOffset,
            int scriptId, boolean isWASM, boolean isModule);

    /**
     * Create a synthetic Module with the given name and export values.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param name            the name
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 3.0.1
     */
    Object moduleCreate(long v8RuntimeHandle, String name, long v8ValueHandle, int v8ValueType);

    /**
     * Evaluate a Module and optionally return the result.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param resultRequired  whether the result is required
     * @return the result
     * @since 0.8.0
     */
    Object moduleEvaluate(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, boolean resultRequired);

    /**
     * Compile and execute a Module from source code.
     *
     * @param v8RuntimeHandle      the V8 runtime handle
     * @param script               the script source code
     * @param cachedData           the cached data
     * @param returnResult         whether to return the result
     * @param resourceName         the resource name
     * @param resourceLineOffset   the resource line offset
     * @param resourceColumnOffset the resource column offset
     * @param scriptId             the script ID
     * @param isWASM               whether the script is WebAssembly
     * @return the result
     * @since 2.2.0
     */
    Object moduleExecute(
            long v8RuntimeHandle, String script, byte[] cachedData, boolean returnResult,
            String resourceName, int resourceLineOffset, int resourceColumnOffset,
            int scriptId, boolean isWASM);

    /**
     * Get the cached compiled data of a Module.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the cached data
     * @since 2.2.0
     */
    byte[] moduleGetCachedData(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the exception from a Module if it is in an errored state.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 0.8.0
     */
    Object moduleGetException(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the identity hash of a Module.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the identity hash
     * @since 3.1.0
     */
    int moduleGetIdentityHash(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the static requests of a Module.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the module requests
     * @since 6.0.6
     */
    Object[] moduleGetModuleRequests(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the namespace object of a Module.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 0.8.0
     */
    Object moduleGetNamespace(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the resource name of a Module.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the resource name
     * @since 3.1.0
     */
    String moduleGetResourceName(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the script ID of a Module.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the script ID
     * @since 0.8.0
     */
    int moduleGetScriptId(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the status of a Module.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the status
     * @since 0.8.0
     */
    int moduleGetStatus(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Instantiate a Module, resolving its dependencies.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return true if successful
     * @since 0.8.0
     */
    boolean moduleInstantiate(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Check if an instantiated module graph contains top-level await.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return true if the module graph is asynchronous
     * @since 6.0.6
     */
    boolean moduleIsGraphAsync(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Check if a Module is a source text module.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return true if the module is a source text module
     * @since 3.0.1
     */
    boolean moduleIsSourceTextModule(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Check if a Module is a synthetic module.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return true if the module is a synthetic module
     * @since 3.0.1
     */
    boolean moduleIsSyntheticModule(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Create a new empty Object.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return the result
     * @since 2.2.0
     */
    Object objectCreate(long v8RuntimeHandle);

    /**
     * Delete a property from an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @return true if successful
     * @since 5.0.10
     */
    boolean objectDelete(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object key, int keyType);

    /**
     * Delete a private property from an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @return true if successful
     * @since 2.2.0
     */
    boolean objectDeletePrivateProperty(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, String key);

    /**
     * Get a property value from an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @return the result
     * @since 5.0.10
     */
    Object objectGet(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object key, int keyType);

    /**
     * Get a boolean property value from an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param primitiveFlags  the primitive flags
     * @return the boolean value
     * @since 5.0.10
     */
    boolean objectGetBoolean(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, boolean[] primitiveFlags);

    /**
     * Get a double property value from an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param primitiveFlags  the primitive flags
     * @return the double value
     * @since 5.0.10
     */
    double objectGetDouble(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, boolean[] primitiveFlags);

    /**
     * Get the identity hash of an Object.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the identity hash
     * @since 2.2.0
     */
    int objectGetIdentityHash(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get an integer property value from an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param primitiveFlags  the primitive flags
     * @return the integer value
     * @since 5.0.10
     */
    int objectGetInteger(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, boolean[] primitiveFlags);

    /**
     * Get a long property value from an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param primitiveFlags  the primitive flags
     * @return the long value
     * @since 5.0.10
     */
    long objectGetLong(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, boolean[] primitiveFlags);

    /**
     * Get the own property names of an Object.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 2.2.0
     */
    Object objectGetOwnPropertyNames(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get a private property value from an Object by name.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param propertyName    the property name
     * @return the result
     * @since 2.2.0
     */
    Object objectGetPrivateProperty(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, String propertyName);

    /**
     * Get a property value from an Object including its prototype chain.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @return the result
     * @since 5.0.10
     */
    Object objectGetProperty(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object key, int keyType);

    /**
     * Get the attributes of an own or inherited property.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the property key
     * @param keyType         the key type
     * @return the V8 property attribute bit mask, or -1 if the property is absent
     * @since 6.0.6
     */
    int objectGetPropertyAttributes(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object key, int keyType);

    /**
     * Get all property names of an Object including inherited ones.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 2.2.0
     */
    Object objectGetPropertyNames(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the prototype of an Object.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 2.2.0
     */
    Object objectGetPrototype(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get a string property value from an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @return the string value
     * @since 5.0.10
     */
    String objectGetString(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object key, int keyType);

    /**
     * Check if an Object has the given key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param value           the value
     * @param valueType       the value type
     * @return true if the key or value exists
     * @since 5.0.10
     */
    boolean objectHas(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object value, int valueType);

    /**
     * Check if an Object has the given own property.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param type            the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @return true if the key or value exists
     * @since 5.0.10
     */
    boolean objectHasOwnProperty(long v8RuntimeHandle, long v8ValueHandle, int type, Object key, int keyType);

    /**
     * Check if an Object has the given private property.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param type            the V8 value type
     * @param propertyName    the property name
     * @return true if the key or value exists
     * @since 2.2.0
     */
    boolean objectHasPrivateProperty(long v8RuntimeHandle, long v8ValueHandle, int type, String propertyName);

    /**
     * Invoke a named method on an Object with the given arguments.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param functionName    the function name
     * @param returnResult    whether to return the result
     * @param values          the argument values
     * @param valueTypes      the value types
     * @return the result
     * @since 5.0.10
     */
    Object objectInvoke(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            String functionName, boolean returnResult, Object[] values, int[] valueTypes);

    /**
     * Check if an Object is frozen.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @return true if the object is frozen
     * @since 3.1.3
     */
    boolean objectIsFrozen(long v8RuntimeHandle, long v8ValueHandle);

    /**
     * Check if an Object is sealed.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @return true if the object is sealed
     * @since 3.1.3
     */
    boolean objectIsSealed(long v8RuntimeHandle, long v8ValueHandle);

    /**
     * Set multiple key-value pairs on an Object.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param keysAndValues   the keys and values array
     * @param valueTypes      the value types
     * @return true if successful
     * @since 5.0.10
     */
    boolean objectSet(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object[] keysAndValues, int[] valueTypes);

    /**
     * Set a property accessor (getter/setter) on an Object.
     *
     * @param v8RuntimeHandle  the V8 runtime handle
     * @param v8ValueHandle    the V8 value handle
     * @param v8ValueType      the V8 value type
     * @param propertyName     the property name
     * @param propertyNameType the property name type
     * @param getter           the getter callback
     * @param setter           the setter callback
     * @return true if successful
     * @since 5.0.10
     */
    boolean objectSetAccessor(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object propertyName, int propertyNameType, Object getter, Object setter);

    /**
     * Set a boolean property on an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param value           the value
     * @return true if successful
     * @since 5.0.10
     */
    boolean objectSetBoolean(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, boolean value);

    /**
     * Set a double property on an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param value           the value
     * @return true if successful
     * @since 5.0.10
     */
    boolean objectSetDouble(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, double value);

    /**
     * Set an integer property on an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param value           the value
     * @return true if successful
     * @since 5.0.10
     */
    boolean objectSetInteger(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, int value);

    /**
     * Set a long property on an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param value           the value
     * @return true if successful
     * @since 5.0.10
     */
    boolean objectSetLong(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, long value);

    /**
     * Set a null property on an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @return true if successful
     * @since 5.0.10
     */
    boolean objectSetNull(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object key, int keyType);

    /**
     * Set a private property on an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param value           the value
     * @param valueType       the value type
     * @return true if successful
     * @since 5.0.10
     */
    boolean objectSetPrivateProperty(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            String key, Object value, int valueType);

    /**
     * Set a property on an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param value           the value
     * @param valueType       the value type
     * @return true if successful
     * @since 5.0.10
     */
    boolean objectSetProperty(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, Object value, int valueType);

    /**
     * Set the prototype of an Object.
     *
     * @param v8RuntimeHandle        the V8 runtime handle
     * @param v8ValueHandle          the V8 value handle
     * @param v8ValueType            the V8 value type
     * @param v8ValueHandlePrototype the prototype V8 value handle
     * @return true if successful
     * @since 2.2.0
     */
    boolean objectSetPrototype(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, long v8ValueHandlePrototype);

    /**
     * Set a string property on an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @param value           the value
     * @return true if successful
     * @since 5.0.10
     */
    boolean objectSetString(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object key, int keyType, String value);

    /**
     * Set an undefined property on an Object by key.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @return true if successful
     * @since 5.0.10
     */
    boolean objectSetUndefined(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object key, int keyType);

    /**
     * Convert an Object to its proto string representation.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the string representation
     * @since 2.2.0
     */
    String objectToProtoString(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Drain the microtask queue of the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @since 6.0.1
     */
    void performMicrotaskCheckpoint(long v8RuntimeHandle);

    /**
     * Register a catch handler on a Promise.
     *
     * @param v8RuntimeHandle       the V8 runtime handle
     * @param v8ValueHandle         the V8 value handle
     * @param v8ValueType           the V8 value type
     * @param v8ValueFunctionHandle the V8 value function handle
     * @return the result
     * @since 0.8.0
     */
    Object promiseCatch(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, long v8ValueFunctionHandle);

    /**
     * Create a new Promise with its resolver.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return the result
     * @since 2.2.0
     */
    Object promiseCreate(long v8RuntimeHandle);

    /**
     * Get the Promise from a Promise resolver.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 0.9.8
     */
    Object promiseGetPromise(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the result value of a settled Promise.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 0.8.0
     */
    Object promiseGetResult(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the state of a Promise (pending, fulfilled, or rejected).
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the state
     * @since 0.8.0
     */
    int promiseGetState(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Check if a Promise has a registered handler.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return true if the promise has a handler
     * @since 0.8.0
     */
    boolean promiseHasHandler(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Mark a Promise as handled to suppress unhandled rejection warnings.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @since 0.8.0
     */
    void promiseMarkAsHandled(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Reject a Promise with the given value.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param value           the value
     * @param valueType       the value type
     * @return true if successful
     * @since 5.0.10
     */
    boolean promiseReject(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object value, int valueType);

    /**
     * Resolve a Promise with the given value.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param value           the value
     * @param valueType       the value type
     * @return true if successful
     * @since 5.0.10
     */
    boolean promiseResolve(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            Object value, int valueType);

    /**
     * Register fulfilled and rejected handlers on a Promise.
     *
     * @param v8RuntimeHandle                the V8 runtime handle
     * @param v8ValueHandle                  the V8 value handle
     * @param v8ValueType                    the V8 value type
     * @param v8ValueFunctionFulfilledHandle the fulfilled function handle
     * @param v8ValueFunctionRejectedHandle  the rejected function handle
     * @return the result
     * @since 0.8.0
     */
    Object promiseThen(
            long v8RuntimeHandle, long v8ValueHandle, int v8ValueType,
            long v8ValueFunctionFulfilledHandle, long v8ValueFunctionRejectedHandle);

    /**
     * Create a new Proxy with the given target.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param target          the target object
     * @param targetType      the target type
     * @return the result
     * @since 5.0.10
     */
    Object proxyCreate(long v8RuntimeHandle, Object target, int targetType);

    /**
     * Get the handler of a Proxy.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 0.9.6
     */
    Object proxyGetHandler(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the target of a Proxy.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 0.9.6
     */
    Object proxyGetTarget(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Check if a Proxy has been revoked.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return true if the proxy is revoked
     * @since 0.9.6
     */
    boolean proxyIsRevoked(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Revoke a Proxy, making it no longer usable.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @since 0.9.6
     */
    void proxyRevoke(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Register a GC epilogue callback for the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @since 1.0.3
     */
    void registerGCEpilogueCallback(long v8RuntimeHandle);

    /**
     * Register a GC prologue callback for the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @since 1.0.3
     */
    void registerGCPrologueCallback(long v8RuntimeHandle);

    /**
     * Register a microtasks completed callback for the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @since 6.0.1
     */
    void registerMicrotasksCompletedCallback(long v8RuntimeHandle);

    /**
     * Register a near-heap-limit callback for the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @since 4.1.6
     */
    void registerNearHeapLimitCallback(long v8RuntimeHandle);

    /**
     * Register a V8 runtime with its Java object reference.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8Runtime       the V8 runtime object
     * @since 0.8.0
     */
    void registerV8Runtime(long v8RuntimeHandle, Object v8Runtime);

    /**
     * Remove a JNI global reference.
     *
     * @param handle the handle
     * @since 0.8.0
     */
    void removeJNIGlobalRef(long handle);

    /**
     * Remove a raw pointer of the given type.
     *
     * @param handle           the handle
     * @param rawPointerTypeId the raw pointer type ID
     * @since 3.1.4
     */
    void removeRawPointer(long handle, int rawPointerTypeId);

    /**
     * Remove a V8 reference handle.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param referenceHandle the reference handle
     * @param referenceType   the reference type
     * @since 3.0.0
     */
    void removeReferenceHandle(long v8RuntimeHandle, long referenceHandle, int referenceType);

    /**
     * Report pending messages in the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return true if successful
     * @since 1.0.4
     */
    boolean reportPendingMessages(long v8RuntimeHandle);

    /**
     * Request garbage collection for testing purposes.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param fullGC          whether to perform a full garbage collection
     * @since 0.8.0
     */
    void requestGarbageCollectionForTesting(long v8RuntimeHandle, boolean fullGC);

    /**
     * Reset the V8 context with the given options.
     * <p>
     * If it fails, the native isolate and context are disposed
     * and the runtime must be closed without being used.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param runtimeOptions  the runtime options
     * @return true : reset, false : failed to reset
     * @since 6.0.4
     */
    boolean resetV8Context(long v8RuntimeHandle, Object runtimeOptions);

    /**
     * Reset the V8 isolate with the given options.
     * <p>
     * If it fails, the native isolate and context are disposed
     * and the runtime must be closed without being used.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param runtimeOptions  the runtime options
     * @return true : reset, false : failed to reset
     * @since 6.0.4
     */
    boolean resetV8Isolate(long v8RuntimeHandle, Object runtimeOptions);

    /**
     * Check if two V8 values are the same value (Object.is semantics).
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle1  the first V8 value handle
     * @param v8ValueHandle2  the second V8 value handle
     * @return true if the values are the same
     * @since 0.8.0
     */
    boolean sameValue(long v8RuntimeHandle, long v8ValueHandle1, long v8ValueHandle2);

    /**
     * Compile a Script from source code with optional cached data.
     *
     * @param v8RuntimeHandle      the V8 runtime handle
     * @param script               the script source code
     * @param cachedData           the cached data
     * @param returnResult         whether to return the result
     * @param resourceName         the resource name
     * @param resourceLineOffset   the resource line offset
     * @param resourceColumnOffset the resource column offset
     * @param scriptId             the script ID
     * @param isWASM               whether the script is WebAssembly
     * @param isModule             whether the script is a module
     * @return the result
     * @since 2.2.0
     */
    Object scriptCompile(
            long v8RuntimeHandle, String script, byte[] cachedData, boolean returnResult,
            String resourceName, int resourceLineOffset, int resourceColumnOffset,
            int scriptId, boolean isWASM, boolean isModule);

    /**
     * Compile and execute a Script from source code.
     *
     * @param v8RuntimeHandle      the V8 runtime handle
     * @param script               the script source code
     * @param cachedData           the cached data
     * @param returnResult         whether to return the result
     * @param resourceName         the resource name
     * @param resourceLineOffset   the resource line offset
     * @param resourceColumnOffset the resource column offset
     * @param scriptId             the script ID
     * @param isWASM               whether the script is WebAssembly
     * @return the result
     * @since 2.2.0
     */
    Object scriptExecute(
            long v8RuntimeHandle, String script, byte[] cachedData, boolean returnResult,
            String resourceName, int resourceLineOffset, int resourceColumnOffset,
            int scriptId, boolean isWASM);

    /**
     * Get the cached compiled data of a Script.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the cached data
     * @since 2.2.0
     */
    byte[] scriptGetCachedData(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the resource name of a Script.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the resource name
     * @since 3.1.0
     */
    String scriptGetResourceName(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Run a compiled Script and optionally return the result.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param resultRequired  whether the result is required
     * @return the result
     * @since 0.8.0
     */
    Object scriptRun(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, boolean resultRequired);

    /**
     * Add a value to a Set.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param value           the value
     * @param valueType       the value type
     * @since 5.0.10
     */
    void setAdd(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object value, int valueType);

    /**
     * Convert a Set to an Array.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 3.0.4
     */
    Object setAsArray(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Enable or disable battery saver mode for the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param enabled         whether to enable the mode
     * @since 5.0.3
     */
    void setBatterySaverModeEnabled(long v8RuntimeHandle, boolean enabled);

    /**
     * Remove all entries from a Set.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @since 3.0.4
     */
    void setClear(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Create a new empty Set.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return the result
     * @since 2.2.0
     */
    Object setCreate(long v8RuntimeHandle);

    /**
     * Delete a value from a Set.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param key             the key
     * @param keyType         the key type
     * @return true if successful
     * @since 5.0.10
     */
    boolean setDelete(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object key, int keyType);

    /**
     * Get the number of entries in a Set.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the size
     * @since 2.2.0
     */
    int setGetSize(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Check if a Set contains the given value.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param value           the value
     * @param valueType       the value type
     * @return true if the key or value exists
     * @since 5.0.10
     */
    boolean setHas(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object value, int valueType);

    /**
     * Enable or disable memory saver mode for the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param enabled         whether to enable the mode
     * @since 5.0.3
     */
    void setMemorySaverModeEnabled(long v8RuntimeHandle, boolean enabled);

    /**
     * Set the microtasks policy of the V8 runtime.
     *
     * @param v8RuntimeHandle  the V8 runtime handle
     * @param microtasksPolicy the microtasks policy value
     * @since 6.0.1
     */
    void setMicrotasksPolicy(long v8RuntimeHandle, int microtasksPolicy);

    /**
     * Set the priority of the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param priority        the priority value
     * @since 5.0.3
     */
    void setPriority(long v8RuntimeHandle, int priority);

    /**
     * Set a V8 value as a weak reference with an associated object reference.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @param objectReference the object reference
     * @since 0.8.0
     */
    void setWeak(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType, Object objectReference);

    /**
     * Create a V8 heap snapshot.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return the snapshot data
     * @since 3.0.3
     */
    byte[] snapshotCreate(long v8RuntimeHandle);

    /**
     * Check if two V8 values are strictly equal (===).
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle1  the first V8 value handle
     * @param v8ValueHandle2  the second V8 value handle
     * @return true if the values are strictly equal
     * @since 0.8.0
     */
    boolean strictEquals(long v8RuntimeHandle, long v8ValueHandle1, long v8ValueHandle2);

    /**
     * Create a String object wrapper.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param str             the string value
     * @return the result
     * @since 3.0.4
     */
    Object stringObjectCreate(long v8RuntimeHandle, String str);

    /**
     * Get the primitive value of a String object.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 3.0.4
     */
    Object stringObjectValueOf(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Create a new Symbol with the given description.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param description     the symbol description
     * @return the result
     * @since 2.2.0
     */
    Object symbolCreate(long v8RuntimeHandle, String description);

    /**
     * Get the description of a Symbol.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the description string
     * @since 3.0.4
     */
    String symbolDescription(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Get the primitive value of a Symbol object wrapper.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 3.0.4
     */
    Object symbolObjectValueOf(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Convert a Symbol to its Object wrapper.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the result
     * @since 3.0.4
     */
    Object symbolToObject(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Terminate JavaScript execution in the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @since 0.8.0
     */
    void terminateExecution(long v8RuntimeHandle);

    /**
     * Throw an error of the given type and message in V8.
     *
     * @param v8RuntimeHandle  the V8 runtime handle
     * @param v8ValueErrorType the V8 value error type
     * @param message          the message
     * @return true if successful
     * @since 3.0.4
     */
    boolean throwError(long v8RuntimeHandle, int v8ValueErrorType, String message);

    /**
     * Throw the given V8 value as an error in V8.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8Value         the V8 value to throw
     * @param v8ValueType     the V8 value type
     * @return true if successful
     * @since 5.0.10
     */
    boolean throwError(long v8RuntimeHandle, Object v8Value, int v8ValueType);

    /**
     * Convert a V8 value to its string representation.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the string representation
     * @since 0.8.0
     */
    String toString(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Copy the raw bytes covered by a V8 typed array.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param v8ValueHandle   the V8 value handle
     * @param v8ValueType     the V8 value type
     * @return the copied bytes
     * @since 6.0.6
     */
    byte[] typedArrayCopyContents(long v8RuntimeHandle, long v8ValueHandle, int v8ValueType);

    /**
     * Create a typed array over a new or existing buffer.
     *
     * @param v8RuntimeHandle          the V8 runtime handle
     * @param v8ValueArrayBufferHandle the backing buffer handle, or zero to allocate a new buffer
     * @param v8ValueType              the V8 typed array type
     * @param byteOffset               the byte offset in the buffer
     * @param length                   the number of elements, or a negative value to omit the length for an existing buffer
     * @return the typed array or null if the length is invalid
     * @since 6.0.6
     */
    Object typedArrayCreate(
            long v8RuntimeHandle, long v8ValueArrayBufferHandle, int v8ValueType, int byteOffset, int length);

    /**
     * Unlock the V8 runtime from the current thread.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @return true if successful
     * @since 0.8.5
     */
    boolean unlockV8Runtime(long v8RuntimeHandle);

    /**
     * Unregister the GC epilogue callback from the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @since 1.0.3
     */
    void unregisterGCEpilogueCallback(long v8RuntimeHandle);

    /**
     * Unregister the GC prologue callback from the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @since 1.0.3
     */
    void unregisterGCPrologueCallback(long v8RuntimeHandle);

    /**
     * Unregister the microtasks completed callback from the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @since 6.0.1
     */
    void unregisterMicrotasksCompletedCallback(long v8RuntimeHandle);

    /**
     * Unregister the near-heap-limit callback from the V8 runtime.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param heapLimit       the heap limit
     * @since 4.1.6
     */
    void unregisterNearHeapLimitCallback(long v8RuntimeHandle, long heapLimit);

    /**
     * Break the program in the V8 inspector.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param sessionId       the inspector session ID
     * @param breakReason     the break reason
     * @param breakDetails    the break details
     * @since 5.0.5
     */
    void v8InspectorBreakProgram(long v8RuntimeHandle, int sessionId, String breakReason, String breakDetails);

    /**
     * Cancel a scheduled pause on the next statement in the V8 inspector.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param sessionId       the inspector session ID
     * @since 5.0.5
     */
    void v8InspectorCancelPauseOnNextStatement(long v8RuntimeHandle, int sessionId);

    /**
     * Close a V8 inspector session.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param sessionId       the inspector session ID
     * @since 5.0.5
     */
    void v8InspectorCloseSession(long v8RuntimeHandle, int sessionId);

    /**
     * Evaluate an expression in the V8 inspector session.
     *
     * @param v8RuntimeHandle       the V8 runtime handle
     * @param sessionId             the inspector session ID
     * @param expression            the expression to evaluate
     * @param includeCommandLineAPI whether to include command line API
     * @return the result
     * @since 5.0.5
     */
    Object v8InspectorEvaluate(long v8RuntimeHandle, int sessionId, String expression, boolean includeCommandLineAPI);

    /**
     * Schedule a pause on the next statement in the V8 inspector.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param sessionId       the inspector session ID
     * @param breakReason     the break reason
     * @param breakDetails    the break details
     * @since 5.0.5
     */
    void v8InspectorSchedulePauseOnNextStatement(long v8RuntimeHandle, int sessionId, String breakReason, String breakDetails);

    /**
     * Send a protocol message to the V8 inspector session.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param sessionId       the inspector session ID
     * @param message         the message
     * @since 5.0.5
     */
    void v8InspectorSend(long v8RuntimeHandle, int sessionId, String message);

    /**
     * Set whether to skip all pauses in the V8 inspector session.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @param sessionId       the inspector session ID
     * @param skip            whether to skip all pauses
     * @since 5.0.5
     */
    void v8InspectorSetSkipAllPauses(long v8RuntimeHandle, int sessionId, boolean skip);

    /**
     * Wait for a debugger to attach to the V8 inspector.
     *
     * @param v8RuntimeHandle the V8 runtime handle
     * @since 5.0.5
     */
    void v8InspectorWaitForDebugger(long v8RuntimeHandle);
}
