package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.CounterType;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaProduction;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardChosenColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaOfColorsEffect;
import com.github.laxika.magicalvibes.model.effect.AwardHasteGrantingManaEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.AwardManaOfColorsEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.ManaProducingEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.ability.ActivationMana;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityEffectHandler;
import com.github.laxika.magicalvibes.service.effect.replacement.mana.LandManaReplacementService;
import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityEffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityManaSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.springframework.beans.factory.annotation.Autowired;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AnyColorManaChoiceSupport;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Builds {@link VirtualManaPool}s describing the mana a player could produce right now:
 * the current pool plus every untapped mana source they control. Shared by the AI's
 * planning ({@code AiManaManager}) and by {@code GameActionAvailabilityService}, which uses it to
 * mark hand cards as "castable if you tap your lands" for the MTGO-style casting flow.
 *
 * <p>Each mana is counted as the ability making it adds it, with its spending restriction and riders (CR 106.6), so what it
 * may pay is judged as for the player's own mana: by a {@code ManaSpendContext} built from the pool that is asked.
 */
@Component
public class PotentialManaService {

    @Autowired
    @Lazy
    private AmountEvaluationService amountEvaluationService;

    /** Counts the permanents a sacrifice-for-mana cost could take; absent in unit tests that build this service by hand. */
    @Autowired(required = false)
    @Lazy
    private PredicateEvaluationService predicateEvaluationService;

    /** Previews land mana through the replacement pool; absent in unit tests that build this service by hand. */
    @Autowired(required = false)
    @Lazy
    private LandManaReplacementService landManaReplacementService;

    /**
     * The pool {@link #canTapForManaNow} measures affordability against. Shared and never mutated:
     * activation legality only reads a pool, and allocating one per ability would land on the MCTS
     * rollout path.
     */
    private static final ManaPool NO_MANA_AVAILABLE = new ManaPool();

    /** Most mixes of colors {@link #manaOutputs} lists of one ability: three mana in any combination of five colors. */
    private static final int MAX_MIXED_OUTPUTS = 35;

    private final GameQueryService gameQueryService;
    /**
     * The authority on activation legality. Injected {@code @Lazy} because the edge closes a
     * construction cycle: {@code AbilityActivationService} reaches back here through the event and
     * view-projection stack (graveyard → log → mutation coordinator → event dispatcher → projection
     * subscriber → view projection factory → {@code GameActionAvailabilityService}). Nothing is
     * called on it during construction, so a deferred proxy costs nothing.
     */
    private final AbilityActivationService abilityActivationService;

    /**
     * Deferred because the handler graph includes logging services that reach view projection and
     * therefore this service again. The registry is only consulted while answering a mana query.
     */
    private final ManaAbilityEffectHandlerRegistry manaAbilityEffectHandlerRegistry;

    public PotentialManaService(GameQueryService gameQueryService,
                                @Lazy AbilityActivationService abilityActivationService) {
        this(gameQueryService, abilityActivationService, null);
    }

    @Autowired
    public PotentialManaService(GameQueryService gameQueryService,
                                @Lazy AbilityActivationService abilityActivationService,
                                @Lazy ManaAbilityEffectHandlerRegistry manaAbilityEffectHandlerRegistry) {
        this.gameQueryService = gameQueryService;
        this.abilityActivationService = abilityActivationService;
        this.manaAbilityEffectHandlerRegistry = manaAbilityEffectHandlerRegistry;
    }

    public VirtualManaPool buildVirtualManaPool(GameData gameData, UUID playerId) {
        return buildVirtualManaPool(gameData, playerId, null);
    }

    /**
     * Variant that leaves out one permanent's own mana production. Used when checking whether
     * a {T}-cost activated ability could be paid by tapping mana sources: the ability's source
     * is tapped by the activation itself, so its mana can never help pay that cost.
     */
    public VirtualManaPool buildVirtualManaPool(GameData gameData, UUID playerId, UUID excludedPermanentId) {
        return buildVirtualManaPool(gameData, playerId, excludedPermanentId, null);
    }

    /**
     * As {@link #buildVirtualManaPool(GameData, UUID)}, leaving out the mana of every permanent of
     * {@code excludedPermanentIds}: one tapped for convoke or improvise can't be tapped for mana too
     * (CR 702.51a, 702.126a).
     */
    public VirtualManaPool buildVirtualManaPoolWithout(GameData gameData, UUID playerId,
                                                       Set<UUID> excludedPermanentIds) {
        return gameQueryService.withQueryScope(gameData, () -> buildVirtualManaPoolInScope(
                gameData, playerId, excludedPermanentIds, null));
    }

    /**
     * The mana {@code playerId} could pay for a spell with, without the mana of the permanents
     * {@code excludedPermanentIds}: as {@link #buildVirtualManaPoolWithout}, leaving out abilities that read "Activate
     * only as an instant" (Diamond Lion). Those need priority, so they can't be activated while a spell is
     * being cast (CR 602.5e, 601.2g). The mana abilities {@code more} accepts that don't just tap their source for mana,
     * or that cost mana, count as in {@link #buildManaWindowPool}; with one of them the pool is an upper bound.
     */
    public VirtualManaPool buildVirtualManaPoolForCast(GameData gameData, UUID playerId,
                                                       Set<UUID> excludedPermanentIds,
                                                       Predicate<ActivatedAbility> more) {
        return buildVirtualManaPoolWith(gameData, playerId, excludedPermanentIds, more, new SourceChecks(true));
    }

    /**
     * As {@link #buildVirtualManaPool(GameData, UUID)}, with the mana abilities {@code more} accepts too, as in
     * {@link #buildVirtualManaPoolForCast}: for a player who activates mana abilities while they have priority, before
     * the ability they pay for.
     */
    public VirtualManaPool buildVirtualManaPoolWith(GameData gameData, UUID playerId, Predicate<ActivatedAbility> more) {
        return buildVirtualManaPoolWith(gameData, playerId, Set.of(), more, new SourceChecks());
    }

    private VirtualManaPool buildVirtualManaPoolWith(GameData gameData, UUID playerId, Set<UUID> excludedPermanentIds,
                                                     Predicate<ActivatedAbility> more, SourceChecks checks) {
        return gameQueryService.withQueryScope(gameData, () -> {
            VirtualManaPool virtual = buildVirtualManaPoolInScope(gameData, playerId, excludedPermanentIds, checks);
            addOtherManaAbilities(virtual, gameData, playerId, excludedPermanentIds, checks, more);
            return virtual;
        });
    }

