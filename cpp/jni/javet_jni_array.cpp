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

#include <algorithm>
#include <limits>

#include "javet_jni.h"

namespace {
    template<typename TypedArray, size_t bytesPerElement, typename GetConstructor>
    jobject CreateTypedArray(
        JNIEnv* jniEnv,
        Javet::V8Runtime* v8Runtime,
        const V8LocalContext& v8Context,
        const V8LocalValue& v8LocalBuffer,
        jint byteOffset,
        jint length,
        GetConstructor getConstructor) {
        static_assert(TypedArray::kMaxLength == v8::TypedArray::kMaxByteLength / bytesPerElement);
        // Both getByteLength() and the Java ByteBuffer capacity are signed ints.
        constexpr size_t maxByteLength = std::numeric_limits<jint>::max();
        constexpr size_t maxLength = std::min(TypedArray::kMaxLength, maxByteLength / bytesPerElement);
        auto v8Isolate = v8Runtime->v8Isolate;
        V8LocalObject v8LocalTypedArray;
        if (v8LocalBuffer.IsEmpty()) {
            if (length < 0 || static_cast<size_t>(length) > maxLength) {
                return nullptr;
            }
            const size_t byteLength = static_cast<size_t>(length) * bytesPerElement;
            v8::Local<v8::ArrayBuffer> v8LocalArrayBuffer;
            if (!v8::ArrayBuffer::MaybeNew(v8Isolate, byteLength).ToLocal(&v8LocalArrayBuffer)) {
                return Javet::Exceptions::ThrowJavetOutOfMemoryException(
                    jniEnv, v8Isolate, "Array buffer allocation failed.");
            }
            v8LocalTypedArray = TypedArray::New(v8LocalArrayBuffer, 0, length);
        }
        else {
            auto v8InternalBuffer = v8::internal::Cast<V8InternalJSArrayBuffer>(
                v8::Utils::OpenHandle(*v8LocalBuffer));
            const size_t byteLength = v8InternalBuffer->GetByteLength();
            if (byteLength > maxByteLength) {
                return Javet::Exceptions::ThrowJavetConverterException(
                    jniEnv, "Array buffer is too large for a Java ByteBuffer.");
            }
            // TypedArray::New requires a valid, aligned fixed range. Check the offset
            // before subtracting and compare element counts to avoid overflow.
            const size_t offset = static_cast<size_t>(byteOffset);
            const bool validOffset = byteOffset >= 0 && offset <= byteLength && offset % bytesPerElement == 0;
            const size_t available = validOffset ? (byteLength - offset) / bytesPerElement : 0;
            const bool lengthOmitted = length < 0;
            const bool validFixedLength = lengthOmitted
                ? !v8InternalBuffer->is_resizable_by_js() && byteLength % bytesPerElement == 0
                : static_cast<size_t>(length) <= available;
            if (validOffset && validFixedLength && !v8InternalBuffer->was_detached()) {
                const size_t elementCount = lengthOmitted ? available : static_cast<size_t>(length);
                v8LocalTypedArray = v8InternalBuffer->is_shared()
                    ? TypedArray::New(v8LocalBuffer.As<v8::SharedArrayBuffer>(), offset, elementCount)
                    : TypedArray::New(v8LocalBuffer.As<v8::ArrayBuffer>(), offset, elementCount);
            }
            else {
                // The intrinsic provides length tracking and V8's original RangeError
                // or TypeError without looking up a mutable global constructor.
                auto v8InternalIsolate = reinterpret_cast<V8InternalIsolate*>(v8Isolate);
                auto v8InternalContext = Javet::Converter::ToV8InternalContext(v8Context);
                auto v8LocalConstructor = v8::Utils::ToLocal(
                    v8::internal::handle(getConstructor(v8InternalContext), v8InternalIsolate));
                V8LocalValue args[] = {
                    v8LocalBuffer,
                    Javet::Converter::ToV8Integer(v8Isolate, byteOffset),
                    Javet::Converter::ToV8Integer(v8Isolate, length),
                };
                V8TryCatch v8TryCatch(v8Isolate);
                v8LocalTypedArray = v8LocalConstructor->NewInstance(
                    v8Context, lengthOmitted ? 2 : 3, args).FromMaybe(V8LocalObject());
                if (v8TryCatch.HasCaught()) {
                    return Javet::Exceptions::ThrowJavetExecutionException(jniEnv, v8Runtime, v8Context, v8TryCatch);
                }
            }
        }
        if (v8LocalTypedArray.IsEmpty()) {
            return Javet::Exceptions::ThrowJavetOutOfMemoryException(
                jniEnv, v8Isolate, "Typed array allocation failed.");
        }
        return v8Runtime->SafeToExternalV8Value(jniEnv, v8Isolate, v8Context, v8LocalTypedArray);
    }
}

