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

#include <chrono>
#include <limits>
#include <memory>
#include <new>
#include <thread>
#include <unordered_map>
#include <utility>
#include "javet_callbacks.h"
#include "javet_converter.h"
#include "javet_exceptions.h"
#include "javet_inspector.h"
#include "javet_v8_internal.h"
#include "javet_v8_runtime.h"

namespace Javet {
    static thread_local std::unordered_map<V8Runtime*, size_t> ExternalExceptionScopeDepths;

    jclass jclassRuntimeOptions;
    jclass jclassV8Runtime;
    jmethodID jmethodRuntimeOptionsIsCreateSnapshotEnabled;
    jmethodID jmethodRuntimeOptionsGetSnapshotBlob;
#ifdef ENABLE_NODE
    jmethodID jmethodNodeRuntimeOptionsGetConsoleArguments;
    jmethodID jmethodNodeRuntimeOptionsIsBuiltInModuleResolution;
    jmethodID jmethodV8RuntimeGetRuntimeOptions;
    std::mutex mutexForNodeResetEnvrironment;
    constexpr auto isolateShutdownTimeout = std::chrono::seconds(10);
    auto oneMillisecond = std::chrono::milliseconds(1);
#else
    jmethodID jmethodV8RuntimeOptionsGetGlobalName;
#endif

    bool Initialize(JNIEnv* jniEnv) noexcept {
        JNIInitializer jniInitializer(jniEnv);
#ifdef ENABLE_NODE
        jniInitializer.FindGlobalClass(jclassRuntimeOptions, "com/caoccao/javet/interop/options/NodeRuntimeOptions");
        jniInitializer.GetMethodID(jmethodNodeRuntimeOptionsGetConsoleArguments, jclassRuntimeOptions, "getConsoleArguments", "()[Ljava/lang/String;");
        jniInitializer.GetMethodID(jmethodNodeRuntimeOptionsIsBuiltInModuleResolution, jclassRuntimeOptions, "isBuiltInModuleResolution", "()Z");
        jniInitializer.FindGlobalClass(jclassV8Runtime, "com/caoccao/javet/interop/V8Runtime");
        jniInitializer.GetMethodID(jmethodV8RuntimeGetRuntimeOptions, jclassV8Runtime, "getRuntimeOptions", "()Lcom/caoccao/javet/interop/options/RuntimeOptions;");
#else
        jniInitializer.FindGlobalClass(jclassRuntimeOptions, "com/caoccao/javet/interop/options/V8RuntimeOptions");
        jniInitializer.GetMethodID(jmethodV8RuntimeOptionsGetGlobalName, jclassRuntimeOptions, "getGlobalName", "()Ljava/lang/String;");
#endif
        jniInitializer.GetMethodID(jmethodRuntimeOptionsIsCreateSnapshotEnabled, jclassRuntimeOptions, "isCreateSnapshotEnabled", "()Z");
        jniInitializer.GetMethodID(jmethodRuntimeOptionsGetSnapshotBlob, jclassRuntimeOptions, "getSnapshotBlob", "()[B");
        // Set V8 flags
        bool isFrozen = V8InternalFlagList::IsFrozen(); // Since V8 v10.5
        if (!isFrozen) {
            jclass jclassV8Flags = nullptr;
            jmethodID jmethodIDV8FlagsToString = nullptr;
            jmethodID jmethodIDV8FlagsSeal = nullptr;
            jfieldID jfieldIDRuntimeOptionsV8Flags = nullptr;
            jniInitializer.FindLocalClass(jclassV8Flags, "com/caoccao/javet/interop/options/V8Flags");
            jniInitializer.GetMethodID(jmethodIDV8FlagsToString, jclassV8Flags, "toString", "()Ljava/lang/String;");
            jniInitializer.GetMethodID(jmethodIDV8FlagsSeal, jclassV8Flags, "seal", "()Lcom/caoccao/javet/interop/options/V8Flags;");
            jniInitializer.GetStaticFieldID(jfieldIDRuntimeOptionsV8Flags, jclassRuntimeOptions, "V8_FLAGS", "Lcom/caoccao/javet/interop/options/V8Flags;");
            if (!jniInitializer.IsValid()) {
                DELETE_LOCAL_REF(jniEnv, jclassV8Flags);
                return false;
            }
            jobject mV8Flags = jniEnv->GetStaticObjectField(jclassRuntimeOptions, jfieldIDRuntimeOptionsV8Flags);
            jstring mV8FlagsString = (jstring)jniEnv->CallObjectMethod(mV8Flags, jmethodIDV8FlagsToString);
            jniEnv->DeleteLocalRef(jniEnv->CallObjectMethod(mV8Flags, jmethodIDV8FlagsSeal));
            auto v8FlagsString = Javet::Converter::ToUtf8String(jniEnv, mV8FlagsString);
            if (!v8FlagsString) {
                DELETE_LOCAL_REF(jniEnv, mV8FlagsString);
                DELETE_LOCAL_REF(jniEnv, mV8Flags);
                DELETE_LOCAL_REF(jniEnv, jclassV8Flags);
                return false;
            }
            v8::V8::SetFlagsFromString(v8FlagsString->data(), v8FlagsString->length());
            DELETE_LOCAL_REF(jniEnv, mV8FlagsString);
            DELETE_LOCAL_REF(jniEnv, mV8Flags);
            jniEnv->DeleteLocalRef(jclassV8Flags);
        }
        return jniInitializer.IsValid();
    }

