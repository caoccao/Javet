/*
 *   Copyright (c) 2021-2026. caoccao.com Sam Cao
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

#pragma once

#include <atomic>
#include <mutex>
#include <optional>
#include <unordered_set>
#include "javet_enums.h"
#include "javet_logging.h"
#include "javet_native.h"

namespace Javet {
    class V8Runtime;
    class V8Scope;

    class V8LockerScope final {
    public:
        explicit V8LockerScope(V8Isolate* v8Isolate) noexcept
            : ownedV8Locker(std::in_place, v8Isolate) {
        }

        // Keep the explicit locker alive if Unlock() is called re-entrantly.
        explicit V8LockerScope(const std::shared_ptr<v8::Locker>& sharedV8Locker) noexcept
            : sharedV8Locker(sharedV8Locker) {
        }

        V8LockerScope(const V8LockerScope&) = delete;
        V8LockerScope(V8LockerScope&&) = delete;
        V8LockerScope& operator=(const V8LockerScope&) = delete;
        V8LockerScope& operator=(V8LockerScope&&) = delete;

    private:
        std::shared_ptr<v8::Locker> sharedV8Locker;
        std::optional<v8::Locker> ownedV8Locker;
    };

    namespace Inspector {
        class JavetInspector;
    }

    namespace Callback {
        class JavetCallbackContextReference;
    }

    [[nodiscard]] bool Initialize(JNIEnv* jniEnv) noexcept;

    class V8Runtime {
    public:
#ifdef ENABLE_NODE
        node::MultiIsolatePlatform* v8PlatformPointer;
#else
        V8Platform* v8PlatformPointer;
#endif
        v8::Isolate* v8Isolate;
        jobject externalV8Runtime;
        jthrowable externalException;
        V8GlobalObject v8GlobalObject;
        std::unique_ptr<Javet::Inspector::JavetInspector> v8Inspector;

#ifdef ENABLE_NODE
        V8Runtime(
            node::MultiIsolatePlatform* v8PlatformPointer,
            std::shared_ptr<node::ArrayBufferAllocator> nodeArrayBufferAllocator) noexcept;
#else
        V8Runtime(
            V8Platform* v8PlatformPointer,
            std::shared_ptr<V8ArrayBufferAllocator> v8ArrayBufferAllocator) noexcept;
#endif

        bool Await(const Javet::Enums::V8AwaitMode::V8AwaitMode awaitMode) noexcept;

        bool Close(JNIEnv* jniEnv) noexcept;

        inline bool ClearExternalException(JNIEnv* jniEnv) noexcept {
            if (HasExternalException()) {
                jniEnv->DeleteGlobalRef(externalException);
                INCREASE_COUNTER(Javet::Monitor::CounterType::DeleteGlobalRef);
                externalException = nullptr;
                return true;
            }
            return false;
        }

        inline bool ClearExternalV8Runtime(JNIEnv* jniEnv) noexcept {
            if (HasExternalV8Runtime()) {
                jniEnv->DeleteGlobalRef(externalV8Runtime);
                INCREASE_COUNTER(Javet::Monitor::CounterType::DeleteGlobalRef);
                externalV8Runtime = nullptr;
                return true;
            }
            return false;
        }

        void CloseV8Context() noexcept;
        void CloseV8Isolate() noexcept;

        void CloseCallbackContextReferences() noexcept;

        jbyteArray CreateSnapshot(JNIEnv* jniEnv) noexcept;

        /*
         * The following methods return false if the isolate or the context cannot be created.
         * The caller must not use the runtime afterwards except for closing it.
         */
        [[nodiscard]] bool CreateV8Context(JNIEnv* jniEnv, const jobject mRuntimeOptions) noexcept;
        [[nodiscard]] bool CreateV8Isolate(JNIEnv* jniEnv, const jobject mRuntimeOptions) noexcept;
        [[nodiscard]] bool CreateV8IsolateAndContext(JNIEnv* jniEnv, const jobject mRuntimeOptions) noexcept;

        static inline V8Runtime* FromHandle(jlong handle) noexcept {
            return reinterpret_cast<V8Runtime*>(handle);
        }

        static inline V8Runtime* FromV8Context(const V8LocalContext& v8Context) noexcept {
#ifdef ENABLE_NODE
            auto v8RuntimePointer = v8Context->GetEmbedderData(EMBEDDER_DATA_INDEX_V8_RUNTIME)
                ->ToBigInt(v8Context).ToLocalChecked()->Int64Value();
#else
            auto v8RuntimePointer = v8Context->GetEmbedderDataV2(EMBEDDER_DATA_INDEX_V8_RUNTIME)
                .As<v8::BigInt>()->Int64Value();
#endif
            return reinterpret_cast<V8Runtime*>(v8RuntimePointer);
        }

        /*
         * Shared V8 locker is for implicit mode.
         * Javet manages the lock automatically.
         */
        inline V8LockerScope GetSharedV8Locker() const noexcept {
            if (v8Locker) {
                return V8LockerScope(v8Locker);
            }
            return V8LockerScope(v8Isolate);
        }

        /*
         * Unique V8 locker is for explicit mode.
         * Application manages the lock.
         */
        inline V8LockerScope GetUniqueV8Locker() const noexcept {
            return V8LockerScope(v8Isolate);
        }

        inline V8ContextScope GetV8ContextScope(const V8LocalContext& v8LocalContext) const noexcept {
            return V8ContextScope(v8LocalContext);
        }

        inline V8LocalContext GetV8LocalContext() const noexcept {
            return v8GlobalContext.Get(v8Isolate);
        }

        inline V8IsolateScope GetV8IsolateScope() const noexcept {
            return V8IsolateScope(v8Isolate);
        }

        inline bool HasExternalException() const noexcept {
            return externalException != nullptr;
        }

        inline bool HasExternalV8Runtime() const noexcept {
            return externalV8Runtime != nullptr;
        }

        inline bool IsLocked() const noexcept {
            return (bool)v8Locker;
        }

        void RegisterCallbackContextReference(
            Callback::JavetCallbackContextReference* callbackContextReference) noexcept;

        void UnregisterCallbackContextReference(
            Callback::JavetCallbackContextReference* callbackContextReference) noexcept;

