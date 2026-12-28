package com.github.laxika.magicalvibes.e2e;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameRandom;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.SaveDeckRequest;
import com.github.laxika.magicalvibes.networking.message.SaveDeckRequest.DeckEntryInfo;
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.webservice.DeckService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import java.util.List;

/**
 * One whole game, from the registration of both players to the win. Nothing is prepared but the decks and the seed, from
 * which the opening hands, the starting player and every draw follow.
 */
@DisplayName("A whole game")
class FullGameScenario {

    /**
     * Alice begins with a hand of one land. The one after her mulligan has a Ball Lightning to cast on each of her turns
     * from the third on, and a Shock for each creature that could block the second and the third of them.
     */
    private static final long SEED = 14493;

    private static final DeckEntryInfo MOUNTAIN = new DeckEntryInfo("10E", "376", 12);
    private static final DeckEntryInfo BALL_LIGHTNING = new DeckEntryInfo("M10", "125", 4);
    private static final DeckEntryInfo SHOCK = new DeckEntryInfo("10E", "232", 4);
    private static final DeckEntryInfo FOREST = new DeckEntryInfo("10E", "380", 12);
    private static final DeckEntryInfo GRIZZLY_BEARS = new DeckEntryInfo("10E", "268", 4);
    private static final DeckEntryInfo CRAW_WURM = new DeckEntryInfo("10E", "257", 4);

    @RegisterExtension
    final BrowserSession session = new BrowserSession();

    private final E2eServer server = E2eServer.running();
    private Player alice;
    private Player bob;
    private PlayerPage alicePage;
    private PlayerPage bobPage;

    @Test
    @DisplayName("Two new players register, meet in the lobby and play until one of them has won")
    void registerAndPlayToTheWin() {
        registerWithDecks();
        startGame();
        mulligan();

        firstTurns();
        blockedAttack();
        bobTurnWithBears();
        alicePage.playLand("Mountain");
        attackPastShockedBlocker();
        expectLifeOfBob(10);
        endTurnSacrificingBallLightning();
        bobTurnWithBears();
        attackPastShockedBlocker();
        expectLifeOfBob(4);
        endTurnSacrificingBallLightning();
        bobTurnWithoutSpell();
        lastAttack();
    }

    private void registerWithDecks() {
        String aliceName = server.newUsername("alice");
        String bobName = server.newUsername("bob");
        alicePage = new PlayerPage(session.open(aliceName, false), server.url(), aliceName);
        bobPage = new PlayerPage(session.open(bobName, false), server.url(), bobName);
        alicePage.register();
        bobPage.register();
        alice = server.user(aliceName);
        bob = server.user(bobName);

        // The lobby lists the decks a player had as they logged in
        alicePage.logOut();
        bobPage.logOut();
        DeckService decks = server.bean(DeckService.class);
        decks.saveDeck(alice.getId(), new SaveDeckRequest("Lightning", List.of(MOUNTAIN, BALL_LIGHTNING, SHOCK)));
        decks.saveDeck(bob.getId(), new SaveDeckRequest("Bears", List.of(FOREST, GRIZZLY_BEARS, CRAW_WURM)));
        alicePage.logInToLobby();
        bobPage.logInToLobby();
    }

    private void startGame() {
        String gameName = "Game of " + alice.getUsername();
        alicePage.createGame(gameName, "Lightning");
        // Not by magicalvibes.game.seed, which would seed the first game of the server, whichever scenario starts it
        GameData game = server.bean(GameRegistry.class).getGameForPlayer(alice.getId());
        synchronized (game) {
            game.random = new GameRandom(SEED);
        }
        bobPage.joinGame(gameName, "Bears");
    }

    private void mulligan() {
        alicePage.expectOpeningHand("Ball Lightning", "Shock", "Ball Lightning", "Mountain", "Shock", "Ball Lightning", "Shock");
        bobPage.expectOpeningHand("Forest", "Grizzly Bears", "Craw Wurm", "Forest", "Craw Wurm", "Craw Wurm", "Forest");
        alicePage.takeMulligan();
        alicePage.expectOpeningHand("Shock", "Mountain", "Shock", "Shock", "Ball Lightning", "Ball Lightning", "Mountain");
        bobPage.keepHand();
        alicePage.keepHand();
        alicePage.putOnBottom("Shock");
    }

