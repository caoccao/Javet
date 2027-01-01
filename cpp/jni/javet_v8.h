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

#pragma once

// V8 mode on Windows, Linux, macOS, and 64-bit Android is built with
// v8_enable_pointer_compression=true and
// v8_enable_pointer_compression_shared_cage=false, so each isolate group gets
// its own 4 GB cage (multi-cage mode). Windows, Linux, and macOS additionally
// enable v8_enable_sandbox=true, which requires use_safe_libcxx (i.e.
// use_custom_libcxx && enable_safe_libcxx). The macOS, Linux, and Windows
// builds therefore pull in V8's hermetic libc++ (see Darwin.cmake / Linux.cmake
// / Windows.cmake). Android keeps the system libc++ and so keeps the sandbox
// off. See
// scripts/v8/gn/{windows-x86_64,linux-*,macos-*,android-{arm64,x86_64}}-args.gn.
//
// V8's public headers gate ABI-affecting types (HeapObjectSlot et al.) on
// these macros, so Javet must define them before any <v8.h> include or
// symbol mangling will diverge from v8_monolith.{lib,a}. 32-bit Android V8
// keeps pointer compression off; Node.js's bundled V8 also doesn't enable
// these macros (ENABLE_NODE is set by JavetNode.cmake). The LP64/_WIN64 guard
// prevents the macros from leaking into 32-bit Android builds, which also
// define __ANDROID__.
//
// V8_COMPRESS_POINTERS_IN_SHARED_CAGE is intentionally NOT defined: the
// public headers detect multi-cage mode via
// `defined(V8_COMPRESS_POINTERS) && !defined(V8_COMPRESS_POINTERS_IN_SHARED_CAGE)`,
// which gates the IsolateGroup-aware overloads on Isolate and
// ArrayBuffer::Allocator. The shared-cage-only defines
// V8_CONTIGUOUS_COMPRESSED_RO_SPACE / _SIZE_MB are likewise omitted.
//
// Values are 1 (not empty) because V8 uses both `#ifdef` and `#if` on these
// macros; `#if V8_COMPRESS_POINTERS` needs a substitutable value.
#if !defined(ENABLE_NODE) && \
    (defined(_WIN32) || defined(__linux__) || defined(__APPLE__) || defined(__ANDROID__)) && \
    (defined(_WIN64) || defined(__LP64__))
#ifndef V8_COMPRESS_POINTERS
#define V8_COMPRESS_POINTERS 1
#endif
#ifndef V8_COMPRESS_POINTERS_IN_MULTIPLE_CAGES
#define V8_COMPRESS_POINTERS_IN_MULTIPLE_CAGES 1
#endif
#ifndef V8_31BIT_SMIS_ON_64BIT_ARCH
#define V8_31BIT_SMIS_ON_64BIT_ARCH 1
#endif
#ifndef V8_EXTERNAL_CODE_SPACE
#define V8_EXTERNAL_CODE_SPACE 1
#endif
#ifndef V8_SHORT_BUILTIN_CALLS
#define V8_SHORT_BUILTIN_CALLS 1
#endif
#ifndef V8_STATIC_ROOTS
#define V8_STATIC_ROOTS 1
#endif
#ifndef V8_ARRAY_BUFFER_INTERNAL_FIELD_COUNT
#define V8_ARRAY_BUFFER_INTERNAL_FIELD_COUNT 0
#endif
#ifndef V8_ARRAY_BUFFER_VIEW_INTERNAL_FIELD_COUNT
#define V8_ARRAY_BUFFER_VIEW_INTERNAL_FIELD_COUNT 0
#endif
#ifndef V8_PROMISE_INTERNAL_FIELD_COUNT
#define V8_PROMISE_INTERNAL_FIELD_COUNT 0
#endif
// Sandbox is enabled for Windows, Linux, and macOS V8 builds. Android keeps it
// off because it doesn't link V8's hermetic libc++ - see comment above.
#if (defined(_WIN32) || defined(__linux__) || defined(__APPLE__)) && !defined(__ANDROID__)
#ifndef V8_ENABLE_SANDBOX
#define V8_ENABLE_SANDBOX 1
#endif
#endif
#endif

#pragma warning(disable: 4018)
#pragma warning(disable: 4244)
#include <libplatform/libplatform.h>
#include <v8.h>
#include <v8-inspector.h>
#pragma warning(default: 4018)
#pragma warning(default: 4244)
#include "javet_enums.h"

