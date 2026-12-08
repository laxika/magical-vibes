package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOptionEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link ChooseOptionEffect}: asks each chooser in turn, changing nothing while they choose, each answer
 * logged as it is made so the later choosers know it (CR 101.4); after the last one it records the
 * {@link StepKind#CHOOSE_OPTION} step, who chose which option, and the resolution goes on with the steps that read it.
 * A player who has left the game doesn't choose. A choice of a kind of counter
 * ({@link ChooseOptionEffect#counterKindOn}) offers the kinds found as it resolves: none is no choice, one is taken
 * unasked.
 */
@Component
@RequiredArgsConstructor
public class ChooseOptionEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameQueryService gameQueryService;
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
        String sourceName = FaceDownVisibility.ref(gameData, entry).renderPublic();
        List<String> options = choose.counterKindsOn() == null ? choose.options()
                : counterKinds(gameData, entry, choose);
        if (choose.counterKindsOn() != null) {
            if (options.isEmpty()) {
                return;
            }
            if (options.size() == 1) {
                // A lone kind is the one chosen.
                choosers.stream().filter(gameData.playerIds::contains).findFirst().ifPresent(chooserId ->
                        completeChoice(gameData, entry, chooserId, options.getFirst(),
                                new ChoiceContext.OptionChoice(List.of(), List.of(), List.of(), sourceName)));
                return;
            }
        }
        next(gameData, entry, new ChoiceContext.OptionChoice(choosers, List.of(), options, sourceName));
    }

    /**
     * The kinds of counter on the permanents {@link ChooseOptionEffect#counterKindsOn()} names that can be chosen, in
     * {@link CounterType} order, each named by {@link CounterType#choiceLabel()}.
     */
    private List<String> counterKinds(GameData gameData, StackEntry entry, ChooseOptionEffect choose) {
        Set<CounterType> kinds = EnumSet.noneOf(CounterType.class);
        for (Permanent permanent : subjectResolutionService.permanents(gameData, entry, choose,
                choose.counterKindsOn())) {
            if (!gameQueryService.cantBeChosen(gameData, permanent)) {
                kinds.addAll(PermanentCounterSupport.counterKindsOn(permanent));
            }
        }
        return kinds.stream().map(CounterType::choiceLabel).toList();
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
        completeChoice(gameData, entry, chooserId, option, context);
    }

    private void completeChoice(GameData gameData, StackEntry entry, UUID chooserId, String option,
                                ChoiceContext.OptionChoice context) {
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
                ChoiceOption.plain(context.options()), GameText.builder().ref(FaceDownVisibility.ref(gameData, entry))
                        .text(" — choose " + options + ".").build()));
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
