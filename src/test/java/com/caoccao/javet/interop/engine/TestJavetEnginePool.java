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

package com.caoccao.javet.interop.engine;

import com.caoccao.javet.BaseTestJavet;
import com.caoccao.javet.annotations.V8Function;
import com.caoccao.javet.enums.V8AllocationSpace;
import com.caoccao.javet.exceptions.JavetError;
import com.caoccao.javet.exceptions.JavetException;
import com.caoccao.javet.exceptions.JavetExecutionException;
import com.caoccao.javet.exceptions.JavetTerminatedException;
import com.caoccao.javet.interfaces.IJavetAnonymous;
import com.caoccao.javet.interfaces.IJavetLogger;
import com.caoccao.javet.interop.V8Guard;
import com.caoccao.javet.interop.V8Runtime;
import com.caoccao.javet.interop.engine.observers.IV8RuntimeObserver;
import com.caoccao.javet.interop.executors.IV8Executor;
import com.caoccao.javet.interop.monitoring.V8HeapSpaceStatistics;
import com.caoccao.javet.interop.monitoring.V8HeapStatistics;
import com.caoccao.javet.interop.options.RuntimeOptions;
import com.caoccao.javet.utils.JavetDateTimeUtils;
import com.caoccao.javet.utils.JavetResourceUtils;
import com.caoccao.javet.values.reference.V8ValueObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

public class TestJavetEnginePool extends BaseTestJavet {
    public static final int TEST_ENGINE_GUARD_CHECK_INTERVAL_MILLIS = 1;
    public static final int TEST_POOL_DAEMON_CHECK_INTERVAL_MILLIS = 1;
    public static final int TEST_MAX_TIMEOUT = 1000;
    protected JavetEngineConfig javetEngineConfig;
    protected JavetEnginePool<?> javetEnginePool;

    @AfterEach
    public void afterEach() throws JavetException {
        assertEquals(0, javetEnginePool.getAverageCallbackContextCount());
        assertEquals(0, javetEnginePool.getAverageReferenceCount());
        assertEquals(0, javetEnginePool.getAverageV8ModuleCount());
        javetEnginePool.close();
        assertEquals(0, javetEnginePool.getActiveEngineCount());
        assertEquals(0, javetEnginePool.getIdleEngineCount());
        assertEquals(javetEnginePool.getConfig().getPoolMaxSize(), javetEnginePool.getReleasedEngineCount());
        assertFalse(javetEnginePool.isActive());
        assertTrue(javetEnginePool.isClosed());
        assertEquals(0, v8Host.getV8RuntimeCount());
    }

    protected void assertStatistics() {
        assertNotNull(javetEnginePool.getAverageV8HeapStatistics().toString());
        assertNotNull(javetEnginePool.getAggregateV8SharedMemoryStatistics().toString());
        for (V8AllocationSpace v8AllocationSpace : V8AllocationSpace.getDistinctValues()) {
            V8HeapSpaceStatistics v8HeapSpaceStatistics =
                    javetEnginePool.getAverageV8HeapSpaceStatistics(v8AllocationSpace);
            assertSame(v8AllocationSpace, v8HeapSpaceStatistics.getAllocationSpace());
            assertNotNull(v8HeapSpaceStatistics.toString());
        }
    }

    @BeforeEach
    public void beforeEach() {
        v8Host.setSleepIntervalMillis(TEST_ENGINE_GUARD_CHECK_INTERVAL_MILLIS);
        javetEnginePool = new JavetEnginePool<>();
        assertTrue(javetEnginePool.isActive());
        assertFalse(javetEnginePool.isClosed());
        assertEquals(0, javetEnginePool.getActiveEngineCount());
        assertEquals(0, javetEnginePool.getIdleEngineCount());
        assertEquals(javetEnginePool.getConfig().getPoolMaxSize(), javetEnginePool.getReleasedEngineCount());
        javetEngineConfig = javetEnginePool.getConfig();
        javetEngineConfig.setPoolDaemonCheckIntervalMillis(TEST_POOL_DAEMON_CHECK_INTERVAL_MILLIS);
        javetEngineConfig.setJSRuntimeType(v8Host.getJSRuntimeType());
        assertEquals(0, javetEnginePool.getAverageCallbackContextCount());
        assertEquals(0, javetEnginePool.getAverageReferenceCount());
        assertEquals(0, javetEnginePool.getAverageV8ModuleCount());
    }