    ExternalExceptionScope::ExternalExceptionScope(
        JNIEnv* jniEnv,
        V8Runtime* v8Runtime) noexcept
        : jniEnv(jniEnv), v8Runtime(v8Runtime) {
        if (v8Runtime != nullptr) {
            ++ExternalExceptionScopeDepths[v8Runtime];
        }
    }

    ExternalExceptionScope::~ExternalExceptionScope() {
        if (v8Runtime == nullptr) {
            return;
        }
        auto iterator = ExternalExceptionScopeDepths.find(v8Runtime);
        if (iterator != ExternalExceptionScopeDepths.end()) {
            if (--iterator->second == 0) {
                ExternalExceptionScopeDepths.erase(iterator);
                if (jniEnv != nullptr) {
                    v8Runtime->ClearExternalException(jniEnv);
                }
            }
        }
    }

    void GlobalAccessorGetterCallback(
        V8LocalName propertyName,
        const v8::PropertyCallbackInfo<v8::Value>& args) noexcept {
        args.GetReturnValue().Set(args.GetIsolate()->GetCurrentContext()->Global());
    }

#ifdef ENABLE_NODE
    V8Runtime::V8Runtime(
        node::MultiIsolatePlatform* v8PlatformPointer,
        std::shared_ptr<node::ArrayBufferAllocator> nodeArrayBufferAllocator) noexcept
        : closeState(V8RuntimeState::Open), nodeEnvironment(nullptr, node::FreeEnvironment), nodeIsolateData(nullptr, node::FreeIsolateData), nodeStopping(false), uvLoop(), uvLoopInitialized(false),
#else
    V8Runtime::V8Runtime(
        V8Platform* v8PlatformPointer,
        std::shared_ptr<V8ArrayBufferAllocator> v8ArrayBufferAllocator) noexcept
        : closeState(V8RuntimeState::Open),
#endif
        v8SnapshotCreator(nullptr), v8StartupData(nullptr, [](v8::StartupData* x) {
            delete[] x->data;
            delete x;
        }), v8Locker(nullptr) {
#ifdef ENABLE_NODE
        this->nodeArrayBufferAllocator = nodeArrayBufferAllocator;
#else
        this->v8ArrayBufferAllocator = v8ArrayBufferAllocator;
#endif
        externalV8Runtime = nullptr;
        externalException = nullptr;
        v8Isolate = nullptr;
        this->v8PlatformPointer = v8PlatformPointer;
    }

#ifdef ENABLE_NODE
    bool V8Runtime::Await(const Javet::Enums::V8AwaitMode::V8AwaitMode awaitMode) noexcept {
        bool hasMoreTasks = false;
        using namespace Javet::Enums::V8AwaitMode;
        uv_run_mode uvRunMode;
        switch (awaitMode)
        {
        case RunOnce:
        case RunTillNoMoreTasks:
            // UV_RUN_ONCE waits for libuv's backend timeout. Node's per-isolate
            // platform async handle wakes the loop when V8 tasks are posted.
            uvRunMode = UV_RUN_ONCE;
            break;
        default:
            uvRunMode = UV_RUN_NOWAIT;
            break;
        }
        uv_loop_t* loop = nodeCommonSetup ? nodeCommonSetup->event_loop() : &uvLoop;
        node::Environment* env = nodeCommonSetup ? nodeCommonSetup->env() : nodeEnvironment.get();
        do {
            {
                // Reduce the locking granularity so that Node.js can respond to requests from other threads.
                auto v8Locker = GetUniqueV8Locker();
                auto v8IsolateScope = GetV8IsolateScope();
                V8HandleScope v8HandleScope(v8Isolate);
                auto v8Context = GetV8LocalContext();
                auto v8ContextScope = GetV8ContextScope(v8Context);
                uv_run(loop, uvRunMode);
                // DrainTasks is thread-safe.
                v8PlatformPointer->DrainTasks(v8Isolate);
            }
            hasMoreTasks = uv_loop_alive(loop);
            if (awaitMode == RunTillNoMoreTasks && hasMoreTasks) {
                continue;
            }
            else {
                auto v8Locker = GetUniqueV8Locker();
                auto v8IsolateScope = GetV8IsolateScope();
                V8HandleScope v8HandleScope(v8Isolate);
                auto v8Context = GetV8LocalContext();
                auto v8ContextScope = GetV8ContextScope(v8Context);
                // node::EmitProcessBeforeExit is thread-safe.
                node::EmitProcessBeforeExit(env);
                hasMoreTasks = uv_loop_alive(loop);
            }
        } while (awaitMode == RunTillNoMoreTasks && hasMoreTasks);
        return hasMoreTasks;
    }
#else
    bool V8Runtime::Await(const Javet::Enums::V8AwaitMode::V8AwaitMode awaitMode) noexcept {
        // It has to be v8::platform::MessageLoopBehavior::kDoNotWait, otherwise it blockes;
        v8::platform::PumpMessageLoop(v8PlatformPointer, v8Isolate);
        // There is no event loop in the V8 mode, so the microtask queue is the only queue
        // left to drain. Even under the default kAuto policy the queue is not necessarily
        // empty here: V8 only drains it when the JS call depth drops to zero out of an Api
        // call that fires the call completed callback, and Promise::Then() / Promise::Catch()
        // do not, so the reaction jobs they enqueue would otherwise stay pending forever.
        v8Isolate->PerformMicrotaskCheckpoint();
        return false;
    }
#endif