    /**
     * As {@link #buildVirtualManaPool(GameData, UUID, UUID)}, answering the per-source checks from
     * {@code checks}: a caller building several pools over one unchanged game state (one leaving out
     * each {T} ability's source) asks each source's checks once instead of once per pool.
     */
    public VirtualManaPool buildVirtualManaPool(GameData gameData, UUID playerId, UUID excludedPermanentId,
                                                SourceChecks checks) {
        return gameQueryService.withQueryScope(gameData, () -> buildVirtualManaPoolInScope(
                gameData, playerId, excludedPermanentId == null ? Set.of() : Set.of(excludedPermanentId), checks));
    }

    /**
     * The mana {@code playerId} could have while a mana window is open to them: an effect asks them for a mana payment
     * as it resolves, or they cast a spell or take a special action whose cost they pay now. Any mana ability may be
     * activated then (CR 605.3a), so this is the {@link #buildVirtualManaPool} pool plus the mana of their mana
     * abilities that don't tap and can be activated now, such as a sacrifice-for-mana ability (Blood Pet, Ashnod's
     * Altar), and of those that cost mana the rest of the pool can pay ({@link #addConversionToVirtualPool}). A
     * question bounded by this pool never leaves out mana the player could make: an ability that adds X mana for an X
     * its cost gives it (Springjack Pasture) counts with the most X that cost could take. An ability counts as
     * often as its cost could be paid with the counters, life and permanents there are. The pool may overcount (a
     * creature fed to two such abilities, or sacrificed after its own mana was counted; the mana of the color a
     * conversion was paid with); the payment itself is checked against the real pool.
     */
    public VirtualManaPool buildManaWindowPool(GameData gameData, UUID playerId) {
        if (gameData.isPlayingWordOfCommandCard(playerId)) {
            return buildLandManaPool(gameData, playerId);
        }
        return gameQueryService.withQueryScope(gameData, () -> {
            SourceChecks checks = new SourceChecks();
            VirtualManaPool virtual = buildVirtualManaPoolInScope(gameData, playerId, Set.of(), checks);
            addOtherManaAbilities(virtual, gameData, playerId, Set.of(), checks, ability -> true);
            return virtual;
        });
    }

    /**
     * Adds the mana of {@code playerId}'s mana abilities that {@code counted} accepts and that
     * {@link #buildVirtualManaPoolInScope} leaves out: those that don't tap their source, cost mana, or give an X.
     */
    private void addOtherManaAbilities(VirtualManaPool virtual, GameData gameData, UUID playerId,
                                       Set<UUID> excludedPermanentIds, SourceChecks checks,
                                       Predicate<ActivatedAbility> counted) {
        List<ManaConversion> conversions = new ArrayList<>();
        for (Permanent permanent : List.copyOf(gameData.playerBattlefields.getOrDefault(playerId, List.of()))) {
            if (excludedPermanentIds.contains(permanent.getId())) {
                continue;
            }
            List<ActivatedAbility> abilities = activatedAbilitiesFor(gameData, permanent, permanent.getCard());
            if (abilities.stream().noneMatch(ability -> AbilityActivationService.isManaAbility(ability)
                    && counted.test(ability)) || !canActivateManaAbility(gameData, permanent, checks)) {
                continue;
            }
            List<Integer> paidTapAbilities = new ArrayList<>();
            for (int abilityIndex = 0; abilityIndex < abilities.size(); abilityIndex++) {
                ActivatedAbility ability = abilities.get(abilityIndex);
                if (!AbilityActivationService.isManaAbility(ability) || !counted.test(ability)) {
                    continue;
                }
                if (ability.getManaCost() != null) {
                    if (ability.isRequiresTap()) {
                        paidTapAbilities.add(abilityIndex);
                    } else {
                        conversions.add(new ManaConversion(permanent, abilities, List.of(abilityIndex)));
                    }
                    continue;
                }
                int mostX = abilityActivationService.mostXOfCosts(gameData, playerId, permanent, ability);
                if (ability.isRequiresTap() && mostX > 0) {
                    // The pool counted it for an X of 0: it is the source's other way to be tapped, for more.
                    paidTapAbilities.add(abilityIndex);
                    continue;
                }
                if (ability.isRequiresTap() || !abilityActivationService.canActivateAbility(
                        gameData, playerId, permanent, abilityIndex, NO_MANA_AVAILABLE)) {
                    continue;
                }
                List<Map<ManaUnit, Integer>> outputs = outputsOf(gameData, playerId, permanent, ability, mostX);
                for (int activation = activationsPayable(gameData, playerId, permanent, ability);
                     activation > 0; activation--) {
                    virtual.markUpperBound();
                    virtual.addOneOf(outputs);
                }
            }
            if (!paidTapAbilities.isEmpty()) {
                conversions.add(new ManaConversion(permanent, abilities, paidTapAbilities));
            }
        }
        // One conversion may pay for another (a Signet's mana for a filter land), so they are tried until none is
        // payable any more.
        boolean converted = !conversions.isEmpty();
        while (converted) {
            converted = conversions.removeIf(conversion ->
                    addConversionToVirtualPool(virtual, gameData, playerId, conversion, checks));
        }
    }

    /**
     * The mana abilities of {@code source} at {@code abilityIndexes} of its {@code abilities} that cost mana, or that
     * tap it for an X their other costs give them, of which one can be used: all that tap it, or a single one that
     * doesn't.
     */
    private record ManaConversion(Permanent source, List<ActivatedAbility> abilities, List<Integer> abilityIndexes) {
    }

