package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PlayersAsked;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawUpToNCardsEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Asks each player {@link DrawUpToNCardsEffect} names how many cards they draw, resolving again with each answer
 * ({@link PlayersAsked}), and records the numbers as a {@link StepKind#CHOOSE_NUMBER} step; that everyone then draws
 * their number is a step of its own. A player who can't draw is asked nothing (CR 121.3).
 */
@Component
@RequiredArgsConstructor
public class DrawUpToNCardsEffectHandler implements NormalEffectHandlerBean {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final SubjectResolutionService subjectResolutionService;
    private final OptionalDrawSupport optionalDrawSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DrawUpToNCardsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var upTo = (DrawUpToNCardsEffect) effect;
        int effectIndex = entry.getResolvingEffectIndex();
        PlayersAsked asked = entry.playersAsked(effectIndex);
        asked = asked == null
                ? PlayersAsked.asking(effectIndex,
                        subjectResolutionService.players(gameData, entry, effect, upTo.player()))
                : asked.among(gameData.playerIds);
        while (asked.current() != null) {
            int most = optionalDrawSupport.mostChoosable(gameData, asked.current(), upTo.max());
            if (most > 0) {
                entry.setProgress(asked);
                GameText cardName = GameText.of(FaceDownVisibility.ref(gameData, entry));
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.XValueChoice(asked.current(), 0, most,
                        GameText.builder().text("Draw up to " + most + " card" + (most == 1 ? "" : "s") + " for ")
                                .append(cardName).text(".").build(), cardName));
                return;
            }
            asked = asked.skipped();
        }
        entry.endProgress(effectIndex);
        gameData.rerunCurrentEffectAfterInteraction = false;
        Map<UUID, Integer> numbers = new LinkedHashMap<>();
        asked.answers(PlayersAsked.Number.class).forEach(given -> numbers.put(given.playerId(), given.value()));
        entry.recordStep(StepKind.CHOOSE_NUMBER, StepOutcome.ofAmount(numbers.size(), List.copyOf(numbers.keySet()))
                .withAmountByPlayer(numbers));
        entry.insertEffectsToResolve(effectIndex + 1,
                List.of(DrawCardEffect.eachEvaluatedFor(AmountThisWay.numberYouChose(), upTo.player())));
    }
}