    bool V8Runtime::Close(JNIEnv* jniEnv) noexcept {
        V8RuntimeState expectedState = V8RuntimeState::Open;
        if (!closeState.compare_exchange_strong(expectedState, V8RuntimeState::Closing)) {
            return false;
        }
        // V8 and Node teardown may invoke Java callbacks, so their global
        // references must remain valid until all native resources are closed.
        CloseV8Context();
        CloseV8Isolate();
        ClearExternalException(jniEnv);
        ClearExternalV8Runtime(jniEnv);
        closeState.store(V8RuntimeState::Closed);
        return true;
    }

    void V8Runtime::CloseV8Context() noexcept {
        v8Locker.reset();
        if (!v8GlobalContext.IsEmpty()) {
            auto internalV8Locker = GetUniqueV8Locker();
            auto v8IsolateScope = GetV8IsolateScope();
            V8HandleScope v8HandleScope(v8Isolate);
            auto v8LocalContext = GetV8LocalContext();
            CloseCallbackContextReferences();
            if (v8Inspector) {
                v8Inspector->contextDestroyed();
            }
            Unregister(v8LocalContext);
            v8GlobalObject.Reset();
        }
#ifdef ENABLE_NODE
        if (nodeCommonSetup) {
            if (!nodeCommonSetup->snapshot_creator()) {
                // Restoration path: drain event loop and stop before setup destructor.
                int errorCode = 0;
                if (!IsStopping()) {
                    auto internalV8Locker = GetUniqueV8Locker();
                    auto v8IsolateScope = GetV8IsolateScope();
                    V8HandleScope v8HandleScope(v8Isolate);
                    auto v8LocalContext = GetV8LocalContext();
                    auto v8ContextScope = GetV8ContextScope(v8LocalContext);
                    errorCode = node::SpinEventLoop(nodeCommonSetup->env()).FromMaybe(1);
                }
                if (errorCode == 0) {
                    node::Stop(nodeCommonSetup->env());
                }
            }
        }
        else if (nodeEnvironment) {
            int errorCode = 0;
            if (!IsStopping()) {
                auto internalV8Locker = GetUniqueV8Locker();
                auto v8IsolateScope = GetV8IsolateScope();
                V8HandleScope v8HandleScope(v8Isolate);
                auto v8LocalContext = GetV8LocalContext();
                auto v8ContextScope = GetV8ContextScope(v8LocalContext);
                errorCode = node::SpinEventLoop(nodeEnvironment.get()).FromMaybe(1);
            }
            if (errorCode != 0) {
                LOG_ERROR("node::EmitProcessExit() returns " << errorCode << ".");
            }
            // node::Stop is thread-safe and must be attempted even when
            // draining the event loop fails.
            int stopErrorCode = node::Stop(nodeEnvironment.get());
            if (stopErrorCode != 0) {
                LOG_ERROR("node::Stop() returns " << stopErrorCode << ".");
            }
            std::lock_guard<std::mutex> lock(mutexForNodeResetEnvrironment);
            auto internalV8Locker = GetUniqueV8Locker();
            auto v8IsolateScope = GetV8IsolateScope();
            LOG_DEBUG("nodeEnvironment.reset() begin");
            nodeEnvironment.reset();
            LOG_DEBUG("nodeEnvironment.reset() end");
            // A FinalizationRegistry cleanup task must not run the JavaScript finalizers
            // after the Environment is freed. This removes the registries of this context
            // from the dirty list so that a task that is still queued on the isolate, which
            // outlives the context in resetContext(), finds nothing to do. It has to be
            // called in the context because V8 only cleans up the current context.
            if (!v8GlobalContext.IsEmpty()) {
                V8HandleScope v8HandleScope(v8Isolate);
                auto v8LocalContext = GetV8LocalContext();
                auto v8ContextScope = GetV8ContextScope(v8LocalContext);
                v8Isolate->ContextDisposedNotification(v8::ContextDependants::kNoDependants);
            }
        }
#endif
        v8GlobalContext.Reset();
    }