    /**
     * Adds the mana {@code conversion} could make of the pool's other mana ("{1}, {T}: Add one mana of any color"),
     * with its source's traits, and returns whether any of its abilities can be paid for. The mana spent on it and, for
     * a source it taps, the mana the source's own free ability would add are recorded as an over-count, so the total
     * rises only by what the conversion gains and never falls: it need not be used.
     */
    private boolean addConversionToVirtualPool(VirtualManaPool virtual, GameData gameData, UUID playerId,
                                               ManaConversion conversion, SourceChecks checks) {
        Permanent source = conversion.source();
        VirtualManaPool ownFreeMana = new VirtualManaPool();
        List<Map<ManaUnit, Integer>> outputs = new ArrayList<>();
        List<Integer> taken = new ArrayList<>();
        for (int abilityIndex : conversion.abilityIndexes()) {
            ActivatedAbility ability = conversion.abilities().get(abilityIndex);
            if (!abilityActivationService.canActivateAbility(gameData, playerId, source, abilityIndex, virtual)) {
                continue;
            }
            int price = Math.max(0, (ability.getManaCost() == null ? 0
                    : new ManaCost(ability.getManaCost()).getManaValue())
                    + abilityActivationService.getActivatedAbilityAdditionalGenericCost(gameData, playerId, source,
                    abilityIndex, null, null));
            // Mana that pays only abilities pays for it first, and takes nothing of what pays for anything.
            int paidApart = price == 0 || virtual.getUnitRestrictions().isEmpty() ? 0
                    : abilityActivationService.activationMana(gameData, playerId, source, abilityIndex, virtual, null, null)
                    .map(mana -> virtual.getMostBesidesPlain(mana::spends)).orElse(0);
            int activations = 1;
            if (ability.isRequiresTap()) {
                if (ownFreeMana.getTotal() == 0) {
                    addSourceToVirtualPool(ownFreeMana, gameData, playerId, source, checks);
                }
                if (ownFreeMana.getTotal() > 0 && virtual.getTotal() + paidApart - ownFreeMana.getTotal() < price) {
                    continue;
                }
            } else {
                activations = activationsPayable(gameData, playerId, source, ability,
                        price == 0 ? 1 : (virtual.getTotal() + paidApart) / price);
            }
            for (Map<ManaUnit, Integer> output : outputsOf(gameData, playerId, source, ability,
                    abilityActivationService.mostXOfCosts(gameData, playerId, source, ability))) {
                Map<ManaUnit, Integer> made = new LinkedHashMap<>();
                for (Map.Entry<ManaUnit, Integer> mana : output.entrySet()) {
                    made.put(mana.getKey(), mana.getValue() * activations);
                }
                outputs.add(made);
                taken.add(Math.max(0, price * activations - paidApart) + ownFreeMana.getTotal());
            }
        }
        if (outputs.isEmpty()) {
            return false;
        }
        virtual.markUpperBound();
        virtual.addOneOf(outputs, taken, ownFreeMana);
        return true;
    }

    /** As {@link #activationsPayable(GameData, UUID, Permanent, ActivatedAbility, int)}, for one that costs no mana. */
    public int activationsPayable(GameData gameData, UUID playerId, Permanent source, ActivatedAbility ability) {
        return activationsPayable(gameData, playerId, source, ability, Integer.MAX_VALUE);
    }

