package com.home.media.difference.service.phone;

import com.home.media.difference.exception.LocationScanException;
import com.home.media.difference.model.DirectorySnapshot;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import org.springframework.stereotype.Component;

@Component
public class PhoneScanExecutor {

    private final ExecutorService executor = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().name("phone-metadata-", 0).factory());

    public DirectorySnapshot execute(Callable<DirectorySnapshot> operation) {
        try {
            return await(executor.submit(operation));
        } catch (Throwable exception) {
            throw metadataFailure(exception);
        }
    }

    private DirectorySnapshot await(Future<DirectorySnapshot> result) {
        try {
            return result.get();
        } catch (InterruptedException exception) {
            result.cancel(true);
            Thread.currentThread().interrupt();
            throw new LocationScanException("The phone scan was interrupted.", exception);
        } catch (ExecutionException exception) {
            throw metadataFailure(exception.getCause());
        }
    }

    private LocationScanException metadataFailure(Throwable cause) {
        if (cause instanceof LocationScanException failure) {
            return failure;
        }
        return new LocationScanException("The phone metadata could not be read.", cause);
    }

    @PreDestroy
    public void close() {
        executor.shutdownNow();
    }
}
