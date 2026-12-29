package com.home.media.difference.service;

import com.home.media.difference.dto.ComparisonResponse;
import com.home.media.difference.exception.ComparisonException;
import com.home.media.difference.exception.ComparisonTimeoutException;
import java.io.IOException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.RunnableFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.TimeUnit;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedConstruction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ComparisonExecutorTest {
    private ComparisonExecutor executor;
    private MockedConstruction<ThreadPoolExecutor> pools;
    private ThreadPoolExecutor pool;
    private RunnableFuture<ComparisonResponse> result;
    private Callable<ComparisonResponse> operation;
    private ComparisonResponse response;
    private List<?> poolArguments;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        pools = mockConstruction(ThreadPoolExecutor.class, (mock, context) -> poolArguments = context.arguments());
        executor = new ComparisonExecutor();
        pool = pools.constructed().getFirst();
        result = mock(RunnableFuture.class);
        operation = mock(Callable.class);
        response = new ComparisonResponse("first", "second", 0, 0, 0, List.of(), List.of(), List.of());
        when(pool.submit(ArgumentMatchers.<Callable<ComparisonResponse>>any())).thenReturn(result);
    }

    @AfterEach
    void tearDown() {
        executor.close();
        pools.close();
    }

    @Test
    void returnsWorkerResultWithinSingleComparisonBudget() throws Exception {
        when(result.get(30_000L, TimeUnit.MILLISECONDS)).thenReturn(response);
        assertSame(response, executor.execute(operation));
        verify(pool).submit(operation);
        verify(result).get(30_000L, TimeUnit.MILLISECONDS);
    }

    @Test
    void timeoutCancelsRunningOrQueuedWorkAndThrowsNamedException() throws Exception {
        when(result.get(30_000L, TimeUnit.MILLISECONDS)).thenThrow(new TimeoutException());
        var failure = assertThrows(ComparisonTimeoutException.class, () -> executor.execute(operation));
        assertNull(failure.getField());
        assertTrue(failure.getMessage().contains("30 seconds"));
        verify(result).cancel(true);
        verify(pool).remove(result);
    }

    @Test
    void interruptionCancelsWorkAndPreservesCallerInterruptFlag() throws Exception {
        when(result.get(30_000L, TimeUnit.MILLISECONDS)).thenThrow(new InterruptedException());
        try {
            assertThrows(ComparisonException.class, () -> executor.execute(operation));
            assertTrue(Thread.currentThread().isInterrupted());
            verify(result).cancel(true);
            verify(pool).remove(result);
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void preservesDomainFailureAndItsLocationField() throws Exception {
        var failure = new ComparisonException("firstPath", "Unavailable");
        when(result.get(30_000L, TimeUnit.MILLISECONDS)).thenThrow(new ExecutionException(failure));
        assertSame(failure, assertThrows(ComparisonException.class, () -> executor.execute(operation)));
    }

    @Test
    void wrapsUnexpectedRuntimeFailures() throws Exception {
        var failure = new IllegalArgumentException("invalid operation");
        when(result.get(30_000L, TimeUnit.MILLISECONDS)).thenThrow(new ExecutionException(failure));
        assertSame(failure, assertThrows(ComparisonException.class, () -> executor.execute(operation)).getCause());
    }

    @Test
    void wrapsErrorsWithTheirOriginalCause() throws Exception {
        var failure = new AssertionError("fatal failure");
        when(result.get(30_000L, TimeUnit.MILLISECONDS)).thenThrow(new ExecutionException(failure));
        assertSame(failure, assertThrows(ComparisonException.class, () -> executor.execute(operation)).getCause());
    }

    @Test
    void translatesCheckedWorkerFailureToComparisonError() throws Exception {
        when(result.get(30_000L, TimeUnit.MILLISECONDS)).thenThrow(new ExecutionException(new IOException("internal")));
        var failure = assertThrows(ComparisonException.class, () -> executor.execute(operation));
        assertNull(failure.getField());
        assertEquals("The comparison could not be completed.", failure.getMessage());
    }

    @Test
    void rejectsExcessWorkWithoutWaitingOnFuture() {
        when(pool.submit(ArgumentMatchers.<Callable<ComparisonResponse>>any())).thenThrow(new RejectedExecutionException());
        var failure = assertThrows(ComparisonException.class, () -> executor.execute(operation));
        assertTrue(failure.getMessage().contains("Another comparison is still running"));
        verifyNoInteractions(result);
    }

    @Test
    void boundsBacklogAndKeepsComparisonWorkOnSinglePlatformWorker() {
        assertEquals(1, poolArguments.get(0));
        assertEquals(1, poolArguments.get(1));
        var queue = assertInstanceOf(ArrayBlockingQueue.class, poolArguments.get(4));
        assertEquals(1, queue.remainingCapacity());
        var factory = assertInstanceOf(ThreadFactory.class, poolArguments.get(5));
        var thread = factory.newThread(() -> {});
        assertTrue(thread.isDaemon());
        assertFalse(thread.isVirtual());
    }

    @Test
    void shutsDownWorkerPool() {
        executor.close();
        verify(pool).shutdownNow();
    }
}
