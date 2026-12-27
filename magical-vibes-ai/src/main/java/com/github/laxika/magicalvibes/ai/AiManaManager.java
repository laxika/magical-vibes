package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaDue;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.ManaSpendPermissions;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
import com.github.laxika.magicalvibes.model.effect.TapCreaturesForManaCost;
import com.github.laxika.magicalvibes.model.effect.DamageDealingEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ManaProducingEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.service.effect.replacement.mana.LandManaReplacementService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;

import com.github.laxika.magicalvibes.service.trigger.WatchedAbilities;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * Shared mana management logic for AI: virtual mana pool calculation,
 * land tapping, and X-cost spell management.
 */
public class AiManaManager {

    private static final int MAX_PAYMENT_SEARCH_NODES = 100_000;
    private static final int ACTIVATION_COST = 100;
    private static final int PAIN_MANA_COST = 10_000;
    private static final int ATTACHED_TAP_TRIGGER_COST = 1_000_000;

    private final GameQueryService gameQueryService;
    private final PotentialManaService potentialManaService;
    private final AmountEvaluationService amountEvaluationService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ManaSpendRules manaSpendRules;

    /** A manager that judges payments with no spending permission and no restricted mana accepted. */
    public AiManaManager(GameQueryService gameQueryService, PotentialManaService potentialManaService) {
        this(gameQueryService, potentialManaService, null);
    }

    /** A manager that judges each payment by {@code manaSpendRules}, as the engine judges it. */
    public AiManaManager(GameQueryService gameQueryService, PotentialManaService potentialManaService,
                         ManaSpendRules manaSpendRules) {
        this.gameQueryService = gameQueryService;
        this.potentialManaService = potentialManaService;
        this.manaSpendRules = manaSpendRules;
        this.predicateEvaluationService = new PredicateEvaluationService(gameQueryService);
        this.amountEvaluationService = new AmountEvaluationService(predicateEvaluationService, gameQueryService);
    }

    /**
     * Callback for tapping a permanent for mana. When abilityIndex is null,
     * uses the basic tapPermanent path (for a land whose land types an effect set). When non-null,
     * activates the specific activated ability at that index.
     */
    @FunctionalInterface
    public interface ManaTapAction {
        void tap(int permanentIndex, Integer abilityIndex);

        /**
         * Answers the choice of a mana's color a tap opened with {@code key}, the color the payment was planned with.
         * An action that leaves the choice to be answered later does nothing.
         */
        default void chooseManaColor(String key) {
        }
    }

    private record TappedPermanentRequirement(int count, List<UUID> candidateIds) {
        private TappedPermanentRequirement {
            candidateIds = List.copyOf(candidateIds);
        }
    }

    private record ManaActivation(UUID permanentId, Integer abilityIndex,
                                  List<TappedPermanentRequirement> tappedPermanentRequirements) {
        private ManaActivation {
            tappedPermanentRequirements = List.copyOf(tappedPermanentRequirements);
        }

        private ManaActivation(UUID permanentId, Integer abilityIndex) {
            this(permanentId, abilityIndex, List.of());
        }
    }

    private record PlannedTap(ManaActivation activation, Map<ManaColor, Integer> output) {
    }

    private record ManaPaymentPlan(List<PlannedTap> taps) {
        private ManaPaymentPlan {
            taps = List.copyOf(taps);
        }
    }

    @FunctionalInterface
    private interface ManaPaymentRequirement {
        boolean isSatisfied(ManaPool pool, Set<UUID> activatedPermanentIds);
    }

