package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.text.GameText;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Supplier;

/**
 * Modal spell effect: prompts the controller to choose one of the given options,
 * then resolves only the chosen option's effect.
 * <p>
 * Used by cards like Slagstorm: "Choose one — Slagstorm deals 3 damage to each creature.
 * — Slagstorm deals 3 damage to each player."
 * <p>
 * {@code choicesRequired} is the minimum number of modes that must be chosen;
 * {@code choicesMax} is the maximum (inclusive). Classic "choose one" is {@code (1, 1)};
 * "choose two" is {@code (2, 2)}; "choose one or more" is {@code (1, options.size())}.
 * <p>
 * {@code modeRestriction} limits which modes a triggered ability may choose by what its source chose before ("choose
 * one that hasn't been chosen", Demonic Pact; "... this turn", Galadriel, Light of Valinor; "... that wasn't chosen
 * during your last combat", By Elspeth's Command). A triggered ability's mode is chosen as it is put on the stack
 * (CR 603.3c, 700.2b), so the restriction is judged, and the chosen mode recorded on the source permanent, there: a
 * mode chosen for an ability that is later countered still counts as chosen.
 * <p>
 * {@code chooser} says who chooses the mode. {@link ModeChooser#AN_OPPONENT} is "an opponent chooses one —" (Fatal
 * Lore, Misfortune, Library of Lat-Nam): the spell goes on the stack with this modal unresolved, and before anyone gets
 * priority its controller picks which opponent chooses when there is more than one, that opponent chooses the mode, and
 * the controller then chooses the mode's targets (CR 700.2e, 601.2c; {@code StackedModalTriggerService}). That
 * opponent is the mode's "that player" ({@link Subjects#modeChooser()}); a mode's permanent targets are among the
 * permanents that player controls ("target creatures that player controls"). The caster announces no mode, so
 * the casting and view code skip such a modal ({@link #chosenByCaster()}).
 */
