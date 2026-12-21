package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseIndependentModesOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseModeOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneForTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.ETBTokenTargetService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.EffectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.trigger.TriggerTargetCollector;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * The mode of a "choose one" chosen as a spell or ability resolves, or as a permanent enters. Three shapes share the
 * context:
 * <ul>
 *   <li><b>one mode as it resolves:</b> the mode's effects are spliced into the paused resolution where the
 *       {@link ChooseOneEffect} sat, and a mode that targets asks for its target;</li>
 *   <li><b>several modes as it resolves</b> ("choose two", "choose one or more"): each pick asks for the next until the
 *       count is reached or "Done" ends it, then the modes' effects are spliced in together;</li>
 *   <li><b>as it enters</b> ({@link ChoiceContext.ChooseModeChoice#asEnters()}): the chosen modes are recorded on the
 *       permanent, one player at a time when each player chooses, then its enter abilities run.</li>
 * </ul>
 * A mode the prompt greys out is refused by the registry ({@link ChoiceContext#disabledOptionsAreIllegal()}).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChooseModeChoiceContinuation implements ListChoiceContinuation<ChoiceContext.ChooseModeChoice> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final TriggerTargetCollector triggerTargetCollector;
    private final ETBTokenTargetService etbTokenTargetService;
    private final EffectResolutionService effectResolutionService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final StateBasedActionService stateBasedActionService;

    @Override
    public Set<Class<? extends ChoiceContext.ChooseModeChoice>> contextTypes() {
        return Set.of(ChoiceContext.ChooseModeChoice.class);
    }

    /** Refuses "Done" before the required count and a mode already chosen for the same choice (CR 700.2d). */
    @Override
    public void validate(GameData gameData, Player player, ChoiceContext.ChooseModeChoice ctx, ListAnswer answer) {
        String chosenLabel = answer.key();
        if (!ctx.asEnters() && choosesSeveralModes(ctx)
                && ChooseOneEffect.FINISH_MODE_SELECTION.equals(chosenLabel)) {
            if (!ctx.effect().variableModeCount()
                    || ctx.chosenLabels().size() < ctx.effect().choicesRequired()) {
                throw new IllegalArgumentException("Invalid mode: " + chosenLabel);
            }
            return;
        }
        ChooseOneEffect.ChooseOneOption chosen = optionLabelled(ctx, chosenLabel);
        if ((ctx.asEnters() || choosesSeveralModes(ctx)) && ctx.chosenLabels().contains(chosen.label())) {
            throw new IllegalArgumentException("Mode already chosen: " + chosen.label());
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.ChooseModeChoice ctx, ListAnswer answer) {
        if (ctx.asEnters()) {
            return applyAsEntersMode(gameData, player, optionLabelled(ctx, answer.key()), ctx);
        }
        if (choosesSeveralModes(ctx)) {
            return applyMultipleModes(gameData, player, answer.key(), ctx);
        }
        return applySingleMode(gameData, player, answer.key(), ctx);
    }

    private static boolean choosesSeveralModes(ChoiceContext.ChooseModeChoice ctx) {
        return ctx.effect().choicesRequired() > 1 || ctx.effect().variableModeCount();
    }

    private static ChooseOneEffect.ChooseOneOption optionLabelled(ChoiceContext.ChooseModeChoice ctx, String label) {
        return ctx.effect().options().stream()
                .filter(o -> o.label().equals(label))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid mode: " + label));
    }

    /**
     * A modal ("choose one") ability's mode pick, made as the ability resolves. The chosen mode's effects are spliced
     * into the ability's paused resolution (right where the {@link ChooseOneEffect} sat) and resolved in order via the
     * shared pause/resume machinery — so gain-life / lose-life resolve immediately and a surveil mode still queues its
     * "may" prompt. Used by non-targeting modal upkeep triggers such as Etherwrought Page. Ends with nothing when the
     * mode's target is asked, else as the default does.
     */
    private Epilogue applySingleMode(GameData gameData, Player player, String chosenLabel,
            ChoiceContext.ChooseModeChoice ctx) {
        ChooseOneEffect.ChooseOneOption chosen = optionLabelled(ctx, chosenLabel);

        // Splice the chosen mode's effects into the paused resolution at the ChooseOneEffect's slot
        // so they resolve in card-text order through the same effect loop.
        if (gameData.pendingEffectResolutionEntry != null) {
            gameData.pendingEffectResolutionEntry.insertEffectsToResolve(
                    gameData.pendingEffectResolutionIndex, chosen.effects());
        }

        if (!ctx.secret()) {
            // The mode as its own text, never the string the chooser was shown: a face-down permanent it names is
            // named only to who may look at it (CR 708.5).
            gameLogService.append(gameData, GameLog.builder()
                    .text(player.getUsername() + " chooses \"").text(ctx.shownLabel(chosenLabel)).text("\" for ")
                    .card(ctx.sourceCard()).text(".").build());
        }
        log.info("Game {} - {} chooses mode \"{}\" for {}", gameData.id, player.getUsername(),
                ctx.shownLabel(chosenLabel).renderPublic(), ctx.sourceCard().getName());

        if (beginResolvingModalTargetChoice(gameData, ctx, chosen.effects(), chosen.targetFilter())) {
            return Epilogue.NONE;
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    /**
     * Asks for the target of the chosen modes when the paused resolution carries none yet, returning whether it did.
     */
    private boolean beginResolvingModalTargetChoice(GameData gameData, ChoiceContext.ChooseModeChoice ctx,
                                                    List<CardEffect> effects, TargetFilter targetFilter) {
        StackEntry pendingEntry = gameData.pendingEffectResolutionEntry;
        // Shared-target modes reuse the target chosen when the spell or ability was put on
        // the stack. Choosing zero targets for an optional group remains final.
        boolean sharedTargetMode = Stream.concat(
                        Stream.concat(ctx.sourceCard().getCastingCostsAndSpellEffects().stream(),
                                ctx.sourceCard().getStaticEffects().stream()),
                        ctx.sourceCard().getTriggeredEffects().stream())
                .anyMatch(effect -> effect instanceof ChooseOneForTargetPermanentEffect modal
                        && modal.options().equals(ctx.effect().options()));
        if (sharedTargetMode) {
            return false;
        }
        // A modal's "that player" effects reuse the player the entry already carries (a combat damage trigger's
        // damaged player); choosing a mode with no permanent target and no player target the card declares does not
        // choose a different player.
        if (pendingEntry != null && pendingEntry.getTargetId() != null
                && gameData.playerIds.contains(pendingEntry.getTargetId())
                && effects.stream().noneMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT)
                        || ctx.sourceCard().hasEffectTargetIndex(effect))) {
            return false;
        }
        boolean combatContextPlayerTarget = pendingEntry != null
                && pendingEntry.isNonTargeting()
                && pendingEntry.getTargetId() != null
                && gameData.playerIds.contains(pendingEntry.getTargetId())
                && effects.stream().anyMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT))
                && effects.stream().noneMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PLAYER));
        boolean nonTargetingCombatEntry = pendingEntry != null && pendingEntry.isNonTargeting()
                && pendingEntry.getTargetId() != null
                && gameData.playerIds.contains(pendingEntry.getTargetId());
        if (pendingEntry == null
                || (pendingEntry.getTargetId() != null && !nonTargetingCombatEntry)
                || !pendingEntry.getTargetIds().isEmpty()
                || targetsAnnouncedOnActivation(pendingEntry, ctx)) {
            return false;
        }

        boolean needsTarget = effects.stream().anyMatch(effect ->
                effect.targetSpec().admits(TargetPredicate.Kind.PLAYER)
                        || effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT));
        if (!needsTarget) {
            return false;
        }

        Permanent source = ctx.sourcePermanentId() == null
                ? null
                : gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        UUID defendingPlayerId = combatContextPlayerTarget ? pendingEntry.getTargetId() : null;
        TriggerTargetCollector.Result result = triggerTargetCollector.collect(
                gameData, effects, targetFilter, ctx.controllerId(), ctx.sourceCard(),
                TriggerTargetCollector.Options.ATTACK, source, defendingPlayerId);
        if (result.validTargets().isEmpty()) {
            return false;
        }

        List<UUID> validPlayers = result.validTargets().stream()
                .filter(gameData.playerIds::contains)
                .toList();
        List<UUID> validPermanents = result.validTargets().stream()
                .filter(id -> !gameData.playerIds.contains(id))
                .toList();
        String targetDescription = result.canTargetPlayers() && result.canTargetPermanents()
                ? "any target"
                : result.canTargetPlayers() ? "target player" : "target permanent";

        gameData.interaction.setPermanentChoiceContext(
                new PermanentChoiceContext.ResolvingModalTarget(ctx.sourceCard(), ctx.controllerId()));
        playerInputService.beginAnyTargetChoice(gameData, ctx.controllerId(), validPermanents, validPlayers,
                ctx.sourceCard().getName() + "'s ability - Choose " + targetDescription + ".");
        return true;
    }

    /**
     * Whether {@code entry} is an activated ability whose targets were announced as it was activated (CR 602.2b applies
     * CR 601.2c): the ability holding {@code ctx}'s modal effect declares targets of its own. Choosing its mode as it
     * resolves never asks for a target then, so an "up to one target" ability activated with no target resolves with
     * none.
     */
    private static boolean targetsAnnouncedOnActivation(StackEntry entry, ChoiceContext.ChooseModeChoice ctx) {
        return entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                && ctx.sourceCard().getActivatedAbilities().stream()
                .anyMatch(ability -> ability.getEffects().contains(ctx.effect())
                        && (ability.getTargetFilter() != null || !ability.getMultiTargetFilters().isEmpty()
                        || ability.getMaxTargets() > 0));
    }

    /**
     * One pick of a "choose two" or "choose one or more" as it resolves. Ends with nothing while the next mode or a
     * target is asked; once targets chosen as a target group let the paused resolution go on, it is resumed here and
     * ends with state-based actions; else the answer ends as the default does.
     */
    private Epilogue applyMultipleModes(GameData gameData, Player player, String chosenLabel,
            ChoiceContext.ChooseModeChoice ctx) {
        List<String> chosenLabels = new ArrayList<>(ctx.chosenLabels());
        if (!ChooseOneEffect.FINISH_MODE_SELECTION.equals(chosenLabel)) {
            chosenLabels.add(optionLabelled(ctx, chosenLabel).label());
        }
        if (chosenLabels.size() < ctx.effect().choicesRequired()) {
            playerInputService.beginChooseModeChoice(gameData, ctx.controllerId(), ctx.sourceCard(), ctx.effect(),
                    ctx.sourcePermanentId(), chosenLabels);
            return Epilogue.NONE;
        }
        if (ctx.effect().variableModeCount() && chosenLabels.size() < ctx.effect().choicesMax()
                && !ChooseOneEffect.FINISH_MODE_SELECTION.equals(chosenLabel)) {
            playerInputService.beginChooseModeChoice(gameData, ctx.controllerId(), ctx.sourceCard(), ctx.effect(),
                    ctx.sourcePermanentId(), chosenLabels);
            return Epilogue.NONE;
        }

        List<CardEffect> selectedEffects = ctx.effect().options().stream()
                .filter(option -> chosenLabels.contains(option.label()))
                .flatMap(option -> option.effects().stream())
                .toList();
        if (gameData.pendingEffectResolutionEntry != null) {
            gameData.pendingEffectResolutionEntry.insertEffectsToResolve(
                    gameData.pendingEffectResolutionIndex, selectedEffects);
        }

        gameLogService.append(gameData, GameLog.textCardText(
                player.getUsername() + " chooses " + chosenLabels + " for ", ctx.sourceCard(), "."));
        log.info("Game {} - {} chooses modes {} for {}", gameData.id, player.getUsername(), chosenLabels,
                ctx.sourceCard().getName());

        boolean hasTargets = selectedEffects.stream().anyMatch(effect ->
                effect.targetSpec().admits(TargetPredicate.Kind.PLAYER)
                        || effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT));
        if (hasTargets && ctx.sourceCard().getTargetGroups().isEmpty()) {
            TargetFilter targetFilter = ctx.effect().options().stream()
                    .filter(option -> chosenLabels.contains(option.label()))
                    .map(ChooseOneEffect.ChooseOneOption::targetFilter)
                    .filter(Objects::nonNull)
                    .findFirst().orElse(null);
            if (beginResolvingModalTargetChoice(gameData, ctx, selectedEffects, targetFilter)) {
                return Epilogue.NONE;
            }
        }
        if (hasTargets && !ctx.sourceCard().getTargetGroups().isEmpty()) {
            gameData.queueInteraction(new PermanentChoiceContext.ETBTokenMultiTargetTrigger(
                    ctx.sourceCard(), ctx.controllerId(), selectedEffects, ctx.sourcePermanentId(),
                    List.of(), 0, 0, List.of(), 0, true));
            etbTokenTargetService.processNextETBTokenMultiTargetTrigger(gameData);
            if (gameData.interaction.isAwaitingInput()) {
                return Epilogue.NONE;
            }
            if (gameData.pendingEffectResolutionEntry != null) {
                effectResolutionService.resolveEffectsFrom(
                        gameData, gameData.pendingEffectResolutionEntry, gameData.pendingEffectResolutionIndex);
            }
            return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.SBA_MAY_THEN_AUTO_PASS;
        }

        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    /**
     * A mode chosen as a permanent enters: recorded on it, with the next mode, mode group or player asked until every
     * one is chosen, then its enter abilities run. Ends with nothing while another pick is asked, else with state-based
     * actions checked by hand before the default ending.
     */
    private Epilogue applyAsEntersMode(GameData gameData, Player player, ChooseOneEffect.ChooseOneOption chosen,
            ChoiceContext.ChooseModeChoice ctx) {
        ChooseModeOnEnterEffect modeChoice = ctx.sourceCard().getStaticEffects().stream()
                .filter(ChooseModeOnEnterEffect.class::isInstance)
                .map(ChooseModeOnEnterEffect.class::cast)
                .findFirst()
                .orElse(null);
        ChooseIndependentModesOnEnterEffect independentModeChoice = ctx.sourceCard()
                .getStaticEffects().stream()
                .filter(ChooseIndependentModesOnEnterEffect.class::isInstance)
                .map(ChooseIndependentModesOnEnterEffect.class::cast)
                .findFirst()
                .orElse(null);
        if (independentModeChoice != null) {
            return applyIndependentAsEntersMode(gameData, player, chosen, ctx, independentModeChoice);
        }
        if (modeChoice != null && modeChoice.eachPlayer()) {
            return applyEachPlayerAsEntersMode(gameData, player, chosen, ctx, modeChoice);
        }

        Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        if (source != null) {
            List<String> chosenLabels = new ArrayList<>(ctx.chosenLabels());
            chosenLabels.add(chosen.label());
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " chooses \"" + chosen.label() + "\" for ", ctx.sourceCard(), "."));
            log.info("Game {} - {} chooses as-enters mode \"{}\" for {}", gameData.id,
                    player.getUsername(), chosen.label(), ctx.sourceCard().getName());
            if (chosenLabels.size() < ctx.effect().choicesRequired()) {
                playerInputService.beginChooseModeOnEnterChoice(gameData, player.getId(), ctx.sourceCard(),
                        source.getId(), modeChoice.modes(), ctx.effect().choicesRequired(), chosenLabels);
                return Epilogue.NONE;
            }
            source.addAsEntersModes(chosenLabels);
            battlefieldEntryService.processCreatureETBEffects(
                    gameData, player.getId(), source.getCard(), null, false);
        }

        stateBasedActionService.performStateBasedActions(gameData);
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    /** One player's mode for a permanent each player chooses a mode for as it enters, in APNAP order. */
    private Epilogue applyEachPlayerAsEntersMode(GameData gameData, Player player,
            ChooseOneEffect.ChooseOneOption chosen, ChoiceContext.ChooseModeChoice ctx,
            ChooseModeOnEnterEffect modeChoice) {
        Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        if (source == null) {
            stateBasedActionService.performStateBasedActions(gameData);
            return Epilogue.MAY_THEN_AUTO_PASS;
        }

        source.setChosenModeOfPlayer(player.getId(), chosen.label());
        gameLogService.append(gameData, GameLog.textCardText(
                player.getUsername() + " chooses \"" + chosen.label() + "\" for ", ctx.sourceCard(), "."));
        log.info("Game {} - {} chooses as-enters mode \"{}\" for {}", gameData.id,
                player.getUsername(), chosen.label(), ctx.sourceCard().getName());

        if (playerInputService.beginChooseModeOnEnterChoiceForEachPlayer(
                gameData, ctx.sourceCard(), source.getId(), modeChoice.modes())) {
            return Epilogue.NONE;
        }

        UUID sourceControllerId = gameData.findControllerOf(source);
        if (sourceControllerId != null) {
            battlefieldEntryService.processCreatureETBEffects(
                    gameData, sourceControllerId, source.getCard(), null, false);
        }
        stateBasedActionService.performStateBasedActions(gameData);
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    /** The mode of one of several independent mode groups a permanent chooses from as it enters, group by group. */
    private Epilogue applyIndependentAsEntersMode(GameData gameData, Player player,
            ChooseOneEffect.ChooseOneOption chosen, ChoiceContext.ChooseModeChoice ctx,
            ChooseIndependentModesOnEnterEffect modeChoice) {
        Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        if (source == null) {
            stateBasedActionService.performStateBasedActions(gameData);
            return Epilogue.MAY_THEN_AUTO_PASS;
        }

        List<String> chosenLabels = new ArrayList<>(ctx.chosenLabels());
        chosenLabels.add(chosen.label());
        source.addAsEntersModes(List.of(chosen.label()));
        gameLogService.append(gameData, GameLog.textCardText(
                player.getUsername() + " chooses \"" + chosen.label() + "\" for ", ctx.sourceCard(), "."));
        log.info("Game {} - {} chooses as-enters mode \"{}\" for {}", gameData.id,
                player.getUsername(), chosen.label(), ctx.sourceCard().getName());

        if (chosenLabels.size() < modeChoice.modeGroups().size()) {
            playerInputService.beginChooseIndependentModesOnEnterChoice(gameData, player.getId(),
                    ctx.sourceCard(), source.getId(), modeChoice.modeGroups(), chosenLabels.size());
            return Epilogue.NONE;
        }
        battlefieldEntryService.processCreatureETBEffects(
                gameData, player.getId(), source.getCard(), null, false);

        stateBasedActionService.performStateBasedActions(gameData);
        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
