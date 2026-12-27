package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Puts the cards the subject names in exile, in a library or in a hand into their owners' graveyards, each from the
 * zone it is in (a card from a hand is put there, not discarded).
 */
@Component
@RequiredArgsConstructor
public class PutExiledCardsIntoOwnersGraveyardEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GraveyardService graveyardService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutExiledCardsIntoOwnersGraveyardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var put = (PutExiledCardsIntoOwnersGraveyardEffect) effect;
        var cards = subjectResolutionService.locatedCards(gameData, entry, put, put.cards());
        entry.recordStep(StepKind.PUT_INTO_GRAVEYARD, StepOutcome.NONE);
        Map<UUID, List<Card>> fromLibraries = new LinkedHashMap<>();
        for (SubjectResolutionService.LocatedCard located : cards) {
            if (!removeFromItsZone(gameData, located)) {
                continue;
            }
            if (located.zone() == Zone.LIBRARY) {
                fromLibraries.computeIfAbsent(located.ownerId(), ignored -> new ArrayList<>()).add(located.card());
            } else if (graveyardService.addCardToGraveyard(gameData, located.ownerId(), located.card(),
                    located.zone())) {
                recordPut(entry, located.ownerId(), List.of(located.card()));
            }
            gameLogService.append(gameData, GameLog.textCardText(entry.getDescription() + " puts ", located.card(),
                    " into its owner's graveyard."));
        }
        // The cards from one library are put there in one event, so "one or more cards" abilities trigger once.
        fromLibraries.forEach((ownerId, fromLibrary) -> recordPut(entry, ownerId,
                graveyardService.addCardsFromLibraryToGraveyard(gameData, ownerId, fromLibrary)));
    }

    /** Adds the cards that entered {@code ownerId}'s graveyard to the step's result. */
    private static void recordPut(StackEntry entry, UUID ownerId, List<Card> entered) {
        if (!entered.isEmpty()) {
            entry.addToStep(StepKind.PUT_INTO_GRAVEYARD, StepOutcome.ofObjects(
                    entered.stream().map(Card::getId).toList(), List.of(ownerId)));
        }
    }

    private static boolean removeFromItsZone(GameData gameData, SubjectResolutionService.LocatedCard located) {
        if (located.zone() == Zone.EXILE) {
            return gameData.removeFromExile(located.card().getId());
        }
        return switch (located.zone()) {
            case LIBRARY -> gameData.playerDecks.get(located.ownerId()).remove(located.card());
            case HAND -> gameData.playerHands.get(located.ownerId()).remove(located.card());
            default -> false;
        };
    }
}
