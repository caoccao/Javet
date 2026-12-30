===================
Release Notes 6.0.x
===================

6.0.6
-----

* Upgraded Node.js to ``v26.15.1`` `(2026-12-17) <https://nodejs.org/en/blog/release/v26.15.1>`_
* Upgraded V8 to ``v16.0.141.32`` (2026-12-23)
* Upgraded Visual Studio 2026 to `v18.13.2 <https://learn.microsoft.com/en-us/visualstudio/releases/2026/release-notes#18.13.2>`_
* Fixed a regression in Node.js mode where ``V8Runtime.await()`` blocked ``V8ValueFunction.call()`` on other threads
* Added ``copyContents()`` to ``V8ValueTypedArray`` to copy only the bytes in the typed array view into a new Java ``byte[]``
* Changed ``V8Runtime.createV8ValueTypedArray()`` to use the native V8 API in both V8 and Node.js modes without calling global JavaScript constructors
* Changed ``V8ValueTypedArray.getBuffer()`` and ``V8ValueDataView.getBuffer()`` to retrieve the backing buffer directly from V8 in both V8 and Node.js modes
* Added ``V8ValueFunction.getScriptMetadata()`` to retrieve the script ID, original resource name, line, column, and start position without copying the script source
* Added ``getCachedDataState()`` to ``V8Script``, ``V8Module``, and ``V8ValueFunction`` to report whether cached data was omitted, accepted, or rejected
* Added ``V8ValueArrayBuffer.copyArrayBufferBytes()`` to copy byte ranges natively between buffers of the same kind in both modes and between ``ArrayBuffer`` and ``SharedArrayBuffer`` in V8 mode
* Added ``V8HeapStatistics.getTotalAllocatedBytes()`` to report cumulative heap allocations in bytes since isolate creation in both V8 and Node.js modes
* Changed ``V8Runtime.createV8ValueDataView()`` to create views natively in both V8 and Node.js modes without looking up the global ``DataView`` constructor
* Added native inspection of current and maximum byte lengths, detachability, detachment, immutability, and resizability for ``ArrayBuffer`` and ``SharedArrayBuffer`` in both V8 and Node.js modes
* Added ``V8ValueObject.getPropertyAttributes()`` to inspect own and inherited property flags natively and distinguish missing properties from unrestricted ones in both V8 and Node.js modes
* Added ``createV8ValueTypedArray()`` overloads to ``V8Runtime`` and ``V8Scope`` for zero-copy, fixed-length or length-tracking views over existing ``ArrayBuffer`` and ``SharedArrayBuffer`` instances in both V8 and Node.js modes

6.0.5
-----

* Upgraded Node.js to ``v26.14.0`` `(2026-11-30) <https://nodejs.org/en/blog/release/v26.14.0>`_
* Upgraded V8 to ``v15.9.128.65`` (2026-12-08)

6.0.4
-----

