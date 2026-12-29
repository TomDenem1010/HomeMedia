package com.home.media.difference.service;

import com.home.media.difference.dto.ComparisonResponse;
import com.home.media.difference.exception.ComparisonException;
import com.home.media.difference.exception.ComparisonTimeoutException;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

@Component
public class ComparisonExecutor {

    private static final Duration COMPARISON_TIMEOUT = Duration.ofSeconds(30);

    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(
            1, 1, 0, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(1),
            Thread.ofPlatform().daemon().name("comparison-", 0).factory());

    public ComparisonResponse execute(Callable<ComparisonResponse> operation) {
        Future<ComparisonResponse> result = submit(operation);
        try {
            return result.get(COMPARISON_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException exception) {
            cancel(result);
            throw new ComparisonTimeoutException(COMPARISON_TIMEOUT);
        } catch (InterruptedException exception) {
            cancel(result);
            Thread.currentThread().interrupt();
            throw new ComparisonException(null, "The comparison was interrupted.");
        } catch (ExecutionException exception) {
            throw failure(exception);
        }
    }

    private Future<ComparisonResponse> submit(Callable<ComparisonResponse> operation) {
        try {
            return executor.submit(operation);
        } catch (RejectedExecutionException exception) {
            throw new ComparisonException(null,
                    "Another comparison is still running. Wait for it to finish and try again.");
        }
    }

    private void cancel(Future<?> result) {
        result.cancel(true);
        if (result instanceof Runnable queued) {
            executor.remove(queued);
        }
    }

    private RuntimeException failure(ExecutionException exception) {
        Throwable cause = exception.getCause();
        if (cause instanceof RuntimeException failure) {
            return failure;
        }
        if (cause instanceof Error failure) {
            throw failure;
        }
        return new ComparisonException(null, "The comparison could not be completed.");
    }

    @PreDestroy
    public void close() {
        executor.shutdownNow();
    }
}