    @Test
    public void testAllowEvalAfterReset() throws JavetException {
        javetEngineConfig.setAllowEval(true);
        try (IJavetEngine<?> engine = javetEnginePool.getEngine()) {
            V8Runtime v8Runtime = engine.getV8Runtime();
            assertEquals(1, v8Runtime.getExecutor("eval('1');").executeInteger());
            // The eval policy belongs to the context, so the resets must apply it to the new context.
            engine.resetContext();
            assertEquals(1, v8Runtime.getExecutor("eval('1');").executeInteger(),
                    "The engine pool should allow eval() after resetContext().");
            engine.resetIsolate();
            assertEquals(1, v8Runtime.getExecutor("eval('1');").executeInteger(),
                    "The engine pool should allow eval() after resetIsolate().");
        }
    }

    @Test
    public void testCloseEngineTwice() throws JavetException {
        IJavetEngine<?> engine = javetEnginePool.getEngine();
        engine.close();
        // The second close must not return the same engine to the pool again.
        engine.close();
        assertEquals(1, javetEnginePool.getIdleEngineCount());
        try (IJavetEngine<?> engine1 = javetEnginePool.getEngine();
             IJavetEngine<?> engine2 = javetEnginePool.getEngine()) {
            assertNotSame(engine1, engine2);
        }
    }

    @Test
    public void testCloseWakesUpDaemon() throws Exception {
        // This pool intentionally keeps the default daemon check interval so that a
        // close() delegating to a sleeping daemon shows up as a ~1s pause.
        final int poolDaemonCheckIntervalMillis = JavetEngineConfig.DEFAULT_POOL_DAEMON_CHECK_INTERVAL_MILLIS;
        JavetEnginePool<?> pool = new JavetEnginePool<>();
        pool.getConfig()
                .setJSRuntimeType(v8Host.getJSRuntimeType())
                .setPoolDaemonCheckIntervalMillis(poolDaemonCheckIntervalMillis);
        try (IJavetEngine<?> engine = pool.getEngine()) {
            assertEquals(2, engine.getV8Runtime().getExecutor("1 + 1").executeInteger());
        }
        // Give the daemon time to finish its pass and fall asleep.
        TimeUnit.MILLISECONDS.sleep(poolDaemonCheckIntervalMillis / 10);
        final long startTime = System.currentTimeMillis();
        pool.close();
        final long closeDurationMillis = System.currentTimeMillis() - startTime;
        assertTrue(pool.isClosed());
        assertEquals(0, pool.getActiveEngineCount());
        assertEquals(pool.getConfig().getPoolMaxSize(), pool.getReleasedEngineCount());
        assertTrue(
                closeDurationMillis < poolDaemonCheckIntervalMillis / 2,
                "close() took " + closeDurationMillis + "ms. It is supposed to wake up the daemon"
                        + " instead of waiting out its " + poolDaemonCheckIntervalMillis + "ms check interval.");
    }

