package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.replacement.MoveOutcome;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

/** A {@link DepartureService} for unit tests of its callers, with no rules of its own. */
public final class TestDepartures {

    private TestDepartures() {
    }

    /**
     * A mock whose {@link DepartureService#departNow} takes each permanent of the batch off the test's battlefields,
     * puts its nontoken cards where its intent says (a zone the test didn't set up gets nothing) and tells the
     * caller's hooks.
     */
    public static DepartureService moving() {
        DepartureService departureService = mock(DepartureService.class);
        lenient().when(departureService.departNow(any(), any(), any())).thenAnswer(invocation -> {
            GameData gameData = invocation.getArgument(0);
            DepartureBatch batch = invocation.getArgument(1);
            DepartureService.Hooks hooks = invocation.getArgument(2);
            hooks.beforePerform().run();
            for (DepartureIntent intent : batch.intents()) {
                move(gameData, intent, hooks);
            }
            return new DepartureService.Outcome.Done(List.of(), Set.of());
        });
        return departureService;
    }

    private static void move(GameData gameData, DepartureIntent intent, DepartureService.Hooks hooks) {
        Destination destination = intent.destination();
        for (Map.Entry<UUID, List<Permanent>> battlefield : gameData.playerBattlefields.entrySet()) {
            for (Permanent permanent : List.copyOf(battlefield.getValue())) {
                if (!permanent.getId().equals(intent.permanentId())) {
                    continue;
                }
                UUID ownerId = gameData.stolenCreatures.getOrDefault(permanent.getId(), battlefield.getKey());
                DepartureSnapshot snapshot = new DepartureSnapshot(new Permanent(permanent), battlefield.getKey(),
                        ownerId, false, Map.of(), List.of(), null);
                battlefield.getValue().remove(permanent);
                for (Card card : permanent.cardsLeavingBattlefield()) {
                    if (!card.isToken()) {
                        place(gameData, destination, ownerId, card);
                    }
                }
                hooks.afterEach().departed(intent, permanent, snapshot, destination.zone());
            }
        }
    }

    private static void place(GameData gameData, Destination destination, UUID ownerId, Card card) {
        switch (destination.zone()) {
            case HAND -> gameData.playerHands.getOrDefault(ownerId, new ArrayList<>()).add(card);
            case LIBRARY -> gameData.playerDecks.getOrDefault(ownerId, new ArrayList<>()).add(card);
            case EXILE -> gameData.addToExile(ownerId, card,
                    destination instanceof Destination.Exile exile ? exile.exiledWithId() : null);
            case GRAVEYARD -> gameData.playerGraveyards.getOrDefault(ownerId, new ArrayList<>()).add(card);
            default -> { }
        }
    }

    /** The one thing that becomes of a permanent or card going to {@code destination}. */
    public static MoveOutcome outcome(Destination destination) {
        return new MoveOutcome("0", GameText.empty(), destination, List.of());
    }

    /** Makes the mocked {@code permanentRemovalService} find no replacement effect for what leaves. */
    public static void withoutReplacements(PermanentRemovalService permanentRemovalService) {
        lenient().when(permanentRemovalService.moveOutcomes(any(), any(), any()))
                .thenAnswer(invocation -> List.of(outcome(invocation.getArgument(2))));
    }
}
