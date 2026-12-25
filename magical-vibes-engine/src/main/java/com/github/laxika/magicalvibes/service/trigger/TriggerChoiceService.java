package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellTarget;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.TriggerChoices;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.ETBTokenTargetService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.GraveyardTargetingSupport;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.input.choice.ChosenTargetNames;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Asks for what a triggered ability needs chosen as it goes on the stack ({@code
 * PermanentChoiceContext.TriggerTargetChoice}) and records the answers on the ability's own entry: its modes (CR 603.3c), which opponent
 * chooses its target, and its target or the targets of its one group (CR 603.3d). An ability with nothing legal to choose
 * is removed; one with everything chosen goes on the stack.
 */
@Service
public class TriggerChoiceService {

    private final TriggerTargetLegality triggerTargetLegality;
    private final GraveyardTargetingSupport graveyardTargetingSupport;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final ChosenTargetNames chosenTargetNames;
    private final ETBTokenTargetService etbTokenTargetService;
    private final TriggeredAbilityStackService triggeredAbilityStackService;

    public TriggerChoiceService(TriggerTargetLegality triggerTargetLegality,
                                GraveyardTargetingSupport graveyardTargetingSupport,
                                GameQueryService gameQueryService,
                                GameLogService gameLogService,
                                PlayerInputService playerInputService,
                                ChosenTargetNames chosenTargetNames,
                                @Lazy ETBTokenTargetService etbTokenTargetService,
                                @Lazy TriggeredAbilityStackService triggeredAbilityStackService) {
        this.triggerTargetLegality = triggerTargetLegality;
        this.graveyardTargetingSupport = graveyardTargetingSupport;
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.playerInputService = playerInputService;
        this.chosenTargetNames = chosenTargetNames;
        this.etbTokenTargetService = etbTokenTargetService;
        this.triggeredAbilityStackService = triggeredAbilityStackService;
    }