public record ChooseOneEffect(List<ChooseOneOption> options, boolean optional, int choicesRequired, int choicesMax,
                              boolean allModesWhenOptionalCostPaid, boolean modesMayRepeat,
                              Condition choicesMaxCondition, List<Integer> modeCosts, int modeBudget,
                              boolean choicesEqualModalXValue, boolean anyNumberWhenConditionMet,
                              boolean allModesWhenConditionMet, ModeRestriction modeRestriction,
                              ModeChooser chooser)
        implements CardEffect {

    /** Who chooses the mode (CR 700.2a, 700.2e). */
    public enum ModeChooser {
        /** The spell's or ability's controller. */
        CONTROLLER,
        /** "An opponent chooses one": an opponent of the controller, picked by the controller among several. */
        AN_OPPONENT
    }

    /**
     * Which modes a triggered modal ability may choose, by the modes its source permanent chose before. The record
     * lives on the source permanent, so a new object (one that left and returned) starts over, and it doesn't matter
     * who controlled the source when a mode was chosen.
     */
    public enum ModeRestriction {
        /** Any mode. */
        NONE,
        /** "Choose one that hasn't been chosen": a mode the source chose once is never offered again. */
        NOT_YET_CHOSEN,
        /** "Choose one that hasn't been chosen this turn": the record is cleared as each turn begins. */
        NOT_YET_CHOSEN_THIS_TURN,
        /** "Choose one that wasn't chosen during your last combat": the mode the source chose last time. */
        NOT_CHOSEN_DURING_LAST_COMBAT
    }

    public ChooseOneEffect(List<ChooseOneOption> options, boolean optional, int choicesRequired, int choicesMax,
                           boolean allModesWhenOptionalCostPaid, boolean modesMayRepeat,
                           Condition choicesMaxCondition, List<Integer> modeCosts, int modeBudget,
                           boolean choicesEqualModalXValue, boolean anyNumberWhenConditionMet,
                           boolean allModesWhenConditionMet, ModeRestriction modeRestriction) {
        this(options, optional, choicesRequired, choicesMax, allModesWhenOptionalCostPaid, modesMayRepeat,
                choicesMaxCondition, modeCosts, modeBudget, choicesEqualModalXValue, anyNumberWhenConditionMet,
                allModesWhenConditionMet, modeRestriction, ModeChooser.CONTROLLER);
    }

    public ChooseOneEffect(List<ChooseOneOption> options, boolean optional, int choicesRequired, int choicesMax,
                           boolean allModesWhenOptionalCostPaid, boolean modesMayRepeat,
                           Condition choicesMaxCondition, List<Integer> modeCosts, int modeBudget,
                           boolean choicesEqualModalXValue, boolean anyNumberWhenConditionMet,
                           boolean allModesWhenConditionMet) {
        this(options, optional, choicesRequired, choicesMax, allModesWhenOptionalCostPaid, modesMayRepeat,
                choicesMaxCondition, modeCosts, modeBudget, choicesEqualModalXValue, anyNumberWhenConditionMet,
                allModesWhenConditionMet, ModeRestriction.NONE);
    }

    public ChooseOneEffect(List<ChooseOneOption> options, boolean optional, int choicesRequired, int choicesMax,
                           boolean allModesWhenOptionalCostPaid, boolean modesMayRepeat,
                           Condition choicesMaxCondition, List<Integer> modeCosts, int modeBudget,
                           boolean choicesEqualModalXValue, boolean anyNumberWhenConditionMet) {
        this(options, optional, choicesRequired, choicesMax, allModesWhenOptionalCostPaid, modesMayRepeat,
                choicesMaxCondition, modeCosts, modeBudget, choicesEqualModalXValue, anyNumberWhenConditionMet,
                false);
    }

    public ChooseOneEffect(List<ChooseOneOption> options, boolean optional, int choicesRequired, int choicesMax,
                           boolean allModesWhenOptionalCostPaid, boolean modesMayRepeat,
                           Condition choicesMaxCondition, List<Integer> modeCosts, int modeBudget,
                           boolean choicesEqualModalXValue) {
        this(options, optional, choicesRequired, choicesMax, allModesWhenOptionalCostPaid, modesMayRepeat,
                choicesMaxCondition, modeCosts, modeBudget, choicesEqualModalXValue, false, false);
    }

    public static final String NO_MODE_LABEL = "Choose no modes";
    public static final String FINISH_MODE_SELECTION = "Done";

    public ChooseOneEffect(List<ChooseOneOption> options, boolean optional, int choicesRequired,
                           int choicesMax, boolean allModesWhenOptionalCostPaid) {
        this(options, optional, choicesRequired, choicesMax, allModesWhenOptionalCostPaid,
                false, null, List.of(), 0, false);
    }

    public ChooseOneEffect {
        modeRestriction = modeRestriction == null ? ModeRestriction.NONE : modeRestriction;
        chooser = chooser == null ? ModeChooser.CONTROLLER : chooser;
        if (choicesRequired < 0) {
            throw new IllegalArgumentException("choicesRequired must be >= 0");
        }
        if (choicesMax < choicesRequired) {
            throw new IllegalArgumentException("choicesMax must be >= choicesRequired");
        }
        modeCosts = modeCosts == null ? List.of() : List.copyOf(modeCosts);
        if (modeBudget < 0) {
            throw new IllegalArgumentException("modeBudget must be >= 0");
        }
        if (modeBudget > 0 && (modeCosts.size() != options.size()
                || modeCosts.stream().anyMatch(cost -> cost == null || cost < 1))) {
            throw new IllegalArgumentException("Budgeted modes require one positive cost per mode");
        }
    }

    public ChooseOneEffect(List<ChooseOneOption> options, boolean optional, int choicesRequired,
                           int choicesMax, boolean allModesWhenOptionalCostPaid,
                           boolean modesMayRepeat, Condition choicesMaxCondition) {
        this(options, optional, choicesRequired, choicesMax, allModesWhenOptionalCostPaid,
                modesMayRepeat, choicesMaxCondition, List.of(), 0, false);
    }

    public ChooseOneEffect(List<ChooseOneOption> options, boolean optional, int choicesRequired, int choicesMax,
                           boolean allModesWhenOptionalCostPaid, boolean modesMayRepeat) {
        this(options, optional, choicesRequired, choicesMax, allModesWhenOptionalCostPaid, modesMayRepeat, null);
    }

    public ChooseOneEffect(List<ChooseOneOption> options, boolean optional, int choicesRequired, int choicesMax,
                           boolean allModesWhenOptionalCostPaid, Condition choicesMaxCondition) {
        this(options, optional, choicesRequired, choicesMax, allModesWhenOptionalCostPaid, false,
                choicesMaxCondition);
    }

    public ChooseOneEffect(List<ChooseOneOption> options) {
        this(options, false, 1, 1, false, null);
    }

    public ChooseOneEffect(List<ChooseOneOption> options, boolean optional) {
        this(options, optional, 1, 1, false, null);
    }

    public ChooseOneEffect(List<ChooseOneOption> options, int choicesRequired) {
        this(options, false, choicesRequired, choicesRequired, false, null);
    }

    public ChooseOneEffect(List<ChooseOneOption> options, boolean optional, int choicesRequired, int choicesMax) {
        this(options, optional, choicesRequired, choicesMax, false, null);
    }


    /** "Choose one that hasn't been chosen —" (Demonic Pact): a triggered "choose one" whose modes are used up. */
    public static ChooseOneEffect notYetChosen(List<ChooseOneOption> options) {
        return new ChooseOneEffect(options).withModeRestriction(ModeRestriction.NOT_YET_CHOSEN);
    }

    /** "Choose one that hasn't been chosen this turn —" (Galadriel, Light of Valinor). */
    public static ChooseOneEffect notYetChosenThisTurn(List<ChooseOneOption> options) {
        return new ChooseOneEffect(options).withModeRestriction(ModeRestriction.NOT_YET_CHOSEN_THIS_TURN);
    }

    /** "Choose one that wasn't chosen during your last combat —" (By Elspeth's Command). */
    public static ChooseOneEffect notChosenDuringLastCombat(List<ChooseOneOption> options) {
        return new ChooseOneEffect(options).withModeRestriction(ModeRestriction.NOT_CHOSEN_DURING_LAST_COMBAT);
    }

    /**
     * "An opponent chooses one —": a single-mode modal spell whose mode an opponent of its controller chooses as it is
     * cast (CR 700.2e).
     */
    public static ChooseOneEffect anOpponentChooses(List<ChooseOneOption> options) {
        return new ChooseOneEffect(options).withChooser(ModeChooser.AN_OPPONENT);
    }

    /** This modal with its mode chosen by {@code modeChooser}. */
    public ChooseOneEffect withChooser(ModeChooser modeChooser) {
        return new ChooseOneEffect(options, optional, choicesRequired, choicesMax, allModesWhenOptionalCostPaid,
                modesMayRepeat, choicesMaxCondition, modeCosts, modeBudget, choicesEqualModalXValue,
                anyNumberWhenConditionMet, allModesWhenConditionMet, modeRestriction, modeChooser);
    }

    /** Whether the caster announces this modal's mode as part of casting (CR 601.2b), not another player. */
    public boolean chosenByCaster() {
        return chooser == ModeChooser.CONTROLLER;
    }

    /**
     * Whether {@code effect} is a modal whose mode its caster announces (CR 601.2b): what the casting, target and view
     * code looks for in a card's spell effects. An "an opponent chooses one" modal is not; it is announced on the stack.
     */
    public static boolean isCastersModal(Object effect) {
        return effect instanceof ChooseOneEffect modal && modal.chosenByCaster();
    }

    /** This modal with {@code restriction} on the modes its triggered ability may choose. */
    public ChooseOneEffect withModeRestriction(ModeRestriction restriction) {
        return new ChooseOneEffect(options, optional, choicesRequired, choicesMax, allModesWhenOptionalCostPaid,
                modesMayRepeat, choicesMaxCondition, modeCosts, modeBudget, choicesEqualModalXValue,
                anyNumberWhenConditionMet, allModesWhenConditionMet, restriction, chooser);
    }

    /**
     * This modal with between {@code choicesRequired} and {@code choicesMax} modes to choose: the number its triggered
     * ability's choice has once the trigger event set it ("choose up to X", a "choose both instead" condition judged as
     * the ability triggers), the choice made as the ability is put on the stack (CR 700.2b).
     */
    public ChooseOneEffect withChoiceCount(int choicesRequired, int choicesMax) {
        return new ChooseOneEffect(options, optional, choicesRequired, choicesMax, allModesWhenOptionalCostPaid,
                modesMayRepeat, choicesMaxCondition, modeCosts, modeBudget, choicesEqualModalXValue,
                anyNumberWhenConditionMet, allModesWhenConditionMet, modeRestriction, chooser);
    }

    @Override
    public ChooseOneEffect modal() {
        return this;
    }

    /** Chosen as the ability triggers when its modes depend on what its source chose before ("that hasn't been chosen"). */
    @Override
    public ChooseOneEffect modesChosenAsItTriggers() {
        return modeRestriction != ModeRestriction.NONE ? this : null;
    }

    /** "Choose one or more —" modal: at least one mode, up to every mode. */
    public static ChooseOneEffect oneOrMore(List<ChooseOneOption> options) {
        return new ChooseOneEffect(options, false, 1, options.size(), false, null);
    }

    /** Modal with one required mode and additional modes available when the condition is met. */
    public static ChooseOneEffect oneOrMoreWhen(List<ChooseOneOption> options, Condition choicesMaxCondition) {
        return new ChooseOneEffect(options, false, 1, options.size(), false, false, choicesMaxCondition);
    }

    /** "Choose one. If [condition], choose all of them instead." */
    public static ChooseOneEffect allWhen(List<ChooseOneOption> options, Condition choicesMaxCondition) {
        return new ChooseOneEffect(options, false, 1, options.size(), false, false, choicesMaxCondition,
                List.of(), 0, false, false, true);
    }

    /**
     * "Choose one. If [condition], choose any number instead." Exactly one mode is required unless the
     * condition holds, in which case any number of modes, including none, may be chosen.
     */
    public static ChooseOneEffect anyNumberWhen(List<ChooseOneOption> options, Condition choicesMaxCondition) {
        return new ChooseOneEffect(options, false, 1, options.size(), false, false, choicesMaxCondition,
                List.of(), 0, false, true);
    }

    /** Modal with an exact number of selections where a mode may be selected repeatedly. */
    public static ChooseOneEffect withRepeatedModes(List<ChooseOneOption> options, int choicesRequired) {
        return new ChooseOneEffect(options, false, choicesRequired, choicesRequired, false, true);
    }

    /** Modal spell that must select exactly the paid X number of modes, with repetition allowed. */
    public static ChooseOneEffect withRepeatedModesForX(List<ChooseOneOption> options) {
        return new ChooseOneEffect(options, false, 0, Integer.MAX_VALUE, false, true,
                null, List.of(), 0, true);
    }

    public static ChooseOneEffect budgetedModes(List<ChooseOneOption> options, List<Integer> modeCosts,
                                                 int modeBudget) {
        return new ChooseOneEffect(options, false, 0, modeBudget, false, true, null,
                modeCosts, modeBudget, false);
    }

    public static ChooseOneEffect upToWithRepeatedModes(List<ChooseOneOption> options, int maxChoices) {
        return new ChooseOneEffect(options, true, 0, maxChoices, false, true);
    }

    /**
     * Encodes a modal selection for casting. Exact choose-one ({@code choicesRequired == choicesMax == 1})
     * uses a 0-based mode index; any multi-mode or variable-count spell uses a negative bitmask
     * ({@code -(1 << mode0 | 1 << mode1 | ...)}), including selecting a single mode of a
     * "choose one or more" spell.
     */
    public static int encodeModeSelection(int choicesRequired, int... modeIndices) {
        return encodeModeSelection(choicesRequired, choicesRequired, modeIndices);
    }

    /**
     * Encodes a selection of {@code modal}'s modes as {@link #decodeModeIndices(int, int)} reads it: as the ranged
     * selection of {@link #encodeModeSelection(int, int, int...)}, by budget for a budgeted modal, and with no mode
     * as 0 for a spell that may "choose any number instead" (CR 107.1c: any number may be zero), legal only when its
     * condition is met.
     */
    public static int encodeModeSelection(ChooseOneEffect modal, int... modeIndices) {
        if (modeIndices.length == 0 && modal.anyNumberWhenConditionMet() && !modal.isBudgeted()) {
            return 0;
        }
        if (!modal.isBudgeted()) {
            return encodeModeSelection(modal.choicesRequired(), modal.choicesMax(), modeIndices);
        }
        long encoded = 0;
        long base = (long) modal.modeBudget() + 1;
        int totalCost = 0;
        int[] counts = new int[modal.options().size()];
        for (int modeIndex : modeIndices) {
            if (modeIndex < 0 || modeIndex >= counts.length) {
                throw new IllegalArgumentException("Invalid mode index: " + modeIndex);
            }
            counts[modeIndex]++;
            totalCost += modal.modeCosts().get(modeIndex);
        }
        if (totalCost > modal.modeBudget()) {
            throw new IllegalArgumentException("Mode selections exceed the modal budget");
        }
        long place = 1;
        for (int count : counts) {
            encoded += place * count;
            place *= base;
        }
        return (int) (-encoded - 1);
    }

    public static int encodeBudgetedModeSelection(int modeBudget, List<Integer> modeCosts,
                                                   int... modeIndices) {
        if (modeBudget < 1 || modeCosts == null || modeCosts.isEmpty()) {
            throw new IllegalArgumentException("Budgeted modal requires a positive budget and modes");
        }
        long encoded = 0;
        long base = (long) modeBudget + 1;
        int totalCost = 0;
        int[] counts = new int[modeCosts.size()];
        for (int modeIndex : modeIndices) {
            if (modeIndex < 0 || modeIndex >= modeCosts.size()) {
                throw new IllegalArgumentException("Invalid mode index: " + modeIndex);
            }
            Integer modeCost = modeCosts.get(modeIndex);
            if (modeCost == null || modeCost < 1) {
                throw new IllegalArgumentException("Mode costs must be positive");
            }
            counts[modeIndex]++;
            totalCost += modeCost;
            if (totalCost > modeBudget) {
                throw new IllegalArgumentException("Mode selections exceed the modal budget");
            }
        }
        long place = 1;
        for (int count : counts) {
            encoded += place * count;
            place *= base;
        }
        if (encoded > Integer.MAX_VALUE - 1L) {
            throw new IllegalArgumentException("Modal selection encoding exceeds integer range");
        }
        return (int) (-encoded - 1);
    }

    /** Variable-count / ranged modal encoding ({@code choicesMin}..{@code choicesMax}). */
    public static int encodeModeSelection(int choicesMin, int choicesMax, int[] modeIndices) {
        if (choicesMin == 1 && choicesMax == 1) {
            if (modeIndices.length != 1) {
                throw new IllegalArgumentException("Choose-one requires exactly one mode index");
            }
            return modeIndices[0];
        }
        if (modeIndices.length < choicesMin || modeIndices.length > choicesMax) {
            throw new IllegalArgumentException(
                    "Expected between " + choicesMin + " and " + choicesMax + " mode indices");
        }
        int mask = 0;
        for (int modeIndex : modeIndices) {
            mask |= (1 << modeIndex);
        }
        return -mask;
    }

    /** Encodes an ordered modal selection that may contain repeated mode indices. */
    public static int encodeRepeatedModeSelectionInRange(int choicesMin, int choicesMax, int optionCount,
                                                  int... modeIndices) {
        if (modeIndices.length < choicesMin || modeIndices.length > choicesMax) {
            throw new IllegalArgumentException(
                    "Expected between " + choicesMin + " and " + choicesMax + " mode indices");
        }
        return repeatedEncoding(1, optionCount, modeIndices)
                .orElseThrow(() -> new IllegalArgumentException("Mode selection is too large to encode"));
    }

    /**
     * The encoding of modes that may repeat, one digit for each after {@code leadingDigit}, or empty when there are
     * more of them than an int holds.
     */
    private static OptionalInt repeatedEncoding(int leadingDigit, int optionCount, int... modeIndices) {
        if (optionCount < 1) {
            throw new IllegalArgumentException("optionCount must be positive");
        }
        long encoded = leadingDigit;
        for (int modeIndex : modeIndices) {
            if (modeIndex < 0 || modeIndex >= optionCount) {
                throw new IllegalArgumentException("Invalid mode index: " + modeIndex);
            }
            encoded = encoded * (optionCount + 1L) + modeIndex + 1;
            if (encoded > Integer.MAX_VALUE) {
                return OptionalInt.empty();
            }
        }
        return OptionalInt.of((int) -encoded);
    }

    /**
     * The encoding {@link #decodeModeIndices(int)} reads the modes {@code modeIndices} from, or empty when they aren't
     * a selection this modal allows: too few or too many modes, more than its budget (CR 700.2i), or more repeats than
     * the encoding holds.
     */
    public OptionalInt encodingOf(List<Integer> modeIndices) {
        int[] indices = modeIndices.stream().mapToInt(Integer::intValue).toArray();
        if (isBudgeted()) {
            return modeIndices.stream().mapToInt(modeCosts::get).sum() > modeBudget
                    ? OptionalInt.empty() : OptionalInt.of(encodeModeSelection(this, indices));
        }
        boolean noModes = indices.length == 0 && anyNumberWhenConditionMet;
        if (!noModes && (indices.length < choicesRequired || indices.length > choicesMax)) {
            return OptionalInt.empty();
        }
        return modesMayRepeat && !noModes
                ? repeatedEncoding(variableModeCount() ? 1 : 0, options.size(), indices)
                : OptionalInt.of(encodeModeSelection(this, indices));
    }

    /** Returns the chosen mode indices in card-text order. */
    public List<Integer> decodeModeIndices(int xValue) {
        return decodeModeIndices(xValue, choicesMax);
    }

    /**
     * The modes {@code xValue} selects, of which at most {@code effectiveChoicesMax} may be chosen.
     *
     * @throws IllegalStateException when it selects none this modal allows ({@link #checkModeSelection})
     */
    public List<Integer> decodeModeIndices(int xValue, int effectiveChoicesMax) {
        ModeSelection selection = readSelection(xValue, effectiveChoicesMax);
        if (selection.refusal() != null) {
            throw new IllegalStateException(selection.refusal());
        }
        return selection.modeIndices();
    }

    /**
     * Why {@code xValue} isn't a selection of modes this modal allows, at most {@code effectiveChoicesMax} of them
     * (CR 700.2), or empty when it is.
     */
    public Optional<GameText> checkModeSelection(int xValue, int effectiveChoicesMax) {
        return Optional.ofNullable(readSelection(xValue, effectiveChoicesMax).refusal()).map(GameText::plain);
    }

    /** The modes {@code xValue} selects, or empty when it is no selection of modes this modal allows. */
    public Optional<List<Integer>> selectedModes(int xValue) {
        return Optional.ofNullable(readSelection(xValue, choicesMax).modeIndices());
    }

    /** What an encoding selects: the chosen modes in card-text order, or why it selects none. */
    private record ModeSelection(List<Integer> modeIndices, String refusal) {

        static ModeSelection of(List<Integer> modeIndices) {
            return new ModeSelection(modeIndices, null);
        }

        static ModeSelection refused(String refusal) {
            return new ModeSelection(null, refusal);
        }
    }

    private ModeSelection readSelection(int xValue, int effectiveChoicesMax) {
        if (isBudgeted()) {
            if (xValue >= 0) {
                return ModeSelection.refused("Invalid budgeted mode encoding: " + xValue);
            }
            long encoded = -(long) xValue - 1;
            long base = (long) modeBudget + 1;
            List<Integer> chosen = new java.util.ArrayList<>();
            int totalCost = 0;
            for (int i = 0; i < options.size(); i++) {
                int count = (int) (encoded % base);
                encoded /= base;
                for (int j = 0; j < count; j++) {
                    chosen.add(i);
                    totalCost += modeCosts.get(i);
                }
            }
            if (encoded != 0 || totalCost > modeBudget) {
                return ModeSelection.refused("Invalid budgeted modal selection");
            }
            return ModeSelection.of(chosen);
        }
        if (choicesRequired == 1 && choicesMax == 1) {
            if (xValue < 0 || xValue >= options.size()) {
                return ModeSelection.refused("Invalid mode index: " + xValue);
            }
            return ModeSelection.of(List.of(xValue));
        }
        if (xValue == 0 && anyNumberWhenConditionMet) {
            // "Choose any number instead": the empty selection is encoded as 0 and is only legal when the
            // condition allows the larger number of modes (validated when the spell is cast).
            return ModeSelection.of(List.of());
        }
        if (xValue >= 0) {
            return ModeSelection.refused("Invalid mode bitmask: " + xValue);
        }
        if (modesMayRepeat && variableModeCount()) {
            return decodeRepeatedModeIndices(xValue);
        }
        if (modesMayRepeat) {
            long encoded = -(long) xValue;
            int base = options.size() + 1;
            List<Integer> chosen = new java.util.ArrayList<>(choicesRequired);
            for (int i = 0; i < choicesRequired; i++) {
                long digit = encoded % base;
                if (digit < 1 || digit > options.size()) {
                    return ModeSelection.refused("Invalid repeated mode encoding: " + xValue);
                }
                chosen.add((int) digit - 1);
                encoded /= base;
            }
            if (encoded != 0) {
                return ModeSelection.refused("Invalid repeated mode encoding: " + xValue);
            }
            java.util.Collections.sort(chosen);
            return ModeSelection.of(chosen);
        }
        int mask = -xValue;
        List<Integer> chosen = new java.util.ArrayList<>();
        for (int i = 0; i < options.size(); i++) {
            if ((mask & (1 << i)) != 0) {
                chosen.add(i);
            }
        }
        if (chosen.size() < choicesRequired || chosen.size() > effectiveChoicesMax) {
            return ModeSelection.refused(
                    "Expected between " + choicesRequired + " and " + effectiveChoicesMax
                            + " modes, got " + chosen.size());
        }
        return ModeSelection.of(chosen);
    }

    /** Encodes repeated modal selections using a positional representation that preserves duplicates. */
    public static int encodeRepeatedModeSelection(int optionCount, int... modeIndices) {
        if (modeIndices.length < 1) {
            throw new IllegalArgumentException("At least one mode index is required");
        }
        return repeatedEncoding(0, optionCount, modeIndices)
                .orElseThrow(() -> new IllegalArgumentException("Mode selection does not fit in an integer"));
    }

    public Condition additionalModesCondition() {
        return choicesMaxCondition;
    }

    public int effectiveChoicesMax(boolean additionalModesAllowed) {
        return choicesMaxCondition == null || additionalModesAllowed ? choicesMax : choicesRequired;
    }

    private ModeSelection decodeRepeatedModeIndices(int xValue) {
        long encoded = -(long) xValue;
        if (encoded == 1) {
            if (choicesRequired > 0) {
                return ModeSelection.refused("No modes selected");
            }
            return ModeSelection.of(List.of());
        }
        long base = options.size() + 1L;
        List<Integer> chosen = new java.util.ArrayList<>();
        while (encoded > 1) {
            long digit = encoded % base;
            if (digit == 0 || digit > options.size()) {
                return ModeSelection.refused("Invalid repeated mode encoding: " + xValue);
            }
            chosen.add((int) digit - 1);
            encoded /= base;
        }
        java.util.Collections.sort(chosen);
        if (chosen.size() < choicesRequired || chosen.size() > choicesMax) {
            return ModeSelection.refused(
                    "Expected between " + choicesRequired + " and " + choicesMax + " modes, got " + chosen.size());
        }
        return ModeSelection.of(chosen);
    }

    public boolean allowRepeatedModes() {
        return modesMayRepeat;
    }

    /** True when this modal allows a variable number of modes (e.g. "choose one or more"). */
    public boolean variableModeCount() {
        return choicesMax > choicesRequired;
    }

    public boolean isBudgeted() {
        return modeBudget > 0;
    }

    /**
     * A single selectable mode. A mode may resolve one or more effects (e.g. "Surveil 2, then draw
     * a card" or "each opponent loses 3 life and you gain 3 life"); when chosen, all of the mode's
     * effects are spliced into the spell's resolution in order. The optional {@code targetFilter}
     * overrides the spell's cast-time target filter for this mode.
     * <p>
     * A mode whose effects each target a distinct object (e.g. Choreographed Sparks' "both" mode:
     * copy one instant/sorcery spell AND one creature spell) supplies {@code targetFilters} — one
     * per declared target — instead. When present, the modal cast declares one {@code target()} slot
     * per filter and maps each of the mode's effects (in order) to its own target index.
     * <p>
     * {@code minTargets}/{@code maxTargets}/{@code xScaledTargets} control the target group
     * declared from {@code targetFilter} at unwrap time. Defaults are a single required target
     * ({@code 1, 1, false}). Pass {@code xScaledTargets=true} with {@code minTargets=0} for
     * "up to X target …" modes (Profane Command's fear mode) — the paid X bounds the count via
     * {@link com.github.laxika.magicalvibes.model.Card#targetX}.
     * <p>
     * {@code manaCost} is a per-mode total mana cost that replaces the card's printed cost when this
     * mode is chosen. It is {@code null} for ordinary modals (every mode costs the same) and is used
     * by split cards with fuse (CR 709.3 / CR 702.102c): each half is a mode paying that half's cost
     * and the fuse mode pays both halves combined.
     */
    public record ChooseOneOption(String label, List<CardEffect> effects, TargetFilter targetFilter,
                                  List<TargetFilter> targetFilters, int minTargets, int maxTargets,
                                  boolean xScaledTargets, String manaCost,
                                  Supplier<List<CardEffect>> effectFactory, boolean handOnly, CardType spellType,
                                  boolean distinctTargets) {
        public ChooseOneOption(String label, List<CardEffect> effects, TargetFilter targetFilter,
                               List<TargetFilter> targetFilters, int minTargets, int maxTargets,
                               boolean xScaledTargets, String manaCost,
                               Supplier<List<CardEffect>> effectFactory, boolean handOnly, CardType spellType) {
            this(label, effects, targetFilter, targetFilters, minTargets, maxTargets,
                    xScaledTargets, manaCost, effectFactory, handOnly, spellType, false);
        }
        public ChooseOneOption(String label, List<CardEffect> effects, TargetFilter targetFilter,
                               List<TargetFilter> targetFilters, int minTargets, int maxTargets,
                               boolean xScaledTargets, String manaCost,
                               Supplier<List<CardEffect>> effectFactory, boolean handOnly) {
            this(label, effects, targetFilter, targetFilters, minTargets, maxTargets,
                    xScaledTargets, manaCost, effectFactory, handOnly, null);
        }
        public ChooseOneOption(String label, List<CardEffect> effects, TargetFilter targetFilter,
                               List<TargetFilter> targetFilters, int minTargets, int maxTargets,
                               boolean xScaledTargets, String manaCost,
                               Supplier<List<CardEffect>> effectFactory) {
            this(label, effects, targetFilter, targetFilters, minTargets, maxTargets,
                    xScaledTargets, manaCost, effectFactory, false);
        }

        public ChooseOneOption {
            if (minTargets < 0) {
                throw new IllegalArgumentException("minTargets must be >= 0");
            }
            if (maxTargets < minTargets) {
                throw new IllegalArgumentException("maxTargets must be >= minTargets");
            }
        }

        public ChooseOneOption(String label, List<CardEffect> effects, TargetFilter targetFilter,
                               List<TargetFilter> targetFilters, int minTargets, int maxTargets,
                               boolean xScaledTargets, String manaCost) {
            this(label, effects, targetFilter, targetFilters, minTargets, maxTargets,
                    xScaledTargets, manaCost, null);
        }

        public ChooseOneOption(String label, CardEffect effect) {
            this(label, List.of(effect), null, null, 1, 1, false, null, null);
        }

        public ChooseOneOption(String label, CardEffect effect, TargetFilter targetFilter) {
            this(label, List.of(effect), targetFilter, null, 1, 1, false, null, null);
        }

        public ChooseOneOption(String label, List<CardEffect> effects) {
            this(label, effects, null, null, 1, 1, false, null, null);
        }

        public ChooseOneOption(String label, List<CardEffect> effects, TargetFilter targetFilter) {
            this(label, effects, targetFilter, null, 1, 1, false, null, null);
        }

        /** Multi-target mode: one target filter per effect, mapped positionally. */
        public ChooseOneOption(String label, List<CardEffect> effects, List<TargetFilter> targetFilters) {
            this(label, effects, null, targetFilters, 1, 1, false, null, null);
        }

        /** A single-effect mode that creates a fresh effect for each repeated selection. */
        public static ChooseOneOption withEffectFactory(String label, Supplier<? extends CardEffect> factory,
                                                        TargetFilter targetFilter) {
            CardEffect template = factory.get();
            return new ChooseOneOption(label, List.of(template), targetFilter, null,
                    1, 1, false, null, () -> List.of(factory.get()));
        }

        /**
         * Mode whose target count scales with the spell's paid X ("up to X target creatures …").
         * {@code cap} is only a sanity ceiling; the effective max is {@code min(X, cap)}.
         */
        public static ChooseOneOption upToXTargets(String label, CardEffect effect, TargetFilter filter, int cap) {
            return new ChooseOneOption(label, List.of(effect), filter, null, 0, cap, true, null, null);
        }

        /** A mode whose target count is exactly the spell's paid X value. */
        public static ChooseOneOption exactlyXTargets(String label, CardEffect effect,
                                                       TargetFilter filter, int cap) {
            return new ChooseOneOption(label, List.of(effect), filter, null, cap, cap, true, null);
        }

        /** This mode with its own total mana cost (split-card half / fuse mode). */
        public ChooseOneOption withManaCost(String manaCost) {
            return new ChooseOneOption(label, effects, targetFilter, targetFilters,
                    minTargets, maxTargets, xScaledTargets, manaCost, effectFactory, handOnly, spellType, distinctTargets);
        }

        /** Restricts this mode to casting the card from hand, as with fuse. */
        public ChooseOneOption onlyFromHand() {
            return new ChooseOneOption(label, effects, targetFilter, targetFilters,
                    minTargets, maxTargets, xScaledTargets, manaCost, effectFactory, true, spellType, distinctTargets);
        }

        /** Sets the spell type of a split half on the stack. */
        public ChooseOneOption withSpellType(CardType spellType) {
            return new ChooseOneOption(label, effects, targetFilter, targetFilters,
                    minTargets, maxTargets, xScaledTargets, manaCost, effectFactory, handOnly, spellType, distinctTargets);
        }

        /**
         * Marks this mode's targets as required to be different objects even when its target clauses
         * use different filters, as with "deals damage to any other target" (Special Move's Foot Toss).
         */
        public ChooseOneOption withDistinctTargets() {
            return new ChooseOneOption(label, effects, targetFilter, targetFilters,
                    minTargets, maxTargets, xScaledTargets, manaCost, effectFactory, handOnly, spellType, true);
        }

        /** Returns fresh effects when this mode supports repeated selection. */
        public List<CardEffect> effectsForSelection() {
            return effectFactory == null ? effects : effectFactory.get();
        }

        /** Backward-compatible accessor for single-effect modes (returns the first effect). */
        public CardEffect effect() {
            return effects.getFirst();
        }
    }
}