* Upgraded Node.js to ``v26.13.1`` `(2026-11-11) <https://nodejs.org/en/blog/release/v26.13.1>`_
* Upgraded V8 to ``v15.8.62.52`` (2026-11-18)
* Fixed the JVM crash when a Node.js runtime is created or reset with a malformed or incompatible snapshot blob
* Added ``RuntimeCreateFailure``, ``RuntimeResetFailure`` to ``JavetError``
* Changed ``createV8Runtime()`` in ``V8Host`` to throw ``RuntimeCreateFailure`` if the runtime cannot be created
* Changed ``resetContext()``, ``resetIsolate()`` in ``V8Runtime`` to close the runtime and throw ``RuntimeResetFailure`` if the runtime cannot be recreated
* Fixed ``JavetEnginePool`` lending an engine whose runtime is closed
* Fixed ``JavetEnginePool`` losing an engine slot permanently when the engine cannot be created
* Enhanced ``getEngine()`` in ``JavetEnginePool`` to throw ``EngineNotAvailable`` with the last engine creation failure as its cause
* Changed ``resetContext()``, ``resetIsolate()`` in ``V8Runtime`` to remove the GC callbacks, the microtasks completed callbacks and the near heap limit callback
* Fixed ``V8Runtime`` not registering the callbacks added after ``resetContext()`` or ``resetIsolate()`` to the native isolate
* Fixed the JVM crash when ``setNearHeapLimitCallback()`` replaces the near heap limit callback
* Added ``getHeapSnapshotNearHeapLimit()``, ``setHeapSnapshotNearHeapLimit()`` to ``NodeFlags``
* Fixed the known issue that ``getNearHeapLimitCallback()``, ``setNearHeapLimitCallback()`` break in Node.js mode
* Fixed ``JavetEnginePool`` ignoring the snapshot blob in ``JavetEngineConfig`` in Node.js mode
* Fixed ``removeV8Modules(true)`` in ``V8Runtime`` throwing ``ConcurrentModificationException`` when more than one module is cached
* Fixed some bugs in ``splice()`` in ``JavetProxyPluginList`` and ``toSpliced()`` in ``JavetProxyPluginArray`` and ``JavetProxyPluginList``
* Fixed the JVM crash when an expired ``V8Guard``, ``isInUse()`` or ``terminateExecution()`` accesses a ``V8Runtime`` that is being reset by ``resetIsolate()`` or ``resetContext()``, or closed
* Fixed ``JavetEngine`` losing the eval policy in ``JavetEngineConfig`` after ``resetContext()`` or ``resetIsolate()``
* Fixed the deadlock when ``addV8Module()`` in ``V8Runtime`` replaces a module while another module is being closed
* Fixed closing a ``V8Module`` removing another module with the same resource name from the module cache
* Fixed ``removeV8Module(IV8Module)`` in ``V8Runtime`` removing or force closing another module with the same resource name
* Fixed ``bigint`` just out of the range of ``long`` (e.g. ``2n ** 63n``) silently changing value when it is converted to ``long`` instead of ``BigInteger``
* Fixed the JVM crash when a ``V8Runtime`` with an open ``V8Inspector`` is closed or its isolate is reset
* Changed ``close()``, ``resetIsolate()`` in ``V8Runtime``, and ``resetContext()`` for Node.js snapshot runtimes, to close the ``V8Inspector`` sessions, so that a session created before the isolate is reset no longer closes or sends requests to a session created after the reset
* Fixed the futures of ``getV8HeapSpaceStatistics()``, ``getV8HeapStatistics()``, ``getV8SharedMemoryStatistics()`` in ``V8Runtime`` never completing when the request times out after 60 seconds, by cancelling them
* Fixed ``call()``, ``callAsConstructor()`` in ``V8ValueFunction``, ``invoke()`` in ``V8ValueObject``, and ``set()`` with multiple key-value pairs in ``V8ValueObject`` and ``V8ValueMap`` leaking the converted values when a later value cannot be converted
* Fixed ``JavetObjectConverter`` failing to convert an object whose own ``constructor`` property is not a function, which made ``executeObject()`` return ``null``
* Fixed ``registerCustomObject()`` in ``JavetObjectConverter`` returning ``false`` when the registration succeeds
* Fixed the reflection proxies of a Java class dispatching to the proxy plugin selected by the first converter that proxies the class, instead of the proxy plugin selected by the converter of the runtime
* Fixed ``Reflect.ownKeys()`` on an empty proxied Java map or set returning the keys of the first proxied map or set of the same class
* Removed the proxy plugin from ``ClassDescriptor`` because ``ClassDescriptor`` only caches the reflection metadata shared by all runtimes
* Fixed ``concat()`` in ``JavetProxyPluginArray`` and ``JavetProxyPluginList`` leaking the references to the elements of the array arguments
* Fixed ``every()``, ``filter()``, ``find()``, ``findIndex()``, ``findLast()``, ``findLastIndex()``, ``flatMap()``, ``forEach()``, ``map()``, ``reduce()``, ``reduceRight()``, ``some()`` in ``JavetProxyPluginList`` throwing ``ConcurrentModificationException`` when the callback adds or removes items, by visiting the original indices like JavaScript
* Fixed ``lastIndexOf()`` in ``JavetProxyPluginArray`` and ``JavetProxyPluginList`` returning ``-1`` when ``fromIndex`` is greater than or equal to the length, and searching the whole array or list when ``fromIndex`` is less than ``-length``
* Fixed ``join()`` in ``JavetProxyPluginArray`` and ``JavetProxyPluginList`` throwing ``NullPointerException`` when an element is ``null``, by joining it as the empty string like JavaScript
* Fixed ``V8PathExecutor`` reading the file with the same path string on the default file system instead of the path in its own file system (e.g. a ZIP file system)
* Fixed ``V8FileExecutor`` and ``V8PathExecutor`` truncating the script when the file reports fewer available bytes than it delivers (e.g. a named pipe)
* Fixed ``setResourceName()`` in ``IV8Executor`` keeping ``__dirname``, ``__filename``, the ``require`` root directory and the working directory of the previous script in Node.js mode when the resource name is a bare file name (e.g. ``main.js``)
* Fixed ``V8FileExecutor`` and ``V8PathExecutor`` failing to read a relative script with a directory part (e.g. ``scripts/main.js``) in Node.js mode, because the working directory is changed to the script directory before the script is read
* Fixed ``V8Host`` failing to load the native library when the class resource stream of ``JavetLibLoader``, ``NodeNative`` or ``V8Native`` reports fewer available bytes than it delivers, because ``JavetClassLoader`` truncated the class
* Fixed a slow ``resetContext()``, ``resetIsolate()`` or ``close()`` in ``V8Runtime`` (e.g. Node.js draining an active timer) suspending the ``V8Guard`` timeouts of the other runtimes of the same ``V8Host``
* Added ``getOrInsert()``, ``getOrInsertComputed()`` to ``JavetProxyPluginMap``
* Fixed ``Object.prototype.toString()`` returning ``[object Object]`` instead of ``[object Map]`` for a proxied Java map, by adding ``Symbol.toStringTag`` to ``JavetProxyPluginMap``
* Fixed the iterators of ``JavetProxyPluginArray``, ``JavetProxyPluginList``, ``JavetProxyPluginMap`` and ``JavetProxyPluginSet`` missing the iterator helpers (e.g. ``map()``, ``filter()``, ``toArray()``) and ``Symbol.dispose``, by making ``V8VirtualIterator`` inherit ``Iterator.prototype``
* Fixed ``values()`` in ``JavetProxyPluginMap`` calling ``Map.values()`` in Java, which returned an array instead of an iterator
* Fixed ``toGMTString()`` and ``toTemporalInstant()`` throwing ``TypeError`` on a bridged ``ZonedDateTime`` by calling both methods with a native ``Date`` receiver
* Fixed the ``in`` operator on reflection proxies missing plugin and target properties and throwing ``TypeError`` for non-configurable properties such as ``length`` on a proxied Java array

