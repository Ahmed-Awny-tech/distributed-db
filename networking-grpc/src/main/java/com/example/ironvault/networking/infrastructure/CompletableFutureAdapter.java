package com.example.ironvault.networking.infrastructure;

import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;
import java.util.concurrent.CompletableFuture;

final class CompletableFutureAdapter {

  private CompletableFutureAdapter() {}

  static <T> CompletableFuture<T> fromListenableFuture(ListenableFuture<T> future) {
    CompletableFuture<T> completableFuture = new CompletableFuture<>();
    Futures.addCallback(
        future,
        new FutureCallback<>() {
          @Override
          public void onSuccess(T result) {
            completableFuture.complete(result);
          }

          @Override
          public void onFailure(Throwable throwable) {
            completableFuture.completeExceptionally(throwable);
          }
        },
        MoreExecutors.directExecutor());
    return completableFuture;
  }
}

