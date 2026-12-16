package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * A player's mana pool (CR 106.4): a count of each kind of {@link ManaUnit}, with its color, spending restriction,
 * riders, provenance and expiry (CR 106.6). {@link #get(ManaColor)} and {@link #getTotal()} count unrestricted mana;
 * restricted mana, mana from a source with a trait and mana carrying a rider are read with
 * {@link #getRestrictedMana}, {@link #getSourceMana} and {@link #getRiderMana}, or any unit with {@link #count}.
 * Costs are paid from it through {@link ManaCost}, which spends the units its {@link ManaPaymentSolver} picks.
 */
public class ManaPool {

    /** The mana units in this pool, each with its restriction, riders, provenance and expiry. */
    private final ManaUnitStore units;
    /**
     * How many units carrying each copy rider were spent since the spell or ability they paid for last claimed them
     * ({@link #takeSpentCopyGrantingMana}). Each unit is its own delayed trigger (CR 106.6).
     */
    private final EnumMap<ManaCopyRider, Integer> spentCopyRiderMana = new EnumMap<>(ManaCopyRider.class);
    /**
     * The units carrying a rider other than a copy rider spent on each spell's payments, by the spell's card id, until
     * the spell claims them as it becomes cast ({@link #takeSpentSpellRiderMana}) or its cast is forgotten
     * ({@link #forgetSpentSpellRiderMana}).
     */
    private final Map<UUID, LinkedHashMap<ManaUnit, Integer>> spentSpellRiderMana = new LinkedHashMap<>();
    /** Traits whose mana the payment in progress spends last, keeping it for a later part of the cost. */
    private final EnumSet<ManaSourceTrait> keptTraits = EnumSet.noneOf(ManaSourceTrait.class);
    /** The spend logs open on this pool, innermost last; every spent unit is recorded in each. */
    private final List<SpendLog> openSpendLogs = new ArrayList<>();

    public ManaPool() {
        units = new ManaUnitStore();
    }

    /** Merges mana with its restrictions, original sources and associated effects (CR 106.13). */
    public void addManaFrom(ManaPool source) {
        if (source == this) return;
        units.addAll(source.units);
    }

    /** Copy constructor for deep-copying game state during AI simulation. */
    public ManaPool(ManaPool source) {
        units = new ManaUnitStore(source.units);
        keptTraits.addAll(source.keptTraits);
        spentCopyRiderMana.putAll(source.spentCopyRiderMana);
        source.spentSpellRiderMana.forEach((spellId, spent) ->
                spentSpellRiderMana.put(spellId, new LinkedHashMap<>(spent)));
    }

    public void add(ManaColor color) {
        units.adjust(color, 1);
    }

    public void add(ManaColor color, int amount) {
        units.adjust(color, amount);
    }

    /** Adds {@code amount} mana of {@code color} produced by a source with {@code provenance}. */
    public void add(ManaColor color, int amount, ManaProvenance provenance) {
        units.add(ManaUnit.of(color, provenance), amount);
    }

    /**
     * Records that up to {@code amount} units of {@code color} mana already in this pool came from a source
     * with {@code trait}, choosing the most recently added unrestricted units without it. For producers that add
     * mana first and learn its source afterwards; adding the mana with its {@link ManaProvenance} is preferred.
     */
    public void recordSource(ManaColor color, int amount, ManaSourceTrait trait) {
        if (color == null || amount <= 0) {
            return;
        }
        units.rewriteNewest(unit -> unit.color() == color && unit.isUnrestricted() && !unit.has(trait),
                unit -> unit.withProvenance(unit.provenance().with(trait)), amount);
    }

    /** Spends one mana produced by a source that could produce two or more colors. */
    public void removeMulticoloredSourceMana() {
        if (getSourceManaTotal(ManaSourceTrait.MULTICOLORED) < 1) {
            throw new IllegalStateException("No multicolored-source mana available");
        }
        spendMatching(unit -> unit.has(ManaSourceTrait.MULTICOLORED), 1);
    }

    /** A pool holding only this pool's units from a source with {@code trait}. */
    private ManaPool copyUnitsWith(ManaSourceTrait trait) {
        ManaPool copy = new ManaPool();
        units.asMap().forEach((unit, amount) -> {
            if (unit.has(trait)) {
                copy.units.add(unit, amount);
            }
        });
        return copy;
    }

    /**
     * Runs {@code payment} spending mana from a source with {@code trait} only after all other mana of the same
     * color, so it stays available for a later part of the cost (snow mana for a later {S}).
     */
    public void keepingForLater(ManaSourceTrait trait, Runnable payment) {
        boolean added = keptTraits.add(trait);
        try {
            payment.run();
        } finally {
            if (added) {
                keptTraits.remove(trait);
            }
        }
    }

    /** A payment pool containing only the Treasure-produced mana in this pool. */
    private ManaPool copyForTreasurePayment() {
        return copyUnitsWith(ManaSourceTrait.TREASURE);
    }

    public boolean canPayWithTreasureMana(ManaCost cost, ManaSpendContext context, int xValue) {
        return cost.canPay(copyForTreasurePayment(), context, xValue);
    }

    /** Pays a cost from Treasure-produced mana only, spending the same units from this pool. */
    public void payWithTreasureMana(ManaCost cost, ManaSpendContext context, int xValue) {
        ManaPool treasurePaymentPool = copyForTreasurePayment();
        if (!cost.canPay(treasurePaymentPool, context, xValue)) {
            throw new IllegalStateException("Not enough Treasure mana to pay cost");
        }
        spendUnits(treasurePaymentPool.recordSpending(() -> cost.pay(treasurePaymentPool, context, xValue)),
                context);
    }

    public boolean canPayWithTreasureManaAfterReduction(ManaCost cost, ManaSpendContext context,
                                                        ManaCost reduction) {
        return cost.canPayAfterReduction(copyForTreasurePayment(), context, reduction, 0);
    }

    public void payWithTreasureManaAfterReduction(ManaCost cost, ManaSpendContext context, ManaCost reduction) {
        ManaPool treasurePaymentPool = copyForTreasurePayment();
        if (!cost.canPayAfterReduction(treasurePaymentPool, context, reduction, 0)) {
            throw new IllegalStateException("Not enough Treasure mana to pay cost");
        }
        spendUnits(treasurePaymentPool.recordSpending(
                () -> cost.payAfterReduction(treasurePaymentPool, context, reduction, 0)), context);
    }

    private Comparator<ManaUnit> spendOrder() {
        return ManaUnitStore.spendOrder(keptTraits, Set.of());
    }

    /** Spends {@code amount} units matching {@code filter} in spend order, recording them in open spend logs. */
    private void spendMatching(Predicate<ManaUnit> filter, int amount) {
        recordSpent(units.spend(filter, spendOrder(), amount));
    }

    private void recordSpent(Map<ManaUnit, Integer> spent) {
        for (SpendLog log : openSpendLogs) {
            spent.forEach(log::spent);
        }
        spent.forEach((unit, amount) -> {
            for (ManaRider rider : unit.riders()) {
                if (rider instanceof ManaRider.Copy copy) {
                    spentCopyRiderMana.merge(copy.kind(), amount, Integer::sum);
                }
            }
        });
    }

    /**
     * Keeps the units of {@code spent} that carry a rider other than a copy rider for the spell {@code context} pays
     * for, when it pays for one, until that spell claims them as it becomes cast ({@link #takeSpentSpellRiderMana}).
     */
    public void keepSpellRiderMana(ManaSpendContext context, ManaPayment spent) {
        if (context.purpose() != ManaSpendContext.Purpose.SPELL || context.source() == null) {
            return;
        }
        spent.units().forEach((unit, amount) -> {
            if (unit.riders().stream().anyMatch(rider -> !(rider instanceof ManaRider.Copy))) {
                spentSpellRiderMana.computeIfAbsent(context.source().getId(), ignored -> new LinkedHashMap<>())
                        .merge(unit, amount, Integer::sum);
            }
        });
    }

    /**
     * Returns the units carrying a rider other than a copy rider spent on the payments for the spell with any of the
     * cards {@code spellIds}, its faces ({@link #keepSpellRiderMana}), and forgets them. The spell claims them as it
     * becomes cast, once every part of its total cost is paid, and their riders apply to it, one effect per unit
     * (CR 106.6).
     */
    public ManaPayment takeSpentSpellRiderMana(UUID... spellIds) {
        Map<ManaUnit, Integer> taken = new LinkedHashMap<>();
        for (UUID spellId : spellIds) {
            Map<ManaUnit, Integer> spent = spellId == null ? null : spentSpellRiderMana.remove(spellId);
            if (spent != null) {
                spent.forEach((unit, amount) -> taken.merge(unit, amount, Integer::sum));
            }
        }
        return taken.isEmpty() ? ManaPayment.NONE : new ManaPayment(taken);
    }

    /** Forgets the rider mana kept for a cast of the card {@code spellId} that won't claim it. */
    public void forgetSpentSpellRiderMana(UUID spellId) {
        spentSpellRiderMana.remove(spellId);
    }

    /**
     * Returns how many units carrying the {@code kind} copy rider were spent since the last claim, and resets that
     * count. The spell or ability those units paid for claims them right after its payment; units spent on anything
     * the rider doesn't match (a mana ability, a tax, a spell outside the rider's filter) are discarded with
     * {@link #discardSpentCopyGrantingMana}, since their trigger never fires.
     */
    public int takeSpentCopyGrantingMana(ManaCopyRider kind) {
        Integer spent = spentCopyRiderMana.remove(kind);
        return spent == null ? 0 : spent;
    }

    /** Discards every spent copy-rider unit not yet claimed. */
    public void discardSpentCopyGrantingMana() {
        spentCopyRiderMana.clear();
    }

    /**
     * Spends exactly the units of {@code payment} from this pool, as when a payment made from a copy holding
     * part of this pool's mana (Treasure mana, basic-land mana) is carried over.
     *
     * @throws IllegalStateException if the pool lacks one of the units
     */
    public void spendUnits(ManaPayment payment) {
        payment.units().forEach((unit, amount) -> {
            if (units.count(candidate -> candidate.equals(unit)) < amount) {
                throw new IllegalStateException("The pool lacks " + amount + " of " + unit);
            }
        });
        payment.units().forEach((unit, amount) -> spendMatching(candidate -> candidate.equals(unit), amount));
    }

    /** As {@link #spendUnits(ManaPayment)}, for the payment {@code context} describes ({@link #keepSpellRiderMana}). */
    public void spendUnits(ManaPayment payment, ManaSpendContext context) {
        spendUnits(payment);
        keepSpellRiderMana(context, payment);
    }

    /**
     * Opens a spend log: until the matching {@link #endSpendLog()}, every unit spent from this pool is recorded
     * in it. Logs nest; each records every spend made while it is open. Always close it in a {@code finally}.
     */
    public void beginSpendLog() {
        openSpendLogs.add(new SpendLog());
    }

    /**
     * Closes the most recently opened spend log and returns the units spent while it was open. Mana spent as
     * though it were another color (CR 609.4b) is recorded as the mana it is.
     */
    public ManaPayment endSpendLog() {
        if (openSpendLogs.isEmpty()) {
            throw new IllegalStateException("No spend log is open");
        }
        return openSpendLogs.removeLast().payment();
    }

    /** Runs {@code payment} inside a spend log and returns the units it spent. */
    public ManaPayment recordSpending(Runnable payment) {
        beginSpendLog();
        boolean paid = false;
        try {
            payment.run();
            paid = true;
        } finally {
            if (!paid) {
                endSpendLog();
            }
        }
        return endSpendLog();
    }

    /** The units spent while a spend log is open. */
    private static final class SpendLog {

        private final LinkedHashMap<ManaUnit, Integer> spent = new LinkedHashMap<>();

        void spent(ManaUnit unit, int amount) {
            spent.merge(unit, amount, Integer::sum);
        }

        ManaPayment payment() {
            return new ManaPayment(spent);
        }
    }

    public void clear() {
        units.clear();
        spentCopyRiderMana.clear();
        spentSpellRiderMana.clear();
    }

    public int get(ManaColor color) {
        return units.count(color);
    }

    public int getTotal() {
        return units.total();
    }

    /**
     * Inflation of {@link #getTotal()} from sources whose mana abilities are mutually
     * exclusive (only one ability activates per tap). Always 0 for a plain pool;
     * overridden by {@link VirtualManaPool}.
     */
    public int getFlexibleOvercount() {
        return 0;
    }

    /**
     * Inflation of {@link #get(ManaColor)} for the given color from a single source
     * with multiple abilities producing that color. Always 0 for a plain pool;
     * overridden by {@link VirtualManaPool}.
     */
    public int getPerColorOvercount(ManaColor color) {
        return 0;
    }

    /** Every unit of mana in this pool, restricted mana included. */
    public int getTotalAllMana() {
        return units.totalAll();
    }

    /** Units of mana in this pool matching {@code filter}. */
    public int count(Predicate<ManaUnit> filter) {
        return units.count(filter);
    }

    /**
     * Mana per color, restricted mana and colorless included. Used to snapshot the pool before and after a
     * payment so the exact types and amounts spent can be noted.
     */
    public EnumMap<ManaColor, Integer> getAllManaTotals() {
        EnumMap<ManaColor, Integer> totals = getColoredManaTotals();
        int colored = 0;
        for (int value : totals.values()) {
            colored += value;
        }
        totals.put(ManaColor.COLORLESS, getTotalAllMana() - colored);
        return totals;
    }

    /**
     * Spends one mana of {@code color}, the unit {@link ManaUnitStore#spendOrder spend order} picks, and records
     * it in every open spend log.
     *
     * @throws IllegalStateException if the pool holds no mana of that color
     */
    public void remove(ManaColor color) {
        removeMatching(color, unit -> unit.color() == color);
    }

    /**
     * Spends one unit of {@code color} mana matching {@code filter}, the one {@link ManaUnitStore#spendOrder spend
     * order} picks, as {@link #remove(ManaColor)} does.
     *
     * @throws IllegalStateException if no such unit is in the pool
     */
    void removeMatching(ManaColor color, Predicate<ManaUnit> filter) {
        spendMatching(unit -> unit.color() == color && unit.isUnrestricted() && filter.test(unit), 1);
    }

    /** Spends up to {@code amount} mana of {@code color} that creatures produced. */
    public void removeCreatureMana(ManaColor color, int amount) {
        int available = getSourceMana(ManaSourceTrait.CREATURE, color);
        spendMatching(unit -> unit.color() == color && unit.has(ManaSourceTrait.CREATURE),
                Math.min(Math.max(0, amount), available));
    }

    /**
     * Returns a fresh pool holding only the ordinary mana that was produced by life-loss abilities, with its
     * provenance and this pool's spending permissions, for paying a spell cast through a permission that accepts
     * no other mana. Pay from it inside a {@link #beginSpendLog() spend log} and hand the result to
     * {@link #spendUnits}.
     */
    public ManaPool lifeLossAbilityManaPool() {
        return copyUnitsWith(ManaSourceTrait.LIFE_LOSS_ABILITY);
    }

    /** Adds {@code amount} units of {@code unit} to the pool. */
    public void add(ManaUnit unit, int amount) {
        units.add(unit, amount);
    }

    /**
     * Spends {@code amount} units equal to {@code unit} but for their expiry, those that expire soonest first (so a
     * Karn's mana that lasts until end of turn is kept), recording them in every open spend log.
     *
     * @throws IllegalStateException if the pool holds fewer of them
     */
    void spend(ManaUnit unit, int amount) {
        ManaUnit kind = unit.withExpiry(ManaExpiry.STEP);
        spendMatching(candidate -> candidate.withExpiry(ManaExpiry.STEP).equals(kind), amount);
    }

    /**
     * Puts {@code rider} on up to {@code amount} unrestricted units of {@code color} already in this pool that
     * don't carry it, the most recently added kind first: for producers that add their mana first and describe
     * its rider afterwards. A replacement effect that changes the mana produced keeps the rider on all of it
     * (CR 106.6a).
     */
    public void addRider(ManaColor color, int amount, ManaRider rider) {
        if (color == null || amount <= 0) {
            return;
        }
        units.rewriteNewest(unit -> unit.color() == color && unit.isUnrestricted() && !unit.has(rider),
                unit -> unit.withRider(rider), amount);
    }

    /** Units of mana in this pool carrying {@code rider}. */
    public int getRiderManaTotal(ManaRider rider) {
        return units.count(unit -> unit.has(rider));
    }

    /** Units of {@code color} mana in this pool carrying {@code rider}. */
    public int getRiderMana(ManaRider rider, ManaColor color) {
        return units.count(unit -> unit.color() == color && unit.has(rider));
    }

    /** Every distinct rider the mana in this pool carries. */
    public Set<ManaRider> getRiders() {
        Set<ManaRider> riders = new HashSet<>();
        units.asMap().keySet().forEach(unit -> riders.addAll(unit.riders()));
        return riders;
    }

    /** Every distinct restriction the mana units in this pool carry. */
    public Set<ManaRestriction> getUnitRestrictions() {
        Set<ManaRestriction> restrictions = new HashSet<>();
        units.asMap().keySet().forEach(unit -> {
            if (!unit.isUnrestricted()) {
                restrictions.add(unit.restriction());
            }
        });
        return restrictions;
    }

    /**
     * Puts {@code restriction} on the unrestricted units added to this pool since {@code before}, a copy of
     * {@link #getUnits()} taken then, keeping every other property: for producers whose mana arrives through another
     * ability and is restricted afterwards (a land tapped through Piracy).
     */
    public void restrictAddedSince(Map<ManaUnit, Integer> before, ManaRestriction restriction) {
        Map<ManaUnit, Integer> added = new LinkedHashMap<>();
        units.asMap().forEach((unit, amount) -> {
            int increase = amount - before.getOrDefault(unit, 0);
            if (increase > 0 && unit.isUnrestricted()) {
                added.put(unit, increase);
            }
        });
        added.forEach((unit, amount) -> {
            units.take(unit, amount);
            units.add(unit.withRestriction(restriction), amount);
        });
    }

    /** Units of {@code color} mana in this pool that carry a restriction matching {@code restriction}. */
    public int getRestrictedMana(Predicate<ManaRestriction> restriction, ManaColor color) {
        return units.count(unit -> unit.color() == color && !unit.isUnrestricted()
                && restriction.test(unit.restriction()));
    }

    /** Units of mana in this pool that carry a restriction matching {@code restriction}. */
    public int getRestrictedManaTotal(Predicate<ManaRestriction> restriction) {
        return units.count(unit -> !unit.isUnrestricted() && restriction.test(unit.restriction()));
    }

    /** Units of {@code color} mana in this pool from a source with {@code trait}, restricted mana included. */
    public int getSourceMana(ManaSourceTrait trait, ManaColor color) {
        return units.count(unit -> unit.color() == color && unit.has(trait));
    }

    /** Units of mana in this pool from a source with {@code trait}, restricted mana included. */
    public int getSourceManaTotal(ManaSourceTrait trait) {
        return units.count(unit -> unit.has(trait));
    }

    /** {@link #getSourceMana} for every color. */
    public EnumMap<ManaColor, Integer> getSourceManaByColor(ManaSourceTrait trait) {
        EnumMap<ManaColor, Integer> byColor = new EnumMap<>(ManaColor.class);
        for (ManaColor color : ManaColor.values()) {
            byColor.put(color, getSourceMana(trait, color));
        }
        return byColor;
    }

    /** Unrestricted mana of {@code color} that expires at {@code expiry}. */
    public int get(ManaColor color, ManaExpiry expiry) {
        return units.count(color, expiry);
    }

    /** Every unit of mana in this pool with its count, in the order the units arrived. */
    public Map<ManaUnit, Integer> getUnits() {
        return units.asMap();
    }

    /** Adds mana that survives step and phase ends until the end of the turn. */
    public void addPersistentMana(ManaColor color, int amount) {
        add(new ManaUnit(color, ManaExpiry.END_OF_TURN), amount);
    }

    /** Adds mana that survives step and phase ends until the current combat ends. */
    public void addManaUntilEndOfCombat(ManaColor color, int amount) {
        add(new ManaUnit(color, ManaExpiry.END_OF_COMBAT), amount);
    }

    /**
     * Turns the colored mana that empties at the end of this step into colorless mana, except mana of
     * {@code unconvertedColors}, keeping every other property (CR 106.6).
     */
    public void convertNonPersistentManaToColorless(Set<ManaColor> unconvertedColors) {
        convertNonPersistentManaTo(ManaColor.COLORLESS, unconvertedColors);
    }

    /**
     * Turns the mana that empties at the end of this step into {@code replacementColor} mana, except mana of
     * {@code unconvertedColors}, keeping every other property (CR 106.6).
     */
    public void convertNonPersistentManaTo(ManaColor replacementColor, Set<ManaColor> unconvertedColors) {
        for (ManaColor color : ManaColor.values()) {
            if (color != replacementColor && !unconvertedColors.contains(color)) {
                recolorDraining(color, replacementColor);
            }
        }
    }

    /** Changes every unit of {@code color} that empties at the end of this step to {@code replacementColor}. */
    private void recolorDraining(ManaColor color, ManaColor replacementColor) {
        units.takeAll(unit -> unit.color() == color && unit.expiry() == ManaExpiry.STEP)
                .forEach((unit, amount) -> units.add(unit.withColor(replacementColor), amount));
    }

    /**
     * Empties the mana that expires at the end of the current step or phase (CR 106.4). Mana that
     * lasts until end of combat or end of turn stays.
     *
     * @return whether any mana was drained
     */
    public boolean drainNonPersistent() {
        return drainNonPersistent(Set.of());
    }

    /**
     * Empties the mana that expires at the end of the current step or phase (CR 106.4), except mana
     * of the given colors. A spell is cast within one step, so the rider mana kept for a cast that never claimed it
     * ({@link #keepSpellRiderMana}) is forgotten too.
     *
     * @param protectedColors colors whose mana stays
     * @return whether any mana was drained
     */
    public boolean drainNonPersistent(Set<ManaColor> protectedColors) {
        int totalBefore = getTotalAllMana();
        for (ManaColor color : ManaColor.values()) {
            if (!protectedColors.contains(color)) {
                units.takeAll(unit -> unit.color() == color && unit.expiry() == ManaExpiry.STEP);
            }
        }
        spentSpellRiderMana.clear();
        return totalBefore != getTotalAllMana();
    }

    /**
     * Ends the "until end of turn" duration of the mana in this pool: it now empties at the end of the
     * current step like ordinary mana, so the cleanup step's drain removes it.
     */
    public void clearPersistentMana() {
        shortenExpiry(ManaExpiry.END_OF_TURN);
    }

    /**
     * Ends the "until end of combat" duration of the mana in this pool: it now empties at the end of
     * the current step like ordinary mana, so the end of combat step's drain removes it.
     */
    public void clearCombatMana() {
        shortenExpiry(ManaExpiry.END_OF_COMBAT);
    }

    private void shortenExpiry(ManaExpiry ended) {
        units.replaceUnits(unit -> unit.expiry() == ended ? unit.withExpiry(ManaExpiry.STEP) : unit);
    }

    public Map<String, Integer> toMap() {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (ManaColor color : ManaColor.values()) {
            map.put(color.getCode(), units.count(unit -> unit.color() == color));
        }
        return map;
    }

    /** Colored mana per color, restricted mana included. */
    public EnumMap<ManaColor, Integer> getColoredManaTotals() {
        EnumMap<ManaColor, Integer> totals = new EnumMap<>(ManaColor.class);
        for (ManaColor color : ManaColor.values()) {
            if (color == ManaColor.COLORLESS) {
                continue;
            }
            int amount = units.count(unit -> unit.color() == color);
            totals.put(color, amount);
        }
        return totals;
    }

    /**
     * Counts distinct colors of mana spent between two snapshots, including convoke contributions.
     * Colorless mana does not count toward Converge.
     */
    public static int countDistinctColoredManaSpent(EnumMap<ManaColor, Integer> before,
                                                   EnumMap<ManaColor, Integer> after,
                                                   Collection<ManaColor> convokeContributions) {
        EnumSet<ManaColor> colorsSpent = EnumSet.noneOf(ManaColor.class);
        for (ManaColor color : ManaColor.values()) {
            if (color == ManaColor.COLORLESS) {
                continue;
            }
            int spent = before.getOrDefault(color, 0) - after.getOrDefault(color, 0);
            if (spent > 0) {
                colorsSpent.add(color);
            }
        }
        if (convokeContributions != null) {
            for (ManaColor color : convokeContributions) {
                if (color != null && color != ManaColor.COLORLESS) {
                    colorsSpent.add(color);
                }
            }
        }
        return colorsSpent.size();
    }

    /**
     * Returns the set of colors of mana spent between two snapshots, including convoke
     * contributions. Colorless is never included. Used by "if {C} was spent to cast this
     * spell" effects (e.g. Repel Intruders).
     */
    public static EnumSet<ManaColor> coloredManaColorsSpent(EnumMap<ManaColor, Integer> before,
                                                            EnumMap<ManaColor, Integer> after,
                                                            Collection<ManaColor> convokeContributions) {
        EnumSet<ManaColor> colorsSpent = EnumSet.noneOf(ManaColor.class);
        colorsSpent.addAll(coloredManaSpent(before, after, convokeContributions).keySet());
        return colorsSpent;
    }

    /**
     * Returns the amount of each color of mana spent between two snapshots, including convoke
     * contributions. Colorless is never included.
     */
    public static EnumMap<ManaColor, Integer> coloredManaSpent(EnumMap<ManaColor, Integer> before,
                                                               EnumMap<ManaColor, Integer> after,
                                                               Collection<ManaColor> convokeContributions) {
        EnumMap<ManaColor, Integer> manaSpent = new EnumMap<>(ManaColor.class);
        for (ManaColor color : ManaColor.values()) {
            if (color == ManaColor.COLORLESS) {
                continue;
            }
            int spent = before.getOrDefault(color, 0) - after.getOrDefault(color, 0);
            if (spent > 0) {
                manaSpent.put(color, spent);
            }
        }
        if (convokeContributions != null) {
            for (ManaColor color : convokeContributions) {
                if (color != null && color != ManaColor.COLORLESS) {
                    manaSpent.merge(color, 1, Integer::sum);
                }
            }
        }
        return manaSpent;
    }

    /** Records colored and colorless mana spent on a spell without treating colorless as a color. */
    public static EnumMap<ManaColor, Integer> manaSpentByColorIncludingColorless(
            EnumMap<ManaColor, Integer> before, EnumMap<ManaColor, Integer> after,
            Collection<ManaColor> convokeContributions) {
        EnumMap<ManaColor, Integer> spent = coloredManaSpent(before, after, convokeContributions);
        int colorless = before.getOrDefault(ManaColor.COLORLESS, 0)
                - after.getOrDefault(ManaColor.COLORLESS, 0);
        if (colorless > 0) {
            spent.put(ManaColor.COLORLESS, colorless);
        }
        return spent;
    }
}