    /**
     * How many times in a row {@code ability}, legal to activate now, could be activated for its costs, at most
     * {@code payableByMana} times: once when nothing it takes runs out by number, else once for each set of counters it
     * removes, of permanents its exact-count {@link SacrificePermanentCost} or its {@link TapMultiplePermanentsCost}
     * could take, and for each time its player can pay its life.
     */
    private int activationsPayable(GameData gameData, UUID playerId, Permanent source, ActivatedAbility ability,
                                   int payableByMana) {
        int activations = payableByMana;
        if (ability.getMaxActivationsPerTurn() != null) {
            activations = Math.min(activations, ability.getMaxActivationsPerTurn());
        }
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        boolean once = false;
        for (CardEffect effect : ability.getEffects()) {
            if (!(effect instanceof CostEffect)) {
                continue;
            }
            switch (effect) {
                case SacrificePermanentCost cost when cost.exactCount() && predicateEvaluationService != null -> {
                    FilterContext context = FilterContext.of(gameData).withSourcePermanentId(source.getId());
                    long candidates = battlefield.stream()
                            .filter(permanent -> !cost.excludeSource() || !permanent.getId().equals(source.getId()))
                            .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                                    permanent, cost.filter(), context))
                            .filter(permanent -> gameQueryService.canChooseToSacrificeForCosts(
                                    gameData, permanent, cost.filter()))
                            .count();
                    activations = Math.min(activations, (int) (candidates / cost.count()));
                }
                case TapMultiplePermanentsCost cost when cost.count() instanceof Fixed(int count) && count > 0
                        && predicateEvaluationService != null -> {
                    FilterContext context = FilterContext.of(gameData).withSourcePermanentId(source.getId());
                    long candidates = battlefield.stream()
                            .filter(permanent -> !permanent.isTapped())
                            .filter(permanent -> !cost.excludeSource() || !permanent.getId().equals(source.getId()))
                            .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                                    permanent, cost.filter(), context))
                            .count();
                    activations = Math.min(activations, (int) (candidates / count));
                }
                case RemoveCounterFromSourceCost cost when cost.count() > 0
                        && cost.counterType() != CounterType.ANY ->
                        activations = Math.min(activations, source.getCounterCount(cost.counterType()) / cost.count());
                case PayLifeCost cost when cost.amount() instanceof Fixed(int life) && life > 0 ->
                        activations = Math.min(activations, gameData.getLife(playerId) / life);
                default -> once = true;
            }
        }
        return once || activations == Integer.MAX_VALUE ? 1 : Math.max(1, activations);
    }

    /**
     * Every source check below is a read-only layered query, so a caller runs the whole walk in one query scope: unscoped,
     * each per-permanent check (summoning sickness, mana-ability activation, land overrides) re-fingerprints the board,
     * making one pool cost O(n^2) in the battlefield size.
     */
    private VirtualManaPool buildVirtualManaPoolInScope(GameData gameData, UUID playerId,
                                                        Set<UUID> excludedPermanentIds, SourceChecks checks) {
        VirtualManaPool virtual = new VirtualManaPool();

        ManaPool current = gameData.playerManaPools.get(playerId);
        if (current != null) {
            current.getUnits().forEach(virtual::add);
        }

        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield != null) {
            for (Permanent perm : battlefield) {
                if (!excludedPermanentIds.contains(perm.getId())) {
                    addSourceToVirtualPool(virtual, gameData, playerId, perm, checks);
                }
            }
        }

        return virtual;
    }

    /** Adds the mana tapping {@code perm} for free could produce now, none when it can't be tapped for mana. */
    private void addSourceToVirtualPool(VirtualManaPool virtual, GameData gameData, UUID playerId, Permanent perm,
                                        SourceChecks checks) {
        if (perm.isTapped() || gameQueryService.isSummoningSickForTapCost(gameData, perm, playerId)
                || !canActivateManaAbility(gameData, perm, checks)) {
            return;
        }
        List<Map<ManaUnit, Integer>> outputs = landTypeOutputs(gameData, playerId, perm);
        virtual.addOneOf(outputs.isEmpty() ? tapOutputs(virtual, gameData, playerId, perm, checks) : outputs);
    }

    /** The outputs of {@code perm}'s abilities that just tap it for mana, of which one can be used. */
    private List<Map<ManaUnit, Integer>> tapOutputs(VirtualManaPool virtual, GameData gameData, UUID playerId,
                                                    Permanent perm, SourceChecks checks) {
        List<ActivatedAbility> abilities = activatedAbilitiesFor(gameData, perm, perm.getCard());
        if (perm.getCard().getActivatedAbilities(Zone.BATTLEFIELD).isEmpty()) {
            // A land with no ability but its land types' is what a player has most of: nothing about those needs asking.
            Set<ManaColor> landTypes = gameQueryService.intrinsicBasicLandManaColors(gameData, perm);
            if (!landTypes.isEmpty() && abilities.size() <= landTypes.size()) {
                return basicLandTypeOutputs(gameData, playerId, perm, landTypes);
            }
        }
        List<Map<ManaUnit, Integer>> outputs = new ArrayList<>();
        for (int abilityIndex = 0; abilityIndex < abilities.size(); abilityIndex++) {
            ActivatedAbility ability = abilities.get(abilityIndex);
            if (!canTapForManaNow(ability, abilityIndex, perm, gameData, playerId, checks)) {
                continue;
            }
            if (takesLife(ability)) {
                virtual.markUpperBound();
            }
            outputs.addAll(outputsOf(gameData, playerId, perm, ability, 0));
        }
        return outputs;
    }

    /**
     * The mana tapping {@code land}, whose land types an effect set, makes (CR 305.7): one of any type its land types or a
     * replacement of its mana gives it. Empty for any other permanent, whose mana abilities say what it makes.
     */
    public List<Map<ManaUnit, Integer>> landTypeOutputs(GameData gameData, UUID playerId, Permanent land) {
        List<ManaColor> colors = gameQueryService.getOverriddenLandManaColors(gameData, land);
        if (colors.isEmpty()) {
            return List.of();
        }
        LandManaReplacementService.Preview preview = landManaPreview(gameData, playerId, land);
        return preview == null ? unrestricted(gameData, playerId, land, colors, 1)
                : inEachColor(preview.colors(), 1, null, Set.of(), traitsOf(gameData, land));
    }

    /**
     * The mana of {@code permanent}'s basic land types, {@code colors}: each type is a tap ability of its own (CR 305.6), so a land with
     * several still makes the mana of only one of them.
     */
    private List<Map<ManaUnit, Integer>> basicLandTypeOutputs(GameData gameData, UUID playerId, Permanent permanent,
                                                              Set<ManaColor> colors) {
        LandManaReplacementService.Preview preview = landManaPreview(gameData, playerId, permanent);
        return preview == null ? unrestricted(gameData, playerId, permanent, colors, 1)
                : inEachColor(preview.colors(), preview.amount(), null, Set.of(), traitsOf(gameData, permanent));
    }

    /** {@code amount} mana without restriction of one of {@code colors}, as {@code source} makes it. */
    private List<Map<ManaUnit, Integer>> unrestricted(GameData gameData, UUID playerId, Permanent source,
                                                      Collection<ManaColor> colors, int amount) {
        return inEachColor(colors.stream().map(color -> effectiveColor(gameData, playerId, source, color)).distinct()
                .toList(), amount, null, Set.of(), traitsOf(gameData, source));
    }

    /**
     * Builds a virtual mana pool from non-creature mana sources only (lands, artifacts, etc.).
     * Used to estimate mana available after an alpha strike where all creatures will be
     * tapped from attacking. Includes mana already in the pool plus untapped non-creature
     * permanents with mana abilities that can be activated while casting a spell.
     */
    public VirtualManaPool buildLandOnlyVirtualManaPool(GameData gameData, UUID playerId) {
        return gameQueryService.withQueryScope(gameData,
                () -> buildLandOnlyVirtualManaPoolInScope(gameData, playerId, false));
    }

    /**
     * The mana {@code playerId} has plus what the mana abilities of the lands they control could add, land creatures
     * included: all the mana Word of Command's controlled player may use to play its chosen card. The mana window of
     * that player while they play it ({@link #buildManaWindowPool(GameData, UUID)}).
     */
    public VirtualManaPool buildLandManaPool(GameData gameData, UUID playerId) {
        return gameQueryService.withQueryScope(gameData,
                () -> buildLandOnlyVirtualManaPoolInScope(gameData, playerId, true));
    }

    private VirtualManaPool buildLandOnlyVirtualManaPoolInScope(GameData gameData, UUID playerId, boolean lands) {
        VirtualManaPool virtual = new VirtualManaPool();

        ManaPool current = gameData.playerManaPools.get(playerId);
        if (current != null) {
            current.getUnits().forEach(virtual::add);
        }

        SourceChecks checks = new SourceChecks(true);
        for (Permanent perm : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
            // Creatures will be tapped from attacking.
            if (lands ? gameQueryService.isLand(gameData, perm) : !gameQueryService.isCreature(gameData, perm)) {
                addSourceToVirtualPool(virtual, gameData, playerId, perm, checks);
            }
        }

        return virtual;
    }

    /**
     * The mana one mana ability of {@code land} would produce for {@code playerId} once the
     * land-mana replacements are applied, or {@code null} when none changes its type or lowers its
     * amount. Mirrors {@code ActivatedAbilityExecutionService}, which runs each land mana ability's
     * own mana through the replacements — fixed colors as they are, "any color" mana as every color
     * — so a granted ability (Overlaid Terrain's "two mana of any one color") under Damping Sphere
     * is planned as the single {C} the engine adds, not as two colored mana.
     */
    private LandManaReplacementService.Preview landManaAbilityPreview(GameData gameData, UUID playerId,
                                                                     Permanent land, List<CardEffect> effects,
                                                                     int amount) {
        if (playerId == null || amount <= 0) {
            return null;
        }
        if (landManaReplacementService == null) {
            LandManaReplacementService.Preview preview = landManaPreview(gameData, playerId, land);
            return preview == null ? null : new LandManaReplacementService.Preview(preview.colors(), amount);
        }
        if (!gameQueryService.isLand(gameData, land)) {
            return null;
        }
        Set<ManaColor> baseColors = EnumSet.noneOf(ManaColor.class);
        for (CardEffect effect : effects) {
            if (effect instanceof ManaProducingEffect manaEffect && manaEffect.estimatedManaColor() != null) {
                baseColors.add(manaEffect.estimatedManaColor());
            }
        }
        if (baseColors.isEmpty()) {
            baseColors.addAll(ManaColor.COLORS);
        }
        return landManaReplacementService.previewAbility(gameData, playerId, land, baseColors, amount);
    }

    /**
     * The mana tapping {@code land} would produce for {@code playerId} once the land-mana
     * replacements are applied in any order the player may choose (CR 616.1), or {@code null} when
     * no replacement changes its type, so the land's own mana abilities describe it.
     */
    private LandManaReplacementService.Preview landManaPreview(GameData gameData, UUID playerId, Permanent land) {
        return gameQueryService.withQueryScope(gameData, () -> landManaPreviewInScope(gameData, playerId, land));
    }

    private LandManaReplacementService.Preview landManaPreviewInScope(GameData gameData, UUID playerId,
                                                                      Permanent land) {
        List<ManaColor> overriddenColors = gameQueryService.getOverriddenLandManaColors(gameData, land);
        if (landManaReplacementService == null || playerId == null) {
            return land.getCard().hasType(CardType.LAND)
                    ? fixedOrderLandManaPreview(gameData, land, overriddenColors) : null;
        }
        if (!gameQueryService.isLand(gameData, land)) {
            return null;
        }
        Set<ManaColor> baseColors = EnumSet.noneOf(ManaColor.class);
        if (!overriddenColors.isEmpty()) {
            baseColors.addAll(overriddenColors);
        } else {
            baseColors.addAll(gameQueryService.intrinsicBasicLandManaColors(gameData, land));
            for (ActivatedAbility ability : land.getCard().getActivatedAbilities(Zone.BATTLEFIELD)) {
                if (isFreeTapManaAbility(ability)) {
                    addProducedColors(ability.getEffects(), baseColors);
                }
            }
        }
        int amount = estimateLandManaAmount(land, gameData, overriddenColors.isEmpty() ? null : overriddenColors.getFirst());
        if (baseColors.isEmpty() || amount <= 0) {
            return null;
        }
        return landManaReplacementService.preview(gameData, playerId, land, baseColors, amount);
    }

    /**
     * The fixed-precedence approximation of {@link #landManaPreview} for a service built without
     * the replacement pool (hand-built unit tests): a fixed type, then "a color of your choice",
     * then a basic land type remapping.
     */
    private LandManaReplacementService.Preview fixedOrderLandManaPreview(GameData gameData, Permanent land,
                                                                         List<ManaColor> overriddenColors) {
        int amount = estimateLandManaAmount(land, gameData, overriddenColors.isEmpty() ? null : overriddenColors.getFirst());
        ManaColor fixedColor = gameQueryService.fixedLandManaColor(gameData, land);
        if (fixedColor != null) {
            return amount > 0 ? new LandManaReplacementService.Preview(Set.of(fixedColor), amount) : null;
        }
        if (gameQueryService.landManaProducesColorOfChoice(gameData, land)) {
            return amount > 0 ? new LandManaReplacementService.Preview(Set.copyOf(ManaColor.COLORS), amount) : null;
        }
        Set<ManaColor> twisted = gameQueryService.twistedLandManaColors(gameData, land);
        return twisted.isEmpty() ? null : new LandManaReplacementService.Preview(twisted, 1);
    }

    private static void addProducedColors(List<CardEffect> effects, Set<ManaColor> colors) {
        for (CardEffect effect : effects) {
            if (effect instanceof AwardManaEffect award) {
                colors.add(award.color());
            } else if (effect instanceof AwardAnyColorManaEffect) {
                colors.addAll(ManaColor.COLORS);
            } else if (effect instanceof AwardManaOfColorsEffect ofColors) {
                colors.addAll(ofColors.colors());
            }
        }
    }

    /**
     * The mana {@code card}'s mana abilities could make were it an untapped permanent, a basic land when
     * {@code basicLandSource}: as {@link #manaOutputs}, for hypothetical card evaluation.
     */
    public void addHypotheticalManaAbilitiesToVirtualPool(Card card, VirtualManaPool virtual, boolean basicLandSource) {
        List<Map<ManaUnit, Integer>> outputs = new ArrayList<>();
        for (ActivatedAbility ability : ManaAbilities.withIntrinsic(card)) {
            if (isFreeTapManaAbility(ability)) {
                outputs.addAll(abilityOutputs(ability.getEffects(), ScopedChoices.NONE, null, null, null, 0,
                        ManaProvenance.NONE.withIf(basicLandSource, ManaSourceTrait.BASIC_LAND)));
            }
        }
        virtual.addOneOf(outputs);
    }

    /** Whether activating {@code ability} takes life of its player, which runs out though the mana doesn't. */
    private static boolean takesLife(ActivatedAbility ability) {
        return ability.getEffects().stream().anyMatch(effect -> effect instanceof PayLifeCost
                || effect instanceof DealDamageEffect damage && damage.players() instanceof PlayerSubject.You);
    }

    /**
     * The mutually exclusive mana outputs one activation of {@code ability} of {@code permanent} could have, each unit as
     * the ability adds it (its restriction, its riders, what its source is) and as the land-mana replacements make it, for a
     * planner that needs every one: unlike the pools, which cap what the single-color outputs overlap to, it also gets the
     * mixes of an ability whose mana is chosen one by one (Axebane Guardian's "in any combination of colors"), up to
     * {@link #MAX_MIXED_OUTPUTS} of them. The pools count the same outputs, so a payment they promise can be planned.
     */
    public List<Map<ManaUnit, Integer>> manaOutputs(GameData gameData, UUID playerId, Permanent permanent,
                                                    ActivatedAbility ability) {
        List<Map<ManaUnit, Integer>> outputs = outputsOf(gameData, playerId, permanent, ability, 0);
        List<ManaProducingEffect> producers = ability.getEffects().stream()
                .filter(ManaProducingEffect.class::isInstance).map(ManaProducingEffect.class::cast).toList();
        if (outputs.size() < 2 || producers.size() != 1 || !producers.getFirst().estimatedColorChosenPerMana()) {
            return outputs;
        }
        int amount = amountOf(outputs.getFirst());
        List<ManaUnit> kinds = outputs.stream().flatMap(output -> output.keySet().stream()).distinct().toList();
        List<Map<ManaUnit, Integer>> mixes = new ArrayList<>();
        if (amount > 1 && addMixes(kinds, 0, amount, Map.of(), mixes)) {
            if (producers.getFirst() instanceof AwardAnyColorManaEffect anyColor && anyColor.differentColors()) {
                mixes.removeIf(mix -> mix.values().stream().anyMatch(count -> count > 1));
            }
            return mixes;
        }
        return outputs;
    }

    private static int amountOf(Map<ManaUnit, Integer> output) {
        return output.values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * Adds to {@code mixes} every way to divide {@code left} mana among {@code kinds} from {@code index} on, besides
     * what {@code chosen} holds; false when there are more than {@link #MAX_MIXED_OUTPUTS}.
     */
    private static boolean addMixes(List<ManaUnit> kinds, int index, int left, Map<ManaUnit, Integer> chosen,
                                    List<Map<ManaUnit, Integer>> mixes) {
        if (left == 0 || index == kinds.size() - 1) {
            Map<ManaUnit, Integer> mix = new LinkedHashMap<>(chosen);
            if (left > 0) {
                mix.put(kinds.get(index), left);
            }
            mixes.add(mix);
            return mixes.size() <= MAX_MIXED_OUTPUTS;
        }
        for (int count = left; count >= 0; count--) {
            Map<ManaUnit, Integer> next = new LinkedHashMap<>(chosen);
            if (count > 0) {
                next.put(kinds.get(index), count);
            }
            if (!addMixes(kinds, index + 1, left - count, next, mixes)) {
                return false;
            }
        }
        return true;
    }

    /** The outputs of {@link #manaOutputs} in a single color each, for {@code xValue} as the X its cost gives it. */
    private List<Map<ManaUnit, Integer>> outputsOf(GameData gameData, UUID playerId, Permanent permanent,
                                                   ActivatedAbility ability, int xValue) {
        List<CardEffect> effects = ability.getEffects();
        ScopedChoices choices = permanent.choicesFor(ability.getGainLink());
        ManaProvenance traits = traitsOf(gameData, permanent);
        List<Map<ManaUnit, Integer>> outputs =
                abilityOutputs(effects, choices, permanent, gameData, playerId, xValue, traits);
        LandManaReplacementService.Preview preview = outputs.isEmpty() || !ability.isRequiresTap() ? null
                : landManaAbilityPreview(gameData, playerId, permanent, effects, amountOf(outputs.getFirst()));
        return preview == null ? outputs : inEachColor(preview.colors(), preview.amount(),
                ManaAbilityManaSupport.sharedRestriction(effects, choices), ManaAbilityManaSupport.riders(effects), traits);
    }

    /**
     * What a mana ability with {@code effects} adds, one output for each color its player could choose; the colors of
     * several effects are chosen apart. Without a game ({@code permanent} and {@code gameData} {@code null}) an ability
     * whose mana depends on one adds none.
     */
    private List<Map<ManaUnit, Integer>> abilityOutputs(List<CardEffect> effects, ScopedChoices choices,
                                                        Permanent permanent, GameData gameData, UUID playerId, int xValue,
                                                        ManaProvenance traits) {
        List<Map<ManaUnit, Integer>> outputs = List.of();
        for (CardEffect effect : effects) {
            if (!(effect instanceof ManaProducingEffect producer)) {
                continue;
            }
            List<Map<ManaUnit, Integer>> added =
                    effectOutputs(producer, choices, permanent, gameData, playerId, xValue, traits);
            if (outputs.isEmpty() || added.isEmpty()) {
                outputs = outputs.isEmpty() ? added : outputs;
                continue;
            }
            List<Map<ManaUnit, Integer>> together = new ArrayList<>();
            for (Map<ManaUnit, Integer> one : outputs) {
                for (Map<ManaUnit, Integer> other : added) {
                    Map<ManaUnit, Integer> both = new LinkedHashMap<>(one);
                    other.forEach((unit, amount) -> both.merge(unit, amount, Integer::sum));
                    together.add(both);
                }
            }
            outputs = together;
        }
        ManaProduction production = ManaAbilityManaSupport.copyRiders(effects);
        return production.isNone() ? outputs : outputs.stream().map(output -> {
            Map<ManaUnit, Integer> made = new LinkedHashMap<>();
            output.forEach((unit, amount) -> made.put(production.apply(unit), amount));
            return made;
        }).toList();
    }

    /** What {@code effect} of a mana ability adds, as {@link #abilityOutputs} gives it. */
    private List<Map<ManaUnit, Integer>> effectOutputs(ManaProducingEffect effect, ScopedChoices choices,
                                                       Permanent permanent, GameData gameData, UUID playerId, int xValue,
                                                       ManaProvenance traits) {
        List<ManaColor> colors;
        int amount;
        ManaRestriction restriction = null;
        Set<ManaRider> riders = Set.of();
        switch (effect) {
            case AwardManaEffect fixed -> {
                colors = List.of(fixed.color());
                amount = estimateManaAmount(fixed.amount(), permanent, gameData, xValue);
            }
            case AwardAnyColorManaEffect anyColor -> {
                colors = AnyColorManaChoiceSupport.colorsToChoose(gameQueryService, gameData, playerId, anyColor, choices,
                        permanent);
                amount = permanent == null && !(anyColor.amount() instanceof Fixed) ? anyColor.estimatedWildcardMana()
                        : estimateManaAmount(anyColor.amount(), permanent, gameData, xValue);
                if (!colors.isEmpty()) {
                    restriction = AnyColorManaChoiceSupport.restriction(anyColor, choices);
                    riders = AnyColorManaChoiceSupport.riders(anyColor);
                }
            }
            case AwardRestrictedManaEffect restricted -> {
                colors = List.of(restricted.color());
                amount = estimateManaAmount(restricted.amount(), permanent, gameData, xValue);
                restriction = restricted.restriction();
            }
            case AwardRestrictedManaOfColorsEffect restricted -> {
                colors = restricted.colors();
                amount = estimateManaAmount(restricted.amount(), permanent, gameData, xValue);
                restriction = restricted.restriction();
            }
            case AwardChosenColorManaEffect chosen -> {
                colors = choices.color() == null ? List.of() : List.of(ManaColor.valueOf(choices.color().name()));
                amount = 1;
                restriction = chosen.restriction();
            }
            case AwardHasteGrantingManaEffect rider -> {
                colors = List.of(rider.color());
                amount = rider.amount();
                riders = Set.of(rider.manaRider());
            }
            case AwardManaOfColorsEffect ofColors -> {
                colors = ofColors.colors();
                amount = estimateManaAmount(ofColors.amount(), permanent, gameData, xValue);
                riders = ofColors.grantsRiot() ? Set.of(new ManaRider.Riot()) : Set.of();
            }
            default -> {
                colors = effect.estimatedMutuallyExclusiveManaColors();
                amount = effect.estimatedManaAmount() == null ? 0
                        : estimateManaAmount(effect.estimatedManaAmount(), permanent, gameData, xValue);
                ManaAbilityEffectHandler handler = amount <= 0 || manaAbilityEffectHandlerRegistry == null ? null
                        : manaAbilityEffectHandlerRegistry.getHandler(effect);
                List<ManaColor> now = handler == null ? List.of()
                        : handler.availableManaColors(gameData, playerId, permanent, effect);
                colors = now.isEmpty() ? colors : now;
            }
        }
        if (amount <= 0 || colors.isEmpty()) {
            return List.of();
        }
        List<ManaColor> made = colors.stream().map(color -> effectiveColor(gameData, playerId, permanent, color))
                .distinct().toList();
        return inEachColor(made, amount, restriction, riders, traits);
    }

    private static ManaColor effectiveColor(GameData gameData, UUID playerId, Permanent source, ManaColor color) {
        return gameData == null ? color : ManaProductionSupport.effectiveColor(gameData, playerId, source, color);
    }

    /**
     * {@code amount} mana of each of {@code colors}, an output for each color, from a source with {@code traits}, added as
     * a player's choice of that color adds it: with {@code restriction}, {@code null} for none, and {@code riders}.
     */
    private static List<Map<ManaUnit, Integer>> inEachColor(Collection<ManaColor> colors, int amount,
                                                            ManaRestriction restriction, Set<ManaRider> riders,
                                                            ManaProvenance traits) {
        if (amount <= 0) {
            return List.of();
        }
        List<Map<ManaUnit, Integer>> outputs = new ArrayList<>(colors.size());
        ChoiceContext.ManaColorChoice choice = restriction == null && riders.isEmpty() ? null
                : ChoiceContext.ManaColorChoice.builder().restriction(restriction).riders(riders).build();
        for (ManaColor color : colors) {
            if (choice == null) {
                outputs.add(Map.of(ManaUnit.of(color, traits), amount));
            } else {
                ManaPool made = new ManaPool();
                choice.addTo(made, color, amount, traits);
                outputs.add(Map.copyOf(made.getUnits()));
            }
        }
        return outputs;
    }

    /**
     * What the mana {@code source} makes records about it, of what a cost may ask for: whether it is a creature, snow,
     * basic or legendary.
     */
    private ManaProvenance traitsOf(GameData gameData, Permanent source) {
        return ManaProvenance.NONE
                .withIf(gameQueryService.isCreature(gameData, source), ManaSourceTrait.CREATURE)
                .withIf(gameQueryService.hasEffectiveSupertype(gameData, source, CardSupertype.SNOW),
                        ManaSourceTrait.SNOW)
                .withIf(gameQueryService.hasEffectiveSupertype(gameData, source, CardSupertype.BASIC),
                        ManaSourceTrait.BASIC_LAND)
                .withIf(gameQueryService.hasEffectiveSupertype(gameData, source, CardSupertype.LEGENDARY),
                        ManaSourceTrait.LEGENDARY);
    }

    /**
     * The abilities {@code abilityIndex} is measured against — the same list
     * {@code AbilityActivationService.activateAbility} resolves an index against, so a planner's
     * index and the engine's never name different abilities. Falls back to the printed list for
     * hypothetical card evaluation, where there is no permanent to grant or strip anything.
     */
    public List<ActivatedAbility> activatedAbilitiesFor(GameData gameData, Permanent permanent, Card card) {
        if (gameData == null || permanent == null) {
            return ManaAbilities.withIntrinsic(card);
        }
        return abilityActivationService.getEffectiveActivatedAbilities(gameData, permanent);
    }

    /**
     * Returns true if the ability at {@code abilityIndex} is a mana ability the player could tap
     * {@code permanent} for right now. This is the single predicate every mana-planning path shares
     * — the virtual pool here and the AI's payment planning in {@code AiManaManager} — so a new
     * activation gate is honoured everywhere at once.
     *
     * <p>Legality is not re-derived here: it is asked of
     * {@code AbilityActivationService.checkActivationLegality}, the same check the engine runs
     * before paying any cost. A hand-maintained copy of those rules is what let the AI count mana
     * it could never produce — it knew about timing restrictions and source counters but not about
     * mill/pay-life/sacrifice costs, activation limits, "activate only if" conditions, Sen Triplets
     * or Grand Abolisher, so it tapped its whole board and then sent a cast the engine refused.
     *
     * <p>Affordability is measured against an empty pool. A free tap mana ability has no mana cost,
     * so the only thing that reads the pool is an activation tax (Gloom) — and a taxed source can
     * never back mana a planner has already counted as available, which is exactly the conservative
     * answer an empty pool produces.
     *
     * @param permanent the permanent on the battlefield, or null for hypothetical card evaluation
     *                  (source-relative gates are then assumed satisfiable)
     */
    public boolean canTapForManaNow(ActivatedAbility ability, int abilityIndex, Permanent permanent,
                                    GameData gameData, UUID playerId) {
        if (!isFreeTapManaAbility(ability)) {
            return false;
        }
        if (gameData == null || permanent == null) {
            return true; // hypothetical card evaluation: nothing on the board to gate against
        }
        return abilityActivationService.canActivateAbility(
                gameData, playerId, permanent, abilityIndex, NO_MANA_AVAILABLE);
    }

    /**
     * As {@link #canTapForManaNow(ActivatedAbility, int, Permanent, GameData, UUID)}, for a spell {@code playerId} would
     * cast: not an ability that needs priority ({@link #needsPriority}).
     */
    public boolean canTapForManaWhileCasting(ActivatedAbility ability, int abilityIndex, Permanent permanent,
                                             GameData gameData, UUID playerId) {
        return !needsPriority(ability) && canTapForManaNow(ability, abilityIndex, permanent, gameData, playerId);
    }

    /**
     * Whether {@code playerId} can activate the mana ability at {@code abilityIndex} of {@code permanent} now, paying its
     * mana cost from {@code pool}.
     */
    public boolean canActivateWith(ManaPool pool, GameData gameData, UUID playerId, Permanent permanent,
                                   int abilityIndex) {
        return abilityActivationService.canActivateAbility(gameData, playerId, permanent, abilityIndex, pool);
    }

    /**
     * The mana {@code playerId} takes to activate the ability at {@code abilityIndex} of {@code source} at
     * {@code targetId} with {@code announcedX} as its X ({@code null} for the least it allows), {@code tappedForMana}
     * the creatures tapped rather than pay some of it ({@code null} for an ability no creature may pay for); empty when
     * no mana would let them.
     */
    public Optional<ActivationMana> activationMana(GameData gameData, UUID playerId, Permanent source, int abilityIndex,
                                                   UUID targetId, List<UUID> tappedForMana, Integer announcedX) {
        return abilityActivationService.activationMana(gameData, playerId, source, abilityIndex,
                gameData.playerManaPools.get(playerId), targetId, tappedForMana, announcedX);
    }

    /** The generic mana by which the cost of the ability at {@code abilityIndex} of {@code permanent} is changed now. */
    public int genericCostChange(GameData gameData, UUID playerId, Permanent permanent, int abilityIndex) {
        return abilityActivationService.getActivatedAbilityAdditionalGenericCost(gameData, playerId, permanent,
                abilityIndex, null, null);
    }

    /**
     * Whether {@code ability} reads "Activate only as an instant": it needs priority (CR 602.5e), so even a mana ability
     * can't be activated while a spell is cast.
     */
    public static boolean needsPriority(ActivatedAbility ability) {
        return ability.getTimingRestriction() == ActivationTimingRestriction.INSTANT_SPEED;
    }

    private boolean canTapForManaNow(ActivatedAbility ability, int abilityIndex, Permanent permanent,
                                     GameData gameData, UUID playerId, SourceChecks checks) {
        if (checks != null && checks.whileCasting && needsPriority(ability)) {
            return false;
        }
        if (checks == null || permanent == null || !isFreeTapManaAbility(ability)) {
            return canTapForManaNow(ability, abilityIndex, permanent, gameData, playerId);
        }
        return checks.canTapForManaNow.computeIfAbsent(
                new SourceChecks.SourceAbility(playerId, permanent.getId(), abilityIndex),
                ignored -> canTapForManaNow(ability, abilityIndex, permanent, gameData, playerId));
    }

    private boolean canActivateManaAbility(GameData gameData, Permanent permanent, SourceChecks checks) {
        if (checks == null) {
            return gameQueryService.canActivateManaAbility(gameData, permanent);
        }
        return checks.canActivateManaAbility.computeIfAbsent(permanent.getId(),
                ignored -> gameQueryService.canActivateManaAbility(gameData, permanent));
    }

    /**
     * The answers to the per-source checks of pool builds over one unchanged game state: whether a
     * permanent's mana abilities can be activated at all ({@link GameQueryService#canActivateManaAbility})
     * and whether each free tap mana ability can be activated now ({@link #canTapForManaNow}). Neither
     * depends on which permanent a build leaves out, so the pools {@code GameActionAvailabilityService}
     * builds for one player — the full one and one without each {T} ability's source — share them,
     * and n sources are judged n times rather than once per pool.
     *
     * <p>Make one for a batch of builds that changes nothing in between and drop it with the batch: it
     * is never invalidated, so it must not outlive the state it was filled from.
     */
    public static final class SourceChecks {

        private final Map<UUID, Boolean> canActivateManaAbility = new HashMap<>();
        private final Map<SourceAbility, Boolean> canTapForManaNow = new HashMap<>();
        private final boolean whileCasting;

        public SourceChecks() {
            this(false);
        }

        /** @param whileCasting whether the mana is for a spell, so that no ability needing priority gives any */
        private SourceChecks(boolean whileCasting) {
            this.whileCasting = whileCasting;
        }

        private record SourceAbility(UUID playerId, UUID permanentId, int abilityIndex) {
        }
    }

    /**
     * Returns true if the source carries the counters its ability demands to be activated at all
     * (Pyramid of the Pantheon's "activate only if there are three or more brick counters").
     * If permanent is null (hypothetical card evaluation), assumes the counters can be there.
     */
    public static boolean meetsRequiredSourceCounters(ActivatedAbility ability, Permanent permanent) {
        if (permanent == null || ability.getRequiredSourceCounterType() == null) {
            return true;
        }
        return permanent.getCounterCount(ability.getRequiredSourceCounterType())
                >= ability.getRequiredSourceCounterCount();
    }

    /**
     * Whether the card has a "{T}: Add …" ability that costs no mana: a land's (printed or from its basic land types,
     * CR 305.6), a mana creature's or a mana rock's.
     */
    public static boolean hasFreeTapManaAbility(Card card) {
        return ManaAbilities.withIntrinsic(card).stream().anyMatch(PotentialManaService::isFreeTapManaAbility);
    }

    /**
     * Returns true if an activated ability is a free tap-based mana ability:
     * requires tap, has no mana cost, and produces mana.
     */
    public static boolean isFreeTapManaAbility(ActivatedAbility ability) {
        return ability.isRequiresTap()
                && ability.getManaCost() == null
                && AbilityActivationService.isManaAbility(ability);
    }

    /**
     * Amount of mana a land would produce under a fixed-color replacement (Infernal Darkness),
     * preserving quantity while the type is remapped elsewhere.
     */
    private int estimateLandManaAmount(Permanent perm, GameData gameData, ManaColor overriddenColor) {
        if (overriddenColor != null) {
            return 1;
        }
        if (!gameQueryService.intrinsicBasicLandManaColors(gameData, perm).isEmpty()) {
            return 1;
        }
        int total = 0;
        for (ActivatedAbility ability : perm.getCard().getActivatedAbilities(Zone.BATTLEFIELD)) {
            if (!isFreeTapManaAbility(ability)) {
                continue;
            }
            for (CardEffect effect : ability.getEffects()) {
                total += estimateModeledManaAmount(effect, perm, gameData);
            }
            break; // one tap
        }
        return total;
    }

    private int estimateModeledManaAmount(CardEffect effect, Permanent permanent, GameData gameData) {
        if (!(effect instanceof ManaProducingEffect manaEffect) || !manaEffect.modeledByManaEstimator()) {
            return 0;
        }
        DynamicAmount amount = manaEffect.estimatedManaAmount();
        return amount != null
                ? estimateManaAmount(amount, permanent, gameData, 0)
                : manaEffect.estimatedWildcardMana();
    }

    /**
     * The mana quantity a mana ability of {@code permanent} adding {@code amount} would produce now, evaluated as the
     * ability's resolution evaluates it. A flat {@link Fixed} amount and those read from the permanent alone —
     * counters ({@link CountersOnSource}) and power ({@link SourcePower}) — are answered without the evaluator, since
     * mana is estimated often. An X the cost chooses counts {@code xValue}, and
     * {@code null} permanent/game data (hypothetical card evaluation) yields the fixed value or 0.
     */
    private int estimateManaAmount(DynamicAmount amount, Permanent permanent, GameData gameData, int xValue) {
        if (amount instanceof Fixed fixed) {
            return fixed.value();
        }
        if (permanent == null || gameData == null) {
            return 0;
        }
        if (amount instanceof CountersOnSource counters) {
            return permanent.getCounterCount(counters.counterType());
        }
        if (amount instanceof SourcePower) {
            return Math.max(0, gameQueryService.getEffectivePower(gameData, permanent));
        }
        if (amountEvaluationService == null) {
            return 0;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
        return Math.max(0, amountEvaluationService.evaluate(gameData, amount,
                AmountContext.forManaAbility(permanent, controllerId, xValue)));
    }
}
