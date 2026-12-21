package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ChosenModeHolder;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * A player picks one of a paused resolution's labelled options: a "sacrifice, discard or lose life" penalty
 * (Torment of Hailfire, Forbidden Ritual, each-player sacrifice-or-discard effects), a villainous choice, Winter's
 * Chill's payment, or whether to pay to repeat Forgotten Lore. The pick is recorded on the resolution's
 * {@link ChosenModeHolder} and logged, and the resumed resolution carries it out.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChosenModeContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final GameLogService gameLogService;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.TormentPenaltyChoice.class, ChoiceContext.ForbiddenRitualPenaltyChoice.class,
                ChoiceContext.EachPlayerSacrificeOrDiscardChoice.class, ChoiceContext.VillainousChoice.class,
                ChoiceContext.WintersChillPaymentChoice.class, ChoiceContext.ForgottenLorePaymentChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        PausedResolution paused = pausedResolution(gameData, context);
        String chosen = answer.key();
        paused.holder().recordChosenMode(chosen);
        gameLogService.append(gameData, GameLog.text(
                player.getUsername() + " chooses \"" + chosen + "\" for " + paused.sourceCardName() + "."));
        log.info("Game {} - {} chooses {} for {}", gameData.id, player.getUsername(), chosen,
                paused.sourceCardName());
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private static PausedResolution pausedResolution(GameData gameData, ChoiceContext context) {
        return switch (context) {
            case ChoiceContext.TormentPenaltyChoice choice ->
                    new PausedResolution(gameData.torment, choice.sourceCardName());
            case ChoiceContext.ForbiddenRitualPenaltyChoice choice ->
                    new PausedResolution(gameData.forbiddenRitual, choice.sourceCardName());
            case ChoiceContext.EachPlayerSacrificeOrDiscardChoice choice ->
                    new PausedResolution(gameData.eumidianWastewaker, choice.sourceCardName());
            case ChoiceContext.VillainousChoice choice ->
                    new PausedResolution(gameData.villainousChoice, choice.sourceCardName());
            case ChoiceContext.WintersChillPaymentChoice choice ->
                    new PausedResolution(gameData.wintersChill, choice.sourceCardName());
            case ChoiceContext.ForgottenLorePaymentChoice choice ->
                    new PausedResolution(gameData.forgottenLore, choice.sourceCardName());
            default -> throw new IllegalStateException("Not a chosen-mode choice: " + context);
        };
    }

    /** Where the pick is recorded, and the name of the card whose resolution is paused for it. */
    private record PausedResolution(ChosenModeHolder holder, String sourceCardName) {
    }
}
