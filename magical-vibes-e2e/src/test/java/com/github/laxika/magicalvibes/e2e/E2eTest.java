package com.github.laxika.magicalvibes.e2e;

import com.github.laxika.magicalvibes.model.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * A scenario of two players, each with a browser, in a game prepared on the running server. A test fills the board with
 * {@link #scenario}, starts it, and from then on acts and looks only through {@link #alicePage} and {@link #bobPage}.
 */
abstract class E2eTest {

    @RegisterExtension
    final BrowserSession session = new BrowserSession();

    Player alice;
    Player bob;
    PlayerPage alicePage;
    PlayerPage bobPage;
    Scenario scenario;

    /** Whether the visual effects play to their end in these scenarios instead of being skipped. */
    boolean playsEffects() {
        return false;
    }

    @BeforeEach
    void prepareGame() {
        E2eServer server = E2eServer.running();
        alice = server.newUser("alice");
        bob = server.newUser("bob");
        alicePage = new PlayerPage(session.open(alice.getUsername(), playsEffects()), server.url(), alice.getUsername());
        bobPage = new PlayerPage(session.open(bob.getUsername(), playsEffects()), server.url(), bob.getUsername());
        scenario = new Scenario(server, alice, bob, () -> {
            alicePage.logInToGame();
            bobPage.logInToGame();
        });
    }
}
