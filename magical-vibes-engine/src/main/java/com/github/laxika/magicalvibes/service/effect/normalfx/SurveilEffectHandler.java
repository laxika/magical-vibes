package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.AdditionalSurveilCardsEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Surveil N (CR 701.25a): the controller looks at the top N cards of their library and puts any number of them into
 * their graveyard and the rest back on top in any order.
 *
 * <p>A {@link StepKind#PUT_INTO_LIBRARY} step: it records nothing as it begins, and the cards kept on top of the library
 * as the choice is answered ({@code ScryInteractionHandler} for surveil 2 or more, the "put it into your graveyard?"
 * answer for surveil 1), so "for each card you put on top of your library" after it is
 * {@code AmountThisWay(PUT_INTO_LIBRARY)} (Starving Revenant). It is a {@link StepKind#PUT_INTO_GRAVEYARD} step too: the
 * cards put into the graveyard, recorded as the same choice is answered, so "if you put a card … into your graveyard
 * this way, put that card into your hand" is {@code cardsThisWay(PUT_INTO_GRAVEYARD, filter)} (Enlightened Confidant).
 * The step pauses only at its end, with its result recorded
 * by then; surveil 0 and an empty library record nothing kept.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SurveilEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final AmountEvaluationService amountEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SurveilEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        SurveilEffect e = (SurveilEffect) effect;
        entry.recordStep(StepKind.PUT_INTO_LIBRARY, StepOutcome.NONE);
        entry.recordStep(StepKind.PUT_INTO_GRAVEYARD, StepOutcome.NONE);
        int count = Math.max(0, amountEvaluationService.evaluate(
                gameData, e.count(), AmountContext.forStackEntry(entry, null)));

        if (e.applyAdditionalChoices()) {
            List<Integer> additionalCounts = additionalSurveilCounts(gameData, entry.getControllerId());
            List<Card> deck = gameData.playerDecks.get(entry.getControllerId());
            if (count > 0 && !additionalCounts.isEmpty() && deck != null && deck.size() > count) {
                // The resolving step, not this effect's position: a wrapper (an intervening "if", a may) holds the
                // step's place in the list while its inner surveil resolves.
                entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(
                        buildAdditionalSurveilChoices(additionalCounts, 0, count)));
                return;
            }
        }

        resolveSurveil(gameData, entry, e, count);
    }

    private void resolveSurveil(GameData gameData, StackEntry entry, SurveilEffect effect, int count) {

        UUID controllerId = entry.getControllerId();
        List<Card> deck = gameData.playerDecks.get(controllerId);
        String playerName = gameData.playerIdToName.get(controllerId);
        GameText sourceName = GameText.of(FaceDownVisibility.ref(gameData, entry));

        // Surveil 0 (or fewer): no surveil event occurs.
        if (count <= 0) {
            return;
        }

        if (deck.isEmpty()) {
            gameLogService.append(gameData, GameLog.builder().text(playerName + "'s library is empty (")
                    .text(sourceName).text(" surveil).").build());
            gameData.surveilled(controllerId);
            return;
        }

        // Surveil 2+ uses the top-of-library / graveyard split interaction (shared with scry).
        // Surveil 1 stays a single "put the top card into your graveyard?" may-ability.
        if (count > 1) {
            int cardsToSurveil = Math.min(count, deck.size());
            List<Card> topCards = new ArrayList<>(deck.subList(0, cardsToSurveil));
            deck.subList(0, cardsToSurveil).clear();

            gameLogService.append(gameData, GameLog.builder().text(playerName + " surveils " + cardsToSurveil + " (")
                    .text(sourceName).text(").").build());
            log.info("Game {} - {} surveils {} ({})", gameData.id, playerName, cardsToSurveil, sourceName);

            interactionHandlerRegistry.begin(gameData,
                    new PendingInteraction.Scry(controllerId, topCards, true));
            return;
        }

        Card topCard = deck.getFirst();

        gameLogService.append(gameData, GameLog.builder().text(playerName + " surveils 1 (").text(sourceName)
                .text(").").build());
        log.info("Game {} - {} surveils 1, top card: {} ({})", gameData.id, playerName, topCard.getName(), sourceName);

        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                entry.getCard(),
                controllerId,
                List.of(effect),
                GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, entry))
                        .text(" — Put ")
                        .ref(FaceDownVisibility.ref(gameData, topCard))
                        .text(" into your graveyard?")
                        .build(),
                null,
                null,
                entry.getSourcePermanentId()
        ));
    }

    /**
     * The "look at an additional N cards each time you surveil" abilities of the surveilling player's permanents
     * (Enhanced Surveillance); none of a permanent that lost its abilities or is face down (CR 613.1f, 708.2a).
     */
    private List<Integer> additionalSurveilCounts(GameData gameData, UUID controllerId) {
        List<Integer> counts = new ArrayList<>();
        for (var active : gameQueryService.staticAbilitiesInForce()
                .controlledBy(gameData, controllerId, AdditionalSurveilCardsEffect.class)) {
            if (active.effect().amount() > 0) {
                counts.add(active.effect().amount());
            }
        }
        return counts;
    }

    private CardEffect buildAdditionalSurveilChoices(List<Integer> additionalCounts, int index, int count) {
        if (index >= additionalCounts.size()) {
            return new SurveilEffect(count, false);
        }

        int additionalCount = additionalCounts.get(index);
        String cardText = additionalCount == 1 ? "card" : "cards";
        return new MayEffect(
                buildAdditionalSurveilChoices(additionalCounts, index + 1, count + additionalCount),
                "Look at " + additionalCount + " additional " + cardText + " with Enhanced Surveillance?",
                buildAdditionalSurveilChoices(additionalCounts, index + 1, count)
        );
    }
}