6.0.3
-----

* Upgraded Node.js to ``v26.13.0`` `(2026-10-28) <https://nodejs.org/en/blog/release/v26.13.0>`_
* Upgraded V8 to ``v15.7.112.19`` (2026-10-31)
* Fixed the JVM crash when closing or resetting a Node.js runtime with pending ``FinalizationRegistry`` cleanup tasks

6.0.2
-----

* Upgraded Node.js to ``v26.10.0`` `(2026-09-22) <https://nodejs.org/en/blog/release/v26.10.0>`_
* Upgraded V8 to ``v15.5.35.14`` (2026-09-28)
* Fixed ``resetContext()`` for Node.js snapshot runtimes to recreate the environment and restore the original snapshot state
* Fixed ``V8Guard`` losing expired guards while runtimes are idle or in calls that don't run scripts
* Fixed ``V8Guard`` timeout update and cancellation races
* Fixed guard queue ordering and end time overflow for long timeouts
* Enhanced ``V8Guard`` to keep terminating scripts after it expires till it is closed, and to log the termination once
* Enhanced the guard daemon to wait for the next due guard instead of polling the queue
* Fixed late engine returns corrupting pool counts after shutdown
* Fixed closing an engine twice corrupting pool counts
* Fixed engine borrows racing with ``JavetEnginePool.close()``, which leaked the new engine or threw ``NullPointerException``

6.0.1
-----

* Upgraded Node.js to ``v26.9.0`` `(2026-09-16) <https://nodejs.org/en/blog/release/v26.9.0>`_
* Upgraded V8 to ``v15.4.80.9`` (2026-09-17)
* Removed ``isJsFloat16Array()``, ``setJsFloat16Array()`` from ``V8Flags`` because V8 has removed the ``--js-float16array`` flag
* Added ``performMicrotaskCheckpoint()``, ``getMicrotasksPolicy()``, ``setMicrotasksPolicy()`` to ``V8Runtime``
* Added ``IJavetMicrotasksCompletedCallback`` with ``addMicrotasksCompletedCallback()``, ``removeMicrotasksCompletedCallback()`` in ``V8Runtime``
* Added ``isRunningMicrotasks()``, ``getMicrotasksScopeDepth()`` to ``V8Runtime``
* Fixed ``await()`` not draining the microtask queue in the V8 mode, which silently dropped the promise reaction jobs registered by ``V8ValuePromise.register()``

6.0.0
-----

* Upgraded Node.js to ``v26.8.1`` `(2026-08-26) <https://nodejs.org/en/blog/release/v26.8.1>`_
* Upgraded V8 to ``v15.3.76.9`` (2026-09-04)
* Upgraded Visual Studio 2026 to `v18.9.2 <https://learn.microsoft.com/en-us/visualstudio/releases/2026/release-notes#18.9.2>`_
* Removed ``isHarmonyTemporal()``, ``setHarmonyTemporal()`` from ``NodeFlags`` because Node.js v26 enables Temporal by default
* Upgraded Android NDK to ``r29`` for Node.js mode
* Fixed ``JavetEnginePool.close()`` waiting out a whole ``poolDaemonCheckIntervalMillis`` (1000ms by default) before the daemon noticed the quitting flag
