package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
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
import com.github.laxika.magicalvibes.model.effect.CardSubject.TargetGraveyardCards.Together;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.input.choice.ChosenTargetNames;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Asks for what a triggered ability needs chosen as it goes on the stack ({@code
 * PermanentChoiceContext.TriggerTargetChoice}) and records the answers on the ability's own entry: its modes (CR 603.3c), which opponent
 * chooses its target, the targets of each of its instructions in turn and how something is divided among them (CR
 * 603.3d). An ability with nothing legal to choose is removed; one with everything chosen goes on the stack.
 */
@Service
public class TriggerChoiceService {

    private final TriggerTargetLegality triggerTargetLegality;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final ChosenTargetNames chosenTargetNames;
    private final TriggeredAbilityStackService triggeredAbilityStackService;

    public TriggerChoiceService(TriggerTargetLegality triggerTargetLegality,
                                GameQueryService gameQueryService,
                                GameLogService gameLogService,
                                PlayerInputService playerInputService,
                                ChosenTargetNames chosenTargetNames,
                                @Lazy TriggeredAbilityStackService triggeredAbilityStackService) {
        this.triggerTargetLegality = triggerTargetLegality;
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.playerInputService = playerInputService;
        this.chosenTargetNames = chosenTargetNames;
        this.triggeredAbilityStackService = triggeredAbilityStackService;
    }

    /** Asks the next choice of the first ability waiting for one, or removes it, or puts it on the stack. */
    public void askNext(GameData gameData) {
        StackEntry trigger = gameData.pollPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class)
                .triggerRecord();
        switch (TriggerChoiceKind.of(trigger)) {
            case MODE -> askMode(gameData, trigger);
            case CHOOSER -> askChooser(gameData, trigger);
            case TARGET -> askTargets(gameData, trigger);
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
        Card card = cardOfModes(trigger.getCard(), modes);
        if (card.getTargetGroups().isEmpty()) {
            trigger.chooseModes(trigger.getCard(), effects);
            triggeredAbilityStackService.finishParked(gameData, trigger, entry -> { });
            return;
        }
        trigger.chooseModes(card, effects);
        // The mode's own target filter restricts its target, not one the ability had before.
        trigger.setTargetFilter(null);
        waitForNextChoice(gameData, trigger);
    }

    /** A runtime copy of {@code card} whose target groups are those of {@code modes}, in order. */
    public static Card cardOfModes(Card card, List<ChooseOneEffect.ChooseOneOption> modes) {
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
                continue;
            }
            TriggerTargetLegality.TargetInstruction instruction =
                    TriggerTargetLegality.TargetInstruction.of(mode, mode.effects());
            if (mode.targetFilter() != null || instruction.graveyardCards() != null
                    || TriggerTargetLegality.choosesTarget(mode.effects())) {
                SpellTarget target = copy.target(mode.targetFilter(), instruction.minTargets(mode),
                        instruction.maxTargets(mode));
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

    /**
     * Asks for the targets of {@code trigger}'s next instruction that can have any, or goes on with it once each
     * instruction has its targets. Without enough legal targets for one the ability is removed (CR 603.3d).
     */
    private void askTargets(GameData gameData, StackEntry trigger) {
        List<TriggerTargetLegality.TargetInstruction> instructions = TriggerTargetLegality.instructionsOf(trigger);
        while (TriggerChoices.of(trigger).targets().size() < instructions.size()) {
            TriggerTargetLegality.TargetChoice choice =
                    triggerTargetLegality.nextTargetChoice(gameData, trigger, instructions);
            if (choice.ids().size() < choice.minTargets()) {
                gameLogService.append(gameData, GameLog.cardThen(trigger.getCard(), choice.ids().isEmpty()
                        ? "'s triggered ability has no valid targets."
                        : "'s triggered ability has too few valid targets."));
                return;
            }
            if (choice.ids().isEmpty() || choice.maxTargets() <= 0) {
                trigger.setProgress(TriggerChoices.of(trigger).withTargets(List.of()));
            } else if (choice.instruction().effects().stream().anyMatch(CardEffect::targetChosenAtRandom)) {
                recordTargets(gameData, trigger, List.of(gameData.random.pick(choice.ids())), " at random");
            } else {
                ask(gameData, trigger, choice);
                return;
            }
        }
        if (TriggerChoices.of(trigger).allTargets().isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(trigger.getCard(),
                    "'s triggered ability triggers without a target."));
        }
        divideOrFinish(gameData, trigger);
    }