    /** Asks the next choice of the first ability waiting for one, or removes it, or puts it on the stack. */
    public void askNext(GameData gameData) {
        StackEntry trigger = gameData.pollPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class)
                .triggerRecord();
        switch (TriggerChoiceKind.of(trigger)) {
            case MODE -> askMode(gameData, trigger);
            case CHOOSER -> askChooser(gameData, trigger);
            case TARGET -> askTarget(gameData, trigger);
        }
    }

    private static void waitForNextChoice(GameData gameData, StackEntry trigger) {
        gameData.queueInteractionFirst(new PermanentChoiceContext.TriggerTargetChoice(trigger));
    }

    private void askMode(GameData gameData, StackEntry trigger) {
        Card card = trigger.getCard();
        TriggerChoices choices = TriggerChoices.of(trigger);
        ChooseOneEffect modal = choices.modal();
        List<ChooseOneEffect.ChooseOneOption> legal = legalModes(gameData, trigger);
        if (choices.chosenModes().isEmpty()) {
            Set<String> used = usedModes(gameData, trigger, modal);
            if (modal.options().stream().allMatch(mode -> used.contains(mode.label()))) {
                gameLogService.append(gameData, GameLog.cardThen(card, "'s trigger has no modes left to choose."));
                return;
            }
            if (legal.isEmpty() || !modal.modesMayRepeat() && legal.size() < modal.choicesRequired()) {
                gameLogService.append(gameData, GameLog.cardThen(card, "'s triggered ability has no legal modes."));
                return;
            }
        }
        List<String> options = new ArrayList<>(legal.stream().map(ChooseOneEffect.ChooseOneOption::label).toList());
        if (modal.optional() && choices.chosenModes().isEmpty()) {
            options.add(ChooseOneEffect.NO_MODE_LABEL);
        }
        if (modal.variableModeCount() && choices.chosenModes().size() >= modal.choicesRequired()) {
            options.add(ChooseOneEffect.FINISH_MODE_SELECTION);
        }
        playerInputService.beginTriggeredModalChoice(gameData, trigger, options);
        gameLogService.append(gameData, GameLog.cardThen(card, "'s ability - choose a mode."));
    }

    /**
     * The modes that can be chosen now for {@code trigger}: not chosen before where the modal says so, nor for this
     * ability already, and with a legal object or player for each target they must have (CR 700.2b).
     */
    public List<ChooseOneEffect.ChooseOneOption> legalModes(GameData gameData, StackEntry trigger) {
        TriggerChoices choices = TriggerChoices.of(trigger);
        ChooseOneEffect modal = choices.modal();
        Set<String> used = usedModes(gameData, trigger, modal);
        return modal.options().stream()
                .filter(mode -> !used.contains(mode.label()))
                .filter(mode -> modal.modesMayRepeat() || !choices.chosenModes().contains(mode))
                .filter(mode -> triggerTargetLegality.hasLegalMode(gameData, trigger, mode))
                .toList();
    }

    /** The labels of the modes the source's earlier choices rule out ("choose one that hasn't been chosen"). */
    private Set<String> usedModes(GameData gameData, StackEntry trigger, ChooseOneEffect modal) {
        Permanent source = modal.modeRestriction() == ChooseOneEffect.ModeRestriction.NONE ? null
                : gameQueryService.findPermanentById(gameData, trigger.getSourcePermanentId());
        if (source == null) {
            return Set.of();
        }
        return switch (modal.modeRestriction()) {
            case NONE -> Set.of();
            case NOT_YET_CHOSEN -> source.getChosenModeLabels();
            case NOT_YET_CHOSEN_THIS_TURN -> gameData.turnRecords.modesChosenFor(source.getId());
            case NOT_CHOSEN_DURING_LAST_COMBAT ->
                    source.getChosenMode() == null ? Set.of() : Set.of(source.getChosenMode());
        };
    }

    /** Records {@code mode} as chosen for {@code trigger}; it waits for its next choice, or for its place on the stack. */
    public void chooseMode(GameData gameData, Player player, StackEntry trigger, ChooseOneEffect.ChooseOneOption mode) {
        TriggerChoices choices = TriggerChoices.of(trigger).withMode(mode);
        trigger.setProgress(choices);
        if (choices.chosenModes().size() < choices.modal().choicesMax()) {
            waitForNextChoice(gameData, trigger);
        } else {
            finishModes(gameData, player, trigger);
        }
    }

    /**
     * Ends the choice of {@code trigger}'s modes: it becomes the ability of the chosen modes and waits for their targets,
     * or goes on the stack when they have none; without a chosen mode it is removed (CR 700.2b).
     */
    public void finishModes(GameData gameData, Player player, StackEntry trigger) {
        TriggerChoices choices = TriggerChoices.of(trigger);
        ChooseOneEffect modal = choices.modal();
        rememberModes(gameData, trigger, modal, choices.chosenModes());
        gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " chooses "
                + choices.chosenModes().stream().map(ChooseOneEffect.ChooseOneOption::label).toList()
                + " for ", trigger.getCard(), "."));
        trigger.setProgress(choices.withModesDone());
        if (choices.chosenModes().isEmpty()) {
            return;
        }
        // CR 608.2c: the chosen modes are followed in the order written on the card, not the order picked.
        List<ChooseOneEffect.ChooseOneOption> modes = choices.chosenModes().stream()
                .sorted(Comparator.comparingInt(mode -> modal.options().indexOf(mode)))
                .toList();
        putWithModes(gameData, trigger, modes);
    }

    private void rememberModes(GameData gameData, StackEntry trigger, ChooseOneEffect modal,
                               List<ChooseOneEffect.ChooseOneOption> modes) {
        Permanent source = modal.modeRestriction() == ChooseOneEffect.ModeRestriction.NONE ? null
                : gameQueryService.findPermanentById(gameData, trigger.getSourcePermanentId());
        if (source == null) {
            return;
        }
        for (ChooseOneEffect.ChooseOneOption mode : modes) {
            switch (modal.modeRestriction()) {
                case NONE -> { }
                case NOT_YET_CHOSEN -> source.getChosenModeLabels().add(mode.label());
                case NOT_YET_CHOSEN_THIS_TURN -> gameData.turnRecords.modeChosen(source.getId(), mode.label());
                case NOT_CHOSEN_DURING_LAST_COMBAT -> source.setChosenMode(mode.label());
            }
        }
    }

    private void putWithModes(GameData gameData, StackEntry trigger, List<ChooseOneEffect.ChooseOneOption> modes) {
        List<CardEffect> effects = modes.stream().flatMap(mode -> mode.effects().stream()).toList();
        if (!TriggerTargetLegality.choosesTarget(effects)) {
            trigger.chooseModes(trigger.getCard(), effects);
            if (effects.stream().anyMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD)
                    || graveyardTargetingSupport.findTarget(List.of(effect)) != null)) {
                // An X in the chosen mode's target count is the ability's ("up to X target creature cards", Orcus,
                // Prince of Undeath).
                gameData.queueInteractionFirst(new PermanentChoiceContext.SpellGraveyardTargetTrigger(trigger.getCard(),
                        trigger.getControllerId(), effects, null, 0, trigger.getXValue()).withTriggerRecord(trigger));
            } else {
                triggeredAbilityStackService.finishParked(gameData, trigger, entry -> { });
            }
            return;
        }
        trigger.chooseModes(cardOfModes(trigger.getCard(), modes), effects);
        // The mode's own target filter restricts its target, not one the ability had before.
        trigger.setTargetFilter(null);
        boolean targetsSpell = modes.size() == 1 && effects.stream().anyMatch(EffectResolution::targetsSpellOnStack);
        if (!targetsSpell && (trigger.getCard().getTargetGroups().size() > 1
                || etbTokenTargetService.needsSlotBySlotTargetSelection(trigger.getCard()))) {
            gameData.queueInteractionFirst(new PermanentChoiceContext.ETBTokenMultiTargetTrigger(trigger.getCard(),
                    trigger.getControllerId(), effects, trigger.getSourcePermanentId(), List.of(), 0, 0, List.of(),
                    trigger.getXValue(), List.copyOf(trigger.getRepeatedAdditionalCosts()))
                    .withEventValue(trigger.getEventValue()).withTriggerRecord(trigger));
            return;
        }
        waitForNextChoice(gameData, trigger);
    }

    /** A runtime copy of {@code card} whose target groups are those of {@code modes}, in order. */
    private static Card cardOfModes(Card card, List<ChooseOneEffect.ChooseOneOption> modes) {
        Card copy = card.createRuntimeCopy();
        copy.clearRuntimeSpellTargets();
        copy.setCastTimeTargetFilter(null);
        // Each chosen mode has its own target instruction. The same object may be chosen for different modes, while
        // repeated choices within one mode must stay distinct.
        if (modes.size() > 1 && card.getMultiTargetConstraint() != MultiTargetConstraint.DISTINCT_TARGETS) {
            copy.setAllowSharedTargets(true);
        }
        for (ChooseOneEffect.ChooseOneOption mode : modes) {
            if (mode.targetFilters() != null) {
                for (int i = 0; i < mode.targetFilters().size(); i++) {
                    SpellTarget target = copy.target(mode.targetFilters().get(i));
                    if (i < mode.effects().size()) {
                        copy.registerEffectTargetIndex(mode.effects().get(i), target.getIndex());
                    }
                }
            } else if (mode.targetFilter() != null || TriggerTargetLegality.choosesTarget(mode.effects())) {
                SpellTarget target = mode.minTargets() == 1 && mode.maxTargets() == 1
                        ? copy.target(mode.targetFilter())
                        : copy.target(mode.targetFilter(), mode.minTargets(), mode.maxTargets());
                mode.effects().forEach(effect -> copy.registerEffectTargetIndex(effect, target.getIndex()));
            }
        }
        return copy;
    }

    private void askChooser(GameData gameData, StackEntry trigger) {
        List<UUID> opponents = gameData.orderedPlayerIds.stream()
                .filter(playerId -> !playerId.equals(trigger.getControllerId()))
                .toList();
        if (opponents.isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(trigger.getCard(),
                    "'s triggered ability has no opponent to choose its target."));
        } else if (opponents.size() == 1) {
            chooseChooser(gameData, trigger, opponents.getFirst());
        } else {
            playerInputService.beginPlayerChoice(gameData, trigger.getControllerId(), opponents,
                    new PermanentChoiceContext.TriggerTargetChoice(trigger), trigger.getCard().getName()
                            + "'s ability - choose the opponent who chooses its target.");
        }
    }

    /** Records {@code opponentId} as the opponent who chooses {@code trigger}'s target; it waits for that choice. */
    public void chooseChooser(GameData gameData, StackEntry trigger, UUID opponentId) {
        trigger.setProgress(TriggerChoices.of(trigger).withChooser(opponentId));
        waitForNextChoice(gameData, trigger);
    }

    private void askTarget(GameData gameData, StackEntry trigger) {
        Card card = trigger.getCard();
        TriggerTargetLegality.Candidates candidates = triggerTargetLegality.candidates(gameData, trigger);
        TargetGroup group = TriggerTargetLegality.targetGroupOf(trigger);
        boolean several = group != null && group.getMaxTargets() > 1;
        boolean mayTargetNone = TriggerTargetLegality.isOptionalSingleTarget(trigger)
                || group != null && group.getMinTargets() == 0 && group.getDynamicMinTargets() == null;
        if (candidates.ids().isEmpty()) {
            if (mayTargetNone) {
                // "Up to one target", "up to two target creatures" with none to choose: the ability goes on the stack with
                // no target.
                finish(gameData, trigger, List.of(), false);
                gameLogService.append(gameData, GameLog.cardThen(card, "'s triggered ability triggers without a target."));
            } else {
                gameLogService.append(gameData, GameLog.cardThen(card, "'s triggered ability has no valid targets."));
            }
            return;
        }
        int minTargets = several ? group.getMinTargets() : mayTargetNone ? 0 : 1;
        int maxTargets = several ? Math.min(group.getMaxTargets(), candidates.ids().size()) : 1;
        if (several && card.getMultiTargetConstraint() == MultiTargetConstraint.ONE_PER_PLAYER) {
            minTargets = gameData.orderedPlayerIds.size();
            maxTargets = minTargets;
            boolean everyPlayerHasTarget = gameData.orderedPlayerIds.stream().allMatch(playerId -> candidates.ids()
                    .stream().anyMatch(id -> playerId.equals(gameQueryService.findPermanentController(gameData, id))));
            if (!everyPlayerHasTarget) {
                minTargets = Integer.MAX_VALUE;
            }
        }
        if (candidates.ids().size() < minTargets) {
            gameLogService.append(gameData, GameLog.cardThen(card, "'s triggered ability has too few valid targets."));
            return;
        }
        String description = describe(gameData, candidates);
        if (!several && !mayTargetNone) {
            askOneTarget(gameData, trigger, candidates.ids(), card.getName() + "'s ability - Choose " + description + ".");
        } else {
            askTargets(gameData, trigger, candidates.ids(), minTargets, maxTargets, card.getName()
                    + "'s ability - Choose up to " + (several ? maxTargets + " target permanents"
                    : "one " + description) + ".");
        }
        gameLogService.append(gameData, GameLog.cardThen(card, "'s triggered ability - choose " + description + "."));
    }

    private static String describe(GameData gameData, TriggerTargetLegality.Candidates candidates) {
        TriggerTargetCollector.Result collected = candidates.collected();
        if (candidates.ids().stream().allMatch(id -> onStack(gameData, id) != null)) {
            return candidates.ids().stream().allMatch(id -> !onStack(gameData, id).getEntryType().isAbility())
                    ? "target spell" : "target spell or ability";
        }
        if (collected.canTargetPlayers()) {
            return collected.canTargetPermanents() ? "any target"
                    : collected.opponentOnly() ? "target opponent" : "target player";
        }
        if (collected.canTargetExiledCards()) {
            return collected.canTargetPermanents() ? "target permanent or card in exile" : "target face-up card in exile";
        }
        return !collected.validGraveyardCardIds().isEmpty() && !collected.canTargetPermanents()
                ? "target card in a graveyard" : "target permanent";
    }

    private static StackEntry onStack(GameData gameData, UUID id) {
        return gameData.stack.stream().filter(entry -> entry.isIdentifiedBy(id)).findFirst().orElse(null);
    }

    private void askOneTarget(GameData gameData, StackEntry trigger, List<UUID> candidates, String prompt) {
        UUID chooserId = TriggerTargetLegality.targetChooser(gameData, trigger);
        PermanentChoiceContext context = new PermanentChoiceContext.TriggerTargetChoice(trigger);
        List<UUID> players = candidates.stream().filter(gameData.playerIds::contains).toList();
        if (players.isEmpty()) {
            playerInputService.beginPermanentChoice(gameData, chooserId, candidates, context, prompt);
        } else {
            playerInputService.beginAnyTargetChoice(gameData, chooserId,
                    candidates.stream().filter(id -> !gameData.playerIds.contains(id)).toList(), players, context,
                    prompt);
        }
    }

    private void askTargets(GameData gameData, StackEntry trigger, List<UUID> candidates, int minTargets, int maxTargets,
                            String prompt) {
        List<UUID> players = new ArrayList<>();
        List<UUID> cards = new ArrayList<>();
        List<UUID> others = new ArrayList<>();
        for (UUID id : candidates) {
            Zone zone = zoneOf(gameData, id);
            (gameData.playerIds.contains(id) ? players
                    : zone == Zone.EXILE || zone == Zone.GRAVEYARD ? cards : others).add(id);
        }
        playerInputService.beginMultiPermanentOrPlayerChoice(gameData,
                TriggerTargetLegality.targetChooser(gameData, trigger), others, players, cards, maxTargets, new MultiPermanentChoiceContext.TriggerTargets(
                        new PermanentChoiceContext.TriggerTargetChoice(trigger), minTargets), prompt);
    }

    /** Puts {@code trigger} on the stack with {@code targetIds}, the targets chosen for it, none of them for none. */
    public void chooseTargets(GameData gameData, StackEntry trigger, List<UUID> targetIds) {
        TargetGroup group = TriggerTargetLegality.targetGroupOf(trigger);
        boolean several = group != null && group.getMaxTargets() > 1;
        Card card = trigger.getCard();
        finish(gameData, trigger, targetIds, several);
        if (targetIds.isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(card, "'s ability targets nothing."));
        } else if (several) {
            gameLogService.append(gameData, GameLog.cardThen(card, "'s ability targets " + targetIds.size()
                    + " permanent" + (targetIds.size() == 1 ? "" : "s") + "."));
        } else {
            gameLogService.append(gameData, GameLog.builder().card(card).text("'s ability targets ")
                    .text(chosenTargetNames.of(gameData, targetIds.getFirst())).text(".").build());
        }
    }

    private void finish(GameData gameData, StackEntry trigger, List<UUID> targetIds, boolean several) {
        UUID target = several || targetIds.isEmpty() ? null : targetIds.getFirst();
        Zone zone = target == null ? null : zoneOf(gameData, target);
        TargetFilter targetFilter = TriggerTargetLegality.targetFilterOf(trigger);
        triggeredAbilityStackService.finishParked(gameData, trigger, entry -> {
            entry.setNonTargeting(false);
            entry.setTargetId(target);
            if (several) {
                entry.chooseTargetIds(targetIds);
            } else if (target != null) {
                entry.setTargetZone(zone);
                if (zone == null && targetFilter != null) {
                    entry.setTargetFilter(targetFilter);
                }
            }
        });
    }

    /** The zone of a target that is a card in exile or a graveyard or on the stack; {@code null} for any other. */
    private Zone zoneOf(GameData gameData, UUID id) {
        if (gameData.playerIds.contains(id) || gameQueryService.findPermanentById(gameData, id) != null) {
            return null;
        }
        if (gameQueryService.findCardInExileById(gameData, id) != null) {
            return Zone.EXILE;
        }
        if (gameQueryService.findCardInGraveyardById(gameData, id) != null) {
            return Zone.GRAVEYARD;
        }
        return onStack(gameData, id) != null ? Zone.STACK : null;
    }
}
