package com.github.laxika.magicalvibes.review;

import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;

/**
 * Keeps every run in its own SQLite file, so that no file outgrows what GitHub accepts.
 *
 * <p>The configured path gives the directory and the start of the file names: {@code review.sqlite} stores run 2 in
 * {@code review-run-2.sqlite}. Run, task and card IDs are unique over all files, and a card has the same ID in every
 * file. Which run is active is kept in {@code review-active-run.txt}, so that switching runs leaves the files of
 * finished runs untouched.
 */
@Component
public class ReviewDatabases {
    private static final String PAUSED = "none";
    private final Path directory;
    private final String stem;
    private final Path activeRunFile;
    private final List<RunDatabase> databases = new CopyOnWriteArrayList<>();
    private volatile Long activeRun;

    public ReviewDatabases(Path reviewRepositoryRoot,
                           @Value("${review.database-path:magical-vibes-review-server/review.sqlite}") String configured)
            throws IOException {
        Path base = reviewRepositoryRoot.resolve(configured).normalize();
        directory = base.getParent();
        stem = base.getFileName().toString().replaceFirst("\\.[^.]+$", "");
        activeRunFile = directory.resolve(stem + "-active-run.txt");
        Files.createDirectories(directory);
        try {
            openExisting();
            Long saved = readActiveRun();
            // The file of the active run may be missing, for example in a checkout that only has older snapshots.
            activeRun = saved != null && databases.stream().anyMatch(database -> database.contains("review_run", saved)) ? saved : null;
        } catch (IOException | RuntimeException e) {
            close();
            throw e;
        }
    }

    /** All files that hold a run, newest run first. */
    List<RunDatabase> newestFirst() {
        return databases;
    }

    RunDatabase withRun(long id) {
        return containing("review_run", id);
    }

    RunDatabase withTask(long id) {
        return containing("review_task", id);
    }

    Long activeRun() {
        return activeRun;
    }

    /** Makes a run the active one, or pauses all of them for {@code null}. */
    synchronized void activate(Long id) {
        if (id != null) {
            withRun(id);
        }
        try {
            Files.writeString(activeRunFile, (id == null ? PAUSED : id) + "\n");
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save the active run", e);
        }
        activeRun = id;
    }

    /**
     * Creates the file for the next run and fills it in one transaction. The very first run becomes active.
     *
     * @param fill receives the empty database and the ID its run must use
     */
    synchronized long create(BiConsumer<RunDatabase, Long> fill) throws IOException {
        long id = databases.stream().mapToLong(RunDatabase::newestRun).max().orElse(0) + 1;
        Path path = runFile(id);
        boolean existed = Files.exists(path);
        RunDatabase database = RunDatabase.open(path, RunDatabase.CHANGELOG);
        try {
            long lastTask = databases.stream().mapToLong(ReviewDatabases::lastTask).max().orElse(0);
            database.transactions().executeWithoutResult(transaction -> {
                database.jdbc().update("DELETE FROM sqlite_sequence WHERE name='review_task'");
                database.jdbc().update("INSERT INTO sqlite_sequence(name,seq) VALUES ('review_task',?)", lastTask);
                fill.accept(database, id);
            });
        } catch (RuntimeException e) {
            database.close();
            if (!existed) {
                Files.deleteIfExists(path);
            }
            throw e;
        }
        boolean first = databases.isEmpty();
        databases.addFirst(database);
        if (first) {
            activate(id);
        }
        return id;
    }

    @PreDestroy
    void close() {
        databases.forEach(RunDatabase::close);
        databases.clear();
    }

    private Path runFile(long id) {
        return directory.resolve(stem + "-run-" + id + ".sqlite");
    }

    private void openExisting() throws IOException {
        Pattern runFile = Pattern.compile(Pattern.quote(stem) + "-run-\\d+\\.sqlite");
        List<Path> paths = new ArrayList<>();
        try (var files = Files.list(directory)) {
            files.filter(path -> runFile.matcher(path.getFileName().toString()).matches())
                    .forEach(paths::add);
        }
        for (Path path : paths) {
            RunDatabase database = RunDatabase.open(path, RunDatabase.CHANGELOG);
            if (database.newestRun() == 0) {
                // Left behind by a crash while a run was being created; the next run reuses the file.
                database.close();
            } else {
                databases.add(database);
            }
        }
        databases.sort(Comparator.comparingLong(RunDatabase::newestRun).reversed());
    }

    private Long readActiveRun() throws IOException {
        String value = Files.exists(activeRunFile) ? Files.readString(activeRunFile).trim() : PAUSED;
        return value.equals(PAUSED) ? null : Long.valueOf(value);
    }

    private RunDatabase containing(String table, long id) {
        return databases.stream().filter(database -> database.contains(table, id)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review record not found"));
    }

    private static long lastTask(RunDatabase database) {
        return database.jdbc().queryForObject("SELECT COALESCE(MAX(id),0) FROM review_task", Long.class);
    }
}
