/*
 *   Copyright (c) 2021-2027. caoccao.com Sam Cao
 *   All rights reserved.

 *   Licensed under the Apache License, Version 2.0 (the "License");
 *   you may not use this file except in compliance with the License.
 *   You may obtain a copy of the License at

 *   http://www.apache.org/licenses/LICENSE-2.0

 *   Unless required by applicable law or agreed to in writing, software
 *   distributed under the License is distributed on an "AS IS" BASIS,
 *   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *   See the License for the specific language governing permissions and
 *   limitations under the License.
 */

#include <cstdint>
#include <cstring>
#include <limits>
#include <memory>
#include <new>

#include "javet_jni.h"

#ifndef V8_ENABLE_SANDBOX
namespace {
    struct DirectByteBufferReference {
        jobject byteBuffer;
        JavaVM* javaVM;
    };

    void DeleteDirectByteBufferReference(void*, size_t, void* deleterData) {
        auto directByteBufferReference =
            std::unique_ptr<DirectByteBufferReference>(
                static_cast<DirectByteBufferReference*>(deleterData));
        if (directByteBufferReference == nullptr ||
            directByteBufferReference->byteBuffer == nullptr ||
            directByteBufferReference->javaVM == nullptr) {
            return;
        }
        auto jniEnvScope = Javet::JNIEnvScope::Acquire(directByteBufferReference->javaVM);
        if (jniEnvScope) {
            JNIEnv* jniEnv = jniEnvScope.Get();
            jniEnv->DeleteGlobalRef(directByteBufferReference->byteBuffer);
            INCREASE_COUNTER(Javet::Monitor::CounterType::DeleteGlobalRef);
        }
    }
}
#endif

JNIEXPORT jint JNICALL Java_com_caoccao_javet_interop_V8Native_arrayBufferCopyBytes
(JNIEnv* jniEnv, jobject caller, jlong v8RuntimeHandle, jlong sourceV8ValueHandle, jint sourceStart,
    jint bytesToCopy, jlong targetV8ValueHandle, jint targetStart) {
    if (sourceStart < 0 || bytesToCopy < 0 || targetStart < 0) {
        Javet::Exceptions::ThrowJavetConverterException(jniEnv, "Array buffer offsets and byte count must be non-negative.");
        return 0;
    }
    RUNTIME_AND_2_VALUES_HANDLES_TO_OBJECTS_WITH_SCOPE(v8RuntimeHandle, sourceV8ValueHandle, targetV8ValueHandle);
#ifdef ENABLE_NODE
    if (v8LocalValue1->IsArrayBuffer() && v8LocalValue2->IsArrayBuffer()) {
        return static_cast<jint>(v8LocalValue1.As<v8::ArrayBuffer>()->CopyArrayBufferBytes(
            sourceStart, bytesToCopy, v8LocalValue2.As<v8::ArrayBuffer>(), targetStart));
    }
    if (v8LocalValue1->IsSharedArrayBuffer() && v8LocalValue2->IsSharedArrayBuffer()) {
        return static_cast<jint>(v8LocalValue1.As<v8::SharedArrayBuffer>()->CopyArrayBufferBytes(
            sourceStart, bytesToCopy, v8LocalValue2.As<v8::SharedArrayBuffer>(), targetStart));
    }
#else
    if ((v8LocalValue1->IsArrayBuffer() || v8LocalValue1->IsSharedArrayBuffer()) &&
        (v8LocalValue2->IsArrayBuffer() || v8LocalValue2->IsSharedArrayBuffer())) {
        return static_cast<jint>(v8LocalValue1.As<v8::ArrayBufferBase>()->CopyArrayBufferBytes(
            sourceStart, bytesToCopy, v8LocalValue2.As<v8::ArrayBufferBase>(), targetStart));
    }
#endif
    Javet::Exceptions::ThrowJavetConverterException(jniEnv, "Expected compatible array buffers.");
    return 0;
}

