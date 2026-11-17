package com.comp2042;

import javafx.application.Platform;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

final class FxTestSupport {
    private FxTestSupport() {
    }

    static {
        Platform.startup(() -> Platform.setImplicitExit(false));
    }

    static void onFxThread(Callable<Void> check) throws Exception {
        FutureTask<Void> task = new FutureTask<>(check);
        Platform.runLater(task);
        try {
            task.get(10, TimeUnit.SECONDS);
        } catch (ExecutionException failure) {
            Throwable cause = failure.getCause();
            if (cause instanceof Error error) {
                throw error;
            }
            if (cause instanceof Exception exception) {
                throw exception;
            }
            throw new AssertionError(cause);
        } finally {
            task.cancel(false);
        }
    }
}