    /** Each player's first two turns: lands, and Bob's first Grizzly Bears. */
    private void firstTurns() {
        alicePage.playLand("Mountain");
        endTurnFromFirstMain(alicePage, bobPage);
        bobPage.playLand("Forest");
        endTurnFromFirstMain(bobPage, alicePage);

        alicePage.playLand("Mountain");
        endTurnFromFirstMain(alicePage, bobPage);
        bobTurnWithBears();
        expectLifeOfBob(20);
    }

    /** Alice's third turn: Bob's Bears block her Ball Lightning, and both die. */
    private void blockedAttack() {
        alicePage.playLand("Mountain");
        castBallLightning();
        passToAttack();
        alicePage.attackWith("Ball Lightning");
        alicePage.confirmAttackers();
        bobPage.block("Ball Lightning", "Grizzly Bears");
        bobPage.confirmBlockers();
        alicePage.pass();
        // Trample: two to the Bears is lethal, the rest goes to Bob
        alicePage.assignDamage("Grizzly Bears", 2);
        alicePage.assignDamage(bob.getUsername(), 4);
        alicePage.confirmDamage();

        expectLifeOfBob(16);
        bobPage.expectInGraveyard(bob, "Grizzly Bears");
        alicePage.expectInGraveyard(alice, "Ball Lightning");
        endTurnFromSecondMain(alicePage, bobPage);
    }

    /** One of Alice's turns: she kills Bob's Bears with Shock and attacks a defenceless Bob. */
    private void attackPastShockedBlocker() {
        alicePage.cast("Shock");
        alicePage.choosePermanent(bob, "Grizzly Bears");
        alicePage.tapForMana("Mountain", 1);
        alicePage.pay();
        resolveStack();
        alicePage.expectNotOnBattlefield(bob, "Grizzly Bears");
        castBallLightning();
        attackUnblocked();
    }

    private void endTurnSacrificingBallLightning() {
        endTurnFromSecondMain(alicePage, bobPage);
        // The end step puts the ability that sacrifices it on the stack
        resolveStack();
        bobPage.expectNotOnBattlefield(alice, "Ball Lightning");
    }

    /** Alice's sixth turn. */
    private void lastAttack() {
        alicePage.expectTurn(11);
        castBallLightning();
        attackUnblocked();

        alicePage.expectWinner(alice);
        bobPage.expectWinner(alice);
    }

    private void bobTurnWithBears() {
        bobPage.playLand("Forest");
        bobPage.cast("Grizzly Bears");
        bobPage.tapForMana("Forest", 2);
        bobPage.pay();
        bobPage.pass();
        alicePage.pass();
        alicePage.expectOnBattlefield(bob, "Grizzly Bears");
        endTurnFromFirstMain(bobPage, alicePage);
    }

    private void bobTurnWithoutSpell() {
        bobPage.playLand("Forest");
        endTurnFromFirstMain(bobPage, alicePage);
    }

    private void castBallLightning() {
        alicePage.cast("Ball Lightning");
        alicePage.tapForMana("Mountain", 3);
        alicePage.pay();
        resolveStack();
        bobPage.expectOnBattlefield(alice, "Ball Lightning");
    }

    private void attackUnblocked() {
        passToAttack();
        alicePage.attackWith("Ball Lightning");
        alicePage.confirmAttackers();
    }

    private void passToAttack() {
        alicePage.pass();
        bobPage.pass();
    }

    private void resolveStack() {
        alicePage.pass();
        bobPage.pass();
    }

    private void endTurnFromFirstMain(PlayerPage active, PlayerPage other) {
        active.pass();
        other.pass();
        endTurnFromSecondMain(active, other);
    }

    private void endTurnFromSecondMain(PlayerPage active, PlayerPage other) {
        active.pass();
        other.pass();
    }

    private void expectLifeOfBob(int life) {
        alicePage.expectLife(bob, life);
        bobPage.expectLife(bob, life);
    }
}