    @Test
    public void testCloseWhileCreatingEngine() throws Exception {
        final CountDownLatch creatingLatch = new CountDownLatch(1);
        final CountDownLatch createLatch = new CountDownLatch(1);
        final AtomicReference<IJavetEngine<V8Runtime>> engineReference = new AtomicReference<>();
        JavetEnginePool<V8Runtime> pool = new JavetEnginePool<V8Runtime>() {
            @Override
            protected JavetEngine<V8Runtime> createEngine() throws JavetException {
                creatingLatch.countDown();
                try {
                    createLatch.await(TEST_MAX_TIMEOUT, TimeUnit.MILLISECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return super.createEngine();
            }
        };
        pool.getConfig().setJSRuntimeType(v8Host.getJSRuntimeType());
        Thread borrowThread = new Thread(() -> {
            try {
                engineReference.set(pool.getEngine());
            } catch (JavetException e) {
                logger.logError(e, "Failed to get an engine.");
            }
        });
        borrowThread.start();
        assertTrue(creatingLatch.await(TEST_MAX_TIMEOUT, TimeUnit.MILLISECONDS));
        Thread closeThread = new Thread(() -> {
            try {
                pool.close();
            } catch (JavetException e) {
                logger.logError(e, "Failed to close the engine pool.");
            }
        });
        closeThread.start();
        // The pool must wait for the engine being created instead of leaving it behind.
        closeThread.join(100);
        assertTrue(closeThread.isAlive());
        createLatch.countDown();
        closeThread.join();
        borrowThread.join();
        IJavetEngine<V8Runtime> engine = engineReference.get();
        assertNotNull(engine);
        assertTrue(engine.isClosed(), "The engine created during the shutdown must be closed by the pool.");
        engine.close();
        assertEquals(0, pool.getActiveEngineCount());
        assertEquals(0, pool.getIdleEngineCount());
        assertEquals(pool.getConfig().getPoolMaxSize(), pool.getReleasedEngineCount());
    }

    @Test
    public void testCloseWhileWaitingForEngine() throws Exception {
        JavetEnginePool<V8Runtime> pool = new JavetEnginePool<>(new JavetEngineConfig()
                .setJSRuntimeType(v8Host.getJSRuntimeType())
                .setPoolMinSize(1)
                .setPoolMaxSize(1));
        final AtomicReference<Throwable> throwableReference = new AtomicReference<>();
        try (IJavetEngine<V8Runtime> engine = pool.getEngine()) {
            Thread waitThread = new Thread(() -> {
                try {
                    JavetResourceUtils.safeClose(pool.getEngine());
                } catch (Throwable t) {
                    throwableReference.set(t);
                }
            });
            waitThread.start();
            // Wait until the thread is sleeping for an idle engine.
            runAndWait(TEST_MAX_TIMEOUT, () -> waitThread.getState() == Thread.State.TIMED_WAITING);
            pool.close();
            waitThread.join();
        }
        Throwable throwable = throwableReference.get();
        assertInstanceOf(JavetException.class, throwable);
        assertEquals(JavetError.EngineNotAvailable, ((JavetException) throwable).getError());
    }

    @Test
    public void testCloseWithBorrowedEngine() throws JavetException {
        try (IJavetEngine<?> engine = javetEnginePool.getEngine()) {
            javetEnginePool.close();
        }
    }

    @Test
    @Tag("performance")
    public void testDaemonThread() throws InterruptedException {
        javetEngineConfig.setWaitForEngineMaxRetryCount(5);
        IJavetLogger javetLogger = javetEngineConfig.getJavetLogger();
        final Random random = new Random();
        final int threadCount = 100;
        final int semaphorePermits = 10;
        final int loopCount = 10;
        final boolean testEmbeddedEngine = true;
        final Semaphore semaphore = new Semaphore(semaphorePermits);
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        final IJavetAnonymous anonymous = new IJavetAnonymous() {
            @V8Function
            public void run() {
                while (!semaphore.tryAcquire()) {
                    try {
                        long sleepTimeInMillis = random.nextInt(2) + 2;
                        TimeUnit.MILLISECONDS.sleep(sleepTimeInMillis);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        javetLogger.logError("[{0}] is interrupted.", Thread.currentThread().getId());
                        return;
                    }
                }
                long sleepTimeInMillis = random.nextInt(4) + 2;
                javetLogger.logInfo(
                        "[{0}] availablePermits is {1}, sleep {2}ms.",
                        Thread.currentThread().getId(),
                        semaphore.availablePermits(),
                        Long.toString(sleepTimeInMillis));
                if (testEmbeddedEngine) {
                    try (IJavetEngine<?> javetEngine = javetEnginePool.getEngine()) {
                        V8Runtime v8Runtime = javetEngine.getV8Runtime();
                        v8Runtime.getExecutor("1+1").executeVoid();
                        javetLogger.logInfo("[{0}] Execution is successful.", Thread.currentThread().getId());
                    } catch (JavetException e) {
                        javetLogger.logError("[{0}] {1}", Thread.currentThread().getId(), e.getMessage());
                    }
                }
                try {
                    TimeUnit.MILLISECONDS.sleep(sleepTimeInMillis);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    javetLogger.logError("[{0}] is interrupted.", Thread.currentThread().getId());
                }
                semaphore.release();
            }
        };
        for (int i = 0; i < threadCount; ++i) {
            executorService.submit(() -> {
                for (int j = 0; j < loopCount; ++j) {
                    try (IJavetEngine<?> javetEngine = javetEnginePool.getEngine()) {
                        V8Runtime v8Runtime = javetEngine.getV8Runtime();
                        v8Runtime.getGlobalObject().bind(anonymous);
                        v8Runtime.getExecutor("run();").executeVoid();
                        v8Runtime.getGlobalObject().unbind(anonymous);
                    } catch (JavetException e) {
                        javetLogger.logError("[{0}] {1}", Thread.currentThread().getId(), e.getMessage());
                    }
                }
            });
        }
        executorService.shutdown();
        assertTrue(executorService.awaitTermination(10, TimeUnit.MINUTES));
        javetLogger.logInfo("Completed.");
    }

    @Test
    public void testGetEngineWithClosedRuntime() throws Exception {
        V8Runtime closedV8Runtime;
        try (IJavetEngine<?> engine = javetEnginePool.getEngine()) {
            closedV8Runtime = engine.getV8Runtime();
            // A failed reset closes the runtime in the same way.
            closedV8Runtime.close(true);
            assertTrue(engine.isClosed());
        }
        runAndWait(TEST_MAX_TIMEOUT, () -> javetEnginePool.getIdleEngineCount() == 1);
        // The engine with the closed runtime must be replaced instead of being lent.
        try (IJavetEngine<?> engine = javetEnginePool.getEngine()) {
            assertFalse(engine.isClosed());
            V8Runtime v8Runtime = engine.getV8Runtime();
            assertNotSame(closedV8Runtime, v8Runtime);
            assertEquals(2, v8Runtime.getExecutor("1 + 1").executeInteger());
        }
        runAndWait(TEST_MAX_TIMEOUT, () -> javetEnginePool.getIdleEngineCount() == 1);
        assertEquals(0, javetEnginePool.getActiveEngineCount());
    }

    @Test
    public void testGetEngineWithFailedCreation() throws Exception {
        final int maxRetryCount = 3;
        final AtomicInteger createCount = new AtomicInteger();
        final AtomicInteger failureCount = new AtomicInteger(1);
        JavetEngineConfig config = new JavetEngineConfig()
                .setJSRuntimeType(v8Host.getJSRuntimeType())
                .setPoolMinSize(1)
                .setPoolMaxSize(1)
                .setWaitForEngineMaxRetryCount(maxRetryCount);
        try (JavetEnginePool<V8Runtime> pool = new JavetEnginePool<V8Runtime>(config) {
            @Override
            protected JavetEngine<V8Runtime> createEngine() throws JavetException {
                createCount.incrementAndGet();
                if (failureCount.getAndDecrement() > 0) {
                    throw new JavetException(JavetError.RuntimeCreateFailure);
                }
                return super.createEngine();
            }
        }) {
            // The failed creation of a new engine must return the slot and the permit for the retry.
            for (int i = 0; i < 3; ++i) {
                try (IJavetEngine<V8Runtime> engine = pool.getEngine()) {
                    assertEquals(1, pool.getActiveEngineCount());
                    assertEquals(2, engine.getV8Runtime().getExecutor("1 + 1").executeInteger());
                }
                assertEquals(2, createCount.get());
                assertEquals(0, pool.getActiveEngineCount());
                assertEquals(1, pool.getIdleEngineCount());
                assertEquals(0, pool.getReleasedEngineCount());
            }
            // The failed replacement of an engine whose runtime is closed must release the slot,
            // and the exhausted retries must keep the last creation failure.
            try (IJavetEngine<V8Runtime> engine = pool.getEngine()) {
                engine.getV8Runtime().close(true);
            }
            failureCount.set(maxRetryCount);
            JavetException exception = assertThrows(JavetException.class, () -> pool.getEngine().close());
            assertEquals(JavetError.EngineNotAvailable, exception.getError());
            assertInstanceOf(JavetException.class, exception.getCause());
            assertEquals(JavetError.RuntimeCreateFailure, ((JavetException) exception.getCause()).getError());
            assertEquals(2 + maxRetryCount, createCount.get());
            assertEquals(0, pool.getActiveEngineCount());
            assertEquals(0, pool.getIdleEngineCount());
            assertEquals(1, pool.getReleasedEngineCount());
            try (IJavetEngine<V8Runtime> engine = pool.getEngine()) {
                assertFalse(engine.isClosed());
                assertEquals(2, engine.getV8Runtime().getExecutor("1 + 1").executeInteger());
            }
            assertEquals(3 + maxRetryCount, createCount.get());
            assertEquals(0, pool.getActiveEngineCount());
            assertEquals(1, pool.getIdleEngineCount());
            assertEquals(0, pool.getReleasedEngineCount());
        }
    }

    @Test
    public void testMultiThreadedExecutionBelowMaxSize() throws Exception {
        final int threadCount = javetEngineConfig.getPoolMaxSize() - javetEngineConfig.getPoolMinSize();
        Thread[] threads = new Thread[threadCount];
        Object lockObject = new Object();
        AtomicInteger runningCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);
        synchronized (lockObject) {
            IntStream.range(0, threadCount).forEach(j -> {
                Thread thread = new Thread(() -> {
                    try (IJavetEngine<?> engine = javetEnginePool.getEngine()) {
                        runningCount.incrementAndGet();
                        V8Runtime v8Runtime = engine.getV8Runtime();
                        IV8Executor iV8Executor;
                        synchronized (lockObject) {
                            iV8Executor = v8Runtime.getExecutor("1+1");
                        }
                        assertEquals(2, iV8Executor.executeInteger());
                    } catch (Exception e) {
                        failureCount.incrementAndGet();
                        logger.logError("Failed to execute. Error: {0}.", e.getMessage());
                    }
                });
                thread.start();
                threads[j] = thread;
            });
            runAndWait(TEST_MAX_TIMEOUT * threadCount, () -> runningCount.get() == threadCount);
            runAndWait(TEST_MAX_TIMEOUT, () -> 0 == javetEnginePool.getIdleEngineCount());
            runAndWait(TEST_MAX_TIMEOUT, () -> threadCount == javetEnginePool.getActiveEngineCount());
        }
        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.logError("Failed to join the worker thread. Error: {0}.", e.getMessage());
            }
        }
        javetEnginePool.wakeUpDaemon();
        runAndWait(TEST_MAX_TIMEOUT, () -> threadCount == javetEnginePool.getIdleEngineCount());
        assertEquals(0, failureCount.get());
        assertEquals(threadCount, javetEnginePool.getIdleEngineCount());
        assertEquals(0, javetEnginePool.getActiveEngineCount());
        assertStatistics();
    }

    @Test
    public void testMultiThreadedExecutionExceedsMaxSize() throws Exception {
        assertEquals(0, javetEnginePool.getIdleEngineCount());
        assertEquals(0, javetEnginePool.getActiveEngineCount());
        final int threadCount = javetEngineConfig.getPoolMaxSize() + javetEngineConfig.getPoolMinSize();
        Thread[] threads = new Thread[threadCount];
        Object lockObject = new Object();
        AtomicInteger runningCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);
        synchronized (lockObject) {
            IntStream.range(0, threadCount).forEach(j -> {
                Thread thread = new Thread(() -> {
                    try (IJavetEngine<?> engine = javetEnginePool.getEngine()) {
                        runningCount.incrementAndGet();
                        IV8Executor iV8Executor;
                        synchronized (lockObject) {
                            iV8Executor = engine.getV8Runtime().getExecutor("1 + 1");
                        }
                        assertEquals(2, iV8Executor.executeInteger());
                    } catch (Exception e) {
                        failureCount.incrementAndGet();
                        logger.logError(e, "Failed to execute. Error: {0}.", e.getMessage());
                    }
                });
                thread.start();
                threads[j] = thread;
            });
            runAndWait(TEST_MAX_TIMEOUT, () -> runningCount.get() <= threadCount);
            // There shouldn't be any idle engines.
            runAndWait(TEST_MAX_TIMEOUT, () -> 0 == javetEnginePool.getIdleEngineCount());
            // Due to concurrent issue, actual engine count may be greater than max pool size.
            runAndWait(TEST_MAX_TIMEOUT, () -> javetEngineConfig.getPoolMaxSize() <= javetEnginePool.getActiveEngineCount());
        }
        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.logError("Failed to join the worker thread. Error: {0}.", e.getMessage());
            }
        }
        javetEnginePool.wakeUpDaemon();
        runAndWait(TEST_MAX_TIMEOUT, () -> javetEngineConfig.getPoolMaxSize() == javetEnginePool.getIdleEngineCount());
        assertEquals(0, failureCount.get());
        runAndWait(TEST_MAX_TIMEOUT, () -> 0 == javetEnginePool.getActiveEngineCount());
        assertStatistics();
    }

    @Test
    public void testSingleThreadedExecution() throws Exception {
        final List<CompletableFuture<V8HeapStatistics>> v8HeapStatisticsFutureList = new ArrayList<>();
        IV8RuntimeObserver<?> observer =
                v8Runtime -> v8HeapStatisticsFutureList.add(v8Runtime.getV8HeapStatistics());
        assertEquals(0, javetEnginePool.observe(observer));
        assertEquals(0, javetEnginePool.getAverageV8HeapStatistics().getTotalAllocatedBytes());
        try (IJavetEngine<?> engine = javetEnginePool.getEngine()) {
            assertEquals(0, javetEnginePool.getIdleEngineCount());
            assertEquals(1, javetEnginePool.getActiveEngineCount());
            assertEquals(javetEnginePool.getConfig().getPoolMaxSize() - 1, javetEnginePool.getReleasedEngineCount());
            V8Runtime v8Runtime = engine.getV8Runtime();
            assertTrue(v8Runtime.isPooled());
            assertEquals(2, v8Runtime.getExecutor("1 + 1").executeInteger());
            v8Runtime.close(); // close() doesn't take effect because the V8 runtime is managed by pool
            assertEquals(4, v8Runtime.getExecutor("2 + 2").executeInteger());
            assertThrows(
                    JavetExecutionException.class,
                    () -> v8Runtime.getExecutor("eval('1');").executeVoid(),
                    "By default, the engine pool should disallow eval().");
            // The eval policy belongs to the context, so the resets must apply it to the new context.
            engine.resetContext();
            assertThrows(
                    JavetExecutionException.class,
                    () -> v8Runtime.getExecutor("eval('1');").executeVoid(),
                    "The engine pool should disallow eval() after resetContext().");
            engine.resetIsolate();
            assertThrows(
                    JavetExecutionException.class,
                    () -> v8Runtime.getExecutor("eval('1');").executeVoid(),
                    "The engine pool should disallow eval() after resetIsolate().");
        }
        runAndWait(TEST_MAX_TIMEOUT, () -> javetEnginePool.getIdleEngineCount() == 1);
        // The next borrower gets the reset engine.
        try (IJavetEngine<?> engine = javetEnginePool.getEngine()) {
            V8Runtime v8Runtime = engine.getV8Runtime();
            assertThrows(
                    JavetExecutionException.class,
                    () -> v8Runtime.getExecutor("eval('1');").executeVoid(),
                    "The engine pool should disallow eval() for the next borrower.");
        }
        runAndWait(TEST_MAX_TIMEOUT, () -> javetEnginePool.getIdleEngineCount() == 1);
        assertEquals(1, javetEnginePool.getIdleEngineCount());
        assertEquals(0, javetEnginePool.getActiveEngineCount());
        assertEquals(javetEnginePool.getConfig().getPoolMaxSize() - 1, javetEnginePool.getReleasedEngineCount());
        assertEquals(1, javetEnginePool.observe(observer));
        assertEquals(1, v8HeapStatisticsFutureList.size());
        assertTrue(javetEnginePool.getAverageV8HeapStatistics().getTotalAllocatedBytes() > 0);
        assertNotNull(v8HeapStatisticsFutureList.stream()
                .map(CompletableFuture::join)
                .map(V8HeapStatistics::toString)
                .collect(Collectors.joining()));
    }

    @Test
    public void testSnapshot() throws JavetException {
        RuntimeOptions<?> runtimeOptions = v8Host.getJSRuntimeType().getRuntimeOptions();
        runtimeOptions.setCreateSnapshotEnabled(true);
        byte[] snapshotBlob;
        try (V8Runtime v8Runtime = v8Host.createV8Runtime(runtimeOptions)) {
            v8Runtime.getExecutor("globalThis.snapshotValue = 41; const add = (a, b) => a + b;").executeVoid();
            snapshotBlob = v8Runtime.createSnapshot();
            assertNotNull(snapshotBlob);
            assertTrue(snapshotBlob.length > 0);
        }
        javetEngineConfig.setSnapshotBlob(snapshotBlob);
        try (IJavetEngine<?> engine1 = javetEnginePool.getEngine();
             IJavetEngine<?> engine2 = javetEnginePool.getEngine()) {
            // Every engine is created from the snapshot.
            for (IJavetEngine<?> engine : new IJavetEngine<?>[]{engine1, engine2}) {
                V8Runtime v8Runtime = engine.getV8Runtime();
                assertEquals(41, v8Runtime.getExecutor("snapshotValue").executeInteger());
                assertEquals(3, v8Runtime.getExecutor("add(1, 2)").executeInteger());
            }
            // The resets restore the snapshot.
            V8Runtime v8Runtime = engine1.getV8Runtime();
            v8Runtime.getExecutor("snapshotValue = 99;").executeVoid();
            engine1.resetContext();
            assertEquals(41, v8Runtime.getExecutor("snapshotValue").executeInteger());
            assertEquals(3, v8Runtime.getExecutor("add(1, 2)").executeInteger());
            v8Runtime.getExecutor("snapshotValue = 99;").executeVoid();
            engine1.resetIsolate();
            assertEquals(41, v8Runtime.getExecutor("snapshotValue").executeInteger());
            assertEquals(3, v8Runtime.getExecutor("add(1, 2)").executeInteger());
        }
    }

    @Test
    public void testStatistics() throws Exception {
        final int size = Math.min(4, javetEnginePool.getConfig().getPoolMaxSize());
        IJavetAnonymous anonymous = new IJavetAnonymous() {
            @V8Function
            public void test() {
            }
        };
        List<IJavetEngine<?>> engines = new ArrayList<>();
        List<V8ValueObject> v8ValueObjects = new ArrayList<>();
        for (int i = 0; i < size; ++i) {
            IJavetEngine<?> engine = javetEnginePool.getEngine();
            engines.add(engine);
            v8ValueObjects.add(engine.getV8Runtime().createV8ValueObject());
        }
        assertEquals(0, javetEnginePool.getAverageCallbackContextCount());
        assertEquals(1, javetEnginePool.getAverageReferenceCount());
        for (V8ValueObject v8ValueObject : v8ValueObjects) {
            v8ValueObject.bind(anonymous);
        }
        assertEquals(1, javetEnginePool.getAverageCallbackContextCount());
        assertEquals(1, javetEnginePool.getAverageReferenceCount());
        JavetResourceUtils.safeClose(v8ValueObjects);
        assertEquals(1, javetEnginePool.getAverageCallbackContextCount());
        assertEquals(0, javetEnginePool.getAverageReferenceCount());
        JavetResourceUtils.safeClose(engines);
    }

    @Test
    public void testTermination() throws JavetException {
        // Get an engine from the pool as usual.
        try (IJavetEngine<?> iJavetEngine = javetEnginePool.getEngine()) {
            V8Runtime v8Runtime = iJavetEngine.getV8Runtime();
            // Get a guard and apply try-with-resource pattern.
            try (V8Guard v8Guard = iJavetEngine.getGuard(3)) {
                v8Guard.setDebugModeEnabled(true);
                v8Runtime.getExecutor("while (true) {}").executeVoid();
                // That infinite loop will be terminated in 1 millisecond by the guard.
            } catch (JavetTerminatedException e) {
                // JavetTerminatedException will be thrown to mark that.
                assertFalse(e.isContinuable());
            }
            assertEquals(2, v8Runtime.getExecutor("1 + 1").executeInteger(),
                    "The V8 runtime is not dead and is still able to execute code afterwards.");
        }
    }

    @Test
    @Tag("performance")
    public void testTerminationMultiThreaded() throws InterruptedException {
        final int threadCount = 5;
        final List<Integer> expectedSequence = IntStream.range(0, threadCount).boxed().collect(Collectors.toList());
        final List<Integer> newSequence = new ArrayList<>();
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        final CountDownLatch countDownLatch = new CountDownLatch(threadCount);
        final Object lock = new Object();
        expectedSequence.forEach(i -> executorService.submit(() -> {
            try (IJavetEngine<?> iJavetEngine = javetEnginePool.getEngine()) {
                V8Runtime v8Runtime = iJavetEngine.getV8Runtime();
                countDownLatch.countDown();
                synchronized (lock) {
                    lock.wait();
                }
                try (V8Guard v8Guard = v8Runtime.getGuard(10L * (i + 1))) {
                    v8Guard.setDebugModeEnabled(true);
                    v8Runtime.getExecutor("while (true) {}").executeVoid();
                } catch (JavetTerminatedException e) {
                    assertFalse(e.isContinuable());
                }
                synchronized (newSequence) {
                    newSequence.add(i);
                }
            } catch (Exception e) {
                fail(e);
            }
        }));
        countDownLatch.await();
        synchronized (lock) {
            lock.notifyAll();
        }
        executorService.shutdown();
        assertTrue(executorService.awaitTermination(10000, TimeUnit.MILLISECONDS));
        assertEquals(expectedSequence, newSequence);
    }

    @Test
    public void testWithoutTermination() throws JavetException {
        final long timeoutMillis = 10000;
        ZonedDateTime startZonedDateTime = JavetDateTimeUtils.getUTCNow();
        try (IJavetEngine<?> iJavetEngine = javetEnginePool.getEngine();
             V8Guard v8Guard = iJavetEngine.getGuard(timeoutMillis)) {
            V8Runtime v8Runtime = iJavetEngine.getV8Runtime();
            assertEquals(2, v8Runtime.getExecutor("1 + 1").executeInteger());
        }
        ZonedDateTime endZonedDateTime = JavetDateTimeUtils.getUTCNow();
        Duration duration = Duration.between(startZonedDateTime, endZonedDateTime);
        assertTrue(duration.toMillis() < timeoutMillis);
    }
}
