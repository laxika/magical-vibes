package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DrawnThisWay;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Resolves {@link DrawCardEffect}: the players its subject names (through {@link SubjectResolutionService}) each draw
 * the amount, evaluated once (or once per player for {@link DrawCardEffect#amountPerPlayer()}, every number fixed before
 * the first draw, CR 608.2h), in APNAP order. The cards each player actually drew from the library, a replacement
 * effect's draws included, are recorded as the step's result, once the draws are done; the ones no replacement changed
 * are "that card" of the instruction ({@code Subjects.cardsThisWay(StepKind.DRAW)}, CR 121.6c).
 */
@Component
public class DrawCardEffectHandler implements NormalEffectHandlerBean {

    private final PlayerInteractionSupport playerInteractionSupport;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;
    private final DrawService drawService;

    public DrawCardEffectHandler(PlayerInteractionSupport playerInteractionSupport,
                                 GameQueryService gameQueryService,
                                 AmountEvaluationService amountEvaluationService,
                                 SubjectResolutionService subjectResolutionService,
                                 @Lazy DrawService drawService) {
        this.playerInteractionSupport = playerInteractionSupport;
        this.gameQueryService = gameQueryService;
        this.amountEvaluationService = amountEvaluationService;
        this.subjectResolutionService = subjectResolutionService;
        this.drawService = drawService;
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DrawCardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (DrawCardEffect) effect;

        if (!entry.getDrawsAwaitingAnswer().isEmpty()) {
            // Run again after the answer its draws waited for: they are done now (or wait for another answer).
            recordWhenDrawn(gameData, entry, entry.getDrawsAwaitingAnswer(), true);
            return;
        }
        // Only a step of the resolution itself is run again; one a wrapper or a nested resolution dispatches is not.
        boolean resolvesAsStep = gameData.stepDepartureEffect == effect;

        // Source-relative amounts use the live source permanent when it is still on the
        // battlefield, else the last-known snapshot (e.g. sacrificed as an activation cost).
        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        AmountContext context = AmountContext.forStackEntry(entry, source);
        int amount = amountEvaluationService.evaluate(gameData, e.amount(), context);

        if (e.rememberAmount()) entry.setEventValue(amount);

        List<UUID> players = subjectResolutionService.players(gameData, entry, effect, e.player()).stream()
                .filter(gameData.playerIds::contains)
                .toList();
        // Every player's own number is worked out before anyone draws (CR 608.2h): an earlier player's draw, doubled
        // by a replacement, never changes a later player's count.
        List<Integer> amounts = players.stream()
                .map(playerId -> e.amountPerPlayer()
                        ? amountEvaluationService.evaluate(gameData, e.amount(), context.withControllerId(playerId))
                        : amount)
                .toList();

        List<DrawnThisWay> before = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            UUID playerId = players.get(i);
            before.add(DrawnThisWay.before(gameData, playerId));
            draw(gameData, entry, playerId, amounts.get(i));
        }
        recordWhenDrawn(gameData, entry, before, resolvesAsStep);
    }

    /** {@code playerId} draws {@code amount} cards. */
    private void draw(GameData gameData, StackEntry entry, UUID playerId, int amount) {
        if (entry.isCyclingAbility() && playerId.equals(entry.getControllerId())) {
            for (int i = 0; i < amount; i++) {
                drawService.resolveCyclingDrawCard(gameData, playerId, entry.getCard());
                if (gameData.interaction.isAwaitingInput() || !gameData.pendingMayAbilities.isEmpty()) {
                    break;
                }
            }
        } else {
            playerInteractionSupport.applyDrawCards(gameData, playerId, amount);
        }
    }

    /**
     * Records the cards the instruction drew as its DRAW step once its draws are done. While they wait for an answer
     * (an optional replacement, a dredge, a draw from anywhere in the library), the instruction is run again after it
     * ({@link GameData#rerunCurrentEffectAfterInteraction}) and records them then, so the step a later instruction reads
     * ("reveal it", "that card's mana value") has the card drawn after the answer. A replacement's payload that waits is
     * a resolution of its own, after which this one goes on with its next instruction: the step has the cards drawn
     * so far, the waiting draw being a replaced one. So does an instruction a wrapper or a nested resolution runs,
     * which is not run again.
     */
    private void recordWhenDrawn(GameData gameData, StackEntry entry, List<DrawnThisWay> before,
                                 boolean resolvesAsStep) {
        boolean waiting = gameData.interaction.isAwaitingInput() || !gameData.pendingMayAbilities.isEmpty();
        if (resolvesAsStep && waiting && !DrawService.drawReplacementResolutionPending(gameData)) {
            entry.setDrawsAwaitingAnswer(List.copyOf(before));
            gameData.rerunCurrentEffectAfterInteraction = true;
            return;
        }
        if (!entry.getDrawsAwaitingAnswer().isEmpty()) {
            entry.setDrawsAwaitingAnswer(List.of());
            gameData.rerunCurrentEffectAfterInteraction = false;
        }

        // A replacement's modified event occurs instead of the draw (CR 614.6): the cards it draws are drawn by this
        // instruction too (The Royal Scions' and Ancient Excavation's rulings), but only a card whose draw no
        // replacement changed is "that card" of it (GameData.unreplacedDrawnCards, keyed to the event this instruction
        // is part of; CR 121.6c), named by cardsThisWay(DRAW) while it is in that hand.
        List<UUID> drawnCardIds = new ArrayList<>();
        List<UUID> drawingPlayerIds = new ArrayList<>();
        List<MovedCard> thatCards = new ArrayList<>();
        for (DrawnThisWay snapshot : before) {
            List<Card> drawn = snapshot.cards(gameData);
            for (Card card : drawn) {
                entry.recordCardDrawnThisResolution(card.getId());
                drawnCardIds.add(card.getId());
                if (entry.getDrawReplacementsApplied().equals(gameData.unreplacedDrawnCards.get(card.getId()))) {
                    thatCards.add(gameData.boundToStay(
                            new MovedCard(card.getId(), card.getId(), Zone.HAND, snapshot.playerId())));
                }
            }
            if (!drawn.isEmpty() && !drawingPlayerIds.contains(snapshot.playerId())) {
                drawingPlayerIds.add(snapshot.playerId());
            }
        }
        entry.recordStep(StepKind.DRAW, StepOutcome.ofObjects(drawnCardIds, drawingPlayerIds, thatCards));
    }
}
