package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.DiscardToTopOfLibraryInsteadEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.GrantProtectionFromColorUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.PreventAllDamageToTargetFromChosenColorEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromCardTypesEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromMulticoloredEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.BecomeColorsEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A resolving spell or ability asks for a color and then acts on it: protection from the color (or from artifacts or
 * colorless, where offered) for its targets and players, prevention of the damage a source of that color would deal
 * to its target, a revealed hand's cards of that color discarded, life gained for each permanent of that color, or
 * permanents that become the chosen color or colors (picked one at a time with "DONE" when more than one may be).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChosenColorEffectContinuation implements ListChoiceContinuation<ChoiceContext> {

    private static final String DONE = "DONE";

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final CardRevealService cardRevealService;
    private final GraveyardService graveyardService;
    private final LifeSupport lifeSupport;
    private final BecomeColorsEffectHandler becomeColorsEffectHandler;
    private final PlayerInputService playerInputService;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.ProtectionColorChoice.class,
                ChoiceContext.PreventDamageToTargetFromChosenColorChoice.class,
                ChoiceContext.DiscardChosenColorChoice.class,
                ChoiceContext.GainLifePerPermanentOfChosenColorChoice.class,
                ChoiceContext.BecomeChosenColorsChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        String chosenValue = answer.key();
        switch (context) {
            case ChoiceContext.ProtectionColorChoice ctx -> {
                boolean artifactsChosen = "ARTIFACT".equals(chosenValue);
                boolean colorlessChosen = "COLORLESS".equals(chosenValue);
                if (artifactsChosen && !ctx.includeArtifacts()) {
                    throw new IllegalArgumentException("Artifacts are not an option for this protection choice");
                }
                if (colorlessChosen && !ctx.includeColorless()) {
                    throw new IllegalArgumentException("Colorless is not an option for this protection choice");
                }
                if (!artifactsChosen && !colorlessChosen) {
                    CardColor.valueOf(chosenValue);
                }
            }
            case ChoiceContext.BecomeChosenColorsChoice ctx -> {
                CardColor chosenColor = DONE.equals(chosenValue) && !ctx.oneColor()
                        ? null : CardColor.valueOf(chosenValue);
                if (chosenColor == null && ctx.chosen().isEmpty()) {
                    throw new IllegalArgumentException("At least one color must be chosen");
                }
            }
            default -> CardColor.valueOf(chosenValue);
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        String chosenValue = answer.key();
        return switch (context) {
            case ChoiceContext.ProtectionColorChoice ctx -> protection(gameData, chosenValue, ctx);
            case ChoiceContext.PreventDamageToTargetFromChosenColorChoice ctx -> {
                var prevention = new PreventAllDamageToTargetFromChosenColorEffect(false,
                        CardColor.valueOf(chosenValue));
                gameData.addFloatingEffect(gameData.playerIds.contains(ctx.targetId())
                        ? FloatingContinuousEffect.onPlayer("", null, null, prevention, ctx.targetId(),
                                Duration.UNTIL_END_OF_TURN)
                        : FloatingContinuousEffect.onPermanent("", null, null, prevention, ctx.targetId(),
                                Duration.UNTIL_END_OF_TURN));
                yield Epilogue.MAY_THEN_AUTO_PASS;
            }
            case ChoiceContext.DiscardChosenColorChoice ctx ->
                    discardChosenColor(gameData, CardColor.valueOf(chosenValue), ctx);
            case ChoiceContext.GainLifePerPermanentOfChosenColorChoice ctx ->
                    gainLifePerPermanent(gameData, CardColor.valueOf(chosenValue), ctx);
            case ChoiceContext.BecomeChosenColorsChoice ctx -> becomeChosenColors(gameData, player, chosenValue, ctx);
            default -> throw new IllegalStateException("Not a chosen color effect: " + context);
        };
    }

    private Epilogue protection(GameData gameData, String chosenValue, ChoiceContext.ProtectionColorChoice ctx) {
        boolean artifactsChosen = "ARTIFACT".equals(chosenValue);
        boolean colorlessChosen = "COLORLESS".equals(chosenValue);
        CardColor chosenColor = artifactsChosen || colorlessChosen ? null : CardColor.valueOf(chosenValue);

        for (UUID playerId : ctx.playerIds()) {
            String colorName = chosenColor.name().toLowerCase();
            gameData.addFloatingEffect(FloatingContinuousEffect.onPlayer(null, null, null,
                    new GrantProtectionFromColorUntilEndOfTurnEffect(chosenColor), playerId,
                    Duration.UNTIL_END_OF_TURN));
            String playerName = gameData.playerIdToName.get(playerId);
            gameLogService.append(gameData, GameLog.text(playerName + " gains protection from " + colorName
                    + " until end of turn."));
            log.info("Game {} - {} gains protection from {} until end of turn", gameData.id, playerName, colorName);
        }
        for (UUID targetId : ctx.targetIds()) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null) {
                continue;
            }
            if (artifactsChosen) {
                gameData.addEffectOnPermanent(null, null, null,
                        new GrantEffectEffect(new ProtectionFromCardTypesEffect(Set.of(CardType.ARTIFACT)),
                                Subjects.target()),
                        target.getId(), Duration.UNTIL_END_OF_TURN);
                gameLogService.append(gameData, GameLog.cardThen(target.getCard(),
                        " gains protection from artifacts until end of turn."));
                log.info("Game {} - {} gains protection from artifacts until end of turn", gameData.id,
                        target.getCard().getName());
            } else if (colorlessChosen) {
                gameData.addEffectOnPermanent(null, null, null,
                        new GrantEffectEffect(ProtectionFromMulticoloredEffect.colorless(), Subjects.target()),
                        target.getId(), Duration.UNTIL_END_OF_TURN);
                gameLogService.append(gameData, GameLog.cardThen(target.getCard(),
                        " gains protection from colorless until end of turn."));
                log.info("Game {} - {} gains protection from colorless until end of turn",
                        gameData.id, target.getCard().getName());
            } else {
                gameData.addEffectOnPermanent(null, null, null,
                        new ProtectionFromColorsEffect(Set.of(chosenColor), Subjects.target()),
                        target.getId(), Duration.UNTIL_END_OF_TURN);
                String colorName = chosenColor.name().toLowerCase();
                gameLogService.append(gameData, GameLog.cardThen(target.getCard(), " gains protection from "
                        + colorName + " until end of turn."));
                log.info("Game {} - {} gains protection from {} until end of turn", gameData.id,
                        target.getCard().getName(), colorName);
            }
        }

        // State-based actions are not checked mid-resolution (CR 704.3); any attached aura or equipment made illegal
        // by the new protection is handled once the resolving spell finishes.
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue discardChosenColor(GameData gameData, CardColor color, ChoiceContext.DiscardChosenColorChoice ctx) {
        UUID controllerId = ctx.controllerId();
        UUID targetPlayerId = ctx.targetPlayerId();
        String controllerName = gameData.playerIdToName.get(controllerId);
        String targetName = gameData.playerIdToName.get(targetPlayerId);
        String colorLabel = color.name().toLowerCase();

        List<Card> hand = gameData.playerHands.get(targetPlayerId);
        if (hand == null || hand.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(controllerName + " chooses " + colorLabel
                    + ". " + targetName + " reveals an empty hand."));
        } else {
            gameLogService.append(gameData, GameLog.builder()
                    .text(controllerName + " chooses " + colorLabel + ". " + targetName + " reveals their hand: ")
                    .cards(hand)
                    .text(".")
                    .build());
        }

        cardRevealService.revealToAllPlayers(gameData, targetPlayerId, GameEventFact.RevealZone.HAND,
                hand == null ? List.of() : hand);

        List<Card> toDiscard = hand == null ? List.of()
                : new ArrayList<>(hand.stream()
                .filter(c -> gameQueryService.getEffectiveCardColors(gameData, c).contains(color))
                .toList());
        boolean nothingMatched = toDiscard.isEmpty();
        if (!toDiscard.isEmpty()) {
            gameData.discardCausedByOpponent = !targetPlayerId.equals(controllerId);
            Card replacementSource = graveyardService.findDiscardToLibraryReplacementSource(gameData, targetPlayerId);
            if (replacementSource != null) {
                for (Card card : List.copyOf(toDiscard)) {
                    if (card.isToken()) {
                        continue;
                    }
                    toDiscard.remove(card);
                    gameData.pendingMayAbilities.add(new PendingMayAbility(
                            replacementSource, targetPlayerId,
                            List.of(new DiscardToTopOfLibraryInsteadEffect()),
                            GameText.builder()
                                    .text("Put ")
                                    .ref(FaceDownVisibility.ref(gameData, card))
                                    .text(" on top of your library instead of into your graveyard?")
                                    .build(),
                            card.getId(), null, null, 0, 0, null, null, null, null, null, null, 1));
                }
            }
        }
        if (!toDiscard.isEmpty()) {
            hand.removeAll(toDiscard);
            gameData.beginDiscardEvent(targetPlayerId);
            for (Card card : toDiscard) {
                graveyardService.discardCard(gameData, targetPlayerId, card);
                gameData.discarded(targetPlayerId, card);
            }
            gameData.finishDiscardEvent();
            gameLogService.append(gameData, GameLog.text(targetName + " discards " + toDiscard.size()
                    + " " + colorLabel + " card" + (toDiscard.size() != 1 ? "s" : "") + "."));
            log.info("Game {} - {} discards {} {} card(s) to Persecute-style effect",
                    gameData.id, targetName, toDiscard.size(), colorLabel);
        } else if (nothingMatched) {
            gameLogService.append(gameData, GameLog.text(targetName + " has no " + colorLabel
                    + " cards to discard."));
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    /** Treva, the Renewer: count every permanent of the chosen color on every battlefield. */
    private Epilogue gainLifePerPermanent(GameData gameData, CardColor color,
                                          ChoiceContext.GainLifePerPermanentOfChosenColorChoice ctx) {
        int[] matches = {0};
        gameData.forEachPermanent((playerId, permanent) -> {
            if (gameQueryService.getEffectiveColors(gameData, permanent).contains(color)) {
                matches[0]++;
            }
        });

        lifeSupport.applyGainLife(gameData, ctx.controllerId(), matches[0], null,
                ctx.sourceCard(), ctx.sourceEntryType());
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    /**
     * Accumulates the controller's color picks for a {@code BecomeColorsEffect}. A one-color choice ends at the first
     * pick; otherwise each color adds to the running set and re-prompts (with a "DONE" option), and "DONE", a repeated
     * color, or all five colors finalizes the choice. The permanents then become those colors.
     */
    private Epilogue becomeChosenColors(GameData gameData, Player player, String chosenValue,
                                        ChoiceContext.BecomeChosenColorsChoice ctx) {
        CardColor chosenColor = DONE.equals(chosenValue) && !ctx.oneColor() ? null : CardColor.valueOf(chosenValue);
        List<CardColor> chosen = new ArrayList<>(ctx.chosen());
        // A repeated color (e.g. a naive AI re-picking the same color) ends the choice rather than looping forever;
        // otherwise add it and, if more may be chosen, re-prompt.
        if (chosenColor != null && !chosen.contains(chosenColor)) {
            chosen.add(chosenColor);
            if (!ctx.oneColor() && chosen.size() < CardColor.values().length) {
                playerInputService.beginBecomeChosenColorsChoice(gameData, player.getId(),
                        ctx.targetIds(), ctx.sourceCardName(), chosen, ctx.duration(), false);
                return Epilogue.PUBLISH_STATE;
            }
        }

        becomeColorsEffectHandler.apply(gameData, ctx.targetIds(), ctx.sourceCardName(),
                player.getId(), new LinkedHashSet<>(chosen), ctx.duration());
        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