JNIEXPORT jobject JNICALL Java_com_caoccao_javet_interop_V8Native_arrayCreate
(JNIEnv* jniEnv, jobject caller, jlong v8RuntimeHandle) {
    RUNTIME_HANDLES_TO_OBJECTS_WITH_SCOPE(v8RuntimeHandle);
    auto v8LocalArray = v8::Array::New(v8Isolate);
    if (!v8LocalArray.IsEmpty()) {
        return v8Runtime->SafeToExternalV8Value(jniEnv, v8Isolate, v8Context, v8LocalArray);
    }
    return Javet::Converter::ToExternalV8ValueUndefined(jniEnv, v8Runtime);
}

JNIEXPORT jint JNICALL Java_com_caoccao_javet_interop_V8Native_arrayGetLength
(JNIEnv* jniEnv, jobject caller, jlong v8RuntimeHandle, jlong v8ValueHandle, jint v8ValueType) {
    RUNTIME_AND_VALUE_HANDLES_TO_OBJECTS_WITH_SCOPE(v8RuntimeHandle, v8ValueHandle);
    if (IS_V8_ARRAY(v8ValueType)) {
        return (jint)v8LocalValue.As<v8::Array>()->Length();
    }
    if (v8LocalValue->IsTypedArray()) {
        return (jint)v8LocalValue.As<v8::TypedArray>()->Length();
    }
    return 0;
}

JNIEXPORT jint JNICALL Java_com_caoccao_javet_interop_V8Native_batchArrayGet
(JNIEnv* jniEnv, jobject caller, jlong v8RuntimeHandle, jlong v8ValueHandle, jint v8ValueType,
    jobjectArray v8Values, jint startIndex, jint endIndex) {
    RUNTIME_AND_VALUE_HANDLES_TO_OBJECTS_WITH_SCOPE(v8RuntimeHandle, v8ValueHandle);
    if (IS_V8_ARRAY(v8ValueType) || IS_V8_ARGUMENTS(v8ValueType)) {
        auto v8LocalArray = v8LocalValue.As<v8::Array>();
        return Javet::Converter::ToExternalV8ValueArray(
            jniEnv,
            v8Runtime,
            v8Context,
            v8LocalArray,
            v8LocalArray->Length(),
            v8Values,
            startIndex,
            endIndex);
    }
    if (v8LocalValue->IsTypedArray()) {
        auto v8LocalTypedArray = v8LocalValue.As<v8::TypedArray>();
        return Javet::Converter::ToExternalV8ValueArray(
            jniEnv,
            v8Runtime,
            v8Context,
            v8LocalTypedArray,
            (int)v8LocalTypedArray->Length(),
            v8Values,
            startIndex,
            endIndex);
    }
    return 0;
}

JNIEXPORT jbyteArray JNICALL Java_com_caoccao_javet_interop_V8Native_typedArrayCopyContents
(JNIEnv* jniEnv, jobject caller, jlong v8RuntimeHandle, jlong v8ValueHandle, jint v8ValueType) {
    RUNTIME_AND_VALUE_HANDLES_TO_OBJECTS_WITH_SCOPE(v8RuntimeHandle, v8ValueHandle);
    if (!v8LocalValue->IsTypedArray()) {
        Javet::Exceptions::ThrowJavetConverterException(jniEnv, "Expected a typed array.");
        return nullptr;
    }
    auto v8LocalTypedArray = v8LocalValue.As<v8::TypedArray>();
    const size_t byteLength = v8LocalTypedArray->ByteLength();
    if (byteLength > static_cast<size_t>(std::numeric_limits<jsize>::max())) {
        Javet::Exceptions::ThrowJavetConverterException(jniEnv, "Typed array is too large for a Java byte array.");
        return nullptr;
    }
    jbyteArray byteArray = jniEnv->NewByteArray(static_cast<jsize>(byteLength));
    if (byteArray == nullptr || byteLength == 0) {
        return byteArray;
    }
    void* bytes = jniEnv->GetPrimitiveArrayCritical(byteArray, nullptr);
    if (bytes == nullptr) {
        return nullptr;
    }
    const size_t bytesCopied = v8LocalTypedArray->CopyContents(bytes, byteLength);
    jniEnv->ReleasePrimitiveArrayCritical(byteArray, bytes, 0);
    if (bytesCopied != byteLength) {
        Javet::Exceptions::ThrowJavetConverterException(jniEnv, "Failed to copy the typed array contents.");
        return nullptr;
    }
    return byteArray;
}