    private void ask(GameData gameData, StackEntry trigger, TriggerTargetLegality.TargetChoice choice) {
        String description = describe(gameData, choice);
        String prompt = trigger.getCard().getName() + "'s ability - Choose ";
        if (choice.instruction().graveyardCards() != null) {
            askGraveyardCards(gameData, trigger, choice, prompt);
        } else if (choice.one()) {
            askOneTarget(gameData, trigger, choice.ids(), prompt + description + ".");
        } else {
            int maxTargets = Math.min(choice.maxTargets(), choice.ids().size());
            askSeveralTargets(gameData, trigger, choice.ids(), choice.minTargets(), maxTargets, prompt
                    + (choice.minTargets() == maxTargets ? "" : "up to ")
                    + (maxTargets == 1 ? "one " + description : maxTargets + " targets") + ".");
        }
        gameLogService.append(gameData, GameLog.cardThen(trigger.getCard(),
                "'s triggered ability - choose " + description + "."));
    }

    private static String describe(GameData gameData, TriggerTargetLegality.TargetChoice choice) {
        TriggerTargetCollector.Result collected = choice.collected();
        if (choice.ids().stream().allMatch(id -> onStack(gameData, id) != null)) {
            return choice.ids().stream().allMatch(id -> !onStack(gameData, id).getEntryType().isAbility())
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

    private void askSeveralTargets(GameData gameData, StackEntry trigger, List<UUID> candidates, int minTargets,
                                   int maxTargets, String prompt) {
        List<UUID> players = new ArrayList<>();
        List<UUID> cards = new ArrayList<>();
        List<UUID> others = new ArrayList<>();
        for (UUID id : candidates) {
            Zone zone = zoneOf(gameData, id);
            (gameData.playerIds.contains(id) ? players
                    : zone == Zone.EXILE || zone == Zone.GRAVEYARD ? cards : others).add(id);
        }
        playerInputService.beginMultiPermanentOrPlayerChoice(gameData,
                TriggerTargetLegality.targetChooser(gameData, trigger), others, players, cards, maxTargets,
                new MultiPermanentChoiceContext.TriggerTargets(new PermanentChoiceContext.TriggerTargetChoice(trigger),
                        minTargets), prompt);
    }

    private void askGraveyardCards(GameData gameData, StackEntry trigger, TriggerTargetLegality.TargetChoice choice,
                                   String prompt) {
        TriggerGraveyardTargets targets = choice.instruction().graveyardCards();
        List<Card> cards = choice.ids().stream().map(id -> gameQueryService.findCardInGraveyardById(gameData, id))
                .toList();
        int maxTargets = Math.min(choice.maxTargets(), cards.size());
        String count = maxTargets == 1 ? choice.minTargets() == 1 ? "target " : "up to one target "
                : (choice.minTargets() == maxTargets ? "" : "up to ") + maxTargets + " target ";
        String kind = CardPredicateUtils.describeFilter(targets.predicates().isEmpty() ? null
                : targets.predicates().getFirst()) + (maxTargets == 1 ? "" : "s");
        String from = TriggerTargetLegality.graveyardOwner(gameData, trigger, choice.instruction()) != null
                ? "that player's graveyard" : switch (targets.scope()) {
                    case ALL_GRAVEYARDS -> targets.singleGraveyard() ? "a single graveyard" : "a graveyard";
                    case OPPONENT_GRAVEYARD -> "an opponent's graveyard";
                    case CONTROLLERS_GRAVEYARD -> "your graveyard";
                    case THAT_PLAYERS_GRAVEYARD -> "that player's graveyard";
                };
        String limit = choice.maxTotalManaValue() != null
                ? " with total mana value " + choice.maxTotalManaValue() + " or less"
                : targets.maxTotalPower() != null ? " with total power " + targets.maxTotalPower() + " or less"
                : targets.together() instanceof Together.WithDifferentNames ? " with different names"
                : targets.together() instanceof Together.WithDifferentManaValues ? " with different mana values" : "";
        playerInputService.beginTriggerGraveyardChoice(gameData, TriggerTargetLegality.targetChooser(gameData, trigger),
                cards, maxTargets, choice.minTargets(),
                choice.maxTotalManaValue(), targets.maxTotalPower(),
                prompt + count + kind + " from " + from + limit + ".", trigger);
    }

    /** Why {@code targetIds} can't be the targets chosen next for {@code trigger}, or empty when they can. */
    public Optional<GameText> refusal(GameData gameData, StackEntry trigger, List<UUID> targetIds) {
        return triggerTargetLegality.refusal(gameData, trigger, targetIds);
    }

    /**
     * Records {@code targetIds}, none of them for none, as the targets chosen next for {@code trigger}; it waits for its
     * next choice, or for its place on the stack.
     */
    public void chooseTargets(GameData gameData, StackEntry trigger, List<UUID> targetIds) {
        recordTargets(gameData, trigger, targetIds, "");
        waitForNextChoice(gameData, trigger);
    }

    private void recordTargets(GameData gameData, StackEntry trigger, List<UUID> targetIds, String how) {
        trigger.setProgress(TriggerChoices.of(trigger).withTargets(targetIds));
        if (targetIds.isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(trigger.getCard(), "'s ability targets nothing."));
        } else {
            GameLog.Builder names = GameLog.builder().card(trigger.getCard()).text("'s ability targets ");
            for (int i = 0; i < targetIds.size(); i++) {
                names.text(i == 0 ? "" : ", ").text(chosenTargetNames.of(gameData, targetIds.get(i)));
            }
            gameLogService.append(gameData, names.text(how + ".").build());
        }
    }

    /**
     * Puts {@code trigger}, whose targets are chosen, on the stack, or first asks how what it divides among them is
     * divided (CR 601.2d via CR 603.3d).
     */
    private void divideOrFinish(GameData gameData, StackEntry trigger) {
        TriggerTargetLegality.Division division = triggerTargetLegality.divisionOf(gameData, trigger);
        List<UUID> targetIds = division == null || division.total() <= 0 ? List.of()
                : targetsOf(trigger, division.group());
        if (targetIds.isEmpty()) {
            finish(gameData, trigger, Map.of());
            return;
        }
        playerInputService.beginCounterDistributionAssignmentChoice(gameData, trigger.getControllerId(),
                new ChoiceContext.CounterDistributionAssignment(
                        new ChoiceContext.CounterDistributionAssignment.ParkedAbility(trigger), division.counterType(),
                        targetIds, division.total(), division.partial()));
    }

    /** The targets chosen for {@code group} of {@code trigger}'s card, or all of them for {@code null}. */
    private static List<UUID> targetsOf(StackEntry trigger, TargetGroup group) {
        List<TriggerTargetLegality.TargetInstruction> instructions = TriggerTargetLegality.instructionsOf(trigger);
        List<List<UUID>> targets = TriggerChoices.of(trigger).targets();
        for (int i = 0; group != null && i < instructions.size(); i++) {
            if (group.equals(instructions.get(i).group())) {
                return targets.get(i);
            }
        }
        return TriggerChoices.of(trigger).allTargets();
    }

    /**
     * Puts {@code trigger} on the stack with the targets chosen for it, what it divides among them divided as
     * {@code division} says (empty for an ability that divides nothing).
     */
    public void finish(GameData gameData, StackEntry trigger, Map<UUID, Integer> division) {
        List<TriggerTargetLegality.TargetInstruction> instructions = TriggerTargetLegality.instructionsOf(trigger);
        List<List<UUID>> targets = TriggerChoices.of(trigger).targets();
        // The cards chosen by the instructions that target nothing but cards in graveyards, and what the others chose.
        List<UUID> cards = new ArrayList<>();
        Map<CardEffect, List<UUID>> cardsByEffect = new IdentityHashMap<>();
        List<TriggerTargetLegality.TargetInstruction> others = new ArrayList<>();
        List<UUID> otherTargets = new ArrayList<>();
        for (int i = 0; i < instructions.size(); i++) {
            if (instructions.get(i).graveyardCards() == null) {
                others.add(instructions.get(i));
                otherTargets.addAll(targets.get(i));
            } else {
                cards.addAll(targets.get(i));
                List<UUID> chosen = targets.get(i);
                instructions.get(i).effects().forEach(effect ->
                        cardsByEffect.computeIfAbsent(effect, bound -> new ArrayList<>()).addAll(chosen));
            }
        }
        // One other target at most is kept as the ability's target beside its cards.
        boolean oneTarget = others.isEmpty() || others.size() == 1 && hasOneTarget(trigger, others.getFirst())
                && (instructions.size() == 1 || others.getFirst().group() == null);
        TargetFilter targetFilter = others.isEmpty() ? null : others.getFirst().targetFilter();
        triggeredAbilityStackService.finishParked(gameData, trigger, entry -> {
            entry.setNonTargeting(false);
            if (others.size() < instructions.size()) {
                entry.setTargetCardIds(cards);
                entry.setTargetCardIdsByEffect(cardsByEffect);
            }
            if (division.isEmpty() && oneTarget) {
                UUID target = otherTargets.isEmpty() ? null : otherTargets.getFirst();
                Zone zone = target == null ? null : zoneOf(gameData, target);
                entry.setTargetId(target);
                entry.setTargetZone(zone);
                if (others.isEmpty()) {
                    entry.setMultiTargetConstraint(entry.targetConstraint());
                }
                if (target != null && zone == null && targetFilter != null) {
                    entry.setTargetFilter(targetFilter);
                }
                return;
            }
            List<UUID> targetIds = TriggerChoices.of(trigger).allTargets();
            entry.setTargetId(null);
            entry.setTargetZone(targetIds.stream().anyMatch(id -> zoneOf(gameData, id) == Zone.STACK)
                    ? Zone.STACK : null);
            entry.setTargetCardIds(targetIds.stream().filter(id -> zoneOf(gameData, id) == Zone.GRAVEYARD).toList());
            entry.setMultiTargetConstraint(entry.targetConstraint());
            entry.setTargetGroupSizes(groupSizes(trigger, instructions));
            if (!division.isEmpty()) {
                entry.announceDamageAssignments(division);
            }
            entry.setDeclaredTargetIds(targetIds);
        });
    }

    /**
     * Whether {@code instruction} has at most one target, which its entry keeps as its target. An Aura's groups after
     * what it enchants are kept among the entry's groups of targets.
     */
    private static boolean hasOneTarget(StackEntry trigger, TriggerTargetLegality.TargetInstruction instruction) {
        TargetGroup group = instruction.group();
        return group == null || !(trigger.getCard().isAura() && group.getIndex() > 0)
                && Math.max(group.getMaxTargets(), group.getKickedMaxTargets()) <= 1;
    }

    /** How many targets were chosen for each target group of {@code trigger}'s card, none for another ability's. */
    private static List<Integer> groupSizes(StackEntry trigger,
                                            List<TriggerTargetLegality.TargetInstruction> instructions) {
        if (instructions.getFirst().group() == null) {
            return List.of();
        }
        List<List<UUID>> targets = TriggerChoices.of(trigger).targets();
        Integer[] sizes = new Integer[trigger.getCard().getTargetGroups().size()];
        Arrays.fill(sizes, 0);
        for (int i = 0; i < instructions.size(); i++) {
            sizes[instructions.get(i).group().getIndex()] = targets.get(i).size();
        }
        return List.of(sizes);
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
