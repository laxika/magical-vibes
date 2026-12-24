package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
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
        for (Map.Entry<UUID, List<Permanent>> battlefield : gameData.playerBattlefields.entrySet()) {
            for (Permanent permanent : List.copyOf(battlefield.getValue())) {
                if (!permanent.getId().equals(intent.permanentId())) {
                    continue;
                }
                UUID ownerId = gameData.stolenCreatures.getOrDefault(permanent.getId(), battlefield.getKey());
                DepartureSnapshot snapshot = new DepartureSnapshot(new Permanent(permanent), battlefield.getKey(),
                        false, Map.of(), List.of());
                battlefield.getValue().remove(permanent);
                Zone zone = intent.destination().zone();
                for (Card card : permanent.cardsLeavingBattlefield()) {
                    if (!card.isToken()) {
                        place(gameData, zone, ownerId, card);
                    }
                }
                hooks.afterEach().departed(intent, permanent, snapshot, zone);
            }
        }
    }

    private static void place(GameData gameData, Zone zone, UUID ownerId, Card card) {
        switch (zone) {
            case HAND -> gameData.playerHands.getOrDefault(ownerId, new ArrayList<>()).add(card);
            case LIBRARY -> gameData.playerDecks.getOrDefault(ownerId, new ArrayList<>()).add(card);
            case EXILE -> gameData.addToExile(ownerId, card);
            case GRAVEYARD -> gameData.playerGraveyards.getOrDefault(ownerId, new ArrayList<>()).add(card);
            default -> { }
        }
    }
}