JNIEXPORT jobject JNICALL Java_com_caoccao_javet_interop_V8Native_typedArrayCreate
(JNIEnv* jniEnv, jobject caller, jlong v8RuntimeHandle, jlong v8ValueArrayBufferHandle, jint v8ValueType,
    jint byteOffset, jint length) {
    RUNTIME_HANDLES_TO_OBJECTS_WITH_SCOPE(v8RuntimeHandle);
    V8LocalValue v8LocalBuffer;
    if (v8ValueArrayBufferHandle != 0L) {
        v8LocalBuffer = TO_V8_PERSISTENT_VALUE_POINTER(v8ValueArrayBufferHandle)->Get(v8Isolate);
        if (!v8LocalBuffer->IsArrayBuffer() && !v8LocalBuffer->IsSharedArrayBuffer()) {
            return Javet::Exceptions::ThrowJavetConverterException(jniEnv, "Expected an ArrayBuffer or SharedArrayBuffer.");
        }
    }
    using V8ValueType = Javet::Enums::V8ValueType;
    switch (static_cast<V8ValueType>(v8ValueType)) {
    case V8ValueType::Int8Array:
        return CreateTypedArray<v8::Int8Array, 1>(
            jniEnv, v8Runtime, v8Context, v8LocalBuffer, byteOffset, length,
            [](auto context) { return context->int8_array_fun(); });
    case V8ValueType::Uint8Array:
        return CreateTypedArray<v8::Uint8Array, 1>(
            jniEnv, v8Runtime, v8Context, v8LocalBuffer, byteOffset, length,
            [](auto context) { return context->uint8_array_fun(); });
    case V8ValueType::Uint8ClampedArray:
        return CreateTypedArray<v8::Uint8ClampedArray, 1>(
            jniEnv, v8Runtime, v8Context, v8LocalBuffer, byteOffset, length,
            [](auto context) { return context->uint8_clamped_array_fun(); });
    case V8ValueType::Int16Array:
        return CreateTypedArray<v8::Int16Array, 2>(
            jniEnv, v8Runtime, v8Context, v8LocalBuffer, byteOffset, length,
            [](auto context) { return context->int16_array_fun(); });
    case V8ValueType::Uint16Array:
        return CreateTypedArray<v8::Uint16Array, 2>(
            jniEnv, v8Runtime, v8Context, v8LocalBuffer, byteOffset, length,
            [](auto context) { return context->uint16_array_fun(); });
    case V8ValueType::Int32Array:
        return CreateTypedArray<v8::Int32Array, 4>(
            jniEnv, v8Runtime, v8Context, v8LocalBuffer, byteOffset, length,
            [](auto context) { return context->int32_array_fun(); });
    case V8ValueType::Uint32Array:
        return CreateTypedArray<v8::Uint32Array, 4>(
            jniEnv, v8Runtime, v8Context, v8LocalBuffer, byteOffset, length,
            [](auto context) { return context->uint32_array_fun(); });
    case V8ValueType::Float16Array:
        return CreateTypedArray<v8::Float16Array, 2>(
            jniEnv, v8Runtime, v8Context, v8LocalBuffer, byteOffset, length,
            [](auto context) { return context->float16_array_fun(); });
    case V8ValueType::Float32Array:
        return CreateTypedArray<v8::Float32Array, 4>(
            jniEnv, v8Runtime, v8Context, v8LocalBuffer, byteOffset, length,
            [](auto context) { return context->float32_array_fun(); });
    case V8ValueType::Float64Array:
        return CreateTypedArray<v8::Float64Array, 8>(
            jniEnv, v8Runtime, v8Context, v8LocalBuffer, byteOffset, length,
            [](auto context) { return context->float64_array_fun(); });
    case V8ValueType::BigInt64Array:
        return CreateTypedArray<v8::BigInt64Array, 8>(
            jniEnv, v8Runtime, v8Context, v8LocalBuffer, byteOffset, length,
            [](auto context) { return context->bigint64_array_fun(); });
    case V8ValueType::BigUint64Array:
        return CreateTypedArray<v8::BigUint64Array, 8>(
            jniEnv, v8Runtime, v8Context, v8LocalBuffer, byteOffset, length,
            [](auto context) { return context->biguint64_array_fun(); });
    default:
        return Javet::Exceptions::ThrowJavetConverterException(jniEnv, "Expected a typed array type.");
    }
}
