package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

public class ManaPool {

    /**
     * The mana units in this pool, each with its restriction, riders, provenance and expiry. Mana whose
     * restriction is still kept in a bucket below is not among them yet.
     */
    private final ManaUnitStore units;
    /**
     * The riders that fire for the payment in progress (CR 106.6), as the engine decided for what is being
     * paid for: mana carrying one is spent first, mana whose riders can't fire last. Empty outside a payment.
     */
    private Set<ManaRider> firingRiders = Set.of();
    /**
     * The restrictions of the mana units the payment in progress may spend, as the engine judged them for what is
     * being paid for (CR 106.6), or {@code null} outside such a payment; see {@link #accepts}.
     */
    private Set<ManaRestriction> paymentAcceptance;
    /**
     * How many units carrying each copy rider were spent since the spell or ability they paid for last claimed them
     * ({@link #takeSpentCopyGrantingMana}). Each unit is its own delayed trigger (CR 106.6a).
     */
    private final EnumMap<ManaCopyRider, Integer> spentCopyRiderMana = new EnumMap<>(ManaCopyRider.class);
    /** Traits whose mana the payment in progress spends last, keeping it for a later part of the cost. */
    private final EnumSet<ManaSourceTrait> keptTraits = EnumSet.noneOf(ManaSourceTrait.class);
    /** The spend logs open on this pool, innermost last; every spent unit is recorded in each. */
    private final List<SpendLog> openSpendLogs = new ArrayList<>();
    private boolean snowManaSpendableAsAnyColor;
    /** Mana spendable only to cast artifact spells or activate any ability (Guidelight Optimizer). */
    private final EnumMap<ManaColor, Integer> artifactSpellOrAbilityOnlyMana = new EnumMap<>(ManaColor.class);
    /** Guidelight Optimizer mana temporarily promoted into the regular pool during ability payment. */
    private final EnumMap<ManaColor, Integer> promotedArtifactSpellOrAbilityOnlyMana = new EnumMap<>(ManaColor.class);
    /**
     * Tag on the subset of {@link #artifactSpellOrAbilityOnlyMana} that is only barred from casting
     * nonartifact spells (Hydraulic Helper), so it can also pay costs that aren't spells, such as Mana
     * Leak's. May transiently exceed the bucket while the bucket is promoted; reads clamp it.
     */
    private final EnumMap<ManaColor, Integer> nonartifactSpellProhibitedMana = new EnumMap<>(ManaColor.class);
    /** Nonartifact-spell-prohibited mana temporarily promoted during a resolution-time cost payment. */
    private final EnumMap<ManaColor, Integer> promotedNonartifactSpellProhibitedMana = new EnumMap<>(ManaColor.class);
    private int artifactOnlyColorless;
    /** Per-color mana spendable only to cast artifact spells or activate abilities of artifacts (Vedalken Engineer). */
    private final EnumMap<ManaColor, Integer> artifactOnlyMana = new EnumMap<>(ManaColor.class);
    /** Per-color mana spendable only to cast artifact spells. */
    private final EnumMap<ManaColor, Integer> artifactSpellOnlyMana = new EnumMap<>(ManaColor.class);
    /** Colorless mana spendable only to cast artifact spells. */
    private int artifactSpellOnlyColorless;
    /** Colorless mana spendable only to activate abilities of artifacts (Soldevi Machinist). */
    private int artifactAbilityOnlyColorless;
    /** Per-color mana spendable only to activate abilities of artifacts. */
    private final EnumMap<ManaColor, Integer> artifactAbilityOnlyMana = new EnumMap<>(ManaColor.class);
    /** Colorless mana that can't be spent to cast nonartifact spells (Powerstone tokens). */
    private int powerstoneOnlyColorless;
    /** The subset of Powerstone mana that survives step and phase transitions until end of turn. */
    private int persistentPowerstoneOnlyColorless;
    private int myrOnlyColorless;
    /**
     * Permission flag (not mana): while set, white mana in this pool may additionally be spent to pay
     * red mana costs (Sunglasses of Urza — "you may spend white mana as though it were red mana"). Set
     * from board state at the payment/affordability sites; honored by {@link ManaCost#canPay}/{@code pay}.
     */
    private boolean whiteSpendableAsRed;
    /**
     * Permission flag (not mana): while set, white mana in this pool may be spent as mana of any
     * color, and every other mana may be spent only as though it were colorless (Celestial Dawn).
     * Set from board state at the payment/affordability sites; honored by
     * {@link ManaCost#canPay}/{@code pay}, which rewrite the pool accordingly before paying.
     */
    private boolean whiteSpendableAsAnyColor;
    /** Permission flag: white mana in this pool may additionally pay any colored requirement. */
    private boolean whiteSpendableAsAnyColorWithoutRestriction;
    /** Permission flag: all mana in this pool may be spent as though it were mana of any color. */
    private boolean allManaSpendableAsAnyColor;
    /** Permission flag (not mana): while set, blue mana in this pool may additionally pay any
     * colored requirement of an activated ability of the current source creature. */
    private boolean blueSpendableAsAnyColorForActivatedAbilities;
    /** Permission flag (not mana): while set, all mana in this pool may pay colored requirements
     * of an activated ability of the current source creature. */
    private boolean allManaSpendableAsAnyColorForActivatedAbilities;

    public ManaPool() {
        units = new ManaUnitStore();
        for (ManaColor color : ManaColor.values()) {
            artifactSpellOrAbilityOnlyMana.put(color, 0);
            promotedArtifactSpellOrAbilityOnlyMana.put(color, 0);
            nonartifactSpellProhibitedMana.put(color, 0);
            promotedNonartifactSpellProhibitedMana.put(color, 0);
            artifactOnlyMana.put(color, 0);
            artifactSpellOnlyMana.put(color, 0);
        }
    }

    /** Merges mana with its restrictions, original sources and associated effects (CR 106.13). */
    public void addManaFrom(ManaPool source) {
        if (source == this) return;
        units.addAll(source.units);
        mergeMana(artifactSpellOrAbilityOnlyMana, source.artifactSpellOrAbilityOnlyMana);
        mergeMana(promotedArtifactSpellOrAbilityOnlyMana, source.promotedArtifactSpellOrAbilityOnlyMana);
        mergeMana(nonartifactSpellProhibitedMana, source.nonartifactSpellProhibitedMana);
        mergeMana(promotedNonartifactSpellProhibitedMana, source.promotedNonartifactSpellProhibitedMana);
        mergeMana(artifactOnlyMana, source.artifactOnlyMana);
        mergeMana(artifactSpellOnlyMana, source.artifactSpellOnlyMana);
        mergeMana(artifactAbilityOnlyMana, source.artifactAbilityOnlyMana);
        artifactOnlyColorless += source.artifactOnlyColorless;
        artifactSpellOnlyColorless += source.artifactSpellOnlyColorless;
        artifactAbilityOnlyColorless += source.artifactAbilityOnlyColorless;
        powerstoneOnlyColorless += source.powerstoneOnlyColorless;
        persistentPowerstoneOnlyColorless += source.persistentPowerstoneOnlyColorless;
        myrOnlyColorless += source.myrOnlyColorless;
    }

    private static <K> void mergeMana(Map<K, Integer> recipient, Map<K, Integer> source) {
        source.forEach((key, amount) -> recipient.merge(key, amount, Integer::sum));
    }

    private static <K> void mergeTrackedMana(Map<K, EnumMap<ManaColor, Integer>> recipient,
                                             Map<K, EnumMap<ManaColor, Integer>> source) {
        source.forEach((key, mana) -> mergeMana(
                recipient.computeIfAbsent(key, ignored -> new EnumMap<>(ManaColor.class)), mana));
    }

    /** Copy constructor for deep-copying game state during AI simulation. */
    public ManaPool(ManaPool source) {
        units = new ManaUnitStore(source.units);
        keptTraits.addAll(source.keptTraits);
        firingRiders = source.firingRiders;
        paymentAcceptance = source.paymentAcceptance;
        spentCopyRiderMana.putAll(source.spentCopyRiderMana);
        artifactSpellOrAbilityOnlyMana.putAll(source.artifactSpellOrAbilityOnlyMana);
        promotedArtifactSpellOrAbilityOnlyMana.putAll(source.promotedArtifactSpellOrAbilityOnlyMana);
        nonartifactSpellProhibitedMana.putAll(source.nonartifactSpellProhibitedMana);
        promotedNonartifactSpellProhibitedMana.putAll(source.promotedNonartifactSpellProhibitedMana);
        this.artifactOnlyColorless = source.artifactOnlyColorless;
        artifactOnlyMana.putAll(source.artifactOnlyMana);
        artifactSpellOnlyMana.putAll(source.artifactSpellOnlyMana);
        this.artifactSpellOnlyColorless = source.artifactSpellOnlyColorless;
        this.artifactAbilityOnlyColorless = source.artifactAbilityOnlyColorless;
        artifactAbilityOnlyMana.putAll(source.artifactAbilityOnlyMana);
        this.powerstoneOnlyColorless = source.powerstoneOnlyColorless;
        this.persistentPowerstoneOnlyColorless = source.persistentPowerstoneOnlyColorless;
        this.myrOnlyColorless = source.myrOnlyColorless;
        this.whiteSpendableAsRed = source.whiteSpendableAsRed;
        this.whiteSpendableAsAnyColor = source.whiteSpendableAsAnyColor;
        this.whiteSpendableAsAnyColorWithoutRestriction = source.whiteSpendableAsAnyColorWithoutRestriction;
        this.allManaSpendableAsAnyColor = source.allManaSpendableAsAnyColor;
        this.snowManaSpendableAsAnyColor = source.snowManaSpendableAsAnyColor;
        this.blueSpendableAsAnyColorForActivatedAbilities = source.blueSpendableAsAnyColorForActivatedAbilities;
        this.allManaSpendableAsAnyColorForActivatedAbilities = source.allManaSpendableAsAnyColorForActivatedAbilities;
    }