#ifdef ENABLE_NODE
        bool IsBuiltInModuleResolution(JNIEnv* jniEnv) const noexcept;

        inline bool IsStopping() const noexcept {
            return nodeStopping.load();
        }
#endif

        inline void Lock() noexcept {
            v8Locker.reset(new v8::Locker(v8Isolate));
        }

        inline void Register(const V8LocalContext& v8Context) noexcept {
#ifdef ENABLE_NODE
            v8Context->SetEmbedderData(EMBEDDER_DATA_INDEX_V8_RUNTIME, v8::BigInt::New(v8Isolate, TO_NATIVE_INT_64(this)));
#else
            v8Context->SetEmbedderDataV3(EMBEDDER_DATA_INDEX_V8_RUNTIME, v8::BigInt::New(v8Isolate, TO_NATIVE_INT_64(this)));
#endif
        }

        /*
         * The following methods return false if the replacement cannot be created.
         * In that case the isolate and the context are disposed,
         * and the runtime must not be used afterwards except for closing it.
         */
        [[nodiscard]] bool ResetV8Context(JNIEnv* jniEnv, const jobject mRuntimeOptions) noexcept;
        [[nodiscard]] bool ResetV8Isolate(JNIEnv* jniEnv, const jobject mRuntimeOptions) noexcept;

        jobject SafeToExternalV8Value(
            JNIEnv* jniEnv,
            V8Isolate* v8Isolate,
            const V8LocalContext& v8Context,
            const v8::internal::Tagged<V8InternalObject>& v8InternalObject) noexcept;

        jobject SafeToExternalV8Value(
            JNIEnv* jniEnv,
            V8Isolate* v8Isolate,
            const V8LocalContext& v8Context,
            const V8LocalValue& v8Value) noexcept;

#ifdef ENABLE_NODE
        inline void SetStopping(bool stopping) noexcept {
            nodeStopping.store(stopping);
        }
#endif

        inline void Unlock() noexcept {
            v8Locker.reset();
        }

        inline void Unregister(const V8LocalContext& v8Context) noexcept {
#ifdef ENABLE_NODE
            v8Context->SetEmbedderData(EMBEDDER_DATA_INDEX_V8_RUNTIME, v8::BigInt::New(v8Isolate, 0));
#else
            v8Context->SetEmbedderDataV3(EMBEDDER_DATA_INDEX_V8_RUNTIME, v8::BigInt::New(v8Isolate, 0));
#endif
        }

        virtual ~V8Runtime();

    private:
        enum class V8RuntimeState {
            Open,
            Closing,
            Closed,
        };

        std::atomic<V8RuntimeState> closeState;
#ifdef ENABLE_NODE
        // The following Node objects must be live as long as V8 context lives.
        std::shared_ptr<node::ArrayBufferAllocator> nodeArrayBufferAllocator;
        std::unique_ptr<node::Environment, decltype(&node::FreeEnvironment)> nodeEnvironment;
        std::unique_ptr<node::IsolateData, decltype(&node::FreeIsolateData)> nodeIsolateData;
        std::atomic_bool nodeStopping;
        uv_loop_t uvLoop;
        bool uvLoopInitialized;
        // CommonEnvironmentSetup manages the full lifecycle for snapshot
        // creation (CreateForSnapshotting). Restoration is managed separately
        // through nodeEnvironment/nodeIsolateData/uvLoop and nodeSnapshotData.
        // When set, nodeEnvironment/nodeIsolateData/uvLoop are NOT used;
        // the setup owns the isolate, environment, and event loop internally.
        std::unique_ptr<node::CommonEnvironmentSetup> nodeCommonSetup;
        node::EmbedderSnapshotData::Pointer nodeSnapshotData;
#else
        std::shared_ptr<V8ArrayBufferAllocator> v8ArrayBufferAllocator;
#endif
        std::unique_ptr<v8::SnapshotCreator> v8SnapshotCreator;
        std::unique_ptr<v8::StartupData, std::function<void(v8::StartupData*)>> v8StartupData;
        std::shared_ptr<v8::Locker> v8Locker;
        V8GlobalContext v8GlobalContext;
        std::mutex callbackContextReferencesMutex;
        std::unordered_set<Callback::JavetCallbackContextReference*> callbackContextReferences;

#ifdef ENABLE_NODE
        void CloseUVLoop() noexcept;
#endif
    };
}
