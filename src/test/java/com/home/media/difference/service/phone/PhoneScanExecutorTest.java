package com.home.media.difference.service.phone;

import com.home.media.difference.model.DirectorySnapshot;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PhoneScanExecutorTest {
    private PhoneScanExecutor executor;
    private ExecutorService pool;
    private Future<DirectorySnapshot> future;
    private MockedStatic<Executors> executors;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        executor = new PhoneScanExecutor();
        pool = mock(ExecutorService.class);
        future = mock(Future.class);
        executors = mockStatic(Executors.class);
    }

    @AfterEach
    void tearDown() {
        executor.close();
        executors.close();
    }

    @Test
    void cancelsTimedOutOperationWithoutWaitingForRealDeadline() throws Exception {
        when(pool.submit(ArgumentMatchers.<Callable<DirectorySnapshot>>any())).thenReturn(future);
        when(future.get(anyLong(), any(TimeUnit.class))).thenThrow(new TimeoutException());
        executors.when(() -> Executors.newSingleThreadExecutor(any(ThreadFactory.class))).thenReturn(pool);
        var timedOutExecutor = new PhoneScanExecutor();
        try {
            assertEquals("The phone scan timed out.", assertThrows(IOException.class, () -> timedOutExecutor.execute(() -> null)).getMessage());
            verify(future).cancel(true);
        } finally {
            timedOutExecutor.close();
        }
        verify(pool).shutdownNow();
    }

    @Test
    void executesAllOperationsOnSameDedicatedPlatformThread() throws Exception {
        var threads = new ArrayList<Thread>();
        var snapshot = new DirectorySnapshot(List.of(), Set.of(), 0, List.of());
        assertSame(snapshot, executor.execute(() -> {
            threads.add(Thread.currentThread());
            return snapshot;
        }));
        executor.execute(() -> {
            threads.add(Thread.currentThread());
            return snapshot;
        });
        assertSame(threads.getFirst(), threads.getLast());
        assertNotSame(Thread.currentThread(), threads.getFirst());
        assertFalse(threads.getFirst().isVirtual());
    }

    @Test
    void wrapsOperationFailureAndShutsDown() {
        var cause = new IOException("device disconnected");
        assertSame(cause, assertThrows(IOException.class, () -> executor.execute(() -> {
            throw cause;
        })).getCause());
        executor.close();
        assertThrows(RejectedExecutionException.class, () -> executor.execute(() -> null));
    }

    @Test
    void preservesCallerInterruption() {
        try {
            Thread.currentThread().interrupt();
            assertThrows(IOException.class, () -> executor.execute(() -> {
                new CountDownLatch(1).await();
                return null;
            }));
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }
}