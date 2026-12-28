package com.github.laxika.magicalvibes.ai;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class FuzzGameLogTest {

    private static final Logger LOG = LoggerFactory.getLogger("com.github.laxika.magicalvibes.FuzzGameLogTest");

    private static void logOn(String threadName, String message) throws InterruptedException {
        Thread thread = new Thread(() -> LOG.error(message), threadName);
        thread.start();
        thread.join();
    }

    private static void logOnThreadsOfTwoGames() throws InterruptedException {
        logOn("fuzz-3", "polling 3");
        logOn("ai-fuzz-3-1", "player 1 of 3");
        logOn("ai-fuzz-3-2", "player 2 of 3");
        logOn("fuzz-31", "polling 31");
        logOn("ai-fuzz-31-1", "player 1 of 31");
        logOn("somebody-else", "no game");
    }

    @Test
    @DisplayName("the log of a game holds the lines of its own threads and of threads of no game")
    void logHoldsOnlyItsOwnGame() throws Exception {
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        try (FuzzGameLog log = new FuzzGameLog(new FuzzGameThreads(3))) {
            logOnThreadsOfTwoGames();
            log.printTo(new PrintStream(printed));
        }

        assertThat(printed.toString(StandardCharsets.UTF_8).lines())
                .extracting(line -> line.substring(line.indexOf(" -- ") + 4))
                .containsExactly("polling 3", "player 1 of 3", "player 2 of 3", "no game");
    }

    @Test
    @DisplayName("many games can open and close their logs at the same time")
    void logsOpenAndCloseConcurrently() throws Exception {
        List<Callable<Void>> workers = new ArrayList<>();
        for (int worker = 0; worker < 16; worker++) {
            int firstGame = worker * 100;
            workers.add(() -> {
                for (int game = firstGame; game < firstGame + 50; game++) {
                    new FuzzGameLog(new FuzzGameThreads(game)).close();
                }
                return null;
            });
        }

        try (ExecutorService executor = Executors.newFixedThreadPool(workers.size())) {
            for (Future<Void> result : executor.invokeAll(workers)) {
                assertThatCode(result::get).doesNotThrowAnyException();
            }
        }
    }

    @Test
    @DisplayName("the watcher of a game does not fail it for an error in another game")
    void watcherIgnoresOtherGames() throws Exception {
        FuzzLogWatcher watcher = FuzzLogWatcher.install(new FuzzGameThreads(31));
        try {
            logOnThreadsOfTwoGames();
        } finally {
            watcher.uninstall();
        }

        assertThat(watcher.drainFailures()).hasSize(3)
                .anyMatch(failure -> failure.endsWith("polling 31"))
                .anyMatch(failure -> failure.endsWith("player 1 of 31"))
                .anyMatch(failure -> failure.endsWith("no game"));
    }
}