JNIEXPORT jobject JNICALL Java_com_caoccao_javet_interop_V8Native_arrayBufferCreate__JI
(JNIEnv* jniEnv, jobject caller, jlong v8RuntimeHandle, jint length) {
    RUNTIME_HANDLES_TO_OBJECTS_WITH_SCOPE(v8RuntimeHandle);
    if (length >= 0) {
        auto v8LocalArrayBuffer = v8::ArrayBuffer::New(v8Isolate, length);
        if (!v8LocalArrayBuffer.IsEmpty()) {
            return v8Runtime->SafeToExternalV8Value(jniEnv, v8Isolate, v8Context, v8LocalArrayBuffer);
        }
    }
    return Javet::Converter::ToExternalV8ValueUndefined(jniEnv, v8Runtime);
}

JNIEXPORT jobject JNICALL Java_com_caoccao_javet_interop_V8Native_arrayBufferCreate__JLjava_nio_ByteBuffer_2
(JNIEnv* jniEnv, jobject caller, jlong v8RuntimeHandle, jobject mByteBuffer) {
    RUNTIME_HANDLES_TO_OBJECTS_WITH_SCOPE(v8RuntimeHandle);
    void* sourceData = jniEnv->GetDirectBufferAddress(mByteBuffer);
    const jlong sourceCapacity = jniEnv->GetDirectBufferCapacity(mByteBuffer);
    if (sourceData == nullptr || sourceCapacity < 0) {
        return Javet::Exceptions::ThrowJavetConverterException(
            jniEnv,
            "Byte buffer must be direct.");
    }
    if (static_cast<std::uintmax_t>(sourceCapacity) >
        static_cast<std::uintmax_t>(std::numeric_limits<size_t>::max())) {
        return Javet::Exceptions::ThrowJavetConverterException(
            jniEnv,
            "Byte buffer capacity is too large.");
    }
    const auto sourceLength = static_cast<size_t>(sourceCapacity);
#ifdef V8_ENABLE_SANDBOX
    // V8's sandbox requires backing stores to live inside the sandbox address
    // space. The JVM direct buffer is on the regular process heap and cannot
    // be wrapped — allocate inside the sandbox via the isolate's allocator
    // and copy. This loses zero-copy sharing with the Java buffer; callers
    // running with sandbox enabled must treat the result as a snapshot.
    auto v8LocalArrayBuffer = v8::ArrayBuffer::New(v8Isolate, sourceLength);
    if (!v8LocalArrayBuffer.IsEmpty() && sourceData != nullptr && sourceLength > 0) {
        std::memcpy(v8LocalArrayBuffer->GetBackingStore()->Data(), sourceData, sourceLength);
    }
#else
    JavaVM* javaVM = nullptr;
    if (jniEnv->GetJavaVM(&javaVM) != JNI_OK || javaVM == nullptr) {
        return Javet::Exceptions::ThrowJavetConverterException(
            jniEnv,
            "Failed to access the Java VM.");
    }
    auto directByteBufferReference = std::unique_ptr<DirectByteBufferReference>(
        new (std::nothrow) DirectByteBufferReference{nullptr, javaVM});
    if (directByteBufferReference == nullptr) {
        return Javet::Exceptions::ThrowJavetConverterException(
            jniEnv,
            "Failed to retain the direct byte buffer.");
    }
    jobject globalByteBuffer = jniEnv->NewGlobalRef(mByteBuffer);
    if (globalByteBuffer == nullptr) {
        if (!jniEnv->ExceptionCheck()) {
            return Javet::Exceptions::ThrowJavetConverterException(
                jniEnv,
                "Failed to retain the direct byte buffer.");
        }
        return nullptr;
    }
    INCREASE_COUNTER(Javet::Monitor::CounterType::NewGlobalRef);
    directByteBufferReference->byteBuffer = globalByteBuffer;
    std::unique_ptr<v8::BackingStore> v8BackingStorePointer = v8::ArrayBuffer::NewBackingStore(
        sourceData,
        sourceLength,
        DeleteDirectByteBufferReference,
        directByteBufferReference.get());
    if (v8BackingStorePointer == nullptr) {
        jniEnv->DeleteGlobalRef(globalByteBuffer);
        INCREASE_COUNTER(Javet::Monitor::CounterType::DeleteGlobalRef);
        return Javet::Converter::ToExternalV8ValueUndefined(jniEnv, v8Runtime);
    }
    directByteBufferReference.release();
    auto v8LocalArrayBuffer = v8::ArrayBuffer::New(v8Isolate, std::move(v8BackingStorePointer));
#endif
    if (!v8LocalArrayBuffer.IsEmpty()) {
        return v8Runtime->SafeToExternalV8Value(jniEnv, v8Isolate, v8Context, v8LocalArrayBuffer);
    }
    return Javet::Converter::ToExternalV8ValueUndefined(jniEnv, v8Runtime);
}