    void V8Runtime::CloseV8Isolate() noexcept {
        if (v8Isolate != nullptr) {
            auto internalV8Locker = GetUniqueV8Locker();
            auto v8IsolateScope = GetV8IsolateScope();
            V8HandleScope v8HandleScope(v8Isolate);
            CloseCallbackContextReferences();
        }
        if (v8Inspector) {
            // The sessions that are not closed yet remove their breakpoints and disable their agents
            // in the isolate when the inspector is destroyed.
            auto internalV8Locker = GetSharedV8Locker();
            auto v8IsolateScope = GetV8IsolateScope();
            V8HandleScope v8HandleScope(v8Isolate);
            v8Inspector.reset();
        }
        v8GlobalObject.Reset();
        v8GlobalContext.Reset();
        v8Locker.reset();
#ifdef ENABLE_NODE
        if (nodeCommonSetup) {
            // CommonEnvironmentSetup owns the isolate, environment, isolate data,
            // and event loop. Its destructor handles all cleanup in the right order.
            nodeCommonSetup.reset();
            nodeSnapshotData.reset();
            v8StartupData.reset();
            v8Isolate = nullptr;
        }
        else {
            // Isolate must be the last one to be disposed.
            if (v8Isolate != nullptr) {
                const auto shutdownDeadline = std::chrono::steady_clock::now() + isolateShutdownTimeout;
                // The foreground tasks must not be flushed here. There is no isolate scope,
                // the Environment is freed and the tasks may run JavaScript that never returns,
                // e.g. FinalizationRegistry cleanup tasks. DisposeIsolate() discards them in
                // the same way as node::CommonEnvironmentSetup does.
                // node::FreeIsolateData is thread-safe.
                nodeIsolateData.reset();
                auto isIsolateFinished = std::make_shared<std::atomic_bool>(false);
                auto callbackState = new std::shared_ptr<std::atomic_bool>(isIsolateFinished);
                // AddIsolateFinishedCallback is thread-safe.
                v8PlatformPointer->AddIsolateFinishedCallback(v8Isolate, [](void* data) {
                    std::unique_ptr<std::shared_ptr<std::atomic_bool>> callbackState(
                        static_cast<std::shared_ptr<std::atomic_bool>*>(data));
                    (*callbackState)->store(true, std::memory_order_release);
                    }, callbackState);
                // UnregisterIsolate is thread-safe.
                v8PlatformPointer->DisposeIsolate(v8Isolate);
                if (v8SnapshotCreator) {
                    v8SnapshotCreator.reset();
                }
                while (!isIsolateFinished->load(std::memory_order_acquire)) {
                    uv_run(&uvLoop, UV_RUN_NOWAIT);
                    if (std::chrono::steady_clock::now() >= shutdownDeadline) {
                        LOG_ERROR("Timed out waiting for Node.js isolate shutdown.");
                        break;
                    }
                    std::this_thread::sleep_for(oneMillisecond);
                }
                v8Isolate = nullptr;
            }
            else {
                nodeIsolateData.reset();
            }
            CloseUVLoop();
            // Free snapshot data after isolate is disposed because the
            // isolate may reference the V8 blob inside SnapshotData.
            nodeSnapshotData.reset();
            v8StartupData.reset();
        }
#else
        // Isolate must be the last one to be disposed.
        if (v8Isolate != nullptr) {
            if (v8SnapshotCreator) {
                v8SnapshotCreator.reset();
            }
            else {
                v8Isolate->Dispose();
            }
            v8StartupData.reset();
            v8Isolate = nullptr;
        }
#endif
    }

    void V8Runtime::CloseCallbackContextReferences() noexcept {
        std::unordered_set<Callback::JavetCallbackContextReference*> references;
        {
            std::lock_guard<std::mutex> lock(callbackContextReferencesMutex);
            references.swap(callbackContextReferences);
        }
        for (auto callbackContextReference : references) {
            callbackContextReference->v8Runtime = nullptr;
            delete callbackContextReference;
            INCREASE_COUNTER(Javet::Monitor::CounterType::DeleteJavetCallbackContextReference);
        }
    }

#ifdef ENABLE_NODE
    void V8Runtime::CloseUVLoop() noexcept {
        if (!uvLoopInitialized) {
            return;
        }
        int errorCode = uv_loop_close(&uvLoop);
        while (errorCode == UV_EBUSY) {
            uv_walk(&uvLoop, [](uv_handle_t* handle, void*) {
                if (!uv_is_closing(handle)) {
                    uv_close(handle, nullptr);
                }
            }, nullptr);
            uv_run(&uvLoop, UV_RUN_DEFAULT);
            errorCode = uv_loop_close(&uvLoop);
        }
        if (errorCode == 0) {
            uvLoopInitialized = false;
        }
        else {
            LOG_ERROR("Failed to close uv loop. Reason: " << uv_err_name(errorCode));
        }
    }
#endif

    void V8Runtime::RegisterCallbackContextReference(
        Callback::JavetCallbackContextReference* callbackContextReference) noexcept {
        std::lock_guard<std::mutex> lock(callbackContextReferencesMutex);
        callbackContextReferences.insert(callbackContextReference);
    }

    void V8Runtime::UnregisterCallbackContextReference(
        Callback::JavetCallbackContextReference* callbackContextReference) noexcept {
        std::lock_guard<std::mutex> lock(callbackContextReferencesMutex);
        callbackContextReferences.erase(callbackContextReference);
    }