    /** See {@link #whiteSpendableAsRed}. */
    public boolean isWhiteSpendableAsRed() {
        return whiteSpendableAsRed;
    }

    /** See {@link #whiteSpendableAsRed}. */
    public void setWhiteSpendableAsRed(boolean whiteSpendableAsRed) {
        this.whiteSpendableAsRed = whiteSpendableAsRed;
    }

    /** See {@link #whiteSpendableAsAnyColor}. */
    public boolean isWhiteSpendableAsAnyColor() {
        return whiteSpendableAsAnyColor;
    }

    /** See {@link #whiteSpendableAsAnyColor}. */
    public void setWhiteSpendableAsAnyColor(boolean whiteSpendableAsAnyColor) {
        this.whiteSpendableAsAnyColor = whiteSpendableAsAnyColor;
    }

    public boolean isWhiteSpendableAsAnyColorWithoutRestriction() {
        return whiteSpendableAsAnyColorWithoutRestriction;
    }

    public void setWhiteSpendableAsAnyColorWithoutRestriction(boolean enabled) {
        this.whiteSpendableAsAnyColorWithoutRestriction = enabled;
    }

    public boolean isAllManaSpendableAsAnyColor() {
        return allManaSpendableAsAnyColor;
    }

    public void setAllManaSpendableAsAnyColor(boolean enabled) {
        this.allManaSpendableAsAnyColor = enabled;
    }

    public boolean isSnowManaSpendableAsAnyColor() {
        return snowManaSpendableAsAnyColor;
    }

    public void setSnowManaSpendableAsAnyColor(boolean enabled) {
        this.snowManaSpendableAsAnyColor = enabled;
    }

    public boolean isBlueSpendableAsAnyColorForActivatedAbilities() {
        return blueSpendableAsAnyColorForActivatedAbilities;
    }

    public void setBlueSpendableAsAnyColorForActivatedAbilities(boolean enabled) {
        this.blueSpendableAsAnyColorForActivatedAbilities = enabled;
    }

    public boolean isAllManaSpendableAsAnyColorForActivatedAbilities() {
        return allManaSpendableAsAnyColorForActivatedAbilities;
    }

    public void setAllManaSpendableAsAnyColorForActivatedAbilities(boolean enabled) {
        this.allManaSpendableAsAnyColorForActivatedAbilities = enabled;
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
     * with {@code trait}, choosing the most recently added units without it. For producers that add mana first
     * and describe its source afterwards; adding the mana with its {@link ManaProvenance} is preferred.
     */
    private void tag(ManaColor color, int amount, ManaSourceTrait trait) {
        if (color == null || amount <= 0) {
            return;
        }
        units.rewriteNewest(unit -> unit.color() == color && unit.isUnrestricted() && !unit.has(trait),
                unit -> unit.withProvenance(unit.provenance().with(trait)), amount);
    }

    /** Units of {@code color} mana from a source with {@code trait}. */
    private int count(ManaColor color, ManaSourceTrait trait) {
        return units.count(unit -> unit.color() == color && unit.has(trait));
    }

    /** Units of mana from a source with {@code trait}. */
    private int count(ManaSourceTrait trait) {
        return units.count(unit -> unit.has(trait));
    }

    /** Per-color units of mana from a source with {@code trait}, every color present. */
    private EnumMap<ManaColor, Integer> countByColor(ManaSourceTrait trait) {
        EnumMap<ManaColor, Integer> byColor = new EnumMap<>(ManaColor.class);
        for (ManaColor color : ManaColor.values()) {
            byColor.put(color, count(color, trait));
        }
        return byColor;
    }

    /** Records a basic-land source on mana already in this pool (see {@link #tag}). */
    public void addBasicLandManaTag(ManaColor color, int amount) {
        tag(color, amount, ManaSourceTrait.BASIC_LAND);
    }

    /** Records a source that could produce two or more colors on mana already in this pool (see {@link #tag}). */
    public void addMulticoloredSourceManaTag(ManaColor color, int amount) {
        tag(color, amount, ManaSourceTrait.MULTICOLORED);
    }

    public int getMulticoloredSourceManaTotal() {
        return count(ManaSourceTrait.MULTICOLORED);
    }

    /** Spends one mana produced by a source that could produce two or more colors. */
    public void removeMulticoloredSourceMana() {
        if (getMulticoloredSourceManaTotal() < 1) {
            throw new IllegalStateException("No multicolored-source mana available");
        }
        spendMatching(unit -> unit.has(ManaSourceTrait.MULTICOLORED), 1);
    }

    /** Records a legendary source on mana already in this pool (see {@link #tag}). */
    public void addLegendarySourceManaTag(ManaColor color, int amount) {
        tag(color, amount, ManaSourceTrait.LEGENDARY);
    }

    public int getLegendarySourceManaTotal() {
        return count(ManaSourceTrait.LEGENDARY);
    }

    public int getBasicLandMana(ManaColor color) {
        return count(color, ManaSourceTrait.BASIC_LAND);
    }

    public int getBasicLandManaTotal() {
        return count(ManaSourceTrait.BASIC_LAND);
    }

    /** A pool holding only this pool's units from a source with {@code trait}, plus its spending permissions. */
    private ManaPool copyUnitsWith(ManaSourceTrait trait) {
        ManaPool copy = new ManaPool();
        units.asMap().forEach((unit, amount) -> {
            if (unit.has(trait)) {
                copy.units.add(unit, amount);
            }
        });
        copy.setWhiteSpendableAsRed(whiteSpendableAsRed);
        copy.setWhiteSpendableAsAnyColor(whiteSpendableAsAnyColor);
        copy.setWhiteSpendableAsAnyColorWithoutRestriction(whiteSpendableAsAnyColorWithoutRestriction);
        copy.setAllManaSpendableAsAnyColor(allManaSpendableAsAnyColor);
        copy.setSnowManaSpendableAsAnyColor(snowManaSpendableAsAnyColor);
        copy.setBlueSpendableAsAnyColorForActivatedAbilities(blueSpendableAsAnyColorForActivatedAbilities);
        copy.setAllManaSpendableAsAnyColorForActivatedAbilities(allManaSpendableAsAnyColorForActivatedAbilities);
        copy.firingRiders = firingRiders;
        return copy;
    }

    /** Adds mana produced by a snow source. The mana keeps its normal color. */
    public void addSnowMana(ManaColor color, int amount) {
        add(color, amount, ManaProvenance.of(ManaSourceTrait.SNOW));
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

    /** Records a snow source on mana already in this pool (see {@link #tag}). */
    public void addSnowManaTag(ManaColor color, int amount) {
        tag(color, amount, ManaSourceTrait.SNOW);
    }

    /** Records a Desert source on mana already in this pool (see {@link #tag}). */
    public void addDesertManaTag(ManaColor color, int amount) {
        tag(color, amount, ManaSourceTrait.DESERT);
    }

    /** Records a Cave source on mana already in this pool (see {@link #tag}). */
    public void addCaveManaTag(ManaColor color, int amount) {
        tag(color, amount, ManaSourceTrait.CAVE);
    }

    /** Records a Treasure source on mana already in this pool (see {@link #tag}). */
    public void addTreasureManaTag(ManaColor color, int amount) {
        tag(color, amount, ManaSourceTrait.TREASURE);
    }

    /** Returns the total amount of Treasure-produced mana currently available. */
    public int getTreasureManaTotal() {
        return count(ManaSourceTrait.TREASURE);
    }

    /** Records a non-Treasure artifact source on mana already in this pool (see {@link #tag}). */
    public void addArtifactSourceManaTag(ManaColor color, int amount) {
        tag(color, amount, ManaSourceTrait.ARTIFACT);
    }

    /** Returns the total amount of non-Treasure artifact-source mana currently available. */
    public int getArtifactSourceManaTotal() {
        return count(ManaSourceTrait.ARTIFACT);
    }

    /** Returns the non-Treasure artifact-source mana currently available by color. */
    public EnumMap<ManaColor, Integer> getArtifactSourceManaTotals() {
        return countByColor(ManaSourceTrait.ARTIFACT);
    }

    /** Creates a payment pool containing only the Treasure-produced mana in this pool. */
    public ManaPool copyForTreasurePayment() {
        return copyUnitsWith(ManaSourceTrait.TREASURE);
    }

    public boolean canPayWithTreasureMana(ManaCost cost, int xValue) {
        return cost.canPay(copyForTreasurePayment(), xValue);
    }

    /** Pays a cost from Treasure-produced mana only, spending the same units from this pool. */
    public void payWithTreasureMana(ManaCost cost, int xValue) {
        ManaPool treasurePaymentPool = copyForTreasurePayment();
        if (!cost.canPay(treasurePaymentPool, xValue)) {
            throw new IllegalStateException("Not enough Treasure mana to pay cost");
        }
        spendUnits(treasurePaymentPool.recordSpending(() -> cost.pay(treasurePaymentPool, xValue)));
    }

    public boolean canPayWithTreasureManaAfterReduction(ManaCost cost, ManaCost reduction) {
        return cost.canPayAfterReduction(copyForTreasurePayment(), reduction);
    }

    public void payWithTreasureManaAfterReduction(ManaCost cost, ManaCost reduction) {
        ManaPool treasurePaymentPool = copyForTreasurePayment();
        if (!cost.canPayAfterReduction(treasurePaymentPool, reduction)) {
            throw new IllegalStateException("Not enough Treasure mana to pay cost");
        }
        spendUnits(treasurePaymentPool.recordSpending(
                () -> cost.payAfterReduction(treasurePaymentPool, reduction)));
    }

    /**
     * Records {@code sourcePermanentId} as the producer of up to {@code amount} units of {@code color} mana
     * already in this pool, for a source-specific spell-cast trigger (see {@link #tag}).
     */
    public void addSpellCastTriggerMana(UUID sourcePermanentId, ManaColor color, int amount) {
        if (sourcePermanentId == null || amount <= 0) {
            return;
        }
        units.rewriteNewest(unit -> unit.color() == color && unit.isUnrestricted()
                        && unit.provenance().spellCastTriggerSourceId() == null,
                unit -> unit.withProvenance(unit.provenance().withSpellCastTriggerSource(sourcePermanentId)),
                amount);
    }

    /** Returns the available mana total for each producing permanent a spell-cast trigger watches. */
    public Map<UUID, Integer> getSpellCastTriggerManaTotals() {
        return new ManaPayment(units.asMap()).spellCastTriggerSources();
    }

    public int getSnowMana(ManaColor color) {
        return count(color, ManaSourceTrait.SNOW);
    }

    public int getSnowManaTotal() {
        return count(ManaSourceTrait.SNOW);
    }

    private Comparator<ManaUnit> spendOrder() {
        return ManaUnitStore.spendOrder(keptTraits, firingRiders);
    }

    /** Spends {@code amount} units matching {@code filter} in spend order, recording them in open spend logs. */
    private void spendMatching(Predicate<ManaUnit> filter, int amount) {
        recordSpent(units.spend(filter, spendOrder(), amount));
    }

    private void recordSpent(Map<ManaUnit, Integer> spent) {
        for (SpendLog log : openSpendLogs) {
            spent.forEach(log::spent);
        }
        spent.forEach((unit, amount) -> unit.riders().forEach(rider -> {
            if (rider instanceof ManaRider.Copy copy) {
                spentCopyRiderMana.merge(copy.kind(), amount, Integer::sum);
            }
        }));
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
        for (ManaColor color : ManaColor.values()) {
            artifactSpellOrAbilityOnlyMana.put(color, 0);
            promotedArtifactSpellOrAbilityOnlyMana.put(color, 0);
            nonartifactSpellProhibitedMana.put(color, 0);
            promotedNonartifactSpellProhibitedMana.put(color, 0);
        }
        artifactOnlyColorless = 0;
        for (ManaColor color : ManaColor.values()) {
            artifactOnlyMana.put(color, 0);
            artifactSpellOnlyMana.put(color, 0);
        }
        artifactSpellOnlyColorless = 0;
        artifactAbilityOnlyColorless = 0;
        for (ManaColor color : ManaColor.values()) {
            artifactAbilityOnlyMana.put(color, 0);
        }
        powerstoneOnlyColorless = 0;
        persistentPowerstoneOnlyColorless = 0;
        myrOnlyColorless = 0;
        for (ManaColor color : ManaColor.values()) {
        }
    }

    public int get(ManaColor color) {
        return units.count(color);
    }

    public int getTotal() {
        return units.total();
    }

    /** Mana of {@code color} that can't be spent to pay generic mana costs (Jegantha, the Wellspring). */
    public int getColoredCostOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.ColoredCosts.class::isInstance, color);
    }

