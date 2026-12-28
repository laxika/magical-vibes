package com.github.laxika.magicalvibes.e2e;

import com.github.laxika.magicalvibes.application.MagicalVibesApplication;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StateCopier;
import com.github.laxika.magicalvibes.networking.message.LoginRequest;
import com.github.laxika.magicalvibes.networking.message.LoginResponse;
import com.github.laxika.magicalvibes.networking.message.RegisterRequest;
import com.github.laxika.magicalvibes.networking.message.RegisterResponse;
import com.github.laxika.magicalvibes.networking.model.MessageType;
import com.github.laxika.magicalvibes.webservice.LoginService;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The real application, started once for all scenarios of a JVM on a free port, with an empty database of its own. It
 * serves the built client as a released server does.
 */
final class E2eServer {

    static final String PASSWORD = "e2e-password";

    private static E2eServer running;

    private final ConfigurableApplicationContext context;
    private final AtomicInteger userNumber = new AtomicInteger();

    private E2eServer() {
        StateCopier.prepare();
        context = new SpringApplicationBuilder(MagicalVibesApplication.class).run(
                "--server.port=0",
                "--spring.datasource.url=jdbc:sqlite:" + temporaryDirectory().resolve("e2e.db"),
                "--spring.jpa.show-sql=false",
                "--oracle.data-load-mode=ON_DEMAND");
    }

    static synchronized E2eServer running() {
        if (running == null) {
            running = new E2eServer();
            ServerLog.watch();
        }
        return running;
    }

    String url() {
        return "http://localhost:" + context.getEnvironment().getProperty("local.server.port");
    }

    <T> T bean(Class<T> type) {
        return context.getBean(type);
    }

    /** A name no other scenario uses, beginning with {@code name}. */
    String newUsername(String name) {
        return name + "-" + userNumber.incrementAndGet();
    }

    /** Registers a new user whose name begins with {@code name} and whose password is {@link #PASSWORD}. */
    Player newUser(String name) {
        String username = newUsername(name);
        RegisterRequest request = new RegisterRequest(MessageType.REGISTER, username, PASSWORD, PASSWORD);
        RegisterResponse response = bean(LoginService.class).register(request);
        if (response.getType() != MessageType.REGISTER_SUCCESS) {
            throw new IllegalStateException("Could not register " + username + ": " + response.getMessage());
        }
        return user(username);
    }

    /** The registered user called {@code username}, whose password is {@link #PASSWORD}. */
    Player user(String username) {
        LoginResponse response = bean(LoginService.class).authenticate(new LoginRequest(MessageType.LOGIN, username, PASSWORD));
        if (response.getType() != MessageType.LOGIN_SUCCESS) {
            throw new IllegalArgumentException("Could not log " + username + " in: " + response.getMessage());
        }
        return new Player(response.getUserId(), response.getUsername());
    }

    private static Path temporaryDirectory() {
        try {
            Path directory = Files.createTempDirectory("magical-vibes-e2e");
            directory.toFile().deleteOnExit();
            directory.resolve("e2e.db").toFile().deleteOnExit();
            return directory;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