    jbyteArray V8Runtime::CreateSnapshot(JNIEnv* jniEnv) noexcept {
        jbyteArray jbytes = nullptr;
#ifdef ENABLE_NODE
        if (nodeCommonSetup && nodeCommonSetup->snapshot_creator()) {
            // Node.js snapshot via CommonEnvironmentSetup::CreateSnapshot().
            // This properly serializes IsolateData (eternal handles, private symbols),
            // Environment state, and all contexts with the correct callbacks.
            // Reset Javet's global handles BEFORE CreateSnapshot. The SnapshotCreator
            // iterates all v8::Global handles during CreateBlob() and crashes on any
            // handle it doesn't know about (like our JSGlobalProxy).
            v8GlobalContext.Reset();
            v8GlobalObject.Reset();
            // Drain the event loop before creating the snapshot.
            node::SpinEventLoop(nodeCommonSetup->env());
            auto snapshot = nodeCommonSetup->CreateSnapshot();
            if (snapshot) {
                auto blobVec = snapshot->ToBlob();
                if (blobVec.size() <= static_cast<size_t>(std::numeric_limits<jsize>::max())) {
                    jbytes = jniEnv->NewByteArray(static_cast<jsize>(blobVec.size()));
                    if (jbytes != nullptr && !blobVec.empty()) {
                        jniEnv->SetByteArrayRegion(
                            jbytes,
                            0,
                            static_cast<jsize>(blobVec.size()),
                            reinterpret_cast<const jbyte*>(blobVec.data()));
                        if (jniEnv->ExceptionCheck()) {
                            DELETE_LOCAL_REF(jniEnv, jbytes);
                            jbytes = nullptr;
                        }
                    }
                }
            }
        }
#else
        if (v8SnapshotCreator) {
            // V8 mode snapshot.
            auto v8LocalContext = GetV8LocalContext();
            v8GlobalContext.Reset();
            v8GlobalObject.Reset();
            v8SnapshotCreator->SetDefaultContext(v8LocalContext);
            v8::StartupData newV8StartupData = v8SnapshotCreator->CreateBlob(v8::SnapshotCreator::FunctionCodeHandling::kKeep);
            if (newV8StartupData.IsValid()) {
                std::unique_ptr<const char[]> snapshotData(newV8StartupData.data);
                jbytes = jniEnv->NewByteArray(newV8StartupData.raw_size);
                if (jbytes != nullptr && newV8StartupData.raw_size > 0) {
                    jniEnv->SetByteArrayRegion(
                        jbytes,
                        0,
                        newV8StartupData.raw_size,
                        reinterpret_cast<const jbyte*>(snapshotData.get()));
                    if (jniEnv->ExceptionCheck()) {
                        DELETE_LOCAL_REF(jniEnv, jbytes);
                        jbytes = nullptr;
                    }
                }
            }
            // Restore context and global object.
            v8GlobalContext.Reset(v8Isolate, v8LocalContext);
            v8GlobalObject.Reset(v8Isolate, v8LocalContext->Global()->ToObject(v8LocalContext).ToLocalChecked());
        }
#endif
        return jbytes;
    }

    bool V8Runtime::CreateV8Context(JNIEnv* jniEnv, const jobject mRuntimeOptions) noexcept {
        if (v8Isolate == nullptr) {
            LOG_ERROR("Failed to create V8 context because there is no isolate.");
            return false;
        }
        auto internalV8Locker = GetSharedV8Locker();
        auto v8IsolateScope = GetV8IsolateScope();
        V8HandleScope v8HandleScope(v8Isolate);
#ifdef ENABLE_NODE
        v8::Local<v8::Context> v8LocalContext;
        if (nodeCommonSetup) {
            // Snapshot creation: context already created by CommonEnvironmentSetup.
            v8LocalContext = nodeCommonSetup->context();
        }
        else if (nodeSnapshotData && !nodeIsolateData) {
            // Snapshot restoration: CreateIsolateData and CreateEnvironment must happen
            // in the same Locker/HandleScope, matching CommonEnvironmentSetup's constructor.
            nodeIsolateData.reset(node::CreateIsolateData(
                v8Isolate, &uvLoop, v8PlatformPointer,
                nodeArrayBufferAllocator.get(), nodeSnapshotData.get()));
            node::crypto::InitCryptoOnce(v8Isolate);
            std::vector<std::string> args{ DEFAULT_SCRIPT_NAME };
            std::vector<std::string> execArgs;
            auto consoleArgumentsResult = Javet::Converter::ExtractStringVector(
                jniEnv,
                mRuntimeOptions,
                jmethodNodeRuntimeOptionsGetConsoleArguments,
                Javet::Converter::StringArrayNullability::Nullable,
                Javet::Converter::StringEncoding::Utf8);
            if (consoleArgumentsResult.success) {
                args.reserve(args.size() + consoleArgumentsResult.strings.size());
                for (auto& consoleArgument : consoleArgumentsResult.strings) {
                    args.emplace_back(std::move(consoleArgument));
                }
            }
            else {
                LOG_ERROR("Failed to extract Node.js console arguments.");
            }
            // node::CreateEnvironment is not thread-safe.
            std::lock_guard<std::mutex> lock(mutexForNodeResetEnvrironment);
            auto flags = static_cast<node::EnvironmentFlags::Flags>(
                node::EnvironmentFlags::kOwnsProcessState
                | node::EnvironmentFlags::kNoCreateInspector);
            // Pass an empty context to trigger snapshot restoration path.
            // Node.js detects snapshot_data() on IsolateData and calls
            // Context::FromSnapshot with the proper deserialization callbacks.
            nodeEnvironment.reset(node::CreateEnvironment(
                nodeIsolateData.get(),
                v8::Local<v8::Context>(),
                args,
                execArgs,
                flags));
            if (nodeEnvironment) {
                v8LocalContext = nodeEnvironment->context();
            }
        }
        else {
            // Normal path: create context via node::NewContext.
            v8LocalContext = node::NewContext(v8Isolate);
        }
        if (v8LocalContext.IsEmpty()) {
            LOG_ERROR("Failed to create Node.js context.");
            return false;
        }
        auto v8ContextScope = GetV8ContextScope(v8LocalContext);
        if (nodeCommonSetup) {
            // Snapshot creation: bootstrap the environment.
            node::LoadEnvironment(nodeCommonSetup->env(), INIT_SCRIPT_WITH_SNAPSHOT);
        }
        else if (nodeSnapshotData && nodeEnvironment) {
            // Snapshot restoration: load with empty callback (state restored from snapshot).
            node::LoadEnvironment(nodeEnvironment.get(), node::StartExecutionCallback{});
        }
        else if (!nodeEnvironment) {
            // Normal path: create and load the environment.
            std::vector<std::string> args{ DEFAULT_SCRIPT_NAME };
            std::vector<std::string> execArgs;
            auto consoleArgumentsResult = Javet::Converter::ExtractStringVector(
                jniEnv,
                mRuntimeOptions,
                jmethodNodeRuntimeOptionsGetConsoleArguments,
                Javet::Converter::StringArrayNullability::Nullable,
                Javet::Converter::StringEncoding::Utf8);
            if (consoleArgumentsResult.success) {
                if (consoleArgumentsResult.present) {
                    LOG_DEBUG("Node.js console argument count is " << consoleArgumentsResult.strings.size());
                }
                args.reserve(args.size() + consoleArgumentsResult.strings.size());
                for (size_t i = 0; i < consoleArgumentsResult.strings.size(); ++i) {
                    LOG_DEBUG("    " << i << ": " << consoleArgumentsResult.strings[i]);
                    args.emplace_back(std::move(consoleArgumentsResult.strings[i]));
                }
            }
            else {
                LOG_ERROR("Failed to extract Node.js console arguments.");
            }
            // node::CreateEnvironment is not thread-safe.
            std::lock_guard<std::mutex> lock(mutexForNodeResetEnvrironment);
            auto flags = static_cast<node::EnvironmentFlags::Flags>(
                node::EnvironmentFlags::kOwnsProcessState
                | node::EnvironmentFlags::kNoCreateInspector);
            nodeEnvironment.reset(node::CreateEnvironment(
                nodeIsolateData.get(),
                v8LocalContext,
                args,
                execArgs,
                flags));
            if (!nodeEnvironment) {
                LOG_ERROR("Failed to create Node.js environment.");
                return false;
            }
            // node::LoadEnvironment is thread-safe.
            V8MaybeLocalValue v8MaybeLocalValue;
            v8MaybeLocalValue = node::LoadEnvironment(
                nodeEnvironment.get(),
                INIT_SCRIPT_WITHOUT_SNAPSHOT
            );
        }
#else
        auto v8ObjectTemplate = v8::ObjectTemplate::New(v8Isolate);
        if (mRuntimeOptions != nullptr) {
            jstring mGlobalName = (jstring)jniEnv->CallObjectMethod(mRuntimeOptions, jmethodV8RuntimeOptionsGetGlobalName);
            if (mGlobalName != nullptr) {
                auto umGlobalName = Javet::Converter::ToV8String(jniEnv, v8Isolate, mGlobalName);
                v8ObjectTemplate->SetNativeDataProperty(umGlobalName, GlobalAccessorGetterCallback);
                DELETE_LOCAL_REF(jniEnv, mGlobalName);
            }
        }
        auto v8LocalContext = v8::Context::New(v8Isolate, nullptr, v8ObjectTemplate);
        if (v8LocalContext.IsEmpty()) {
            LOG_ERROR("Failed to create V8 context.");
            return false;
        }
        auto v8ContextScope = GetV8ContextScope(v8LocalContext);
#endif
        Register(v8LocalContext);
        v8GlobalContext.Reset(v8Isolate, v8LocalContext);
        v8GlobalObject.Reset(
            v8Isolate, v8LocalContext->Global()->ToObject(v8LocalContext).ToLocalChecked());
        // Notify the inspector about the new context.
        if (v8Inspector) {
            v8Inspector->contextCreated();
        }
        return true;
    }

