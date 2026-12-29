package com.home.media.difference.service.phone;

import com.home.media.difference.model.DirectorySnapshot;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import org.springframework.stereotype.Component;

@Component
public class PhoneScanExecutor {

    private final ExecutorService executor = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().name("phone-metadata-", 0).factory());

    public DirectorySnapshot execute(Callable<DirectorySnapshot> operation) throws IOException {
        var result = executor.submit(operation);
        try {
            return result.get();
        } catch (InterruptedException exception) {
            result.cancel(true);
            Thread.currentThread().interrupt();
            throw new IOException("The phone scan was interrupted.", exception);
        } catch (ExecutionException exception) {
            throw new IOException("The phone metadata could not be read.", exception.getCause());
        }
    }

    @PreDestroy
    public void close() {
        executor.shutdownNow();
    }
}
