/*
 * Copyright (c) 2021-2026. caoccao.com Sam Cao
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

import com.caoccao.javet.BaseTestJavet;
import com.caoccao.javet.enums.JSRuntimeType;
import com.caoccao.javet.enums.V8AwaitMode;
import com.caoccao.javet.exceptions.JavetException;
import com.caoccao.javet.interop.converters.JavetProxyConverter;
import com.caoccao.javet.interop.options.NodeRuntimeOptions;
import com.caoccao.javet.node.modules.NodeModuleAny;
import com.caoccao.javet.node.modules.NodeModuleProcess;
import com.caoccao.javet.utils.JavetOSUtils;
import com.caoccao.javet.values.reference.V8ValueArray;
import com.caoccao.javet.values.reference.V8ValueError;
import com.caoccao.javet.values.reference.V8ValueFunction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

public class TestNodeRuntime extends BaseTestJavet {
    protected NodeModuleProcess nodeModuleProcess;
    protected NodeRuntime nodeRuntime;

    public TestNodeRuntime() {
        super(getLibFile(JSRuntimeType.Node) != null && getLibFile(JSRuntimeType.Node).exists()
                ? JSRuntimeType.Node
                : JSRuntimeType.NodeI18n);
    }

    @AfterEach
    public void afterEach() throws JavetException {
        nodeModuleProcess.setWorkingDirectory(new File(JavetOSUtils.WORKING_DIRECTORY));
        assertEquals(nodeRuntime.getNodeModuleCount(), nodeRuntime.getReferenceCount(),
                "Reference count should be equal to node module count after test case is ended.");
        nodeRuntime.close();
        assertTrue(nodeRuntime.isClosed());
        assertEquals(0, v8Host.getV8RuntimeCount());
    }

    @BeforeEach
    public void beforeEach() throws JavetException {
        nodeRuntime = v8Host.createV8Runtime();
        assertFalse(nodeRuntime.isPooled());
        assertEquals(0, nodeRuntime.getReferenceCount(),
                "Reference count should be 0 before test case is started.");
        try {
            nodeModuleProcess = nodeRuntime.getNodeModule(NodeModuleProcess.class);
            nodeModuleProcess.setWorkingDirectory(
                    new File(JavetOSUtils.WORKING_DIRECTORY, "scripts/node/test-node"));
        } catch (JavetException e) {
            fail(e.getMessage());
        }
    }

    protected File getScriptFile(String relativePath) throws JavetException {
        return nodeModuleProcess.getWorkingDirectory().toPath().resolve(relativePath).toFile();
    }

    protected void internalTest(String fileName, String expectedJsonString) throws JavetException {
        try (V8ValueArray v8ValueArray = nodeRuntime.getExecutor(getScriptFile(
                fileName)).execute()) {
            assertEquals(expectedJsonString, v8ValueArray.toJsonString());
        }
    }

    protected void registerFinalizers(NodeRuntime runtime, String finalizer) throws JavetException {
        runtime.getExecutor("globalThis.registry = new FinalizationRegistry(" + finalizer + ");\n" +
                "for (let i = 0; i < 1000; i++) registry.register({}, i);").executeVoid();
    }

    /**
     * Issue 575: a call from another thread must be able to cancel a timer during await().
     */
    @Test
    public void testAwaitAllowsCrossThreadCall() throws Exception {
        CountDownLatch eventLoopStartedLatch = new CountDownLatch(1);
        nodeRuntime.setConverter(new JavetProxyConverter());
        nodeRuntime.getGlobalObject().set("eventLoopStartedLatch", eventLoopStartedLatch);
        try (V8ValueFunction cancelTimerFunction = nodeRuntime.getExecutor(
                "let hasTimerFired = false;\n" +
                "const timerHandle = setTimeout(() => { hasTimerFired = true; }, 5000);\n" +
                "setImmediate(() => eventLoopStartedLatch.countDown());\n" +
                "() => { clearTimeout(timerHandle); return !hasTimerFired; }").execute()) {
            FutureTask<Boolean> cancelTimerTask = new FutureTask<>(() -> {
                assertTrue(eventLoopStartedLatch.await(5, TimeUnit.SECONDS));
                // Allow the loop to resume polling after the setImmediate callback.
                TimeUnit.MILLISECONDS.sleep(50);
                return cancelTimerFunction.callBoolean(null);
            });
            new Thread(cancelTimerTask).start();
            assertFalse(nodeRuntime.await());
            assertTrue(cancelTimerTask.get(5, TimeUnit.SECONDS), "The cross-thread call should run before the timer fires.");
        } finally {
            nodeRuntime.getGlobalObject().delete("eventLoopStartedLatch");
            nodeRuntime.lowMemoryNotification();
        }
    }

    @Test
    public void testAwaitRunNoWait() {
        try {
            nodeRuntime.setConverter(new JavetProxyConverter());
            AtomicInteger counter = new AtomicInteger();
            nodeRuntime.getGlobalObject().set("counter", counter);
            nodeRuntime.getExecutor("let timeoutIDs = [];" +
                    "function a() {\n" +
                    "  counter.incrementAndGet();\n" +
                    "  if (counter.get() < 10) {\n" +
                    "    timeoutIDs.push(setTimeout(a, 1000));\n" +
                    "  }\n" +
                    "};\n" +
                    "a();").executeVoid();
            assertTrue(nodeRuntime.await(V8AwaitMode.RunNoWait));
            nodeRuntime.getExecutor("timeoutIDs.forEach(id => clearTimeout(id));").executeVoid();
            assertEquals(1, counter.get());
            nodeRuntime.getGlobalObject().delete("counter");
        } catch (Throwable t) {
            fail(t);
        } finally {
            nodeRuntime.lowMemoryNotification();
        }
    }

    @Test
    public void testAwaitRunOnce() {
        try {
            nodeRuntime.setConverter(new JavetProxyConverter());
            AtomicInteger counter = new AtomicInteger();
            nodeRuntime.getGlobalObject().set("counter", counter);
            nodeRuntime.getExecutor("let timeoutIDs = [];" +
                    "function a() {\n" +
                    "  counter.incrementAndGet();\n" +
                    "  if (counter.get() < 10) {\n" +
                    "    timeoutIDs.push(setTimeout(a, 0));\n" +
                    "  }\n" +
                    "};\n" +
                    "a();").executeVoid();
            while (counter.get() < 2) {
                assertTrue(nodeRuntime.await(V8AwaitMode.RunOnce));
            }
            nodeRuntime.getExecutor("timeoutIDs.forEach(id => clearTimeout(id));").executeVoid();
            assertEquals(2, counter.get());
            nodeRuntime.getGlobalObject().delete("counter");
        } catch (Throwable t) {
            fail(t);
        } finally {
            nodeRuntime.lowMemoryNotification();
        }
    }

    @Test
    public void testAwaitRunTillNoMoreTasks() {
        try {
            nodeRuntime.setConverter(new JavetProxyConverter());
            AtomicInteger counter = new AtomicInteger();
            nodeRuntime.getGlobalObject().set("counter", counter);
            nodeRuntime.getExecutor("function a() {\n" +
                    "  counter.incrementAndGet();\n" +
                    "  if (counter.get() < 10) {\n" +
                    "    setTimeout(a, 0);\n" +
                    "  }\n" +
                    "};\n" +
                    "a();").executeVoid();
            assertFalse(nodeRuntime.await(V8AwaitMode.RunTillNoMoreTasks));
            assertEquals(10, counter.get());
            nodeRuntime.getGlobalObject().delete("counter");
        } catch (Throwable t) {
            fail(t);
        } finally {
            nodeRuntime.lowMemoryNotification();
        }
    }

    @Test
    public void testConsoleArguments() throws JavetException {
        NodeRuntimeOptions nodeRuntimeOptions = new NodeRuntimeOptions();
        nodeRuntimeOptions.setConsoleArguments(new String[]{"--abc", "--def"});
        try (NodeRuntime testNodeRuntime = v8Host.createV8Runtime(nodeRuntimeOptions)) {
            List<String> consoleArguments = testNodeRuntime.getExecutor("process.argv;").executeObject();
            assertEquals(3, consoleArguments.size());
            assertEquals("--abc", consoleArguments.get(1));
            assertEquals("--def", consoleArguments.get(2));
        }
    }

    @Test
    public void testDynamicImport() throws JavetException {
        nodeRuntime.getExecutor("const { Script, constants } = require('node:vm');\n" +
                        "const script = new Script(\n" +
                        "  'import(\"node:fs\").then(({readFile}) => readFile instanceof Function)',\n" +
                        "  { importModuleDynamically: constants.USE_MAIN_CONTEXT_DEFAULT_LOADER });\n" +
                        "globalThis.a = null;" +
                        "script.runInNewContext().then((x) => { globalThis.a = x; });")
                .setModule(true)
                .executeVoid();
        nodeRuntime.await();
        assertFalse(nodeRuntime.getGlobalObject().getBoolean("a"));
    }

    /**
     * Finalizers run when the event loop is drained.
     */
    @Test
    public void testFinalizationRegistryAwait() throws JavetException {
        try (NodeRuntime runtime = v8Host.createV8Runtime(new NodeRuntimeOptions().setBuiltInModuleResolution(true))) {
            runtime.getExecutor("globalThis.finalized = 0;").executeVoid();
            registerFinalizers(runtime, "() => { ++globalThis.finalized; }");
            runtime.lowMemoryNotification();
            runtime.await(V8AwaitMode.RunNoWait);
            assertTrue(runtime.getExecutor("globalThis.finalized").executeInteger() > 0);
        }
    }

    /**
     * Issue 572: the GC is triggered by the allocation instead of lowMemoryNotification().
     */
    @Test
    public void testFinalizationRegistryCloseAfterAllocationPressure() throws JavetException {
        NodeRuntime closedRuntime;
        try (NodeRuntime runtime = v8Host.createV8Runtime(new NodeRuntimeOptions().setBuiltInModuleResolution(true))) {
            closedRuntime = runtime;
            registerFinalizers(runtime, "() => {}");
            runtime.getExecutor("let keep = [];\n" +
                    "for (let i = 0; i < 400; i++) {\n" +
                    "  keep.push(new Array(100000).fill({}));\n" +
                    "  if (keep.length > 8) keep.shift();\n" +
                    "}\n" +
                    "keep = null;").executeVoid();
            runtime.setStopping(true);
        }
        assertTrue(closedRuntime.isClosed());
    }

    /**
     * Issue 572: terminating the execution doesn't remove the pending cleanup task.
     */
    @Test
    public void testFinalizationRegistryCloseAfterTerminateExecution() throws JavetException {
        NodeRuntime closedRuntime;
        try (NodeRuntime runtime = v8Host.createV8Runtime(new NodeRuntimeOptions().setBuiltInModuleResolution(true))) {
            closedRuntime = runtime;
            registerFinalizers(runtime, "() => {}");
            runtime.lowMemoryNotification();
            runtime.terminateExecution();
            runtime.setStopping(true);
        }
        assertTrue(closedRuntime.isClosed());
    }

    /**
     * Issue 572: closing the runtime with a pending cleanup task and the event loop skipped crashes the JVM.
     */
    @Test
    public void testFinalizationRegistryCloseWhileStopping() throws JavetException {
        NodeRuntime closedRuntime;
        try (NodeRuntime runtime = v8Host.createV8Runtime(new NodeRuntimeOptions().setBuiltInModuleResolution(true))) {
            closedRuntime = runtime;
            registerFinalizers(runtime, "() => {}");
            runtime.lowMemoryNotification();
            runtime.setStopping(true);
        }
        assertTrue(closedRuntime.isClosed());
    }

    /**
     * Issue 572: a finalizer that never returns must not block the runtime from being closed.
     */
    @Test
    public void testFinalizationRegistryCloseWithStuckFinalizer() throws JavetException {
        NodeRuntime closedRuntime;
        try (NodeRuntime runtime = v8Host.createV8Runtime(new NodeRuntimeOptions().setBuiltInModuleResolution(true))) {
            closedRuntime = runtime;
            registerFinalizers(runtime, "() => { while (true) {} }");
            runtime.lowMemoryNotification();
            runtime.setStopping(true);
        }
        assertTrue(closedRuntime.isClosed());
    }

    /**
     * Issue 572: the cleanup task outlives the Environment on the same isolate,
     * so it must not call Node.js API in the old context after the context is reset.
     */
    @Test
    public void testFinalizationRegistryResetContext() throws JavetException {
        try (NodeRuntime runtime = v8Host.createV8Runtime(new NodeRuntimeOptions().setBuiltInModuleResolution(true))) {
            registerFinalizers(runtime, "() => { process.hrtime(); console.log('finalizer ran'); }");
            runtime.lowMemoryNotification();
            runtime.setStopping(true);
            runtime.resetContext();
            runtime.setStopping(false);
            runtime.await(V8AwaitMode.RunNoWait);
            assertEquals(2, runtime.getExecutor("1 + 1").executeInteger());
        }
    }

    @Test
    public void testModuleAny() throws JavetException {
        NodeModuleAny nodeModuleFS = nodeRuntime.getNodeModule("fs", NodeModuleAny.class);
        assertTrue(nodeModuleFS.getModuleObject().invokeBoolean(
                "existsSync",
                getScriptFile("test-node-module-fs.js").getAbsolutePath()));
    }

    @Test
    public void testModuleFS() throws JavetException {
        internalTest(
                "test-node-module-fs.js",
                "[false,true,true,false]");
    }

    @Test
    public void testModuleProcess() throws JavetException {
        Path path1 = nodeModuleProcess.getWorkingDirectory().toPath();
        Path path2 = path1.resolve("../");
        nodeModuleProcess.setWorkingDirectory(path2.toFile());
        Path path3 = nodeModuleProcess.getWorkingDirectory().toPath();
        nodeModuleProcess.setWorkingDirectory(path1.toFile());
        Path path4 = nodeModuleProcess.getWorkingDirectory().toPath();
        assertNotEquals(path1.toAbsolutePath().toString(), path3.toAbsolutePath().toString());
        assertEquals(path1.toAbsolutePath().toString(), path4.toAbsolutePath().toString());
        assertEquals("v26.15.1", nodeModuleProcess.getVersion());
    }

    @Test
    public void testModuleVM() throws JavetException {
        internalTest(
                "test-node-module-vm.js",
                "[{\"a\":\"x\",\"b\":3},\"undefined\",\"undefined\"]");
    }

    @Test
    public void testPurgeEventLoopBeforeClose() throws JavetException {
        nodeRuntime.getExecutor(
                "const log = () => console.log('Event loop is purged before close.');" +
                        "setTimeout(log, 10);").executeVoid();
    }

    @Test
    public void testSWC() throws JavetException {
        File swcCoreFile = getScriptFile("../node_modules/@swc/core/index.js");
        if (swcCoreFile.exists()) {
            File scriptFile = getScriptFile("test-node-module-swc-sync.js");
            try {
                nodeRuntime.getExecutor(scriptFile).executeVoid();
            } catch (Throwable t) {
                t.printStackTrace(System.err);
                fail(MessageFormat.format("{0} should pass.", scriptFile.getAbsolutePath()));
            }
        }
    }

    @Test
    public void testStopping() throws JavetException {
        IntStream.range(0, 5).forEach(i -> assertFalse(nodeRuntime.isStopping()));
        IntStream.range(0, 5).forEach(i -> {
            nodeRuntime.setStopping(false);
            assertFalse(nodeRuntime.isStopping());
            nodeRuntime.setStopping(true);
            assertTrue(nodeRuntime.isStopping());
        });
        nodeRuntime.getExecutor("let count = 0; setInterval(()=> console.log(count++), 1000);").executeVoid();
    }

    @Test
    public void testTimers() throws JavetException {
        nodeRuntime.getExecutor(getScriptFile("test-node-module-timers.js")).executeVoid();
        try (V8ValueArray v8ValueArray = nodeRuntime.getGlobalObject().get("results")) {
            assertEquals("[1]", v8ValueArray.toJsonString(),
                    "setTimeout() hasn't been executed before await().");
            nodeRuntime.await();
            assertEquals("[1,2]", v8ValueArray.toJsonString(),
                    "setTimeout() has been executed after await().");
        }
    }

    @Test
    public void testUncaughtException() throws JavetException {
        nodeRuntime.getExecutor("let a = [];\n" +
                "process.on('uncaughtException', (error, origin) => {\n" +
                "  a.push(origin, error);\n" +
                "});").executeVoid();
        nodeRuntime.getExecutor("setTimeout(() => { throw new Error('Error'); }, 0);").executeVoid();
        nodeRuntime.await();
        assertEquals("uncaughtException", nodeRuntime.getExecutor("a[0]").executeString());
        try (V8ValueError v8ValueError = nodeRuntime.getExecutor("a[1]").execute()) {
            assertEquals("Error", v8ValueError.getMessage());
        }
    }
}