    bool V8Runtime::CreateV8Isolate(JNIEnv* jniEnv, const jobject mRuntimeOptions) noexcept {
        bool createSnapshotEnabled = false;
        jbyteArray snapshotBlob = nullptr;
        if (mRuntimeOptions != nullptr) {
            createSnapshotEnabled = jniEnv->CallBooleanMethod(mRuntimeOptions, jmethodRuntimeOptionsIsCreateSnapshotEnabled);
            snapshotBlob = (jbyteArray)jniEnv->CallObjectMethod(mRuntimeOptions, jmethodRuntimeOptionsGetSnapshotBlob);
            if (snapshotBlob) {
                jsize snapshotBlobSize = jniEnv->GetArrayLength(snapshotBlob);
                auto startupData = std::unique_ptr<v8::StartupData>(
                    new (std::nothrow) v8::StartupData());
                auto snapshotData = std::unique_ptr<char[]>(
                    new (std::nothrow) char[snapshotBlobSize]);
                if (startupData && snapshotData) {
                    if (snapshotBlobSize > 0) {
                        jniEnv->GetByteArrayRegion(
                            snapshotBlob,
                            0,
                            snapshotBlobSize,
                            reinterpret_cast<jbyte*>(snapshotData.get()));
                    }
                    if (!jniEnv->ExceptionCheck()) {
                        startupData->data = snapshotData.release();
                        startupData->raw_size = snapshotBlobSize;
                        v8StartupData.reset(startupData.release());
                    }
                }
                DELETE_LOCAL_REF(jniEnv, snapshotBlob);
                if (!v8StartupData) {
                    // The runtime must not silently start without the requested snapshot.
                    LOG_ERROR("Failed to copy the snapshot blob.");
                    return false;
                }
            }
        }
#ifdef ENABLE_NODE
        if (createSnapshotEnabled) {
            // Snapshot creation: use CommonEnvironmentSetup::CreateForSnapshotting.
            // This is the official Node.js embedder API that properly handles
            // SnapshotCreator setup, IsolateData serialization (eternal handles),
            // and the is_building_snapshot() flag for code cache guards.
            std::vector<std::string> errors;
            std::vector<std::string> args{ DEFAULT_SCRIPT_NAME, node::GetAnonymousMainPath() };
            std::vector<std::string> execArgs;
            auto consoleArgumentsResult = Javet::Converter::ExtractStringVector(
                jniEnv,
                mRuntimeOptions,
                jmethodNodeRuntimeOptionsGetConsoleArguments,
                Javet::Converter::StringArrayNullability::Nullable,
                Javet::Converter::StringEncoding::Utf8);
            if (consoleArgumentsResult.success) {
                args.reserve(args.size() + consoleArgumentsResult.strings.size());
                for (auto& consoleArgument : consoleArgumentsResult.strings) {
                    args.emplace_back(std::move(consoleArgument));
                }
            }
            else {
                LOG_ERROR("Failed to extract Node.js console arguments.");
            }
            nodeCommonSetup = node::CommonEnvironmentSetup::CreateForSnapshotting(
                v8PlatformPointer, &errors, args, execArgs);
            if (!nodeCommonSetup) {
                LOG_ERROR("CreateForSnapshotting failed with " << errors.size() << " error(s).");
                for ([[maybe_unused]] auto& error : errors) {
                    LOG_ERROR("    " << error);
                }
                return false;
            }
            v8Isolate = nodeCommonSetup->isolate();
        }
        else if (v8StartupData) {
            // Snapshot restoration: bypass CommonEnvironmentSetup::CreateFromSnapshot
            // because node::NewIsolate has a static variable that forces all isolates
            // to use the first-ever snapshot blob (CanUseCustomSnapshotPerIsolate() == false).
            // We create the isolate manually with the correct snapshot blob.
            // Note: CreateIsolateData and CreateEnvironment are deferred to CreateV8Context
            // so they execute in a single Locker/HandleScope, matching the
            // CommonEnvironmentSetup constructor pattern.
            std::vector<char> blobVec(v8StartupData->data, v8StartupData->data + v8StartupData->raw_size);
            // An empty pointer is returned if the blob is malformed or built by another Node.js version.
            nodeSnapshotData = node::EmbedderSnapshotData::FromBlob(blobVec);
            if (!nodeSnapshotData) {
                LOG_ERROR("Failed to parse EmbedderSnapshotData from blob.");
                return false;
            }
            int errorCode = uv_loop_init(&uvLoop);
            if (errorCode != 0) {
                LOG_ERROR("Failed to init uv loop. Reason: " << uv_err_name(errorCode));
                return false;
            }
            uvLoopInitialized = true;
            v8Isolate = Javet::NewIsolateForSnapshotRestore(
                v8PlatformPointer, &uvLoop, nodeSnapshotData.get(), nodeArrayBufferAllocator);
            if (v8Isolate == nullptr) {
                LOG_ERROR("Failed to create Node.js isolate from the snapshot.");
                return false;
            }
            v8Isolate->SetModifyCodeGenerationFromStringsCallback(nullptr);
        }
        else {
            int errorCode = uv_loop_init(&uvLoop);
            if (errorCode != 0) {
                LOG_ERROR("Failed to init uv loop. Reason: " << uv_err_name(errorCode));
                return false;
            }
            uvLoopInitialized = true;
            // node::NewIsolate is thread-safe.
            v8Isolate = node::NewIsolate(nodeArrayBufferAllocator, &uvLoop, v8PlatformPointer);
            if (v8Isolate == nullptr) {
                LOG_ERROR("Failed to create Node.js isolate.");
                return false;
            }
            auto internalV8Locker = GetUniqueV8Locker();
            auto v8IsolateScope = GetV8IsolateScope();
            V8HandleScope v8HandleScope(v8Isolate);
            // node::CreateIsolateData is thread-safe.
            nodeIsolateData.reset(node::CreateIsolateData(v8Isolate, &uvLoop, v8PlatformPointer, nodeArrayBufferAllocator.get()));
            node::crypto::InitCryptoOnce(v8Isolate);
            v8Isolate->SetModifyCodeGenerationFromStringsCallback(nullptr);
        }
#else
        // V8 mode + pointer compression in multi-cage mode: allocate a fresh
        // IsolateGroup so each isolate gets its own 4 GB pointer-compression
        // cage instead of sharing the process-wide cage. The IsolateGroup is
        // reference counted; Isolate::Allocate/New acquires a reference, so
        // the local can drop its reference on scope exit. The cage's virtual
        // memory mapping is released when the isolate is disposed.
#if defined(V8_COMPRESS_POINTERS) && defined(V8_COMPRESS_POINTERS_IN_MULTIPLE_CAGES)
        v8::IsolateGroup v8IsolateGroup = v8::IsolateGroup::Create();
        // With V8_ENABLE_SANDBOX the array buffer backing stores must live
        // inside the IsolateGroup's sandbox address space. The process-wide
        // GlobalV8ArrayBufferAllocator (NewDefaultAllocator() with no group)
        // falls back to malloc/free and triggers
        // "ArrayBuffer backing stores must be allocated inside the sandbox".
        // Override with the group-aware overload so this runtime's backing
        // stores land in the right sandbox. The allocator must outlive the
        // isolate; storing it on the V8Runtime via reset() achieves that.
        v8ArrayBufferAllocator.reset(V8ArrayBufferAllocator::NewDefaultAllocator(v8IsolateGroup));
        if (createSnapshotEnabled) {
            v8Isolate = v8::Isolate::Allocate(v8IsolateGroup);
            v8SnapshotCreator.reset(new v8::SnapshotCreator(v8Isolate, nullptr, v8StartupData.get(), true));
        }
        else {
            v8::Isolate::CreateParams createParams;
            createParams.array_buffer_allocator = v8ArrayBufferAllocator.get();
            createParams.oom_error_callback = Javet::Callback::OOMErrorCallback;
            createParams.snapshot_blob = v8StartupData.get();
            v8Isolate = v8::Isolate::New(v8IsolateGroup, createParams);
        }
#else
        if (createSnapshotEnabled) {
            v8Isolate = v8::Isolate::Allocate();
            v8SnapshotCreator.reset(new v8::SnapshotCreator(v8Isolate, nullptr, v8StartupData.get(), true));
        }
        else {
            v8::Isolate::CreateParams createParams;
            createParams.array_buffer_allocator = v8ArrayBufferAllocator.get();
            createParams.oom_error_callback = Javet::Callback::OOMErrorCallback;
            createParams.snapshot_blob = v8StartupData.get();
            v8Isolate = v8::Isolate::New(createParams);
        }
#endif
        if (v8Isolate == nullptr) {
            LOG_ERROR("Failed to create V8 isolate.");
            return false;
        }
        v8Isolate->SetPromiseRejectCallback(Javet::Callback::JavetPromiseRejectCallback);
#endif
        return true;
    }