#ifdef _WIN32
#pragma comment(lib, "DbgHelp.lib")
#pragma comment(lib, "Iphlpapi.lib")
#pragma comment(lib, "ntdll.lib")
#pragma comment(lib, "Psapi.lib")
#pragma comment(lib, "Userenv.lib")
#pragma comment(lib, "Winmm.lib")
#pragma comment(lib, "Ws2_32.lib")
#endif

// V8 mode on Windows uses Chromium's libc++ instead of MSVC's STL. libc++'s
// std::exception_ptr delegates to MSVC's __ExceptionPtr* family in
// libcpmt.lib, but libc++'s headers set _LIBCPP_NO_AUTO_LINK so libcpmt
// isn't pulled in automatically. Request it here. Node mode keeps MSVC's
// STL, which already auto-links libcpmt via its own pragmas.
#if defined(_WIN32) && !defined(ENABLE_NODE)
#pragma comment(lib, "libcpmt.lib")
#endif

 // Scope

using V8ContextScope = v8::Context::Scope;
using V8EscapableHandleScope = v8::EscapableHandleScope;
using V8HandleScope = v8::HandleScope;
using V8IsolateScope = v8::Isolate::Scope;

// Local

using V8LocalArray = v8::Local<v8::Array>;
using V8LocalBigInt = v8::Local<v8::BigInt>;
using V8LocalBigIntObject = v8::Local<v8::BigIntObject>;
using V8LocalBoolean = v8::Local<v8::Boolean>;
using V8LocalBooleanObject = v8::Local<v8::BooleanObject>;
using V8LocalContext = v8::Local<v8::Context>;
using V8LocalData = v8::Local<v8::Data>;
using V8LocalFixedArray = v8::Local<v8::FixedArray>;
using V8LocalFunction = v8::Local<v8::Function>;
using V8LocalInteger = v8::Local<v8::Integer>;
using V8LocalMap = v8::Local<v8::Map>;
using V8LocalModule = v8::Local<v8::Module>;
using V8LocalName = v8::Local<v8::Name>;
using V8LocalNumber = v8::Local<v8::Number>;
using V8LocalNumberObject = v8::Local<v8::NumberObject>;
using V8LocalObject = v8::Local<v8::Object>;
using V8LocalPrimitive = v8::Local<v8::Primitive>;
using V8LocalPrimitiveArray = v8::Local<v8::PrimitiveArray>;
using V8LocalPromise = v8::Local<v8::Promise>;
using V8LocalProxy = v8::Local<v8::Proxy>;
using V8LocalRegExp = v8::Local<v8::RegExp>;
using V8LocalScript = v8::Local<v8::Script>;
using V8LocalSet = v8::Local<v8::Set>;
using V8LocalString = v8::Local<v8::String>;
using V8LocalStringObject = v8::Local<v8::StringObject>;
using V8LocalSymbol = v8::Local<v8::Symbol>;
using V8LocalSymbolObject = v8::Local<v8::SymbolObject>;
using V8LocalValue = v8::Local<v8::Value>;

// Maybe

using V8MaybeBool = v8::Maybe<bool>;

// Maybe Local

using V8MaybeLocalFunction = v8::MaybeLocal<v8::Function>;
using V8MaybeLocalModule = v8::MaybeLocal<v8::Module>;
using V8MaybeLocalPromise = v8::MaybeLocal<v8::Promise>;
using V8MaybeLocalPromiseResolver = v8::MaybeLocal<v8::Promise::Resolver>;
using V8MaybeLocalProxy = v8::MaybeLocal<v8::Proxy>;
using V8MaybeLocalString = v8::MaybeLocal<v8::String>;
using V8MaybeLocalValue = v8::MaybeLocal<v8::Value>;

// Compile Results

namespace Javet {
    namespace Compiler {
        template<typename T>
        struct CompileResult final {
            v8::MaybeLocal<T> compiledValue;
            Enums::V8CachedDataState cachedDataState = Enums::V8CachedDataState::None;
            bool failed = false;
        };

        using FunctionCompileResult = CompileResult<v8::Function>;
        using ModuleCompileResult = CompileResult<v8::Module>;
        using ScriptCompileResult = CompileResult<v8::Script>;
    }
}

// Global

using V8GlobalContext = v8::Global<v8::Context>;
using V8GlobalObject = v8::Global<v8::Object>;

