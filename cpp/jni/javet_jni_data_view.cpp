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

#include "javet_jni.h"

JNIEXPORT jobject JNICALL Java_com_caoccao_javet_interop_V8Native_dataViewCreate
(JNIEnv* jniEnv, jobject caller, jlong v8RuntimeHandle, jlong v8ValueHandle) {
    RUNTIME_AND_VALUE_HANDLES_TO_OBJECTS_WITH_SCOPE(v8RuntimeHandle, v8ValueHandle);
    const bool isArrayBuffer = v8LocalValue->IsArrayBuffer();
    if (!isArrayBuffer && !v8LocalValue->IsSharedArrayBuffer()) {
        return Javet::Exceptions::ThrowJavetConverterException(jniEnv, "Expected an ArrayBuffer or SharedArrayBuffer.");
    }
    auto v8InternalArrayBuffer = v8::internal::Cast<V8InternalJSArrayBuffer>(
        v8::Utils::OpenHandle(*v8LocalValue));
    V8LocalObject v8LocalDataView;
    if (v8InternalArrayBuffer->was_detached() || v8InternalArrayBuffer->is_resizable_by_js()) {
        // DataView::New only creates fixed-length views. The intrinsic tracks resizes
        // and throws the original TypeError for detached buffers without a global lookup.
        auto v8InternalIsolate = reinterpret_cast<V8InternalIsolate*>(v8Isolate);
        auto v8InternalContext = Javet::Converter::ToV8InternalContext(v8Context);
        auto v8LocalConstructor = v8::Utils::ToLocal(
            v8::internal::handle(v8InternalContext->data_view_fun(), v8InternalIsolate));
        V8TryCatch v8TryCatch(v8Isolate);
        v8LocalDataView = v8LocalConstructor->NewInstance(v8Context, 1, &v8LocalValue).FromMaybe(V8LocalObject());
        if (v8TryCatch.HasCaught()) {
            return Javet::Exceptions::ThrowJavetExecutionException(jniEnv, v8Runtime, v8Context, v8TryCatch);
        }
    }
    else if (isArrayBuffer) {
        auto v8LocalArrayBuffer = v8LocalValue.As<v8::ArrayBuffer>();
        v8LocalDataView = v8::DataView::New(v8LocalArrayBuffer, 0, v8LocalArrayBuffer->ByteLength());
    }
    else {
        auto v8LocalSharedArrayBuffer = v8LocalValue.As<v8::SharedArrayBuffer>();
        v8LocalDataView = v8::DataView::New(v8LocalSharedArrayBuffer, 0, v8LocalSharedArrayBuffer->ByteLength());
    }
    if (v8LocalDataView.IsEmpty()) {
        return Javet::Exceptions::ThrowJavetOutOfMemoryException(jniEnv, v8Isolate, "DataView allocation failed.");
    }
    return v8Runtime->SafeToExternalV8Value(jniEnv, v8Isolate, v8Context, v8LocalDataView);
}