    bool V8Runtime::CreateV8IsolateAndContext(JNIEnv* jniEnv, const jobject mRuntimeOptions) noexcept {
        if (CreateV8Isolate(jniEnv, mRuntimeOptions) && CreateV8Context(jniEnv, mRuntimeOptions)) {
            return true;
        }
        // Dispose the partially initialized resources so that no API runs against
        // a missing isolate or context, and the runtime can still be closed safely.
        CloseV8Context();
        CloseV8Isolate();
        return false;
    }

    bool V8Runtime::ResetV8Context(JNIEnv* jniEnv, const jobject mRuntimeOptions) noexcept {
        CloseV8Context();
#ifdef ENABLE_NODE
        if (nodeCommonSetup || nodeSnapshotData) {
            // Snapshot creation owns the context through CommonEnvironmentSetup.
            // Restoration needs a fresh isolate to deserialize the snapshot again.
            CloseV8Isolate();
            return CreateV8IsolateAndContext(jniEnv, mRuntimeOptions);
        }
#endif
        if (CreateV8Context(jniEnv, mRuntimeOptions)) {
            return true;
        }
        CloseV8Context();
        CloseV8Isolate();
        return false;
    }

    bool V8Runtime::ResetV8Isolate(JNIEnv* jniEnv, const jobject mRuntimeOptions) noexcept {
        CloseV8Context();
        CloseV8Isolate();
        return CreateV8IsolateAndContext(jniEnv, mRuntimeOptions);
    }