JNIEXPORT jint JNICALL Java_com_caoccao_javet_interop_V8Native_arrayBufferGetByteLength
(JNIEnv* jniEnv, jobject caller, jlong v8RuntimeHandle, jlong v8ValueHandle) {
    RUNTIME_AND_VALUE_HANDLES_TO_OBJECTS_WITH_SCOPE(v8RuntimeHandle, v8ValueHandle);
    size_t byteLength;
    if (v8LocalValue->IsArrayBuffer()) {
        byteLength = v8LocalValue.As<v8::ArrayBuffer>()->ByteLength();
    }
    else if (v8LocalValue->IsSharedArrayBuffer()) {
        byteLength = v8LocalValue.As<v8::SharedArrayBuffer>()->ByteLength();
    }
    else {
        Javet::Exceptions::ThrowJavetConverterException(jniEnv, "Expected an ArrayBuffer or SharedArrayBuffer.");
        return 0;
    }
    if (byteLength > static_cast<size_t>(std::numeric_limits<jint>::max())) {
        Javet::Exceptions::ThrowJavetConverterException(jniEnv, "Array buffer is too large for a Java ByteBuffer.");
        return 0;
    }
    return static_cast<jint>(byteLength);
}

JNIEXPORT jlong JNICALL Java_com_caoccao_javet_interop_V8Native_arrayBufferGetMaxByteLength
(JNIEnv* jniEnv, jobject caller, jlong v8RuntimeHandle, jlong v8ValueHandle) {
    RUNTIME_AND_VALUE_HANDLES_TO_OBJECTS_WITH_SCOPE(v8RuntimeHandle, v8ValueHandle);
    if (v8LocalValue->IsArrayBuffer()) {
        auto v8LocalArrayBuffer = v8LocalValue.As<v8::ArrayBuffer>();
        // V8 retains the original maximum after detachment, but JavaScript reports zero.
        return v8LocalArrayBuffer->WasDetached() ? 0 : static_cast<jlong>(v8LocalArrayBuffer->MaxByteLength());
    }
    if (v8LocalValue->IsSharedArrayBuffer()) {
        return static_cast<jlong>(v8LocalValue.As<v8::SharedArrayBuffer>()->MaxByteLength());
    }
    Javet::Exceptions::ThrowJavetConverterException(jniEnv, "Expected an ArrayBuffer or SharedArrayBuffer.");
    return 0;
}

JNIEXPORT jboolean JNICALL Java_com_caoccao_javet_interop_V8Native_arrayBufferIsDetachable
(JNIEnv* jniEnv, jobject caller, jlong v8RuntimeHandle, jlong v8ValueHandle) {
    RUNTIME_AND_VALUE_HANDLES_TO_OBJECTS_WITH_SCOPE(v8RuntimeHandle, v8ValueHandle);
    if (v8LocalValue->IsArrayBuffer()) {
        auto v8LocalArrayBuffer = v8LocalValue.As<v8::ArrayBuffer>();
#ifdef ENABLE_NODE
        // Node's V8 does not account for immutability in IsDetachable().
        if (v8LocalArrayBuffer->IsImmutable()) {
            return false;
        }
#endif
        return v8LocalArrayBuffer->IsDetachable();
    }
    return false;
}

