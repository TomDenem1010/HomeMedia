package com.home.media.difference.service.phone;

import com.home.media.difference.exception.LocationScanException;
import com.home.media.difference.model.DirectorySnapshot;
import java.io.IOException;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhoneScanExecutorTest {
    private PhoneScanExecutor executor;

    @BeforeEach
    void setUp() {
        executor = new PhoneScanExecutor();
    }

    @AfterEach
    void tearDown() {
        executor.close();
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
        assertSame(cause, assertThrows(LocationScanException.class, () -> executor.execute(() -> {
            throw cause;
        })).getCause());
        executor.close();
        assertTrue(assertThrows(LocationScanException.class, () -> executor.execute(() -> null)).getCause() instanceof RejectedExecutionException);
    }

    @Test
    void cancelsPhoneWorkWhenComparisonThreadIsInterrupted() {
        try {
            Thread.currentThread().interrupt();
            assertThrows(LocationScanException.class, () -> executor.execute(() -> {
                new CountDownLatch(1).await();
                return null;
            }));
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void passesExistingMediaFailureThroughWithoutWrapping() {
        var failure = new LocationScanException("Known scan failure");
        assertSame(failure, assertThrows(LocationScanException.class,
                () -> executor.execute(() -> { throw failure; })));
    }

    @Test
    void wrapsUnexpectedRuntimeFailureAsLocationScanFailure() {
        var failure = new IllegalStateException("Unexpected failure");
        assertSame(failure, assertThrows(LocationScanException.class,
                () -> executor.execute(() -> { throw failure; })).getCause());
    }

    @Test
    void wrapsErrorsWithTheirOriginalCause() {
        var failure = new AssertionError("Fatal failure");
        assertSame(failure, assertThrows(LocationScanException.class,
                () -> executor.execute(() -> { throw failure; })).getCause());
    }
}