    jobject V8Runtime::SafeToExternalV8Value(
        JNIEnv* jniEnv,
        V8Isolate* v8Isolate,
        const V8LocalContext& v8Context,
        const v8::internal::Tagged<V8InternalObject>& v8InternalObject) noexcept {
        V8TryCatch v8TryCatch(v8Isolate);
        jobject externalV8Value = Javet::Converter::ToExternalV8Value(jniEnv, this, v8Context, v8InternalObject);
        if (v8TryCatch.HasCaught()) {
            DELETE_LOCAL_REF(jniEnv, externalV8Value);
            return Javet::Exceptions::ThrowJavetExecutionException(jniEnv, this, v8Context, v8TryCatch);
        }
        return externalV8Value;
    }

    jobject V8Runtime::SafeToExternalV8Value(
        JNIEnv* jniEnv,
        V8Isolate* v8Isolate,
        const V8LocalContext& v8Context,
        const V8LocalValue& v8Value) noexcept {
        V8TryCatch v8TryCatch(v8Isolate);
        jobject externalV8Value = Javet::Converter::ToExternalV8Value(jniEnv, this, v8Context, v8Value);
        if (v8TryCatch.HasCaught()) {
            DELETE_LOCAL_REF(jniEnv, externalV8Value);
            return Javet::Exceptions::ThrowJavetExecutionException(jniEnv, this, v8Context, v8TryCatch);
        }
        return externalV8Value;
    }

#ifdef ENABLE_NODE
    bool V8Runtime::IsBuiltInModuleResolution(JNIEnv* jniEnv) const noexcept {
        bool result = false;
        jobject mRuntimeOptions = jniEnv->CallObjectMethod(
            externalV8Runtime, jmethodV8RuntimeGetRuntimeOptions);
        if (mRuntimeOptions != nullptr) {
            result = jniEnv->CallBooleanMethod(
                mRuntimeOptions, jmethodNodeRuntimeOptionsIsBuiltInModuleResolution);
            DELETE_LOCAL_REF(jniEnv, mRuntimeOptions);
        }
        return result;
    }
#endif

    V8Runtime::~V8Runtime() {
        V8RuntimeState expectedState = V8RuntimeState::Open;
        if (closeState.compare_exchange_strong(expectedState, V8RuntimeState::Closing)) {
            CloseV8Context();
            CloseV8Isolate();
            closeState.store(V8RuntimeState::Closed);
        }
    }
}

