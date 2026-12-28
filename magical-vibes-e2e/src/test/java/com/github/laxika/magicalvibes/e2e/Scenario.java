package com.github.laxika.magicalvibes.e2e;

import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameRandom;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.service.GameSetupService;
import com.github.laxika.magicalvibes.testutil.BoardSetup;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The position two players start a scenario from: a running game on the server, prepared before either of them has logged
 * in. A login then takes each player straight into it. Hands, graveyards and the battlefield are empty until a scenario
 * fills them, and each library holds {@value #LIBRARY_SIZE} Plains.
 */
final class Scenario {

    private static final int LIBRARY_SIZE = 20;
    private static final String ANY_DECK = "10e-white-theme-deck";
    private static final long SEED = 1;

    /** The steps a game can be put into as they are: in the others the engine does something, or asks, as they begin. */
    private static final Set<TurnStep> STARTING_STEPS = EnumSet.of(TurnStep.UPKEEP, TurnStep.DRAW, TurnStep.PRECOMBAT_MAIN,
            TurnStep.POSTCOMBAT_MAIN, TurnStep.END_STEP);

    private final GameData game;
    private final BoardSetup board;
    private final Runnable login;

    /** @param login logs both players in */
    Scenario(E2eServer server, Player alice, Player bob, Runnable login) {
        this.login = login;
        GameSetupService setup = server.bean(GameSetupService.class);
        game = setup.createGame("Scenario of " + alice.getUsername(), alice, ANY_DECK, false, null, false,
                DeckFormat.CASUAL);
        game.random = new GameRandom(SEED);
        setup.joinGame(game, bob, ANY_DECK);
        GameService gameService = server.bean(GameService.class);
        gameService.keepHand(game, alice);
        gameService.keepHand(game, bob);

        board = new BoardSetup(game);
        for (Player player : List.of(alice, bob)) {
            hand(player);
            List<Card> library = new ArrayList<>();
            for (int i = 0; i < LIBRARY_SIZE; i++) {
                library.add(new Plains());
            }
            library(player, library.toArray(Card[]::new));
        }
    }

    void hand(Player player, Card... cards) {
        board.setHand(player, List.of(cards));
        own(player, cards);
    }

    /** Makes {@code cards} the player's library, the first of them on top. */
    void library(Player player, Card... cards) {
        board.setLibrary(player, List.of(cards));
        own(player, cards);
    }

    /** Adds permanents the player has controlled since before this turn, so creatures can attack. */
    void battlefield(Player player, Card... cards) {
        own(player, cards);
        for (Card card : cards) {
            Permanent permanent = board.addToBattlefield(player, card);
            permanent.setSummoningSick(false);
        }
    }

    /**
     * Starts the scenario in {@code step} of {@code active}'s turn, with {@code active} holding priority, and logs both
     * players in. From here on only the browsers play: nothing may write to the game any more.
     */
    void start(Player active, TurnStep step) {
        if (!STARTING_STEPS.contains(step)) {
            throw new IllegalArgumentException("Start in a step before " + step + " and let the players pass into it");
        }
        // The server's threads read the game under the same monitor, so they see all that was written before
        synchronized (game) {
            board.forceActivePlayer(active);
            board.forceStep(step);
            board.clearPriorityPassed();
        }
        login.run();
    }

    /** Cards of a real game have an owner from its start; {@link BoardSetup} sets none. */
    private static void own(Player player, Card... cards) {
        for (Card card : cards) {
            card.setOwnerId(player.getId());
            card.freeze();
        }
    }
}