    /** Mana that can't be spent to pay generic mana costs. */
    public int getColoredCostOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.ColoredCosts.class::isInstance);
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

    /**
     * Total mana available across all pool buckets (regular, restricted, flashback-only, etc.).
     * Used to snapshot mana before/after spell payment to compute mana spent.
     */
    public int getTotalAllMana() {
        int total = units.totalAll();
        total += getArtifactSpellOrAbilityOnlyManaTotal();
        total += artifactOnlyColorless;
        total += getArtifactOnlyManaTotal();
        total += artifactSpellOnlyColorless;
        total += getArtifactSpellOnlyManaTotal();
        total += artifactAbilityOnlyColorless;
        total += getArtifactAbilityOnlyManaTotal();
        total += powerstoneOnlyColorless;
        total += myrOnlyColorless;
        return total;
    }

    /** Mana of {@code color} spendable only to cast spells with devoid. */
    public int getDevoidSpellOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.DevoidSpells.class::isInstance, color);
    }

    /** Mana spendable only to cast spells with devoid. */
    public int getDevoidSpellOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.DevoidSpells.class::isInstance);
    }

    /**
     * Total mana available per color across every bucket, colorless included. Used to snapshot the
     * pool before and after a payment so the exact types and amounts spent can be noted.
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
        int promotedArtifactSpellOrAbilityOnly = promotedArtifactSpellOrAbilityOnlyMana.getOrDefault(color, 0);
        if (promotedArtifactSpellOrAbilityOnly > 0) {
            promotedArtifactSpellOrAbilityOnlyMana.put(color, promotedArtifactSpellOrAbilityOnly - 1);
            return;
        }
        int promotedNonartifactSpellProhibited = promotedNonartifactSpellProhibitedMana.getOrDefault(color, 0);
        if (promotedNonartifactSpellProhibited > 0) {
            promotedNonartifactSpellProhibitedMana.put(color, promotedNonartifactSpellProhibited - 1);
        }
    }



    /** Mana of {@code color} spendable only to cast spells (Leyline Immersion, lands tapped through Piracy). */
    public int getSpellOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.Spells.class::isInstance, color);
    }

    /** Mana spendable only to cast spells. */
    public int getSpellOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.Spells.class::isInstance);
    }

    /** Mana of {@code color} spendable only to cast the owner's commander (Jeweled Lotus). */
    public int getCommanderOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.CommanderSpells.class::isInstance, color);
    }

    /** Mana spendable only to cast the owner's commander. */
    public int getCommanderOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.CommanderSpells.class::isInstance);
    }

    /**
     * Mana of {@code color} that can pay for abilities but can't be spent to cast spells: mana spendable only to
     * activate abilities (Cryptic Trilobite) and mana that only can't be spent to cast spells (Thran Turbine).
     */
    public int getAbilityOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaPool::isAbilityOnly, color);
    }

    /** Mana that can pay for abilities but can't be spent to cast spells; see {@link #getAbilityOnlyMana}. */
    public int getAbilityOnlyManaTotal() {
        return getRestrictedManaTotal(ManaPool::isAbilityOnly);
    }

    private static boolean isAbilityOnly(ManaRestriction restriction) {
        return restriction instanceof ManaRestriction.Abilities
                || restriction instanceof ManaRestriction.SpellsProhibited;
    }

    /** Mana of {@code color} that only can't be spent to cast spells (Thran Turbine). */
    public int getSpellProhibitedMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.SpellsProhibited.class::isInstance, color);
    }

    /** Mana of {@code color} spendable only to activate abilities of land sources (Sunken Citadel). */
    public int getLandAbilityOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.LandAbilities.class::isInstance, color);
    }

    /** Mana spendable only to activate abilities of land sources. */
    public int getLandAbilityOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.LandAbilities.class::isInstance);
    }

    /** Mana of {@code color} spendable only to activate power-up abilities (Quinjet Technician). */
    public int getPowerUpAbilityOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.PowerUpAbilities.class::isInstance, color);
    }

    /** Mana spendable only to activate power-up abilities. */
    public int getPowerUpAbilityOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.PowerUpAbilities.class::isInstance);
    }

    /** Temporarily makes artifact-spell-or-ability mana visible to the ordinary payment code, for an ability. */
    public int promoteArtifactSpellOrAbilityOnlyMana() {
        int promoted = 0;
        for (ManaColor color : ManaColor.values()) {
            int amount = artifactSpellOrAbilityOnlyMana.getOrDefault(color, 0);
            if (amount > 0) {
                units.adjust(color, amount);
                artifactSpellOrAbilityOnlyMana.put(color, 0);
                promotedArtifactSpellOrAbilityOnlyMana.merge(color, amount, Integer::sum);
                promoted += amount;
            }
        }
        return promoted;
    }

    /** Returns unused promoted artifact-spell-or-ability mana to its restricted bucket. */
    public void restorePromotedArtifactSpellOrAbilityOnlyMana() {
        for (ManaColor color : ManaColor.values()) {
            int amount = promotedArtifactSpellOrAbilityOnlyMana.getOrDefault(color, 0);
            if (amount > 0) {
                int returned = Math.min(amount, units.count(color));
                units.adjust(color, -returned);
                artifactSpellOrAbilityOnlyMana.merge(color, returned, Integer::sum);
            }
            promotedArtifactSpellOrAbilityOnlyMana.put(color, 0);
            clampNonartifactSpellProhibitedMana(color);
        }
    }

    public int getArtifactSpellOrAbilityOnlyMana(ManaColor color) {
        return artifactSpellOrAbilityOnlyMana.getOrDefault(color, 0);
    }

    public int getArtifactSpellOrAbilityOnlyManaTotal() {
        int total = 0;
        for (int value : artifactSpellOrAbilityOnlyMana.values()) {
            total += value;
        }
        return total;
    }

    /** Adds mana spendable only for artifact spells or any activated ability. */
    public void addArtifactSpellOrAbilityOnlyMana(ManaColor color, int amount) {
        artifactSpellOrAbilityOnlyMana.merge(color, amount, Integer::sum);
    }

    /**
     * Removes artifact-spell-or-ability mana. Untagged mana goes first, so mana that could also pay
     * a cost that isn't a spell (Hydraulic Helper) is kept for as long as possible.
     */
    public void removeArtifactSpellOrAbilityOnlyMana(ManaColor color, int amount) {
        int current = artifactSpellOrAbilityOnlyMana.getOrDefault(color, 0);
        artifactSpellOrAbilityOnlyMana.put(color, Math.max(0, current - amount));
        clampNonartifactSpellProhibitedMana(color);
    }

    /** Mana of {@code color} that only can't be spent to cast nonartifact spells (Hydraulic Helper). */
    public int getNonartifactSpellProhibitedMana(ManaColor color) {
        return Math.min(nonartifactSpellProhibitedMana.getOrDefault(color, 0),
                artifactSpellOrAbilityOnlyMana.getOrDefault(color, 0));
    }

    /**
     * Adds mana that can't be spent to cast nonartifact spells. It lives in the
     * artifact-spell-or-ability bucket, which already covers artifact spells and abilities, and is
     * tagged so a resolution-time cost can also spend it.
     */
    public void addNonartifactSpellProhibitedMana(ManaColor color, int amount) {
        artifactSpellOrAbilityOnlyMana.merge(color, amount, Integer::sum);
        nonartifactSpellProhibitedMana.merge(color, amount, Integer::sum);
    }

    private void clampNonartifactSpellProhibitedMana(ManaColor color) {
        nonartifactSpellProhibitedMana.put(color, getNonartifactSpellProhibitedMana(color));
    }

    /**
     * Opens a special action's payment (CR 116.2), which isn't a spell: Hydraulic Helper's tagged mana and Powerstone
     * mana become visible to the ordinary payment code, and mana units whose restriction accepts every special action
     * (Thran Turbine's) become spendable. Restore it with {@link #restorePromotedSpecialActionMana}, which counts the
     * promoted mana as spent before regular mana.
     */
    public SpecialActionManaState promoteSpecialActionMana() {
        return promoteSpecialActionMana(ManaSpendContext.Purpose.SPECIAL_ACTION);
    }

    /**
     * As {@link #promoteSpecialActionMana()}, for a payment of kind {@code purpose} that isn't a spell either, such as
     * a cost paid while a spell or ability resolves.
     */
    public SpecialActionManaState promoteSpecialActionMana(ManaSpendContext.Purpose purpose) {
        EnumMap<ManaColor, Integer> regularBefore = new EnumMap<>(ManaColor.class);
        EnumMap<ManaColor, Integer> nonartifactSpellProhibited = new EnumMap<>(ManaColor.class);
        for (ManaColor color : ManaColor.values()) {
            regularBefore.put(color, units.count(color));
            int nonartifact = getNonartifactSpellProhibitedMana(color);
            nonartifactSpellProhibited.put(color, nonartifact);
            if (nonartifact > 0) {
                units.adjust(color, nonartifact);
                artifactSpellOrAbilityOnlyMana.merge(color, -nonartifact, Integer::sum);
                nonartifactSpellProhibitedMana.merge(color, -nonartifact, Integer::sum);
            }
        }
        SpecialActionManaState state = new SpecialActionManaState(regularBefore, nonartifactSpellProhibited,
                powerstoneOnlyColorless, persistentPowerstoneOnlyColorless,
                setPaymentAcceptance(acceptedByEvery(purpose)));
        units.adjust(ManaColor.COLORLESS, powerstoneOnlyColorless);
        powerstoneOnlyColorless = 0;
        persistentPowerstoneOnlyColorless = 0;
        return state;
    }

    /**
     * Returns the unspent part of {@link #promoteSpecialActionMana}'s mana to its buckets, persistent Powerstone
     * mana counting as spent last, and closes the payment it opened.
     */
    public void restorePromotedSpecialActionMana(SpecialActionManaState state) {
        for (ManaColor color : ManaColor.values()) {
            int powerstone = color == ManaColor.COLORLESS ? state.powerstone() : 0;
            int persistentPowerstone = color == ManaColor.COLORLESS ? state.persistentPowerstone() : 0;
            int nonartifact = state.nonartifactSpellProhibited().getOrDefault(color, 0);
            int promoted = powerstone + nonartifact;
            int spent = Math.max(0, state.regularBefore().getOrDefault(color, 0)
                    + promoted - units.count(color));
            int remaining = Math.max(0, promoted - spent);
            units.adjust(color, -remaining);

            int keptPersistentPowerstone = Math.min(remaining, persistentPowerstone);
            remaining -= keptPersistentPowerstone;
            int keptNonartifact = Math.min(remaining, nonartifact);
            remaining -= keptNonartifact;
            int keptOtherPowerstone = Math.min(remaining, powerstone - persistentPowerstone);

            if (keptNonartifact > 0) {
                addNonartifactSpellProhibitedMana(color, keptNonartifact);
            }
            powerstoneOnlyColorless += keptPersistentPowerstone + keptOtherPowerstone;
            persistentPowerstoneOnlyColorless += keptPersistentPowerstone;
        }
        setPaymentAcceptance(state.previousAcceptance());
    }

    /**
     * What {@link #promoteSpecialActionMana} changed, for {@link #restorePromotedSpecialActionMana} to undo.
     *
     * @param previousAcceptance the payment acceptance before it, {@code null} when none was set
     */
    public record SpecialActionManaState(Map<ManaColor, Integer> regularBefore,
                                         Map<ManaColor, Integer> nonartifactSpellProhibited,
                                         int powerstone, int persistentPowerstone,
                                         Set<ManaRestriction> previousAcceptance) {
    }

    /** Records a creature source on mana already in this pool (see {@link #tag}). */
    public void addCreatureMana(ManaColor color, int amount) {
        tag(color, amount, ManaSourceTrait.CREATURE);
    }

    /** Spends up to {@code amount} mana of {@code color} that creatures produced. */
    public void removeCreatureMana(ManaColor color, int amount) {
        int available = getCreatureMana(color);
        spendMatching(unit -> unit.color() == color && unit.has(ManaSourceTrait.CREATURE),
                Math.min(Math.max(0, amount), available));
    }

    public int getCreatureMana(ManaColor color) {
        return count(color, ManaSourceTrait.CREATURE);
    }

    public int getCreatureManaTotal() {
        return count(ManaSourceTrait.CREATURE);
    }

    public int getArtifactOnlyColorless() {
        return artifactOnlyColorless;
    }

    public void addArtifactOnlyColorless(int amount) {
        artifactOnlyColorless += amount;
    }

    public void removeArtifactOnlyColorless(int amount) {
        artifactOnlyColorless = Math.max(0, artifactOnlyColorless - amount);
    }

    public int getArtifactOnlyMana(ManaColor color) {
        return artifactOnlyMana.getOrDefault(color, 0);
    }

    public int getArtifactOnlyManaTotal() {
        int total = 0;
        for (int value : artifactOnlyMana.values()) {
            total += value;
        }
        return total;
    }

    public void addArtifactOnlyMana(ManaColor color, int amount) {
        artifactOnlyMana.merge(color, amount, Integer::sum);
    }

    public void removeArtifactOnlyMana(ManaColor color, int amount) {
        int current = artifactOnlyMana.getOrDefault(color, 0);
        artifactOnlyMana.put(color, Math.max(0, current - amount));
    }

    public int getArtifactSpellOnlyColorless() {
        return artifactSpellOnlyColorless;
    }

    public void addArtifactSpellOnlyColorless(int amount) {
        artifactSpellOnlyColorless += amount;
    }

    public void removeArtifactSpellOnlyColorless(int amount) {
        artifactSpellOnlyColorless = Math.max(0, artifactSpellOnlyColorless - amount);
    }

    public int getArtifactSpellOnlyMana(ManaColor color) {
        return artifactSpellOnlyMana.getOrDefault(color, 0);
    }

    public int getArtifactSpellOnlyManaTotal() {
        return artifactSpellOnlyMana.values().stream().mapToInt(Integer::intValue).sum();
    }

    public void addArtifactSpellOnlyMana(ManaColor color, int amount) {
        artifactSpellOnlyMana.merge(color, amount, Integer::sum);
    }

    public void removeArtifactSpellOnlyMana(ManaColor color, int amount) {
        int current = artifactSpellOnlyMana.getOrDefault(color, 0);
        artifactSpellOnlyMana.put(color, Math.max(0, current - amount));
    }

    public int getArtifactAbilityOnlyColorless() {
        return artifactAbilityOnlyColorless;
    }

    public void addArtifactAbilityOnlyColorless(int amount) {
        artifactAbilityOnlyColorless += amount;
    }

    public void removeArtifactAbilityOnlyColorless(int amount) {
        artifactAbilityOnlyColorless = Math.max(0, artifactAbilityOnlyColorless - amount);
    }

    public int getArtifactAbilityOnlyMana(ManaColor color) {
        return artifactAbilityOnlyMana.getOrDefault(color, 0);
    }

    public int getArtifactAbilityOnlyManaTotal() {
        return artifactAbilityOnlyMana.values().stream().mapToInt(Integer::intValue).sum();
    }

    public void addArtifactAbilityOnlyMana(ManaColor color, int amount) {
        artifactAbilityOnlyMana.merge(color, amount, Integer::sum);
    }

    public void removeArtifactAbilityOnlyMana(ManaColor color, int amount) {
        int current = artifactAbilityOnlyMana.getOrDefault(color, 0);
        artifactAbilityOnlyMana.put(color, Math.max(0, current - amount));
    }

    public int getPowerstoneOnlyColorless() {
        return powerstoneOnlyColorless;
    }

    public void addPowerstoneOnlyColorless(int amount) {
        powerstoneOnlyColorless += amount;
    }

    public void addPowerstoneOnlyColorless(int amount, boolean persistent) {
        powerstoneOnlyColorless += amount;
        if (persistent) {
            persistentPowerstoneOnlyColorless += amount;
        }
    }

    public void removePowerstoneOnlyColorless(int amount) {
        int removed = Math.min(amount, powerstoneOnlyColorless);
        powerstoneOnlyColorless -= removed;
        persistentPowerstoneOnlyColorless = Math.max(0, persistentPowerstoneOnlyColorless - removed);
    }

    public int getPersistentPowerstoneOnlyColorless() {
        return persistentPowerstoneOnlyColorless;
    }

    public int getMyrOnlyColorless() {
        return myrOnlyColorless;
    }

    public void addMyrOnlyColorless(int amount) {
        myrOnlyColorless += amount;
    }

    public void removeMyrOnlyColorless(int amount) {
        myrOnlyColorless = Math.max(0, myrOnlyColorless - amount);
    }

    /** Colorless mana spendable only on colorless spells or abilities of colorless permanents of {@code subtype}. */
    public int getColorlessSubtypeSpellOrAbilityMana(CardSubtype subtype) {
        return getRestrictedMana(restriction -> restriction instanceof ManaRestriction.ColorlessSubtypeSpellsOrAbilities mana
                && mana.subtype() == subtype, ManaColor.COLORLESS);
    }

    /** Colorless mana spendable only on colorless spells, colorless permanents' abilities and costs with {C}. */
    public int getColorlessSpellOrPermanentAbilityMana() {
        return getRestrictedMana(ManaRestriction.ColorlessSpellsOrPermanentAbilities.class::isInstance,
                ManaColor.COLORLESS);
    }

    /** Colorless mana spendable only to cast colorless spells. */
    public int getColorlessSpellOnlyMana() {
        return getRestrictedMana(ManaRestriction.ColorlessSpells.class::isInstance, ManaColor.COLORLESS);
    }

    /** Red mana spendable only to cast creature or artifact spells (Geosurge). */
    public int getRestrictedRed() {
        return getRestrictedMana(restriction -> restriction instanceof ManaRestriction.SpellTypes spellTypes
                && spellTypes.allowedSpellTypes().equals(Set.of(CardType.CREATURE, CardType.ARTIFACT)),
                ManaColor.RED);
    }

    /** Mana of {@code color} spendable only to cast kicked spells (Elfhame Druid). */
    public int getKickedOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.KickedCosts.class::isInstance, color);
    }

    /** Mana spendable only to cast kicked spells. */
    public int getKickedOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.KickedCosts.class::isInstance);
    }

    /** Mana spendable only to cast an instant or sorcery spell or a kicked spell (Volshe Tideturner). */
    public int getKickedOrInstantSorceryOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.KickedOrInstantSorceryCosts.class::isInstance);
    }

    /** Adds ordinary mana tagged as produced by an ability that caused its controller to lose life. */
    public void addLifeLossAbilityMana(ManaColor color, int amount) {
        add(color, amount, ManaProvenance.of(ManaSourceTrait.LIFE_LOSS_ABILITY));
    }

    /** Amount of ordinary mana of the color in the pool that was produced by life-loss abilities. */
    public int getLifeLossAbilityMana(ManaColor color) {
        return count(color, ManaSourceTrait.LIFE_LOSS_ABILITY);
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



    /** Colorless mana spendable only to cast instant and sorcery spells. */
    public int getInstantSorceryOnlyColorless() {
        return getRestrictedMana(ManaPool::isInstantSorceryOnly, ManaColor.COLORLESS);
    }

    /** Mana of {@code color} spendable only to cast spells with flashback from a graveyard (Altar of the Lost). */
    public int getFlashbackOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.FlashbackSpellsFromGraveyard.class::isInstance, color);
    }

    /** Mana spendable only to cast spells with flashback from a graveyard. */
    public int getFlashbackOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.FlashbackSpellsFromGraveyard.class::isInstance);
    }

    /** Mana of {@code color} spendable only to cast spells from its controller's graveyard. */
    public int getGraveyardOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.GraveyardSpells.class::isInstance, color);
    }

    /**
     * Mana of {@code color} that can't be spent to cast spells from its controller's hand, whether or not it may also
     * pay for anything other than spells.
     */
    public int getNonHandSpellOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaPool::isNonHandSpellMana, color);
    }

    /** Mana that can't be spent to cast spells from its controller's hand. */
    public int getNonHandSpellOnlyManaTotal() {
        return getRestrictedManaTotal(ManaPool::isNonHandSpellMana);
    }

    private static boolean isNonHandSpellMana(ManaRestriction restriction) {
        return restriction instanceof ManaRestriction.NonHandSpells
                || restriction instanceof ManaRestriction.NonHandSpellsOnly;
    }

    /** Mana of {@code color} spendable only to cast spells its controller doesn't own (Thieving Varmint). */
    public int getNonOwnedSpellOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.NonOwnedSpells.class::isInstance, color);
    }

    /** Mana spendable only to cast spells its controller doesn't own. */
    public int getNonOwnedSpellOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.NonOwnedSpells.class::isInstance);
    }

    /** Mana of {@code color} spendable only to cast spells that aren't from its controller's starting deck. */
    public int getOutsideStartingDeckSpellOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.NonStartingDeckSpells.class::isInstance, color);
    }

    /** Mana of {@code color} spendable only to cast spells from exile (Interdimensional Web Watch). */
    public int getExiledSpellOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.ExiledSpells.class::isInstance, color);
    }

    /** Mana spendable only to cast spells from exile. */
    public int getExiledSpellOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.ExiledSpells.class::isInstance);
    }

    /** The mana spendable only to cast the exiled card {@code exiledCardId} (Ice Cauldron), per color. */
    public Map<ManaColor, Integer> getExiledCardOnlyMana(UUID exiledCardId) {
        EnumMap<ManaColor, Integer> reserved = new EnumMap<>(ManaColor.class);
        ManaRestriction restriction = new ManaRestriction.ExiledCardSpell(exiledCardId);
        for (ManaColor color : ManaColor.values()) {
            int amount = getRestrictedMana(restriction::equals, color);
            if (amount > 0) {
                reserved.put(color, amount);
            }
        }
        return reserved;
    }

    /** Mana of {@code color} spendable only to foretell a card or cast an instant or sorcery spell. */
    public int getForetellOrInstantSorceryOnlyColored(ManaColor color) {
        return getRestrictedMana(ManaRestriction.ForetellOrInstantSorcery.class::isInstance, color);
    }

    /** Mana of {@code color} spendable only to pay a disturb cost or cast an instant or sorcery spell. */
    public int getDisturbOrInstantSorceryOnlyColored(ManaColor color) {
        return getRestrictedMana(ManaRestriction.DisturbOrInstantSorcery.class::isInstance, color);
    }

    /** Colorless mana spendable only on costs that contain {X} (Rosheen Meanderer). */
    public int getXCostOnlyColorless() {
        return getRestrictedMana(ManaRestriction.XCosts.class::isInstance, ManaColor.COLORLESS);
    }

    /** Mana of {@code color} spendable only to cast spells with {X} in their mana costs. */
    public int getXSpellOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.XSpellCosts.class::isInstance, color);
    }

    /** Mana spendable only to cast spells with {X} in their mana costs. */
    public int getXSpellOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.XSpellCosts.class::isInstance);
    }

    /** Colorless mana spendable only to cast colored spells without {X} in their mana costs. */
    public int getColoredSpellWithoutXOnlyColorless() {
        return getRestrictedMana(ManaRestriction.ColoredSpellsWithoutX.class::isInstance, ManaColor.COLORLESS);
    }

    /** Colorless mana spendable only to pay cumulative upkeep costs. */
    public int getCumulativeUpkeepOnlyColorless() {
        return getCumulativeUpkeepOnlyColored(ManaColor.COLORLESS);
    }

    /** Mana of {@code color} spendable only to pay cumulative upkeep costs (Adarkar Unicorn, Snowfall). */
    public int getCumulativeUpkeepOnlyColored(ManaColor color) {
        return getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, color);
    }

    /** Mana of {@code color} spendable only to cast instant and sorcery spells. */
    public int getInstantSorceryOnlyColored(ManaColor color) {
        return getRestrictedMana(ManaPool::isInstantSorceryOnly, color);
    }

    public int getInstantSorceryOnlyColoredTotal() {
        int total = 0;
        for (ManaColor color : ManaColor.values()) {
            total += getInstantSorceryOnlyColored(color);
        }
        return total;
    }

    private static boolean isInstantSorceryOnly(ManaRestriction restriction) {
        return restriction instanceof ManaRestriction.SpellTypes spellTypes
                && spellTypes.allowedSpellTypes().equals(Set.of(CardType.INSTANT, CardType.SORCERY));
    }





    /** Adds mana spendable only to cast spells of {@code subtype} or activate abilities of permanents of it. */
    public void addSubtypeSpellOrAbilityMana(CardSubtype subtype, ManaColor color, int amount) {
        new ManaRestriction.SubtypeSpellsOrAbilities(subtype).applyTo(this, color, amount);
    }

    /** Adds mana spendable only to cast spells with one of {@code subtypes}. */
    public void addSubtypeSpellOnlyMana(Set<CardSubtype> subtypes, ManaColor color, int amount) {
        new ManaRestriction.SubtypeSpellOnly(subtypes).applyTo(this, color, amount);
    }

    /** Mana of {@code color} spendable only to cast spells with a subtype, for one of {@code subtypes}. */
    public int getSubtypeSpellOnlyManaForColor(Set<CardSubtype> subtypes, ManaColor color) {
        return getRestrictedMana(restriction -> restriction instanceof ManaRestriction.SubtypeSpellOnly mana
                && mana.subtypes().stream().anyMatch(subtypes::contains), color);
    }

    /** Mana spendable only to cast spells with a subtype, for one of {@code subtypes}. */
    public int getSubtypeSpellOnlyManaTotal(Set<CardSubtype> subtypes) {
        return getRestrictedManaTotal(restriction -> restriction instanceof ManaRestriction.SubtypeSpellOnly mana
                && mana.subtypes().stream().anyMatch(subtypes::contains));
    }

    /** Mana spendable only to cast instants, sorceries or spells with one of {@code subtypes}. */
    public int getInstantSorceryOrSubtypeSpellOnlyManaTotal(Set<CardSubtype> subtypes) {
        return getRestrictedManaTotal(restriction -> restriction instanceof ManaRestriction.InstantSorceryOrSubtypes mana
                && mana.subtypes().equals(subtypes));
    }

    /** Mana of {@code color} spendable only to cast instants, sorceries or spells with one of {@code subtypes}. */
    public int getInstantSorceryOrSubtypeSpellOnlyManaForColor(Set<CardSubtype> subtypes, ManaColor color) {
        return getRestrictedMana(restriction -> restriction instanceof ManaRestriction.InstantSorceryOrSubtypes mana
                && mana.subtypes().equals(subtypes), color);
    }

    /** Adds mana spendable only to cast spells or activate abilities of permanents with one of {@code subtypes}. */
    public void addSubtypeSpellOrAbilityMana(Set<CardSubtype> subtypes, ManaColor color, int amount) {
        new ManaRestriction.SubtypeSpellsOrAbilities(subtypes, false).applyTo(this, color, amount);
    }

    /**
     * Mana of {@code color} spendable only on spells or abilities of a subtype, for one of {@code subtypes}: "spells
     * or abilities of" a subtype, colorless ones of it, or Equipment spells or equip abilities.
     */
    public int getSubtypeSpellOrAbilityManaForColor(Set<CardSubtype> subtypes, ManaColor color) {
        return getRestrictedMana(restriction -> isSubtypeSpellOrAbility(restriction, subtypes), color);
    }

    /** Mana spendable only on spells or abilities of a subtype, for one of {@code subtypes}. */
    public int getSubtypeSpellOrAbilityManaTotal(Set<CardSubtype> subtypes) {
        return getRestrictedManaTotal(restriction -> isSubtypeSpellOrAbility(restriction, subtypes));
    }

    private static boolean isSubtypeSpellOrAbility(ManaRestriction restriction, Set<CardSubtype> subtypes) {
        return switch (restriction) {
            case ManaRestriction.SubtypeSpellsOrAbilities mana -> mana.subtypes().stream().anyMatch(subtypes::contains);
            case ManaRestriction.ColorlessSubtypeSpellsOrAbilities mana -> subtypes.contains(mana.subtype());
            case ManaRestriction.EquipmentSpellsOrEquipAbilities ignored -> subtypes.contains(CardSubtype.EQUIPMENT);
            default -> false;
        };
    }

    /** Mana of {@code color} spendable only on creature spells or creature sources' abilities of one of {@code subtypes}. */
    public int getSubtypeCreatureSourceSpellOrAbilityManaForColor(Set<CardSubtype> subtypes, ManaColor color) {
        return getRestrictedMana(restriction -> restriction
                instanceof ManaRestriction.SubtypeCreatureSourceSpellsOrAbilities mana
                && subtypes.contains(mana.subtype()), color);
    }

    /** Mana spendable only on creature spells or creature sources' abilities of one of {@code subtypes}. */
    public int getSubtypeCreatureSourceSpellOrAbilityManaTotal(Set<CardSubtype> subtypes) {
        return getRestrictedManaTotal(restriction -> restriction
                instanceof ManaRestriction.SubtypeCreatureSourceSpellsOrAbilities mana
                && subtypes.contains(mana.subtype()));
    }

    /** Mana of {@code color} carrying one of {@code restrictions}. */
    public int getSubtypeOrPlaneswalkerSpellManaForColor(
            Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> restrictions, ManaColor color) {
        return getRestrictedMana(restrictions::contains, color);
    }

    /** Mana carrying one of {@code restrictions}. */
    public int getSubtypeOrPlaneswalkerSpellManaTotal(Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> restrictions) {
        return getRestrictedManaTotal(restrictions::contains);
    }

    /** Mana of {@code color} spendable only to cast creature spells with no abilities. */
    public int getCreatureSpellWithoutAbilitiesOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.CreatureSpellsWithoutAbilities.class::isInstance, color);
    }

    /** Mana spendable only to cast creature spells with no abilities. */
    public int getCreatureSpellWithoutAbilitiesOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.CreatureSpellsWithoutAbilities.class::isInstance);
    }

    /** Mana of {@code color} spendable only to cast creature spells, from creature sources or not. */
    public int getCreatureSpellOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.CreatureSpells.class::isInstance, color);
    }

    /** Mana spendable only to cast creature spells. */
    public int getCreatureSpellOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.CreatureSpells.class::isInstance);
    }

    /** Mana of {@code color} spendable only to cast noncreature spells. */
    public int getNoncreatureSpellOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.NoncreatureSpells.class::isInstance, color);
    }

    /** Mana of {@code color} spendable only to cast multicolored spells. */
    public int getMulticoloredSpellOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.MulticoloredSpells.class::isInstance, color);
    }

    /** Mana spendable only to cast multicolored spells. */
    public int getMulticoloredSpellOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.MulticoloredSpells.class::isInstance);
    }

    /** Mana of {@code color} spendable only to cast monocolored spells of its color. */
    public int getMonocoloredSpellOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.MonocoloredSpells.class::isInstance, color);
    }

    /** Mana of {@code color} spendable only to cast spells with exactly three colors. */
    public int getExactlyThreeColorSpellOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.ExactlyThreeColorSpells.class::isInstance, color);
    }

    /** Mana spendable only to cast spells with exactly three colors. */
    public int getExactlyThreeColorSpellOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.ExactlyThreeColorSpells.class::isInstance);
    }

    /** Mana of {@code color} spendable only to cast creature or enchantment spells. */
    public int getCreatureOrEnchantmentSpellOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.CreatureOrEnchantmentSpells.class::isInstance, color);
    }

    /** Mana spendable only to cast creature or enchantment spells. */
    public int getCreatureOrEnchantmentSpellOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.CreatureOrEnchantmentSpells.class::isInstance);
    }

    /** Adds mana spendable only to cast a creature spell of {@code subtype} or a legendary creature spell. */
    public void addSubtypeOrLegendaryCreatureMana(CardSubtype subtype, ManaColor color, int amount) {
        new ManaRestriction.SubtypeOrLegendaryCreatureSpells(subtype).applyTo(this, color, amount);
    }

    /** Mana of {@code color} spendable only on creature spells of one of {@code subtypes} or legendary ones. */
    public int getSubtypeOrLegendaryCreatureManaForColor(Set<CardSubtype> subtypes, ManaColor color) {
        return getRestrictedMana(restriction -> restriction
                instanceof ManaRestriction.SubtypeOrLegendaryCreatureSpells mana
                && subtypes.contains(mana.subtype()), color);
    }

    /** Mana spendable only on creature spells of one of {@code subtypes} or legendary ones. */
    public int getSubtypeOrLegendaryCreatureManaTotal(Set<CardSubtype> subtypes) {
        return getRestrictedManaTotal(restriction -> restriction
                instanceof ManaRestriction.SubtypeOrLegendaryCreatureSpells mana
                && subtypes.contains(mana.subtype()));
    }

    /** Mana of {@code color} spendable only to cast creature spells or activate abilities of creatures. */
    public int getCreatureSpellOrAbilityMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.CreatureSpellsOrAbilities.class::isInstance, color);
    }

    /** Mana spendable only to cast creature spells or activate abilities of creatures. */
    public int getCreatureSpellOrAbilityManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.CreatureSpellsOrAbilities.class::isInstance);
    }

    /** Mana of {@code color} spendable only to activate abilities of creatures. */
    public int getCreatureAbilityOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.CreatureAbilities.class::isInstance, color);
    }

    /** Mana spendable only to activate abilities of creatures. */
    public int getCreatureAbilityOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.CreatureAbilities.class::isInstance);
    }

    /** Mana of {@code color} spendable only to cast spells with mana value 4 or greater. */
    public int getManaValueAtLeastFourOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.ManaValueAtLeastFourSpells.class::isInstance, color);
    }

    /** Mana spendable only to cast spells with mana value 4 or greater. */
    public int getManaValueAtLeastFourOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.ManaValueAtLeastFourSpells.class::isInstance);
    }

    /** Mana of {@code color} spendable only to cast spells with mana value 5 or greater or {X} in their costs. */
    public int getManaValueAtLeastFiveOrXOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.ManaValueAtLeastFiveOrXCosts.class::isInstance, color);
    }

    /** Mana of {@code color} spendable only to cast creature spells with mana value 4 or greater or {X}. */
    public int getCreatureSpellManaValueAtLeastFourOrXOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.CreatureSpellsManaValueAtLeastFourOrX.class::isInstance, color);
    }

    /** Mana spendable only to cast creature spells with mana value 4 or greater or {X}. */
    public int getCreatureSpellManaValueAtLeastFourOrXOnlyManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.CreatureSpellsManaValueAtLeastFourOrX.class::isInstance);
    }

    /** Mana of {@code color} spendable only for face-down spells or turning creatures face up, either variant. */
    public int getFaceDownSpellsOrTurnFaceUpMana(ManaColor color) {
        return getRestrictedMana(restriction -> restriction instanceof ManaRestriction.FaceDownSpellsOrTurnFaceUp
                || restriction instanceof ManaRestriction.FaceDownSpellsOrTurnCreaturesFaceUp, color);
    }

    /** Mana of {@code color} spendable only for enchantment spells, unlocking doors or turning permanents face up. */
    public int getEnchantmentOrRoomUnlockOrTurnFaceUpMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.EnchantmentOrRoomUnlockOrTurnFaceUp.class::isInstance, color);
    }

    /** Mana of {@code color} spendable only for Room spells or unlocking doors. */
    public int getRoomSpellsOrUnlocksMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.RoomSpellsOrUnlocks.class::isInstance, color);
    }

    /** Mana spendable only for Room spells or unlocking doors. */
    public int getRoomSpellsOrUnlocksManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.RoomSpellsOrUnlocks.class::isInstance);
    }

    /** Mana of {@code color} spendable only for turning permanents face up. */
    public int getTurnPermanentsFaceUpMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.TurnPermanentsFaceUp.class::isInstance, color);
    }

    /** Mana spendable only for turning permanents face up. */
    public int getTurnPermanentsFaceUpManaTotal() {
        return getRestrictedManaTotal(ManaRestriction.TurnPermanentsFaceUp.class::isInstance);
    }

    /** Adds {@code amount} units of {@code unit} to the pool. */
    public void add(ManaUnit unit, int amount) {
        units.add(unit, amount);
    }

    /**
     * Spends {@code amount} of exactly {@code unit}, recording it in every open spend log.
     *
     * @throws IllegalStateException if the pool holds fewer of it
     */
    void spend(ManaUnit unit, int amount) {
        spendMatching(candidate -> candidate.equals(unit), amount);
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

    /** The riders that fire for the payment in progress; see {@link #setFiringRiders}. */
    public Set<ManaRider> getFiringRiders() {
        return firingRiders;
    }

    /**
     * Sets the riders that fire for the payment about to be made, as the engine decided for what is being paid
     * for, and returns the previous set so the caller can restore it: mana carrying one of them is spent first,
     * mana whose riders don't fire last.
     */
    public Set<ManaRider> setFiringRiders(Set<ManaRider> riders) {
        Set<ManaRider> previous = firingRiders;
        firingRiders = riders == null || riders.isEmpty() ? Set.of() : Set.copyOf(riders);
        return previous;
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

    /** The restrictions the payment in progress may spend; see {@link #setPaymentAcceptance}. */
    public Set<ManaRestriction> getPaymentAcceptance() {
        return paymentAcceptance;
    }

    /**
     * Opens a payment that may spend the mana units carrying one of {@code accepted}, as the engine judged them for
     * what is being paid for, or closes it when {@code accepted} is {@code null}. Returns the previous acceptance so
     * the caller can restore it. While it is open, it alone (with what each payment's {@link ManaSpendContext}
     * accepts) decides which restricted units the pool's payments may spend; see {@link #accepts}.
     */
    public Set<ManaRestriction> setPaymentAcceptance(Set<ManaRestriction> accepted) {
        Set<ManaRestriction> previous = paymentAcceptance;
        paymentAcceptance = accepted == null ? null : Set.copyOf(accepted);
        return previous;
    }

    /**
     * Whether a payment described by {@code context} may spend mana units carrying {@code restriction}: when the
     * context accepts it, when the restriction accepts any payment of a cost of the context's shape (see
     * {@link ManaPaymentPredicate#acceptsCost}), when the open payment ({@link #setPaymentAcceptance}) does, or,
     * with no payment open, when the restriction accepts every payment of the context's kind (see
     * {@link ManaPaymentPredicate#acceptsEvery}).
     */
    public boolean accepts(ManaSpendContext context, ManaRestriction restriction) {
        if (context.accepts(restriction)) {
            return true;
        }
        if (restriction instanceof ManaRestriction.UnitRestriction unit
                && unit.payments().acceptsCost(context.cost())) {
            return true;
        }
        if (paymentAcceptance != null) {
            return paymentAcceptance.contains(restriction);
        }
        return restriction instanceof ManaRestriction.UnitRestriction unit
                && unit.payments().acceptsEvery(context.purpose());
    }

    /** The restrictions of the units in this pool that accept every payment of kind {@code purpose}. */
    public Set<ManaRestriction> acceptedByEvery(ManaSpendContext.Purpose purpose) {
        Set<ManaRestriction> accepted = new HashSet<>();
        for (ManaRestriction restriction : getUnitRestrictions()) {
            if (restriction instanceof ManaRestriction.UnitRestriction unit
                    && unit.payments().acceptsEvery(purpose)) {
                accepted.add(restriction);
            }
        }
        return accepted;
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

    /** Colorless mana spendable only to cast legendary spells. */
    public int getLegendarySpellOnlyColorless() {
        return getLegendarySpellOnlyMana(ManaColor.COLORLESS);
    }

    /** Mana of {@code color} spendable only to cast legendary spells. */
    public int getLegendarySpellOnlyMana(ManaColor color) {
        return getRestrictedMana(ManaRestriction.LegendarySpells.class::isInstance, color);
    }

    /** Adds mana spendable only to cast a creature spell of {@code subtype}. */
    public void addSubtypeCreatureMana(CardSubtype subtype, ManaColor color, int amount) {
        addSubtypeCreatureMana(subtype, color, amount, false);
    }

    /**
     * Adds mana spendable only to cast a creature spell of {@code subtype}; with {@code grantsUncounterable}, that
     * spell can't be countered (Cavern of Souls).
     */
    public void addSubtypeCreatureMana(CardSubtype subtype, ManaColor color, int amount,
                                       boolean grantsUncounterable) {
        add(new ManaUnit(color, new ManaRestriction.SubtypeCreatureSpells(subtype),
                grantsUncounterable ? Set.of(new ManaRider.CantBeCountered(false)) : Set.of(),
                ManaProvenance.NONE, ManaExpiry.STEP), amount);
    }

    /** Mana of {@code color} spendable only to cast creature spells of one of {@code subtypes}. */
    public int getSubtypeCreatureManaForColor(Set<CardSubtype> subtypes, ManaColor color) {
        return getRestrictedMana(restriction -> restriction instanceof ManaRestriction.SubtypeCreatureSpells spells
                && subtypes.contains(spells.subtype()), color);
    }

    /** Mana spendable only to cast creature spells of one of {@code subtypes}. */
    public int getSubtypeCreatureManaTotal(Set<CardSubtype> subtypes) {
        return getRestrictedManaTotal(restriction -> restriction instanceof ManaRestriction.SubtypeCreatureSpells spells
                && subtypes.contains(spells.subtype()));
    }

    /** Amount of regular mana of {@code color} that expires at {@code expiry}. */
    public int get(ManaColor color, ManaExpiry expiry) {
        return units.count(color, expiry);
    }

    /** Every unit of regular mana in this pool with its count, in the order the units arrived. */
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
     * Like {@link #convertNonPersistentManaTo(ManaColor)}, except that mana of the given colors is
     * left alone, because it is protected from draining.
     */
    /** Converts draining colored mana to colorless while preserving protected colors. */
    public void convertNonPersistentManaToColorless(Set<ManaColor> unconvertedColors) {
        for (ManaColor color : ManaColor.COLORS) {
            if (unconvertedColors.contains(color)) {
                continue;
            }
            int amount = recolorDraining(color, ManaColor.COLORLESS);
            if (amount == 0) {
                continue;
            }

        }


        artifactOnlyColorless += moveColoredManaToColorless(artifactOnlyMana);
        artifactSpellOnlyColorless += moveColoredManaToColorless(artifactSpellOnlyMana);
        artifactAbilityOnlyColorless += moveColoredManaToColorless(artifactAbilityOnlyMana);
    }

    public void convertNonPersistentManaTo(ManaColor replacementColor, Set<ManaColor> unconvertedColors) {
        if (replacementColor == ManaColor.COLORLESS) {
            convertNonPersistentManaToColorless(unconvertedColors);
            return;
        }

        for (ManaColor color : ManaColor.values()) {
            if (color == replacementColor || unconvertedColors.contains(color)) {
                continue;
            }
            int amount = recolorDraining(color, replacementColor);
            if (amount == 0) {
                continue;
            }
        }

        moveManaToPool(replacementColor, artifactOnlyColorless);
        artifactOnlyColorless = 0;
        moveManaToPool(replacementColor, artifactSpellOnlyColorless);
        artifactSpellOnlyColorless = 0;
        moveManaToPool(replacementColor, artifactAbilityOnlyColorless);
        artifactAbilityOnlyColorless = 0;
        int nonPersistentPowerstone = Math.max(0,
                powerstoneOnlyColorless - persistentPowerstoneOnlyColorless);
        moveManaToPool(replacementColor, nonPersistentPowerstone);
        powerstoneOnlyColorless -= nonPersistentPowerstone;
        persistentPowerstoneOnlyColorless = Math.min(
                powerstoneOnlyColorless, persistentPowerstoneOnlyColorless);
        moveManaToPool(replacementColor, myrOnlyColorless);
        myrOnlyColorless = 0;

        moveManaTo(replacementColor, artifactOnlyMana);
        moveManaTo(replacementColor, artifactSpellOnlyMana);
        moveManaTo(replacementColor, artifactAbilityOnlyMana);
        moveManaTo(replacementColor, artifactSpellOrAbilityOnlyMana);
        moveManaTo(replacementColor, promotedArtifactSpellOrAbilityOnlyMana);
        moveManaTo(replacementColor, nonartifactSpellProhibitedMana);
        moveManaTo(replacementColor, promotedNonartifactSpellProhibitedMana);
    }

    /**
     * Changes every unit of {@code color} that empties at the end of this step to {@code replacementColor},
     * keeping its provenance, and returns how many units changed.
     */
    private int recolorDraining(ManaColor color, ManaColor replacementColor) {
        Map<ManaUnit, Integer> draining = units.takeAll(
                unit -> unit.color() == color && unit.expiry() == ManaExpiry.STEP);
        int amount = 0;
        for (Map.Entry<ManaUnit, Integer> entry : draining.entrySet()) {
            units.add(entry.getKey().withColor(replacementColor), entry.getValue());
            amount += entry.getValue();
        }
        return amount;
    }

    private void moveManaToPool(ManaColor replacementColor, int amount) {
        if (amount > 0) {
            units.adjust(replacementColor, amount);
        }
    }

    private static void moveTaggedMana(EnumMap<ManaColor, Integer> bucket,
                                       ManaColor from, ManaColor to, int amount) {
        int tagged = Math.min(amount, bucket.getOrDefault(from, 0));
        if (tagged > 0) {
            bucket.put(from, bucket.get(from) - tagged);
            bucket.merge(to, tagged, Integer::sum);
        }
    }

    private static void moveManaTo(ManaColor replacementColor, Map<ManaColor, Integer> bucket) {
        for (ManaColor color : ManaColor.values()) {
            if (color == replacementColor) {
                continue;
            }
            int amount = bucket.getOrDefault(color, 0);
            if (amount > 0) {
                bucket.put(color, 0);
                bucket.merge(replacementColor, amount, Integer::sum);
            }
        }
    }

    private static void moveManaToBuckets(ManaColor replacementColor,
                                          Map<?, EnumMap<ManaColor, Integer>> buckets) {
        for (EnumMap<ManaColor, Integer> bucket : buckets.values()) {
            moveManaTo(replacementColor, bucket);
        }
    }

    private static void moveTaggedManaToColorless(EnumMap<ManaColor, Integer> tags,
                                                  ManaColor color, int amount) {
        int tagged = Math.min(amount, tags.getOrDefault(color, 0));
        if (tagged > 0) {
            tags.put(color, tags.get(color) - tagged);
            tags.merge(ManaColor.COLORLESS, tagged, Integer::sum);
        }
    }

    private static int moveColoredManaToColorless(Map<ManaColor, Integer> bucket) {
        int total = 0;
        for (ManaColor color : ManaColor.COLORS) {
            int amount = bucket.getOrDefault(color, 0);
            if (amount > 0) {
                bucket.put(color, 0);
                bucket.merge(ManaColor.COLORLESS, amount, Integer::sum);
                total += amount;
            }
        }
        return total;
    }

    private static void moveColoredManaToColorlessBuckets(Map<?, EnumMap<ManaColor, Integer>> buckets) {
        for (EnumMap<ManaColor, Integer> bucket : buckets.values()) {
            moveColoredManaToColorless(bucket);
        }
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
     * of the given colors.
     *
     * @param protectedColors colors that remain in every mana bucket
     * @return whether any mana was drained
     */
    public boolean drainNonPersistent(Set<ManaColor> protectedColors) {
        int totalBefore = getTotalAllMana();
        for (ManaColor color : ManaColor.values()) {
            if (!protectedColors.contains(color)) {
                units.takeAll(unit -> unit.color() == color && unit.expiry() == ManaExpiry.STEP);
            }
        }

        drainColorBucket(artifactOnlyMana, protectedColors);
        drainColorBucket(artifactSpellOnlyMana, protectedColors);
        drainColorBucket(artifactAbilityOnlyMana, protectedColors);
        drainColorBucket(artifactSpellOrAbilityOnlyMana, protectedColors);
        drainColorBucket(promotedArtifactSpellOrAbilityOnlyMana, protectedColors);
        drainColorBucket(nonartifactSpellProhibitedMana, protectedColors);
        drainColorBucket(promotedNonartifactSpellProhibitedMana, protectedColors);


        if (!protectedColors.contains(ManaColor.COLORLESS)) {
            artifactOnlyColorless = 0;
            artifactSpellOnlyColorless = 0;
            artifactAbilityOnlyColorless = 0;
            powerstoneOnlyColorless = Math.min(powerstoneOnlyColorless,
                    persistentPowerstoneOnlyColorless);
            persistentPowerstoneOnlyColorless = Math.min(
                    powerstoneOnlyColorless, persistentPowerstoneOnlyColorless);
            myrOnlyColorless = 0;
        }

        return totalBefore != getTotalAllMana();
    }

    private static void drainColorBucket(EnumMap<ManaColor, Integer> bucket,
                                          Set<ManaColor> protectedColors) {
        for (ManaColor color : ManaColor.values()) {
            if (!protectedColors.contains(color)) {
                bucket.put(color, 0);
            }
        }
    }

    private void clampColorTag(EnumMap<ManaColor, Integer> bucket,
                               Set<ManaColor> protectedColors) {
        for (ManaColor color : ManaColor.values()) {
            if (!protectedColors.contains(color)) {
                bucket.put(color, Math.min(bucket.getOrDefault(color, 0), units.count(color)));
            }
        }
    }

    private static void drainColorMap(Map<?, EnumMap<ManaColor, Integer>> buckets,
                                       Set<ManaColor> protectedColors) {
        for (EnumMap<ManaColor, Integer> bucket : buckets.values()) {
            bucket.keySet().removeIf(color -> !protectedColors.contains(color));
        }
        buckets.values().removeIf(EnumMap::isEmpty);
    }

    /**
     * Ends the "until end of turn" duration of the mana in this pool: it now empties at the end of the
     * current step like ordinary mana, so the cleanup step's drain removes it.
     */
    public void clearPersistentMana() {
        shortenExpiry(ManaExpiry.END_OF_TURN);
        persistentPowerstoneOnlyColorless = 0;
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

    /** Amount of regular mana of {@code color} that lasts until end of turn. */
    public int getPersistentMana(ManaColor color) {
        return get(color, ManaExpiry.END_OF_TURN);
    }

    public Map<String, Integer> toMap() {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (ManaColor color : ManaColor.values()) {
            int amount = units.count(unit -> unit.color() == color);
            if (color == ManaColor.COLORLESS) {
                amount += artifactOnlyColorless + artifactSpellOnlyColorless + artifactAbilityOnlyColorless + myrOnlyColorless
                        + powerstoneOnlyColorless;
            }
            amount += artifactOnlyMana.getOrDefault(color, 0);
            amount += artifactSpellOnlyMana.getOrDefault(color, 0);
            amount += artifactAbilityOnlyMana.getOrDefault(color, 0);
            amount += artifactSpellOrAbilityOnlyMana.getOrDefault(color, 0);
            map.put(color.getCode(), amount);
        }
        return map;
    }

    /**
     * Returns the total colored mana available across all pool buckets.
     * Colorless-only buckets (artifact-only, myr-only, etc.) are excluded.
     */
    public EnumMap<ManaColor, Integer> getColoredManaTotals() {
        EnumMap<ManaColor, Integer> totals = new EnumMap<>(ManaColor.class);
        for (ManaColor color : ManaColor.values()) {
            if (color == ManaColor.COLORLESS) {
                continue;
            }
            int amount = units.count(unit -> unit.color() == color);
            amount += artifactOnlyMana.getOrDefault(color, 0);
            amount += artifactSpellOnlyMana.getOrDefault(color, 0);
            amount += artifactAbilityOnlyMana.getOrDefault(color, 0);
            amount += artifactSpellOrAbilityOnlyMana.getOrDefault(color, 0);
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
