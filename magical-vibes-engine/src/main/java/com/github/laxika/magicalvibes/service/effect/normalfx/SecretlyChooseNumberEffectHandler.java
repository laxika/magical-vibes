package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PlayersAsked;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SecretlyChooseNumberEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link SecretlyChooseNumberEffect}: asks the choosers one after another in APNAP order (CR 101.4), the numbers
 * kept as the entry's {@link PlayersAsked}, which no player sees. The log names them all at once after the last one.
 */
@Component
@RequiredArgsConstructor
public class SecretlyChooseNumberEffectHandler implements NormalEffectHandlerBean {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameLogService gameLogService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SecretlyChooseNumberEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var choose = (SecretlyChooseNumberEffect) effect;
        int effectIndex = entry.getResolvingEffectIndex();
        PlayersAsked asked = entry.playersAsked(effectIndex);
        asked = asked == null
                ? PlayersAsked.asking(effectIndex,
                        subjectResolutionService.players(gameData, entry, effect, choose.choosers()))
                : asked.among(gameData.playerIds);
        GameText cardName = GameText.of(FaceDownVisibility.ref(gameData, entry));
        if (asked.current() != null) {
            entry.setProgress(asked);
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.XValueChoice(asked.current(),
                    choose.minimum(), choose.maximum(), GameText.builder().text("Choose a number" + range(choose)
                            + " for ").append(cardName).text(".").build(), cardName));
            return;
        }
        entry.endProgress(effectIndex);
        gameData.rerunCurrentEffectAfterInteraction = false;
        Map<UUID, Integer> numbers = new LinkedHashMap<>();
        asked.answers(PlayersAsked.Number.class).forEach(given -> numbers.put(given.playerId(), given.value()));
        gameLogService.append(gameData, GameLog.builder().text(numbers.entrySet().stream()
                .map(number -> gameData.playerIdToName.get(number.getKey()) + " reveals " + number.getValue())
                .collect(Collectors.joining(", ")) + " for ").text(cardName).text(".").build());
        entry.recordStep(StepKind.CHOOSE_NUMBER, StepOutcome.ofAmount(numbers.size(), List.copyOf(numbers.keySet()))
                .withAmountByPlayer(numbers));
    }

    private static String range(SecretlyChooseNumberEffect choose) {
        if (choose.maximum() < Integer.MAX_VALUE) {
            return " from " + choose.minimum() + " to " + choose.maximum();
        }
        return choose.minimum() == 0 ? "" : ", " + choose.minimum() + " or more,";
    }
}
