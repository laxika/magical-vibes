package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOptionEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link ChooseOptionEffect}: asks each chooser in turn, changing nothing while they choose, each answer
 * logged as it is made so the later choosers know it (CR 101.4); after the last one it records the
 * {@link StepKind#CHOOSE_OPTION} step, who chose which option, and the resolution goes on with the steps that read it.
 * A player who has left the game doesn't choose.
 */
@Component
@RequiredArgsConstructor
public class ChooseOptionEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseOptionEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var choose = (ChooseOptionEffect) effect;
        entry.recordStep(StepKind.CHOOSE_OPTION, StepOutcome.NONE);
        List<UUID> choosers = chooserOrder(gameData, entry.getControllerId(), choose,
                subjectResolutionService.players(gameData, entry, effect, choose.choosers()));
        next(gameData, entry, new ChoiceContext.OptionChoice(choosers, List.of(), choose.options(),
                FaceDownVisibility.sourceName(gameData, entry)));
    }

    /** The answer of {@code chooserId}, the player the prompt asked: one more choice, then the next chooser or the end. */
    public void completeChoice(GameData gameData, UUID chooserId, String option, ChoiceContext.OptionChoice context) {
        if (!context.options().contains(option)) {
            throw new IllegalArgumentException("Invalid choice for " + context.sourceName() + ": " + option);
        }
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        if (entry == null) {
            throw new IllegalStateException(context.sourceName() + "'s choice is not resumable");
        }
        List<StepOutcome.Choice> choices = new ArrayList<>(context.choices());
        choices.add(StepOutcome.Choice.ofOption(chooserId, option));
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(chooserId) + " chooses "
                + option.toLowerCase() + " (" + context.sourceName() + ")."));
        next(gameData, entry, new ChoiceContext.OptionChoice(context.remainingChooserIds(), choices,
                context.options(), context.sourceName()));
    }

    private void next(GameData gameData, StackEntry entry, ChoiceContext.OptionChoice context) {
        List<UUID> remaining = new ArrayList<>(context.remainingChooserIds());
        remaining.removeIf(playerId -> !gameData.playerIds.contains(playerId));
        if (remaining.isEmpty()) {
            entry.recordStep(StepKind.CHOOSE_OPTION, StepOutcome.ofOptionChoices(context.choices()));
            return;
        }
        UUID chooserId = remaining.removeFirst();
        String options = context.options().stream().map(String::toLowerCase).collect(Collectors.joining(" or "));
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                chooserId, null, null,
                new ChoiceContext.OptionChoice(remaining, context.choices(), context.options(), context.sourceName()),
                context.options(), context.sourceName() + " — choose " + options + "."));
    }

    /**
     * The players {@code players} names (APNAP order, CR 101.4) in the order the choice asks them: as named, or in turn
     * order starting with the controller ({@link ChooseOptionEffect#startingWithYou()}).
     */
    private static List<UUID> chooserOrder(GameData gameData, UUID controllerId, ChooseOptionEffect choose,
                                           List<UUID> players) {
        List<UUID> turnOrder = gameData.orderedPlayerIds;
        int start = turnOrder.indexOf(controllerId);
        if (choose.first() != ChoosePermanentsEffect.FirstChooser.YOU || start < 0) {
            return players;
        }
        List<UUID> ordered = new ArrayList<>();
        for (int i = 0; i < turnOrder.size(); i++) {
            UUID playerId = turnOrder.get((start + i) % turnOrder.size());
            if (players.contains(playerId)) {
                ordered.add(playerId);
            }
        }
        return ordered;
    }
}