    /**
     * The payment {@code playerId} makes from {@code pool}, their pool or a copy of it, for {@code paidFor}: the mana
     * it may spend and how (CR 106.6, 609.4b). Building it only reads the game; nothing is opened on a pool.
     */
    public ManaSpendContext contextFor(GameData gameData, UUID playerId, ManaPool pool, ManaPaidFor paidFor) {
        return ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, pool, paidFor);
    }

    /** As {@link #contextFor(GameData, UUID, ManaPool, ManaPaidFor)}, from {@code playerId}'s own pool. */
    public ManaSpendContext contextFor(GameData gameData, UUID playerId, ManaPaidFor paidFor) {
        return contextFor(gameData, playerId, gameData.playerManaPools.get(playerId), paidFor);
    }

    public VirtualManaPool buildVirtualManaPool(GameData gameData, UUID aiPlayerId) {
        return potentialManaService.buildVirtualManaPool(gameData, aiPlayerId);
    }

    /**
     * The mana {@code playerId} could pay for a spell with: as {@link #buildVirtualManaPool}, without the abilities that
     * can't be activated while casting ({@link PotentialManaService#buildVirtualManaPoolForCast}).
     */
    public VirtualManaPool buildVirtualManaPoolForCast(GameData gameData, UUID playerId) {
        return buildVirtualManaPoolForCast(gameData, playerId, Set.of());
    }

    /** As {@link #buildVirtualManaPoolForCast}, without the mana of the permanents {@code excludedPermanentIds}. */
    public VirtualManaPool buildVirtualManaPoolForCast(GameData gameData, UUID playerId,
                                                       Set<UUID> excludedPermanentIds) {
        return potentialManaService.buildVirtualManaPoolForCast(gameData, playerId, excludedPermanentIds);
    }

    /** As {@link #buildVirtualManaPool}, without the mana of the permanents {@code excludedPermanentIds}. */
    public VirtualManaPool buildVirtualManaPoolWithout(GameData gameData, UUID playerId,
                                                       Set<UUID> excludedPermanentIds) {
        return potentialManaService.buildVirtualManaPoolWithout(gameData, playerId, excludedPermanentIds);
    }

    /**
     * Builds a virtual mana pool from non-creature mana sources only (lands, artifacts, etc.).
     * Used to estimate mana available after an alpha strike where all creatures will be
     * tapped from attacking. Includes mana already in the pool plus untapped non-creature
     * permanents with mana abilities.
     */
    public VirtualManaPool buildLandOnlyVirtualManaPool(GameData gameData, UUID aiPlayerId) {
        return potentialManaService.buildLandOnlyVirtualManaPool(gameData, aiPlayerId);
    }

    /**
     * Returns true if an activated ability is a free tap-based mana ability:
     * requires tap, has no mana cost, and produces mana.
     */
    public static boolean isFreeTapManaAbility(ActivatedAbility ability) {
        return PotentialManaService.isFreeTapManaAbility(ability);
    }

    /**
     * Returns true if {@code ability} is a mana ability the AI could tap {@code permanent} for right
     * now — the shared gate behind both the virtual pool and every payment path, so planned mana is
     * always mana the engine will actually let us produce.
     */
    public boolean canTapForManaNow(ActivatedAbility ability, int abilityIndex, Permanent permanent,
                                    GameData gameData, UUID playerId) {
        return potentialManaService.canTapForManaNow(ability, abilityIndex, permanent, gameData, playerId);
    }

    /**
     * The permanent's abilities in the order the engine indexes them, so an {@code abilityIndex}
     * the AI plans with is the one {@code activateAbility} resolves.
     */
    public List<ActivatedAbility> activatedAbilitiesFor(GameData gameData, Permanent permanent) {
        return potentialManaService.activatedAbilitiesFor(gameData, permanent, permanent.getCard());
    }

    void tapLandsForCost(GameData gameData, UUID aiPlayerId, String manaCostStr, int costModifier, ManaTapAction action,
                         ManaPaidFor paidFor) {
        tapLandsForCost(gameData, aiPlayerId, manaCostStr, costModifier, action, false, paidFor);
    }

    public void tapSourcesForCost(GameData gameData, UUID playerId, String manaCost,
                                  int additionalGenericCost, ManaTapAction action, ManaPaidFor paidFor) {
        tapLandsForCost(gameData, playerId, manaCost, additionalGenericCost, action, paidFor);
    }

    public void tapSourcesForCost(GameData gameData, UUID playerId, ManaCost cost,
                                  int additionalGenericCost, ManaTapAction action, ManaPaidFor paidFor) {
        tapLandsForCostExcluding(gameData, playerId, cost, additionalGenericCost, action, false, Set.of(), paidFor);
    }

    /**
     * Taps mana sources for the cost of an activated ability, sparing the permanents the activation still needs:
     * {@code sourcePermanentId}, the ability's source when it has a {@code {T}} cost and so can't be tapped for mana
     * too, {@code tappedForMana}, the creatures that pay one mana each of the cost ({@link #creaturesPayingMana},
     * {@code null} for an ability no creature may pay for), and {@code targetId} when giving mana would take it off the
     * battlefield ({@link #poolKeepingTarget}).
     *
     * @return whether the ability can still be activated at {@code targetId}: false when it was a permanent and the
     *         cost of a mana ability took it off the battlefield
     */
    public boolean tapSourcesForAbilityCost(
            GameData gameData, UUID playerId, String manaCost, int additionalGenericCost,
            ManaTapAction action, UUID sourcePermanentId, UUID targetId, List<UUID> tappedForMana,
            ManaPaidFor paidFor) {
        Set<UUID> excludedPermanentIds = new HashSet<>(tappedForMana == null ? List.of() : tappedForMana);
        int generic = additionalGenericCost - excludedPermanentIds.size();
        if (manaCost == null && generic <= 0) {
            return true;
        }
        if (sourcePermanentId != null) {
            excludedPermanentIds.add(sourcePermanentId);
        }
        if (leavesBattlefieldForMana(gameData, playerId, targetId)) {
            excludedPermanentIds.add(targetId);
        }
        boolean targetsPermanent = targetId != null && gameQueryService.findPermanentById(gameData, targetId) != null;
        tapLandsForCostExcluding(gameData, playerId, manaCost == null ? "{0}" : manaCost, generic, action, false,
                excludedPermanentIds, paidFor);
        return !targetsPermanent || gameQueryService.findPermanentById(gameData, targetId) != null;
    }

    /**
     * The mana {@code playerId} can pay an ability at {@code targetId} with: {@code virtualPool}, all they could make,
     * without the mana of a target that leaves the battlefield to give it (Diamond Lion). Its mana abilities are
     * activated before the ability is, so it would be no target any more.
     */
    public ManaPool poolKeepingTarget(GameData gameData, UUID playerId, ManaPool virtualPool, UUID targetId) {
        return leavesBattlefieldForMana(gameData, playerId, targetId)
                ? buildVirtualManaPoolWithout(gameData, playerId, Set.of(targetId))
                : virtualPool;
    }

    /** Whether {@code permanentId} is a permanent of {@code playerId}'s with a mana ability whose cost it is itself. */
    private boolean leavesBattlefieldForMana(GameData gameData, UUID playerId, UUID permanentId) {
        Permanent permanent = permanentId == null ? null
                : findPermanent(gameData.playerBattlefields.getOrDefault(playerId, List.of()), permanentId);
        return permanent != null && activatedAbilitiesFor(gameData, permanent).stream()
                .filter(AiManaManager::isFreeTapManaAbility)
                .flatMap(ability -> ability.getEffects().stream())
                .anyMatch(effect -> effect instanceof ExileSelfCost
                        || effect instanceof CostEffect cost && cost.consumesSourcePermanent());
    }

    /**
     * The creatures {@code playerId} taps rather than pay mana of {@code ability}'s cost ({@link
     * TapCreaturesForManaCost}): as few as let their mana pay the rest, those giving the least mana first and of those
     * the weakest. A creature named here gives no mana, as it can't be tapped or sacrificed for mana and tapped for the
     * cost too, nor does {@code targetId} when that would take it off the battlefield ({@link #poolKeepingTarget}).
     *
     * @param payable whether the ability can be activated with the mana of a pool and those creatures tapped
     * @return the creatures, none when the mana alone pays the cost or nothing does; {@code null} when the ability has
     *         no such cost
     */
    public List<UUID> creaturesPayingMana(GameData gameData, UUID playerId, Permanent source, ActivatedAbility ability,
                                          UUID targetId, BiPredicate<ManaPool, List<UUID>> payable) {
        if (ability.getEffects().stream().noneMatch(TapCreaturesForManaCost.class::isInstance)) {
            return null;
        }
        Map<UUID, Integer> manaWithout = new HashMap<>();
        List<Permanent> creatures = new ArrayList<>();
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
            if (!permanent.isTapped() && !permanent.isTapRestrictedUnlessAttacking()
                    && !(ability.isRequiresTap() && permanent.getId().equals(source.getId()))
                    && gameQueryService.isCreature(gameData, permanent)) {
                creatures.add(permanent);
                manaWithout.put(permanent.getId(),
                        buildVirtualManaPoolWithout(gameData, playerId, Set.of(permanent.getId())).getTotal());
            }
        }
        creatures.sort(Comparator.comparingInt((Permanent creature) -> -manaWithout.get(creature.getId()))
                .thenComparingInt(creature -> gameQueryService.getEffectivePower(gameData, creature)));

        Set<UUID> excludedPermanentIds = new HashSet<>();
        if (ability.isRequiresTap()) {
            excludedPermanentIds.add(source.getId());
        }
        if (leavesBattlefieldForMana(gameData, playerId, targetId)) {
            excludedPermanentIds.add(targetId);
        }
        List<UUID> tapped = new ArrayList<>();
        for (int count = 0; count <= creatures.size(); count++) {
            if (count > 0) {
                UUID creatureId = creatures.get(count - 1).getId();
                tapped.add(creatureId);
                excludedPermanentIds.add(creatureId);
            }
            if (payable.test(buildVirtualManaPoolWithout(gameData, playerId, excludedPermanentIds),
                    List.copyOf(tapped))) {
                return List.copyOf(tapped);
            }
        }
        return List.of();
    }

    void tapLandsForCost(GameData gameData, UUID aiPlayerId, String manaCostStr, int costModifier, ManaTapAction action,
                         boolean skipChoiceSources, ManaPaidFor paidFor) {
        tapLandsForCost(gameData, aiPlayerId, manaCostStr, costModifier, action, skipChoiceSources, null, paidFor);
    }

    /**
     * @param excludePermanentId a permanent that must never be used as a mana source, or null —
     *                           e.g. the source of a {T}-ability whose mana cost is being paid
     *                           (tapping it for mana would make its own ability unactivatable)
     */
    void tapLandsForCost(GameData gameData, UUID aiPlayerId, String manaCostStr, int costModifier, ManaTapAction action,
                         boolean skipChoiceSources, UUID excludePermanentId, ManaPaidFor paidFor) {
        Set<UUID> excludedPermanentIds = excludePermanentId == null
                ? Set.of()
                : Set.of(excludePermanentId);
        tapLandsForCostExcluding(gameData, aiPlayerId, manaCostStr, costModifier, action,
                skipChoiceSources, excludedPermanentIds, paidFor);
    }

    void tapLandsForCostExcluding(GameData gameData, UUID aiPlayerId, String manaCostStr,
                                  int costModifier, ManaTapAction action, boolean skipChoiceSources,
                                  Set<UUID> excludedPermanentIds, ManaPaidFor paidFor) {
        tapLandsForCostExcluding(gameData, aiPlayerId, new ManaCost(manaCostStr),
                costModifier, action, skipChoiceSources, excludedPermanentIds, paidFor);
    }

    void tapLandsForCostExcluding(GameData gameData, UUID aiPlayerId, ManaCost cost,
                                  int costModifier, ManaTapAction action, boolean skipChoiceSources,
                                  Set<UUID> excludedPermanentIds, ManaPaidFor paidFor) {
        tapLandsForCostExcluding(gameData, aiPlayerId, cost, costModifier, action, skipChoiceSources,
                excludedPermanentIds, paidFor, ManaSpendPermissions.NONE);
    }

    /**
     * Taps {@code playerId}'s mana sources, none of them among {@code excludedPermanentIds}, when they can give their
     * pool the mana {@code due} takes; none is tapped when they can't.
     *
     * @return whether they can
     */
    boolean tapSourcesPaying(GameData gameData, UUID playerId, ManaDue due, ManaTapAction action,
                             Set<UUID> excludedPermanentIds) {
        if (!canPay(gameData, playerId, due, excludedPermanentIds)) {
            return false;
        }
        tapSourcesFor(gameData, playerId, due, 0, action, excludedPermanentIds);
        return true;
    }

    /**
     * Whether a mana ability of {@code permanent} sacrifices it (Treasure, Lotus Petal): it can't both give that mana
     * and be given up for another cost of the same cast, as mana abilities are activated before costs are paid
     * (CR 601.2g, 601.2h).
     */
    public boolean sacrificesItselfForMana(GameData gameData, Permanent permanent) {
        return potentialManaService.activatedAbilitiesFor(gameData, permanent, permanent.getCard()).stream()
                .anyMatch(ability -> AbilityActivationService.isManaAbility(ability)
                        && ability.getEffects().stream().anyMatch(SacrificeSelfCost.class::isInstance));
    }

    /**
     * What {@code playerId}'s cast of {@code spell} takes when it pays {@code cost} with X {@code xValue} and
     * {@code additionalGeneric} more generic mana, spent as their permissions let them.
     */
    public ManaDue dueFor(GameData gameData, UUID playerId, Card spell, ManaCost cost, int xValue,
                          int additionalGeneric) {
        ManaPaidFor.Spell paidFor = new ManaPaidFor.Spell(spell);
        return ManaDue.of(cost, xValue, additionalGeneric, List.of(), paidFor,
                contextFor(gameData, playerId, paidFor).permissions());
    }

    /**
     * Whether {@code playerId}'s pool and mana sources, none of them among {@code excludedPermanentIds}, give the mana
     * {@code due} takes.
     */
    public boolean canPay(GameData gameData, UUID playerId, ManaDue due, Set<UUID> excludedPermanentIds) {
        ManaCost cost = new ManaCost(due.manaCost());
        Card spell = due.paidFor().card();
        ManaPool currentPool = gameData.playerManaPools.get(playerId);
        // Whether mana came from a basic land isn't part of a planned tap, so those lands are judged all together.
        ManaPool pool = spell.isRequiresBasicLandMana() ? buildVirtualManaPoolForCast(gameData, playerId) : currentPool;
        ManaSpendContext context = contextFor(gameData, playerId, pool, due.paidFor())
                .withPermissions(due.permissions());
        return covers(pool, context, cost, due)
                || !spell.isRequiresBasicLandMana()
                && hasPaymentPlan(gameData, playerId, currentPool, spell.isRequiresCreatureMana(),
                excludedPermanentIds, (planned, ignored) -> covers(planned, context, cost, due));
    }

    /**
     * Taps mana sources for {@code due}, spent as it may be, and {@code moreGeneric} generic mana besides, as many as
     * there are when they fall short, none of them among {@code excludedPermanentIds}: only creatures, or basic lands,
     * for a spell only their mana can cast, and for one that restricts the mana its X is paid with, sources of that
     * mana.
     */
    void tapSourcesFor(GameData gameData, UUID playerId, ManaDue due, int moreGeneric, ManaTapAction action,
                       Set<UUID> excludedPermanentIds) {
        ManaCost cost = new ManaCost(due.manaCost());
        int generic = due.additionalGeneric() + moreGeneric;
        Card spell = due.paidFor().card();
        if (spell.isRequiresBasicLandMana()) {
            tapBasicLandsForCostExcluding(gameData, playerId, cost, generic, action, excludedPermanentIds,
                    due.paidFor());
        } else if (spell.isRequiresCreatureMana()) {
            tapCreaturesForCostExcluding(gameData, playerId, cost, generic, action, excludedPermanentIds,
                    due.paidFor());
        } else if (spell.getXColorRestrictions() != null && due.paidFor().xValue() > 0) {
            tapLandsForXSpellExcluding(gameData, playerId, spell, withX(cost), due.paidFor().xValue(),
                    generic - due.paidFor().xValue(), action, excludedPermanentIds, due.paidFor());
        } else {
            tapLandsForCostExcluding(gameData, playerId, cost, generic, action, false, excludedPermanentIds,
                    due.paidFor(), due.permissions());
        }
    }

    /** Whether {@code pool} pays {@code due}, with only the mana that may be spent on its spell. */
    boolean covers(GameData gameData, UUID playerId, ManaPool pool, ManaDue due) {
        return covers(pool, contextFor(gameData, playerId, pool, due.paidFor()).withPermissions(due.permissions()),
                new ManaCost(due.manaCost()), due);
    }

    private static boolean covers(ManaPool pool, ManaSpendContext context, ManaCost cost, ManaDue due) {
        Card spell = due.paidFor().card();
        if (spell.isRequiresBasicLandMana()) {
            return cost.canPayBasicLandOnly(pool, context, 0, due.additionalGeneric());
        }
        if (spell.isRequiresCreatureMana()) {
            return cost.canPayCreatureOnly(pool, context, due.additionalGeneric());
        }
        int x = due.paidFor().xValue();
        return spell.getXColorRestrictions() != null && x > 0
                ? withX(cost).canPay(pool, context, x, spell.getXColorRestrictions(), due.additionalGeneric() - x)
                : cost.canPay(pool, context, 0, due.additionalGeneric());
    }

    private static ManaCost withX(ManaCost cost) {
        return new ManaCost("{X}" + cost.toManaCostString());
    }

    private void tapLandsForCostExcluding(GameData gameData, UUID aiPlayerId, ManaCost cost,
                                          int costModifier, ManaTapAction action, boolean skipChoiceSources,
                                          Set<UUID> excludedPermanentIds, ManaPaidFor paidFor,
                                          ManaSpendPermissions permissions) {
        ManaPool currentPool = gameData.playerManaPools.get(aiPlayerId);
        Set<UUID> excludedIds = excludedPermanentIds == null
                ? Set.of()
                : Set.copyOf(excludedPermanentIds);
        ManaSpendContext context = contextFor(gameData, aiPlayerId, currentPool, paidFor)
                .withPermissions(permissions);

        if (cost.canPay(currentPool, context, costModifier)) {
            return;
        }

        List<Permanent> battlefield = gameData.playerBattlefields.get(aiPlayerId);
        if (battlefield == null) {
            return;
        }

        ManaPaymentPlan paymentPlan = findPaymentPlan(gameData, aiPlayerId, cost, currentPool, context,
                costModifier, skipChoiceSources, false, excludedIds);
        if (paymentPlan != null) {
            executePaymentPlan(gameData, aiPlayerId, battlefield,
                    pool -> cost.canPay(pool, context, costModifier), action, paymentPlan);
            return;
        }

        // Track the initial decision so we only bail when a mana ability opens a NEW input
        // prompt (e.g. color choice), not when we're already awaiting input for something
        // else (e.g. attacker declaration during attack tax payment).
        UUID initialDecision = activeDecision(gameData);
        Set<Permanent> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Permanent p : battlefield) {
            if (excludedIds.contains(p.getId())) {
                visited.add(p);
            }
        }

        while (true) {
            int index = pickBestTapIndex(gameData, aiPlayerId, battlefield, cost, currentPool,
                    skipChoiceSources, false, visited);
            if (index < 0) {
                return;
            }
            visited.add(battlefield.get(index));
            if (!tapCandidate(gameData, aiPlayerId, battlefield, index, cost, currentPool, action)) {
                continue;
            }
            currentPool = gameData.playerManaPools.get(aiPlayerId);
            if (cost.canPay(currentPool, context, costModifier)) {
                return;
            }
            if (!Objects.equals(activeDecision(gameData), initialDecision)) {
                return;
            }
        }
    }

    void tapBasicLandsForCostExcluding(GameData gameData, UUID aiPlayerId, String manaCostStr,
                                       int costModifier, ManaTapAction action,
                                       Set<UUID> excludedPermanentIds, ManaPaidFor paidFor) {
        tapBasicLandsForCostExcluding(gameData, aiPlayerId, new ManaCost(manaCostStr), costModifier,
                action, excludedPermanentIds, paidFor);
    }

    void tapBasicLandsForCostExcluding(GameData gameData, UUID aiPlayerId, ManaCost cost,
                                       int costModifier, ManaTapAction action,
                                       Set<UUID> excludedPermanentIds, ManaPaidFor paidFor) {
        ManaPool currentPool = gameData.playerManaPools.get(aiPlayerId);
        Set<UUID> excludedIds = excludedPermanentIds == null
                ? Set.of()
                : Set.copyOf(excludedPermanentIds);
        ManaSpendContext context = contextFor(gameData, aiPlayerId, currentPool, paidFor);

        if (cost.canPayBasicLandOnly(currentPool, context, 0, costModifier)) {
            return;
        }

        List<Permanent> battlefield = gameData.playerBattlefields.get(aiPlayerId);
        if (battlefield == null) {
            return;
        }

        UUID initialDecision = activeDecision(gameData);
        Set<Permanent> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Permanent permanent : battlefield) {
            if (excludedIds.contains(permanent.getId())
                    || !gameQueryService.hasEffectiveSupertype(gameData, permanent, CardSupertype.BASIC)) {
                visited.add(permanent);
            }
        }

        while (true) {
            int index = pickBestTapIndex(gameData, aiPlayerId, battlefield, cost, currentPool,
                    false, false, visited);
            if (index < 0) {
                return;
            }
            visited.add(battlefield.get(index));
            if (!tapCandidate(gameData, aiPlayerId, battlefield, index, cost, currentPool, action)) {
                continue;
            }
            currentPool = gameData.playerManaPools.get(aiPlayerId);
            if (cost.canPayBasicLandOnly(currentPool, context, 0, costModifier)) {
                return;
            }
            if (!Objects.equals(activeDecision(gameData), initialDecision)) {
                return;
            }
        }
    }

    private void executePaymentPlan(GameData gameData, UUID playerId, List<Permanent> battlefield,
                                    Predicate<ManaPool> paid, ManaTapAction action, ManaPaymentPlan plan) {
        UUID initialDecision = activeDecision(gameData);
        for (PlannedTap tap : plan.taps()) {
            ManaActivation activation = tap.activation();
            ManaPool pool = gameData.playerManaPools.get(playerId);
            if (paid.test(pool)) {
                return;
            }
            int index = indexOfPermanent(battlefield, activation.permanentId());
            if (index < 0 || battlefield.get(index).isTapped()) {
                continue;
            }
            action.tap(index, activation.abilityIndex());
            choosePlannedColors(gameData, playerId, initialDecision, action, tap.output());
            if (!Objects.equals(activeDecision(gameData), initialDecision)) {
                return;
            }
        }
    }

    /**
     * Answers the mana color choices a planned tap opened with the colors the plan counts on, one by one for mana in a
     * combination of colors, until {@code initialDecision} is asked again. Any other question is left open.
     */
    private static void choosePlannedColors(GameData gameData, UUID playerId, UUID initialDecision,
                                            ManaTapAction action, Map<ManaColor, Integer> output) {
        Map<ManaColor, Integer> wanted = new HashMap<>(output);
        UUID decision = activeDecision(gameData);
        while (!Objects.equals(decision, initialDecision)) {
            PendingInteraction.ColorChoice choice =
                    gameData.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            if (choice == null || !playerId.equals(choice.playerId()) || choice.keys().isEmpty()
                    || !(choice.context() instanceof ChoiceContext.ManaColorChoice)) {
                return;
            }
            String key = wanted.entrySet().stream()
                    .filter(mana -> mana.getValue() > 0 && choice.keys().contains(mana.getKey().name()))
                    .map(mana -> mana.getKey().name())
                    .findFirst().orElse(choice.keys().getFirst());
            wanted.computeIfPresent(ManaColor.valueOf(key), (color, amount) -> amount - 1);
            action.chooseManaColor(key);
            UUID next = activeDecision(gameData);
            if (Objects.equals(next, decision)) {
                return;
            }
            decision = next;
        }
    }

    private static int indexOfPermanent(List<Permanent> battlefield, UUID permanentId) {
        for (int i = 0; i < battlefield.size(); i++) {
            if (battlefield.get(i).getId().equals(permanentId)) {
                return i;
            }
        }
        return -1;
    }

    void tapCreaturesForCostExcluding(GameData gameData, UUID aiPlayerId, ManaCost cost,
                                      int costModifier, ManaTapAction action,
                                      Set<UUID> excludedPermanentIds, ManaPaidFor paidFor) {
        ManaPool currentPool = gameData.playerManaPools.get(aiPlayerId);
        Set<UUID> excludedIds = excludedPermanentIds == null
                ? Set.of()
                : Set.copyOf(excludedPermanentIds);
        ManaSpendContext context = contextFor(gameData, aiPlayerId, currentPool, paidFor);

        if (cost.canPayCreatureOnly(currentPool, context, costModifier)) {
            return;
        }

        List<Permanent> battlefield = gameData.playerBattlefields.get(aiPlayerId);
        if (battlefield == null) {
            return;
        }

        UUID initialDecision = activeDecision(gameData);
        Set<Permanent> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Permanent p : battlefield) {
            if (excludedIds.contains(p.getId())) {
                visited.add(p);
            }
        }

        while (true) {
            int index = pickBestTapIndex(gameData, aiPlayerId, battlefield, cost, currentPool,
                    false, true, visited);
            if (index < 0) {
                return;
            }
            visited.add(battlefield.get(index));
            if (!tapCandidate(gameData, aiPlayerId, battlefield, index, cost, currentPool, action)) {
                continue;
            }
            currentPool = gameData.playerManaPools.get(aiPlayerId);
            if (cost.canPayCreatureOnly(currentPool, context, costModifier)) {
                return;
            }
            if (!Objects.equals(activeDecision(gameData), initialDecision)) {
                return;
            }
        }
    }

    /**
     * Taps mana sources for {@code card} with X {@code xValue}, each for the mana a plan paying the whole cost takes
     * from it, so a source of several colors gives the one a restricted X needs. As many as there are when none pays.
     */
    void tapLandsForXSpellExcluding(GameData gameData, UUID aiPlayerId, Card card,
                                    ManaCost cost, int xValue, int costModifier,
                                    ManaTapAction action, Set<UUID> excludedPermanentIds, ManaPaidFor paidFor) {
        ManaPool currentPool = gameData.playerManaPools.get(aiPlayerId);
        Set<UUID> excludedIds = excludedPermanentIds == null
                ? Set.of()
                : Set.copyOf(excludedPermanentIds);
        ManaSpendContext context = contextFor(gameData, aiPlayerId, currentPool, paidFor);

        if (isXSpellPaid(cost, card, currentPool, context, xValue, costModifier)) {
            return;
        }

        List<Permanent> battlefield = gameData.playerBattlefields.get(aiPlayerId);
        if (battlefield == null) {
            return;
        }

        ManaPaymentPlan paymentPlan = findPaymentPlanWithRequirement(gameData, aiPlayerId, cost, currentPool,
                false, false, excludedIds,
                (pool, ignored) -> isXSpellPaid(cost, card, pool, context, xValue, costModifier));
        if (paymentPlan != null) {
            executePaymentPlan(gameData, aiPlayerId, battlefield,
                    pool -> isXSpellPaid(cost, card, pool, context, xValue, costModifier), action, paymentPlan);
            return;
        }

        UUID initialDecision = activeDecision(gameData);
        Set<Permanent> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Permanent p : battlefield) {
            if (excludedIds.contains(p.getId())) {
                visited.add(p);
            }
        }

        while (true) {
            int index = pickBestTapIndex(gameData, aiPlayerId, battlefield, cost, currentPool,
                    false, false, visited);
            if (index < 0) {
                return;
            }
            visited.add(battlefield.get(index));
            if (!tapCandidate(gameData, aiPlayerId, battlefield, index, cost, currentPool, action)) {
                continue;
            }
            currentPool = gameData.playerManaPools.get(aiPlayerId);
            if (isXSpellPaid(cost, card, currentPool, context, xValue, costModifier)) {
                return;
            }
            if (!Objects.equals(activeDecision(gameData), initialDecision)) {
                return;
            }
        }
    }

    /**
     * Taps mana sources for {@code cost} with the largest X, at most {@code mostX}, that they and the mana already
     * floating can pay when only {@code xColor} mana may be spent on X. Sources that would ask for a color are left
     * alone, as another choice is open; none is tapped when no X of at least 1 can be paid.
     */
    void tapSourcesForColoredX(GameData gameData, UUID playerId, ManaCost cost, int mostX, ManaColor xColor,
                               ManaTapAction action, ManaPaidFor paidFor) {
        ManaPool currentPool = gameData.playerManaPools.get(playerId);
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return;
        }
        ManaSpendContext context = contextFor(gameData, playerId, currentPool, paidFor);
        Set<ManaColor> xColors = Set.of(xColor);
        for (int candidate = mostX; candidate >= 1; candidate--) {
            int x = candidate;
            if (cost.canPay(currentPool, context, x, xColors, 0)) {
                return;
            }
            ManaPaymentPlan plan = findPaymentPlanWithRequirement(gameData, playerId, cost, currentPool, true, false,
                    Set.of(), (pool, ignored) -> cost.canPay(pool, context, x, xColors, 0));
            if (plan != null) {
                executePaymentPlan(gameData, playerId, battlefield,
                        pool -> cost.canPay(pool, context, x, xColors, 0), action, plan);
                return;
            }
        }
    }

    private static boolean isXSpellPaid(ManaCost cost, Card card, ManaPool pool, ManaSpendContext context, int xValue,
                                        int costModifier) {
        if (card.getXColorRestrictions() != null) {
            return cost.canPay(pool, context, xValue, card.getXColorRestrictions(), costModifier);
        }
        return cost.canPay(pool, context, xValue, costModifier);
    }

    private record ManaOption(ManaActivation activation, Map<ManaColor, Integer> output, int cost) {}

    private record ManaSourceOptions(List<ManaOption> options, boolean creature) {}

    private static final class PaymentSearch {
        private ManaPaymentPlan bestPlan;
        private int bestCost = Integer.MAX_VALUE;
        private int visitedNodes;
        private boolean firstPlanOnly;
    }

    private ManaPaymentPlan findPaymentPlan(GameData gameData, UUID playerId, ManaCost cost,
                                            ManaPool currentPool, ManaSpendContext context,
                                            int additionalGenericCost, boolean skipChoiceSources,
                                            boolean creaturesOnly, Set<UUID> excludedPermanentIds) {
        return findPaymentPlanWithRequirement(gameData, playerId, cost, currentPool,
                skipChoiceSources, creaturesOnly, excludedPermanentIds,
                (pool, ignored) -> cost.canPay(pool, context, additionalGenericCost));
    }

    private ManaPaymentPlan findPaymentPlanWithRequirement(
            GameData gameData, UUID playerId, ManaCost cost, ManaPool currentPool,
            boolean skipChoiceSources, boolean creaturesOnly, Set<UUID> excludedPermanentIds,
            ManaPaymentRequirement requirement) {
        List<ManaSourceOptions> sources = collectManaSourceOptions(gameData, playerId,
                skipChoiceSources, creaturesOnly, excludedPermanentIds, false);
        if (sources.isEmpty()) {
            return null;
        }

        PaymentSearch search = new PaymentSearch();
        searchPaymentPlans(sources, 0, requirement, new ManaPool(currentPool),
                new ArrayList<>(), new HashSet<>(), 0, search);
        return orderPaymentPlan(gameData, playerId, cost, currentPool, search.bestPlan);
    }

    /**
     * Whether there is any plan {@link #findPaymentPlanWithRequirement} could pick while a spell is cast, looking no
     * further than the first.
     */
    private boolean hasPaymentPlan(GameData gameData, UUID playerId, ManaPool currentPool, boolean creaturesOnly,
                                   Set<UUID> excludedPermanentIds, ManaPaymentRequirement requirement) {
        PaymentSearch search = new PaymentSearch();
        search.firstPlanOnly = true;
        searchPaymentPlans(collectManaSourceOptions(gameData, playerId, false, creaturesOnly, excludedPermanentIds, true),
                0, requirement, new ManaPool(currentPool), new ArrayList<>(), new HashSet<>(), 0, search);
        return search.bestPlan != null;
    }

    private ManaPaymentPlan orderPaymentPlan(GameData gameData, UUID playerId, ManaCost cost,
                                             ManaPool currentPool, ManaPaymentPlan plan) {
        if (plan == null || plan.taps().size() < 2) {
            return plan;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        List<PlannedTap> ordered = new ArrayList<>(plan.taps());
        ordered.sort((leftTap, rightTap) -> {
            ManaActivation left = leftTap.activation();
            ManaActivation right = rightTap.activation();
            boolean leftConsumesAnotherPermanent = consumesAnotherPermanent(gameData, battlefield, left);
            boolean rightConsumesAnotherPermanent = consumesAnotherPermanent(gameData, battlefield, right);
            if (leftConsumesAnotherPermanent != rightConsumesAnotherPermanent) {
                return Boolean.compare(leftConsumesAnotherPermanent, rightConsumesAnotherPermanent);
            }
            Permanent leftPermanent = findPermanent(battlefield, left.permanentId());
            Permanent rightPermanent = findPermanent(battlefield, right.permanentId());
            int leftScore = leftPermanent == null ? Integer.MIN_VALUE
                    : scoreTapCandidate(gameData, leftPermanent, cost, currentPool);
            int rightScore = rightPermanent == null ? Integer.MIN_VALUE
                    : scoreTapCandidate(gameData, rightPermanent, cost, currentPool);
            return Integer.compare(rightScore, leftScore);
        });
        return new ManaPaymentPlan(ordered);
    }

    /**
     * A mana ability that consumes another permanent must run after that permanent has produced
     * its mana. Otherwise the cost can remove a source that is still waiting in the payment plan.
     */
    private boolean consumesAnotherPermanent(GameData gameData, List<Permanent> battlefield,
                                             ManaActivation activation) {
        if (activation.abilityIndex() == null) {
            return false;
        }
        Permanent permanent = findPermanent(battlefield, activation.permanentId());
        if (permanent == null) {
            return false;
        }
        List<ActivatedAbility> abilities = potentialManaService.activatedAbilitiesFor(
                gameData, permanent, permanent.getCard());
        int index = activation.abilityIndex();
        if (index < 0 || index >= abilities.size()) {
            return false;
        }
        return abilities.get(index).getEffects().stream()
                .filter(CostEffect.class::isInstance)
                .map(CostEffect.class::cast)
                .anyMatch(cost -> cost.consumedPermanentFilter() != null);
    }

    private static Permanent findPermanent(List<Permanent> battlefield, UUID permanentId) {
        for (Permanent permanent : battlefield) {
            if (permanent.getId().equals(permanentId)) {
                return permanent;
            }
        }
        return null;
    }

    private void searchPaymentPlans(List<ManaSourceOptions> sources, int sourceIndex,
                                    ManaPaymentRequirement requirement, ManaPool pool,
                                    List<PlannedTap> taps,
                                    Set<UUID> activatedPermanentIds, int planCost,
                                    PaymentSearch search) {
        if (++search.visitedNodes > MAX_PAYMENT_SEARCH_NODES || planCost >= search.bestCost
                || search.firstPlanOnly && search.bestPlan != null) {
            return;
        }
        if (requirement.isSatisfied(pool, activatedPermanentIds)
                && canSatisfyTappedPermanentRequirements(taps.stream().map(PlannedTap::activation).toList())) {
            search.bestCost = planCost;
            search.bestPlan = new ManaPaymentPlan(taps);
            return;
        }
        if (sourceIndex >= sources.size()) {
            return;
        }

        ManaSourceOptions source = sources.get(sourceIndex);
        for (ManaOption option : source.options()) {
            ManaPool nextPool = new ManaPool(pool);
            ManaProvenance provenance = source.creature()
                    ? ManaProvenance.of(ManaSourceTrait.CREATURE) : ManaProvenance.NONE;
            option.output().forEach((color, amount) -> nextPool.add(color, amount, provenance));
            taps.add(new PlannedTap(option.activation(), option.output()));
            activatedPermanentIds.add(option.activation().permanentId());
            searchPaymentPlans(sources, sourceIndex + 1, requirement, nextPool, taps,
                    activatedPermanentIds, planCost + option.cost(), search);
            activatedPermanentIds.remove(option.activation().permanentId());
            taps.removeLast();
        }

        searchPaymentPlans(sources, sourceIndex + 1, requirement, pool, taps,
                activatedPermanentIds, planCost, search);
    }

    private static boolean canSatisfyTappedPermanentRequirements(List<ManaActivation> activations) {
        Set<UUID> manaSourceIds = new HashSet<>();
        for (ManaActivation activation : activations) {
            manaSourceIds.add(activation.permanentId());
        }

        List<List<UUID>> candidateIdsByRequiredPermanent = new ArrayList<>();
        for (ManaActivation activation : activations) {
            for (TappedPermanentRequirement requirement : activation.tappedPermanentRequirements()) {
                List<UUID> availableCandidates = requirement.candidateIds().stream()
                        .filter(candidateId -> !manaSourceIds.contains(candidateId))
                        .toList();
                if (availableCandidates.size() < requirement.count()) {
                    return false;
                }
                for (int i = 0; i < requirement.count(); i++) {
                    candidateIdsByRequiredPermanent.add(availableCandidates);
                }
            }
        }
        candidateIdsByRequiredPermanent.sort((left, right) -> Integer.compare(left.size(), right.size()));

        Map<UUID, Integer> assignedRequirementByPermanent = new HashMap<>();
        for (int requirementIndex = 0;
             requirementIndex < candidateIdsByRequiredPermanent.size();
             requirementIndex++) {
            if (!assignTappedPermanent(requirementIndex, candidateIdsByRequiredPermanent,
                    assignedRequirementByPermanent, new HashSet<>())) {
                return false;
            }
        }
        return true;
    }

    private static boolean assignTappedPermanent(
            int requirementIndex, List<List<UUID>> candidateIdsByRequiredPermanent,
            Map<UUID, Integer> assignedRequirementByPermanent, Set<UUID> visitedPermanentIds) {
        for (UUID candidateId : candidateIdsByRequiredPermanent.get(requirementIndex)) {
            if (!visitedPermanentIds.add(candidateId)) {
                continue;
            }
            Integer previousRequirement = assignedRequirementByPermanent.get(candidateId);
            if (previousRequirement == null
                    || assignTappedPermanent(previousRequirement, candidateIdsByRequiredPermanent,
                    assignedRequirementByPermanent, visitedPermanentIds)) {
                assignedRequirementByPermanent.put(candidateId, requirementIndex);
                return true;
            }
        }
        return false;
    }

    private List<ManaSourceOptions> collectManaSourceOptions(GameData gameData, UUID playerId,
                                                              boolean skipChoiceSources,
                                                              boolean creaturesOnly,
                                                              Set<UUID> excludedPermanentIds,
                                                              boolean whileCasting) {
        return gameQueryService.withQueryScope(gameData, () -> collectManaSourceOptionsInScope(gameData, playerId,
                skipChoiceSources, creaturesOnly, excludedPermanentIds, whileCasting));
    }

    private List<ManaSourceOptions> collectManaSourceOptionsInScope(GameData gameData, UUID playerId,
                                                                     boolean skipChoiceSources,
                                                                     boolean creaturesOnly,
                                                                     Set<UUID> excludedPermanentIds,
                                                                     boolean whileCasting) {
        List<ManaSourceOptions> sources = new ArrayList<>();
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        for (Permanent permanent : battlefield) {
            if (permanent.isTapped()
                    || excludedPermanentIds.contains(permanent.getId())
                    || !gameQueryService.canActivateManaAbility(gameData, permanent)) {
                continue;
            }
            boolean creature = gameQueryService.isCreature(gameData, permanent);
            if (creaturesOnly && !creature) {
                continue;
            }
            if (gameQueryService.isSummoningSickForTapCost(gameData, permanent, playerId)) {
                continue;
            }

            List<ManaOption> options = manaOptionsForPermanent(
                    gameData, playerId, permanent, skipChoiceSources, whileCasting);
            if (!options.isEmpty()) {
                sources.add(new ManaSourceOptions(options, creature));
            }
        }
        return sources;
    }

    private List<ManaOption> manaOptionsForPermanent(GameData gameData, UUID playerId,
                                                      Permanent permanent,
                                                      boolean skipChoiceSources, boolean whileCasting) {
        if (skipChoiceSources && potentialManaService.wouldTapForManaOpenChoice(gameData, permanent)) {
            return List.of();
        }
        Card card = permanent.getCard();
        Set<ManaColor> replacementColors = effectiveLandManaColors(gameData, permanent);
        int triggerCost = attachedTapTriggerCost(gameData, permanent);
        List<ManaColor> overriddenLandColors = card.hasType(CardType.LAND)
                ? gameQueryService.getOverriddenLandManaColors(gameData, permanent)
                : List.of();
        int versatilityCost = Math.max(0, (replacementColors.isEmpty()
                ? getProducedColors(card).size()
                : replacementColors.size()) - 1) * 5;
        if (!overriddenLandColors.isEmpty()) {
            ManaActivation activation = new ManaActivation(permanent.getId(), null);
            int optionCost = ACTIVATION_COST + versatilityCost + triggerCost;
            List<ManaOption> options = new ArrayList<>(replacementColors.size());
            for (ManaColor color : replacementColors) {
                options.add(new ManaOption(activation, Map.of(color, 1), optionCost));
            }
            return options;
        }
        List<ManaOption> options = new ArrayList<>();
        List<ActivatedAbility> abilities = potentialManaService.activatedAbilitiesFor(gameData, permanent, card);
        for (int i = 0; i < abilities.size(); i++) {
            ActivatedAbility ability = abilities.get(i);
            if (!(whileCasting
                    ? potentialManaService.canTapForManaWhileCasting(ability, i, permanent, gameData, playerId)
                    : potentialManaService.canTapForManaNow(ability, i, permanent, gameData, playerId))) {
                continue;
            }
            boolean painful = ability.getEffects().stream()
                    .anyMatch(e -> e instanceof DealDamageEffect dmg
                            && dmg.players() instanceof PlayerSubject.You);
            List<ManaOption> abilityOptions = manaOptionsForAbility(permanent.getId(), i,
                    ability, triggerCost, versatilityCost, painful,
                    permanent, gameData, playerId);
            options.addAll(applyLandManaAbilityReplacement(gameData, playerId, permanent, ability, abilityOptions));
        }
        return applyLandManaReplacement(replacementColors, options);
    }

    /**
     * Rewrites one land mana ability's options into what the land-mana replacements turn its own
     * mana into ({@link PotentialManaService#landManaAbilityPreview}): the engine runs each ability's
     * output through them, so Overlaid Terrain's granted "two mana of any one color" under Damping
     * Sphere adds a single {C}. Planning it as two colored mana tapped too few sources and sent a
     * cast the engine refused. The whole-land color rewrite that follows keeps the amount set here.
     */
    private List<ManaOption> applyLandManaAbilityReplacement(GameData gameData, UUID playerId, Permanent permanent,
                                                             ActivatedAbility ability, List<ManaOption> options) {
        if (options.isEmpty()) {
            return options;
        }
        int total = options.getFirst().output().values().stream().mapToInt(Integer::intValue).sum();
        LandManaReplacementService.Preview preview = potentialManaService.landManaAbilityPreview(
                gameData, playerId, permanent, ability.getEffects(), total);
        if (preview == null) {
            return options;
        }
        if (preview.amount() <= 0) {
            return List.of();
        }
        Set<ManaOption> replaced = new LinkedHashSet<>();
        for (ManaOption option : options) {
            for (ManaColor color : preview.colors()) {
                replaced.add(new ManaOption(option.activation(), Map.of(color, preview.amount()), option.cost()));
            }
        }
        return new ArrayList<>(replaced);
    }

    /**
     * Colors a land actually produces after type-changing effects and mana-type replacements:
     * every type the land-mana replacements (Infernal Darkness, Naked Singularity, Pulse of
     * Llanowar, …) can make it produce in an order its controller may choose
     * ({@link PotentialManaService#landManaPreview}), or the intrinsic mana ability of a
     * temporarily assigned basic land type. Empty when the printed colors still apply.
     *
     * <p>Mirrors {@code ActivatedAbilityExecutionService} and {@code AbilityActivationService}: a
     * planner that reads only the printed mana effects would tap a Swamp expecting {B} under Naked
     * Singularity, get {W}, and have the cast rejected after the lands are already tapped.
     */
    private Set<ManaColor> effectiveLandManaColors(GameData gameData, Permanent permanent) {
        if (!permanent.getCard().hasType(CardType.LAND)) {
            return Set.of();
        }
        LandManaReplacementService.Preview preview = potentialManaService.landManaPreview(gameData,
                gameQueryService.findPermanentController(gameData, permanent.getId()), permanent);
        if (preview != null) {
            return new LinkedHashSet<>(preview.colors());
        }
        List<ManaColor> overriddenColors = gameQueryService.getOverriddenLandManaColors(gameData, permanent);
        return overriddenColors.isEmpty() ? Set.of() : new LinkedHashSet<>(overriddenColors);
    }

    /**
     * Rewrites each planned mana option into the replacement colors: only the mana's type is
     * replaced, never its amount, so every option keeps its total and its activation. One option
     * per replacement color, because the controller picks one for all mana produced.
     */
    private List<ManaOption> applyLandManaReplacement(Set<ManaColor> replacementColors, List<ManaOption> options) {
        if (replacementColors.isEmpty() || options.isEmpty()) {
            return options;
        }
        Set<ManaOption> replaced = new LinkedHashSet<>();
        for (ManaOption option : options) {
            int total = option.output().values().stream().mapToInt(Integer::intValue).sum();
            if (total <= 0) {
                continue;
            }
            for (ManaColor color : replacementColors) {
                replaced.add(new ManaOption(option.activation(), Map.of(color, total), option.cost()));
            }
        }
        return replaced.isEmpty() ? List.of() : new ArrayList<>(replaced);
    }

    /**
     * The mana-output options one activation offers, priced for the payment search. Only mana that
     * lands in the plain pool is modelled: a spend-restricted any-color producer (Cavern of Souls,
     * Ancient Ziggurat, Somberwald Sage) is worth nothing here, because the search adds its output
     * to a plain {@link ManaPool} and asks {@link ManaCost#canPay} — which cannot spend the
     * restricted units the engine actually adds. Counting it built plans that tapped every
     * source and still left the cost unpaid, and the AI then sent a cast the engine had to refuse.
     */
    private List<ManaOption> manaOptionsForAbility(UUID permanentId, Integer abilityIndex,
                                                    ActivatedAbility ability, int triggerCost,
                                                    int versatilityCost, boolean painful,
                                                    Permanent permanent, GameData gameData,
                                                    UUID playerId) {
        List<CardEffect> effects = ability.getEffects();
        List<EnumMap<ManaColor, Integer>> outputs = potentialManaService.manaOutputs(effects,
                permanent.choicesFor(ability.getGainLink()), permanent, gameData, playerId);
        if (outputs.isEmpty()) {
            return List.of();
        }
        int optionCost = ACTIVATION_COST + versatilityCost + triggerCost
                + (painful ? PAIN_MANA_COST : 0);
        ManaActivation activation = new ManaActivation(permanentId, abilityIndex,
                tappedPermanentRequirements(effects, permanent, gameData, playerId));
        return outputs.stream()
                .map(output -> new ManaOption(activation, Map.copyOf(output), optionCost))
                .toList();
    }

    private List<TappedPermanentRequirement> tappedPermanentRequirements(
            List<CardEffect> effects, Permanent source, GameData gameData, UUID playerId) {
        List<TappedPermanentRequirement> requirements = new ArrayList<>();
        for (CardEffect effect : effects) {
            if (!(effect instanceof CostEffect cost) || cost.tappedPermanentCount() == null) {
                continue;
            }
            int count = amountEvaluationService.evaluate(gameData, cost.tappedPermanentCount(),
                    AmountContext.forManaAbility(source, playerId));
            if (count <= 0) {
                continue;
            }
            List<UUID> candidateIds = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                    .filter(candidate -> !candidate.isTapped())
                    .filter(candidate -> !cost.excludesSourceFromConsumedPermanents()
                            || !candidate.getId().equals(source.getId()))
                    .filter(candidate -> cost.consumedPermanentFilter() != null
                            && predicateEvaluationService.matchesPermanentPredicate(
                            gameData, candidate, cost.consumedPermanentFilter()))
                    .map(Permanent::getId)
                    .toList();
            requirements.add(new TappedPermanentRequirement(count, candidateIds));
        }
        return requirements;
    }

    private static int attachedTapTriggerCost(GameData gameData, Permanent permanent) {
        int[] cost = {0};
        gameData.forEachPermanent((controllerId, attachment) -> {
            if (attachment.isAttached()
                    && permanent.getId().equals(attachment.getAttachedTo())
                    && !WatchedAbilities.printed(attachment.getCard(), Triggers.enchantedPermanentBecomesTapped(),
                            Zone.BATTLEFIELD).isEmpty()) {
                cost[0] = ATTACHED_TAP_TRIGGER_COST;
            }
        });
        return cost[0];
    }

    /**
     * Taps the permanent at {@code index} for mana. Returns {@code true} if the tap
     * action ran, {@code false} if the candidate is no longer usable (e.g. a mana
     * ability that would trigger a color choice under {@code skipChoiceSources}).
     * The method adjusts for the edge case where the tap action removes the permanent
     * from the battlefield (e.g. SacrificeSelfCost) — callers re-query the battlefield
     * list each iteration so index invalidation is not a concern here.
     */
    private boolean tapCandidate(GameData gameData, UUID aiPlayerId, List<Permanent> battlefield,
                                 int index, ManaCost cost, ManaPool currentPool, ManaTapAction action) {
        Permanent perm = battlefield.get(index);
        Card card = perm.getCard();
        Integer abilityIndex = chooseBestManaAbilityIndex(card, cost, currentPool, perm, gameData, aiPlayerId);
        if (abilityIndex == null) {
            return false;
        }
        action.tap(index, abilityIndex);
        return true;
    }

    /**
     * Picks the battlefield index of the best untapped mana source to tap next,
     * prioritizing sources that produce a color still unmet by the current cost.
     * Permanents in {@code visited} are skipped (already picked in a previous iteration)
     * so the loop never retargets the same source twice in one tapping pass.
     * Returns -1 if no usable candidate remains.
     */
    private int pickBestTapIndex(GameData gameData, UUID aiPlayerId, List<Permanent> battlefield,
                                  ManaCost cost, ManaPool currentPool,
                                  boolean skipChoiceSources, boolean creaturesOnly,
                                  Set<Permanent> visited) {
        int bestIndex = -1;
        int bestScore = Integer.MIN_VALUE;

        for (int i = 0; i < battlefield.size(); i++) {
            Permanent perm = battlefield.get(i);
            if (visited.contains(perm)) {
                continue;
            }
            if (perm.isTapped()) {
                continue;
            }
            boolean isCreature = gameQueryService.isCreature(gameData, perm);
            if (creaturesOnly && !isCreature) {
                continue;
            }
            if (gameQueryService.isSummoningSickForTapCost(gameData, perm, aiPlayerId)) {
                continue;
            }
            if (!gameQueryService.canActivateManaAbility(gameData, perm)) {
                continue;
            }

            Card card = perm.getCard();
            if (skipChoiceSources && potentialManaService.wouldTapForManaOpenChoice(gameData, perm)) {
                continue;
            }
            if (chooseBestManaAbilityIndex(card, cost, currentPool, perm, gameData, aiPlayerId) == null) {
                continue;
            }

            int score = scoreTapCandidate(gameData, perm, cost, currentPool);
            if (score > bestScore) {
                bestScore = score;
                bestIndex = i;
            }
        }
        return bestIndex;
    }

    /**
     * Scores a tap candidate based on how well its produced colors match the unmet
     * colored requirements of the cost. Higher scores tap earlier. Priorities:
     * <ol>
     *     <li>Candidates that can produce an unmet colored requirement rank highest.
     *         Among those, more specialized sources (fewer possible colors) win so
     *         versatile dual/pain lands are saved for later demand.</li>
     *     <li>When all colored needs are met, any source is fine for generic cost;
     *         we still prefer specialized ones to preserve flexibility.</li>
     *     <li>Candidates that cannot help an unmet color are last-resort.</li>
     * </ol>
     * Sources with side-effects (e.g. pain land damage) get a small penalty.
     */
    private int scoreTapCandidate(GameData gameData, Permanent permanent, ManaCost cost, ManaPool currentPool) {
        Card card = permanent.getCard();
        Set<ManaColor> replacementColors = effectiveLandManaColors(gameData, permanent);
        Set<ManaColor> produced = replacementColors.isEmpty() ? getProducedColors(card) : replacementColors;
        Map<ManaColor, Integer> coloredCosts = cost.getColoredCosts();

        boolean helpsUnmet = false;
        boolean anyUnmet = false;
        for (Map.Entry<ManaColor, Integer> entry : coloredCosts.entrySet()) {
            int unmet = entry.getValue() - currentPool.get(entry.getKey());
            if (unmet > 0) {
                anyUnmet = true;
                if (produced.contains(entry.getKey())) {
                    helpsUnmet = true;
                }
            }
        }

        int versatilityPenalty = Math.max(0, produced.size() - 1) * 5;
        int score;
        if (anyUnmet && helpsUnmet) {
            score = 100 - versatilityPenalty;
        } else if (anyUnmet) {
            // Unmet colored demand exists but this source can't help — save for generic/later.
            score = 10 - versatilityPenalty / 5;
        } else {
            // All colored demand met — any source works for generic. Prefer specialized.
            score = 50 - versatilityPenalty;
        }

        if (hasManaAbilityWithDamageCost(card)) {
            score -= 2;
        }
        return score;
    }

    /**
     * Returns true if any free-tap mana ability on this card has a
     * controller-damage side effect (pain lands).
     */
    private static boolean hasManaAbilityWithDamageCost(Card card) {
        for (ActivatedAbility ability : card.getActivatedAbilities(Zone.BATTLEFIELD)) {
            if (!isFreeTapManaAbility(ability)) {
                continue;
            }
            for (CardEffect effect : ability.getEffects()) {
                if (effect instanceof DamageDealingEffect damage && damage.damagesController()) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The costs {@code cost} comes to with as much of its Phyrexian mana paid with life as the AI is willing to: never
     * its last life ({@link AiCastPayment#phyrexianLifeSymbols}), which the engine lets it pay (CR 119.4).
     */
    public List<ManaCost> withinSpareLife(GameData gameData, UUID playerId, ManaCost cost) {
        if (!cost.hasPhyrexianMana()) {
            return List.of(cost);
        }
        return cost.withPhyrexianLifeAtMost(gameQueryService.canPayLifeForCosts(gameData, playerId)
                ? gameData.getLife(playerId) - 1 : 0);
    }

    /**
     * The X of at most {@code maxX}, the most its caster can pay for, worth announcing for {@code card} at
     * {@code targetId}: the mana value of the graveyard card it must equal, 0 when that is out of reach, a creature
     * target's toughness, else all of it.
     */
    int calculateSmartX(GameData gameData, Card card, UUID targetId, int maxX) {
        // For requiresManaValueEqualsX spells (e.g. Postmortem Lunge), X must match the
        // graveyard target's mana value — pick X = target's mana value if affordable.
        if (targetId != null) {
            for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
                if (effect instanceof ReturnCardFromGraveyardEffect rge && rge.requiresManaValueEqualsX()) {
                    Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, targetId);
                    if (graveyardCard != null) {
                        int manaValue = gameData.manaValueOf(graveyardCard);
                        return manaValue >= 1 && manaValue <= maxX ? manaValue : 0;
                    }
                    break;
                }
            }
        }

        if (targetId != null) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target != null && gameQueryService.isCreature(gameData, target)) {
                int toughness = gameQueryService.getEffectiveToughness(gameData, target);
                return Math.min(toughness, maxX);
            }
        }

        return maxX;
    }

    /**
     * Adds the mana that a card would produce if it were an untapped permanent
     * on the battlefield. Used by the Hard AI to compare different land play options.
     * Spend-restricted producers add nothing, matching {@code PotentialManaService}: a land is
     * not worth playing for mana a generic cost could never spend.
     *
     * <p>Pass a {@link VirtualManaPool}: an any-color producer is offered as every color it could
     * make, and only that pool carries the over-count that keeps one tap worth one mana.
     */
    public void addCardManaToPool(GameData gameData, Card card, ManaPool pool) {
        addCardManaToPool(card, pool, gameData.supertypesOf(card).contains(CardSupertype.BASIC));
    }

    private void addCardManaToPool(Card card, ManaPool pool, boolean basic) {
        potentialManaService.addHypotheticalManaAbilitiesToVirtualPool(card, pool,
                card.hasType(CardType.LAND) && basic);
    }

    /**
     * Returns the set of mana colors that a card can produce via tap or
     * activated mana abilities. Used for color coverage tiebreaking when
     * choosing which land to play.
     */
    public Set<ManaColor> getProducedColors(Card card) {
        Set<ManaColor> colors = EnumSet.noneOf(ManaColor.class);
        for (ActivatedAbility ability : ManaAbilities.withIntrinsic(card)) {
            if (isFreeTapManaAbility(ability)) {
                for (CardEffect effect : ability.getEffects()) {
                    addEstimatedColors(effect, colors);
                }
            }
        }
        return colors;
    }

    /**
     * Adds the colors an effect contributes to a card's producible-color set per the lightweight
     * mana estimator: a fixed single color, the listed ones of a choice of colors, or all five colors for a plain
     * any-color producer.
     * Special-routing producers contribute nothing (the estimator ignores them).
     */
    private static void addEstimatedColors(CardEffect effect, Set<ManaColor> colors) {
        if (effect instanceof ManaProducingEffect mp) {
            if (mp.estimatedManaColor() != null) {
                colors.add(mp.estimatedManaColor());
            } else if (mp.estimatedCountsAllColors()) {
                colors.addAll(ManaColor.COLORS);
            } else {
                colors.addAll(mp.estimatedMutuallyExclusiveManaColors());
            }
        }
    }

    /**
     * Builds a virtual mana pool excluding sources whose mana tap would open an interactive
     * choice. Used when computing affordable attackers for attack tax so payment cannot replace
     * the active declaration prompt.
     */
    public VirtualManaPool buildSafeVirtualManaPool(GameData gameData, UUID aiPlayerId) {
        return potentialManaService.buildSafeVirtualManaPool(gameData, aiPlayerId);
    }

    // ── Helpers ──────────────────────────────────────────────────────

    /**
     * Chooses the best activated mana ability index for a permanent, prioritizing
     * colors needed for the spell's colored costs. Returns null if no usable free-tap
     * mana ability exists (including when charge counter costs cannot be paid).
     */
    private Integer chooseBestManaAbilityIndex(Card card, ManaCost cost, ManaPool currentPool, Permanent permanent,
                                                GameData gameData, UUID playerId) {
        List<ActivatedAbility> abilities = potentialManaService.activatedAbilitiesFor(gameData, permanent, card);
        Integer bestIndex = null;
        int bestScore = -1;

        for (int j = 0; j < abilities.size(); j++) {
            ActivatedAbility ability = abilities.get(j);
            if (!potentialManaService.canTapForManaNow(ability, j, permanent, gameData, playerId)) {
                continue;
            }

            int score = scoreManaAbility(ability, cost, currentPool);
            if (score > bestScore) {
                bestScore = score;
                bestIndex = j;
            }
        }
        return bestIndex;
    }

    /**
     * Scores a mana ability based on how useful its produced color is for the current spell.
     * Higher score = more useful. Prioritizes colors needed for colored costs,
     * prefers abilities without side effects (e.g. pain land damage).
     */
    private static int scoreManaAbility(ActivatedAbility ability, ManaCost cost, ManaPool currentPool) {
        boolean hasSideEffects = ability.getEffects().stream()
                .anyMatch(e -> e instanceof DealDamageEffect dmg && dmg.players() instanceof PlayerSubject.You);
        Map<ManaColor, Integer> coloredCosts = cost.getColoredCosts();

        for (CardEffect effect : ability.getEffects()) {
            if (effect instanceof ManaProducingEffect mp) {
                ManaColor color = mp.estimatedManaColor();
                if (color != null) {
                    int needed = coloredCosts.getOrDefault(color, 0);
                    int have = currentPool.get(color);
                    if (needed > have) {
                        // This color is needed for a colored cost we can't yet pay
                        return hasSideEffects ? 15 : 20;
                    }
                    // Can contribute to generic costs
                    return hasSideEffects ? 1 : 5;
                }
                if (mp.estimatedMutuallyExclusiveManaColors().stream().anyMatch(listed ->
                        coloredCosts.getOrDefault(listed, 0) > currentPool.get(listed))) {
                    return hasSideEffects ? 15 : 20;
                }
                if (mp.estimatedCountsAllColors() || !mp.estimatedMutuallyExclusiveManaColors().isEmpty()) {
                    return hasSideEffects ? 1 : 5;
                }
            }
        }
        return 0;
    }

    /**
     * The identity of the active decision, or {@code null} when none is active. A prompt a mana ability opens is a new
     * decision even when it is of the same kind as the one being paid for (a triggered mana ability's "may" asked while
     * a "pay {U}?" is open), and the outer one keeps its identity when it returns.
     */
    private static UUID activeDecision(GameData gameData) {
        return gameData.interaction.activeDecisionId();
    }
}
