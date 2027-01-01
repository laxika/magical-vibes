package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.DrawnThisWay;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.RecordDrawnCardsEffect;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Resolves {@link DrawCardEffect}: the players its subject names (through {@link SubjectResolutionService}) each draw
 * the amount, evaluated once (or once per player for {@link DrawCardEffect#amountPerPlayer()}, every number fixed before
 * the first draw, CR 608.2h), in APNAP order. The cards each player actually drew from the library, a replacement
 * effect's draws included, are recorded as the step's result once the draws are done ({@link RecordDrawnCardsEffect});
 * the ones no replacement changed are "that card" of the instruction ({@code Subjects.cardsThisWay(StepKind.DRAW)}, CR 121.6c).
 */
@Component
public class DrawCardEffectHandler implements NormalEffectHandlerBean {

    private final PlayerInteractionSupport playerInteractionSupport;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;

    public DrawCardEffectHandler(PlayerInteractionSupport playerInteractionSupport,
                                 GameQueryService gameQueryService,
                                 AmountEvaluationService amountEvaluationService,
                                 SubjectResolutionService subjectResolutionService) {
        this.playerInteractionSupport = playerInteractionSupport;
        this.gameQueryService = gameQueryService;
        this.amountEvaluationService = amountEvaluationService;
        this.subjectResolutionService = subjectResolutionService;
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DrawCardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (DrawCardEffect) effect;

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
            playerInteractionSupport.applyDrawCards(gameData, playerId, amounts.get(i));
        }
        // The cards are known once the draws are done: with one still waiting (an optional replacement, a dredge, a draw
        // from anywhere in the library), they are the next step's to record, before any step that reads them.
        int index = entry.getResolvingEffectIndex();
        if (index >= 0 && drawsWait(gameData)) {
            entry.insertEffectsToResolve(index + 1, List.of(new RecordDrawnCardsEffect(before)));
            return;
        }
        RecordDrawnCardsEffectHandler.record(gameData, entry, before);
    }

    private static boolean drawsWait(GameData gameData) {
        return gameData.interaction.isAwaitingInput() || gameData.hasHeldMoves()
                || !gameData.pendingMayAbilities.isEmpty() || !gameData.pendingCardDraws.isEmpty()
                || DrawService.drawReplacementResolutionPending(gameData);
    }
}
