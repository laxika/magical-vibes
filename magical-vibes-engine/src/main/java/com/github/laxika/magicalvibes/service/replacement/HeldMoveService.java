package com.github.laxika.magicalvibes.service.replacement;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Destination;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.replacement.HeldMove;
import com.github.laxika.magicalvibes.model.replacement.MoveOutcome;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Cards that left their zones while more than one thing could become of them ({@link GameData#heldMoves}). Whoever
 * moves a card can't always stop there and ask, so the card waits outside every zone: before the resolving effect's
 * next step, a state-based check, a draw or anybody's priority, the players are asked in APNAP order, and once all have
 * answered the cards arrive together, each still for the cause it left with.
 */
@Service
public class HeldMoveService {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final ZoneMoveReplacementService zoneMoveReplacementService;
    private final GraveyardService graveyardService;

    public HeldMoveService(@Lazy InteractionHandlerRegistry interactionHandlerRegistry,
                           @Lazy ZoneMoveReplacementService zoneMoveReplacementService,
                           @Lazy GraveyardService graveyardService) {
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.zoneMoveReplacementService = zoneMoveReplacementService;
        this.graveyardService = graveyardService;
    }

    /**
     * Asks where the next held card goes, once no other prompt is open. Returns whether a card is held, so nothing else
     * may happen yet.
     */
    public boolean askNext(GameData gameData) {
        if (!gameData.hasHeldMoves()) {
            return false;
        }
        if (gameData.interaction.isAwaitingInput()) {
            return true;
        }
        for (UUID playerId : SubjectResolutionService.apnapOrder(gameData)) {
            for (HeldMove held : gameData.heldMoves) {
                if (held.chosen() == null && held.chooserId().equals(playerId)) {
                    ask(gameData, held);
                    return true;
                }
            }
        }
        interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.CommanderReplacementChoice(gameData.pendingCommanderZoneMoves.getFirst()));
        return true;
    }

    private void ask(GameData gameData, HeldMove held) {
        List<HeldMove> next = unansweredFrom(gameData, held);
        int alike = 0;
        while (alike + 1 < next.size() && next.get(alike + 1).outcomes().equals(held.outcomes())) {
            alike++;
        }
        zoneMoveReplacementService.ask(gameData, held.chooserId(), null, new ChoiceContext.ZoneMoveChoice(
                        new ChoiceContext.ZoneMoveChoice.Subject.OfHeldCard(held.card().getId()), held.outcomes(), alike),
                GameText.plain("Choose which replacement effect applies to " + held.card().getName() + "."));
    }

    /** {@code held} and the held cards its chooser is asked about after it. */
    private static List<HeldMove> unansweredFrom(GameData gameData, HeldMove held) {
        return gameData.heldMoves.subList(gameData.heldMoves.indexOf(held), gameData.heldMoves.size()).stream()
                .filter(other -> other.chosen() == null && other.chooserId().equals(held.chooserId()))
                .toList();
    }

    /**
     * Records what becomes of the held card {@code cardId} and of the {@code alike} cards asked about after it; the
     * last answer lets every held card arrive.
     */
    public void answer(GameData gameData, UUID cardId, MoveOutcome chosen, int alike) {
        HeldMove asked = gameData.heldMoves.stream().filter(held -> held.card().getId().equals(cardId))
                .findFirst().orElseThrow(() -> new IllegalStateException("The card is no longer held"));
        List<HeldMove> answered = unansweredFrom(gameData, asked).subList(0, alike + 1);
        gameData.heldMoves.replaceAll(held -> answered.contains(held) ? held.choosing(chosen) : held);
        if (gameData.heldMoves.stream().allMatch(held -> held.chosen() != null)) {
            arriveTogether(gameData);
        }
    }

    private void arriveTogether(GameData gameData) {
        List<HeldMove> arriving = List.copyOf(gameData.heldMoves);
        gameData.heldMoves.clear();
        Map<UUID, List<Card>> bottomed = new LinkedHashMap<>();
        gameData.rulesEvents.beginBatch();
        try {
            for (HeldMove held : arriving) {
                graveyardService.place(gameData, held.ownerId(), held.card(), held.intended(), held.chosen());
                if (held.chosen().destination().equals(Destination.libraryBottom())) {
                    bottomed.computeIfAbsent(held.ownerId(), ignored -> new ArrayList<>()).add(held.card());
                }
            }
        } finally {
            gameData.rulesEvents.endBatch();
        }
        bottomed.forEach((ownerId, cards) -> graveyardService.orderAtLibraryBottom(gameData, ownerId, cards));
    }
}
