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

#include <limits>

#include "javet_jni.h"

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
