package com.github.laxika.magicalvibes.e2e;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.assertions.PlaywrightAssertions;
import com.microsoft.playwright.options.ReducedMotion;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The browsers of one scenario, a separate one for each player. A scenario also fails, whatever it checks itself, when a
 * page logs an error, the server answers with an error message or logs one, or a page asks a host for something this
 * class has no answer for. A failed scenario leaves each player's Playwright trace and the server's log in the directory
 * named by the system property {@code e2e.failures-dir}.
 */
final class BrowserSession implements BeforeEachCallback, AfterEachCallback {

    /** How long the page may take to show or offer what a scenario waits for; the GitHub machines are slower. */
    private static final double TIMEOUT_MS = System.getenv("CI") == null ? 10_000 : 20_000;
    private static final JsonMapper JSON = new JsonMapper();
    private static final byte[] PICTURE = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==");
    private static final byte[] FONT = resource("static/fonts/cinzel-latin.woff2");

    /** Clicks what skips the visual effects as soon as it is there: the page shows the new board only after them. */
    private static final String SKIP_EFFECTS = """
            new MutationObserver(() => document.querySelector('[aria-label="Skip effects"]')?.click())
                .observe(document, { childList: true, subtree: true })""";

    private static Browser browser;

    private final Map<String, BrowserContext> contexts = new LinkedHashMap<>();
    private final List<String> problems = new ArrayList<>();
    private String serverUrl;

    @Override
    public void beforeEach(ExtensionContext extension) {
        serverUrl = E2eServer.running().url();
        ServerLog.clear();
    }

    /**
     * Opens a browser of its own for the player called {@code username}.
     *
     * @param effects whether the visual effects play to their end, which takes seconds for each spell and attack, and the
     *                page's own transitions run
     */
    Page open(String username, boolean effects) {
        BrowserContext context = browser().newContext(new Browser.NewContextOptions().setViewportSize(1600, 900)
                .setReducedMotion(effects ? ReducedMotion.NO_PREFERENCE : ReducedMotion.REDUCE));
        contexts.put(username, context);
        context.setDefaultTimeout(TIMEOUT_MS);
        context.tracing().start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true));
        context.route(url -> !url.startsWith(serverUrl), this::answerForOtherHosts);

        if (!effects) {
            context.addInitScript(SKIP_EFFECTS);
        }

        Page page = context.newPage();
        page.onConsoleMessage(message -> {
            if (message.type().equals("error")) {
                problems.add(username + "'s console: " + message.text() + " (" + message.location() + ")");
            }
        });
        page.onPageError(error -> problems.add(username + "'s page threw: " + error));
        page.onWebSocket(socket -> socket.onFrameReceived(frame -> {
            if (JSON.readTree(frame.text()).path("type").asString("").equals("ERROR")) {
                problems.add("The server answered " + username + ": " + frame.text());
            }
        }));
        return page;
    }

    @Override
    public void afterEach(ExtensionContext extension) {
        // Playwright hands over what a page did only during a call, so make one for what came last
        contexts.values().forEach(context -> context.pages().forEach(page -> page.evaluate("1")));
        ServerLog.errors().forEach(error -> problems.add("The server logged: " + error));

        boolean failed = extension.getExecutionException().isPresent() || !problems.isEmpty();
        Path directory = failed ? failureDirectory(extension) : null;
        contexts.forEach((username, context) -> {
            if (failed) {
                context.tracing().stop(new Tracing.StopOptions().setPath(directory.resolve(username + "-trace.zip")));
            }
            context.close();
        });
        if (failed) {
            write(directory.resolve("server.log"), ServerLog.lines());
        }
        if (!problems.isEmpty()) {
            throw new AssertionError("Something went wrong behind the scenario:\n" + String.join("\n", problems));
        }
    }

    /** Answers for the card data and pictures of Scryfall and for the symbol fonts, so no scenario needs the network. */
    private void answerForOtherHosts(Route route) {
        URI uri = URI.create(route.request().url());
        Route.FulfillOptions answer = new Route.FulfillOptions().setHeaders(Map.of("Access-Control-Allow-Origin", "*"));
        if ("api.scryfall.com".equals(uri.getHost()) && uri.getPath().equals("/cards/search")) {
            route.fulfill(answer.setContentType("application/json").setBody("{\"data\":[],\"has_more\":false}"));
        } else if ("api.scryfall.com".equals(uri.getHost())) {
            route.fulfill(answer.setContentType("image/png").setBodyBytes(PICTURE));
        } else if ("cdn.jsdelivr.net".equals(uri.getHost()) && uri.getPath().endsWith(".css")) {
            route.fulfill(answer.setContentType("text/css").setBody(""));
        } else if ("cdn.jsdelivr.net".equals(uri.getHost()) && uri.getPath().endsWith(".woff2")) {
            route.fulfill(answer.setContentType("font/woff2").setBodyBytes(FONT));
        } else {
            problems.add("A page asked for " + uri);
            route.abort();
        }
    }

    private static synchronized Browser browser() {
        if (browser == null) {
            PlaywrightAssertions.setDefaultAssertionTimeout(TIMEOUT_MS);
            // Both end with the JVM
            browser = Playwright.create().chromium().launch();
        }
        return browser;
    }

    private static Path failureDirectory(ExtensionContext extension) {
        String name = extension.getRequiredTestClass().getSimpleName() + "." + extension.getRequiredTestMethod().getName();
        Path base = Path.of(System.getProperty("e2e.failures-dir", "build/e2e-failures"));
        try {
            return Files.createDirectories(base.resolve(name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void write(Path file, List<String> lines) {
        try {
            Files.write(file, lines);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static byte[] resource(String name) {
        try (InputStream stream = BrowserSession.class.getClassLoader().getResourceAsStream(name)) {
            if (stream == null) {
                throw new IllegalStateException("The client isn't built: " + name + " is missing. Run the scenarios with "
                        + "the Gradle task e2eTest.");
            }
            return stream.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