// Persistent

using V8PersistentArray = v8::Persistent<v8::Array>;
using V8PersistentBigInt = v8::Persistent<v8::BigInt>;
using V8PersistentContext = v8::Persistent<v8::Context>;
using V8PersistentData = v8::Persistent<v8::Data>;
using V8PersistentFunction = v8::Persistent<v8::Function>;
using V8PersistentMap = v8::Persistent<v8::Map>;
using V8PersistentModule = v8::Persistent<v8::Module>;
using V8PersistentObject = v8::Persistent<v8::Object>;
using V8PersistentPromise = v8::Persistent<v8::Promise>;
using V8PersistentProxy = v8::Persistent<v8::Proxy>;
using V8PersistentRegExp = v8::Persistent<v8::RegExp>;
using V8PersistentScript = v8::Persistent<v8::Script>;
using V8PersistentSet = v8::Persistent<v8::Set>;
using V8PersistentSymbol = v8::Persistent<v8::Symbol>;
using V8PersistentSymbolObject = v8::Persistent<v8::SymbolObject>;
using V8PersistentValue = v8::Persistent<v8::Value>;

using V8ArrayBufferAllocator = v8::ArrayBuffer::Allocator;
using V8Isolate = v8::Isolate;
using V8Platform = v8::Platform;
using V8ScriptCompilerCachedData = v8::ScriptCompiler::CachedData;
using V8ScriptCompilerCachedDataBufferPolicy = v8::ScriptCompiler::CachedData::BufferPolicy;
using V8ScriptCompilerSource = v8::ScriptCompiler::Source;
using V8StringUtf8Value = v8::String::Utf8Value;
using V8StringValue = v8::String::Value;
using V8TryCatch = v8::TryCatch;

// To Java

template<typename T>
constexpr auto TO_JAVA_LONG(T handle) {
    return reinterpret_cast<jlong>(handle);
}

// To Native

template<typename T>
constexpr auto TO_NATIVE_INT_64(T handle) {
    return reinterpret_cast<int64_t>(handle);
}

// To V8 Persistent Pointer

template<typename T>
constexpr auto TO_V8_PERSISTENT_CONTEXT_POINTER(T handle) {
    return reinterpret_cast<V8PersistentContext*>(handle);
}

template<typename T>
constexpr auto TO_V8_PERSISTENT_DATA_POINTER(T handle) {
    return reinterpret_cast<V8PersistentData*>(handle);
}

template<typename T>
constexpr auto TO_V8_PERSISTENT_FUNCTION_POINTER(T handle) {
    return reinterpret_cast<V8PersistentFunction*>(handle);
}

template<typename T>
constexpr auto TO_V8_PERSISTENT_MODULE_POINTER(T handle) {
    return reinterpret_cast<V8PersistentModule*>(handle);
}

template<typename T>
constexpr auto TO_V8_PERSISTENT_SCRIPT_POINTER(T handle) {
    return reinterpret_cast<V8PersistentScript*>(handle);
}

template<typename T>
constexpr auto TO_V8_PERSISTENT_VALUE_POINTER(T handle) {
    return reinterpret_cast<V8PersistentValue*>(handle);
}

// To V8 Persistent

#define TO_V8_PERSISTENT_ARRAY(handle) *reinterpret_cast<V8PersistentArray*>(handle)
#define TO_V8_PERSISTENT_MAP(handle) *reinterpret_cast<V8PersistentMap*>(handle)
#define TO_V8_PERSISTENT_OBJECT(handle) *reinterpret_cast<V8PersistentObject*>(handle)
#define TO_V8_PERSISTENT_PROMISE(handle) *reinterpret_cast<V8PersistentPromise*>(handle)
#define TO_V8_PERSISTENT_PROXY(handle) *reinterpret_cast<V8PersistentProxy*>(handle)
#define TO_V8_PERSISTENT_REG_EXP(handle) *reinterpret_cast<V8PersistentRegExp*>(handle)
#define TO_V8_PERSISTENT_SET(handle) *reinterpret_cast<V8PersistentSet*>(handle)
#define TO_V8_PERSISTENT_SYMBOL(handle) *reinterpret_cast<V8PersistentSymbol*>(handle)
#define TO_V8_PERSISTENT_SYMBOL_OBJECT(handle) *reinterpret_cast<V8PersistentSymbolObject*>(handle)
