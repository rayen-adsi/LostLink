package com.lostlink.client.service;

import com.lostlink.common.exception.LostLinkException;
import javafx.concurrent.Task;

import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class Async {

    private Async() {}

    /** onSuccess and onError are always called on the JavaFX thread. */
    public static <T> void run(Callable<T> work, Consumer<T> onSuccess, Consumer<String> onError) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
        task.setOnFailed(e -> onError.accept(toMessage(task.getException())));

        Thread thread = new Thread(task, "rmi-call");
        thread.setDaemon(true);
        thread.start();
    }

    private static String toMessage(Throwable t) {
        if (t instanceof LostLinkException) {
            return t.getMessage();
        }
        if (t instanceof RemoteException || t instanceof NotBoundException) {
            RmiClient.reset();
            return "Serveur injoignable. Vérifiez que le serveur est démarré.";
        }
        t.printStackTrace();
        return "Une erreur inattendue s'est produite.";
    }
}