JNIEXPORT jboolean JNICALL Java_com_caoccao_javet_interop_V8Native_arrayBufferIsDetached
(JNIEnv* jniEnv, jobject caller, jlong v8RuntimeHandle, jlong v8ValueHandle) {
    RUNTIME_AND_VALUE_HANDLES_TO_OBJECTS_WITH_SCOPE(v8RuntimeHandle, v8ValueHandle);
    return v8LocalValue->IsArrayBuffer() && v8LocalValue.As<v8::ArrayBuffer>()->WasDetached();
}

JNIEXPORT jboolean JNICALL Java_com_caoccao_javet_interop_V8Native_arrayBufferIsImmutable
(JNIEnv* jniEnv, jobject caller, jlong v8RuntimeHandle, jlong v8ValueHandle) {
    RUNTIME_AND_VALUE_HANDLES_TO_OBJECTS_WITH_SCOPE(v8RuntimeHandle, v8ValueHandle);
    return v8LocalValue->IsArrayBuffer() && v8LocalValue.As<v8::ArrayBuffer>()->IsImmutable();
}

JNIEXPORT jboolean JNICALL Java_com_caoccao_javet_interop_V8Native_arrayBufferIsResizableByUserJavaScript
(JNIEnv* jniEnv, jobject caller, jlong v8RuntimeHandle, jlong v8ValueHandle) {
    RUNTIME_AND_VALUE_HANDLES_TO_OBJECTS_WITH_SCOPE(v8RuntimeHandle, v8ValueHandle);
    if (v8LocalValue->IsArrayBuffer()) {
        return v8LocalValue.As<v8::ArrayBuffer>()->IsResizableByUserJavaScript();
    }
    if (v8LocalValue->IsSharedArrayBuffer()) {
#ifdef ENABLE_NODE
        // For shared WebAssembly memory, growability belongs to the buffer and can
        // differ from the backing store. Node's SharedArrayBuffer lacks the accessor.
        return v8::internal::Cast<V8InternalJSArrayBuffer>(
            v8::Utils::OpenHandle(*v8LocalValue))->is_resizable_by_js();
#else
        return v8LocalValue.As<v8::SharedArrayBuffer>()->IsResizableByUserJavaScript();
#endif
    }
    return false;
}

JNIEXPORT jobject JNICALL Java_com_caoccao_javet_interop_V8Native_arrayBufferViewGetBuffer
(JNIEnv* jniEnv, jobject caller, jlong v8RuntimeHandle, jlong v8ValueHandle, jint v8ValueType) {
    RUNTIME_AND_VALUE_HANDLES_TO_OBJECTS_WITH_SCOPE(v8RuntimeHandle, v8ValueHandle);
    if (!v8LocalValue->IsArrayBufferView()) {
        return Javet::Exceptions::ThrowJavetConverterException(jniEnv, "Expected a typed array or DataView.");
    }
    auto v8LocalArrayBufferView = v8LocalValue.As<v8::ArrayBufferView>();
#ifdef ENABLE_NODE
    auto v8LocalArrayBuffer = v8LocalArrayBufferView->Buffer();
#else
    auto v8LocalArrayBuffer = v8LocalArrayBufferView->GetBuffer();
#endif
    if (v8LocalArrayBuffer->ByteLength() > static_cast<size_t>(std::numeric_limits<jint>::max())) {
        return Javet::Exceptions::ThrowJavetConverterException(jniEnv, "Array buffer is too large for a Java ByteBuffer.");
    }
    return v8Runtime->SafeToExternalV8Value(jniEnv, v8Isolate, v8Context, v8LocalArrayBuffer);
}
