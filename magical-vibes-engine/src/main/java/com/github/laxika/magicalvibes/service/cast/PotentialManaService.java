package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;

import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.AddManaOnEnchantedLandTapEffect;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardChosenColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.AwardManaOfColorsEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaOfColorsLandsCouldProduceEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.ManaProducingEffect;
import com.github.laxika.magicalvibes.model.effect.ManaSpendRestriction;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersForManaEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityEffectHandler;
import com.github.laxika.magicalvibes.service.effect.replacement.mana.LandManaReplacementService;
import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityEffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.WatchedAbilities;
import org.springframework.beans.factory.annotation.Autowired;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AnyColorManaChoiceSupport;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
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
 * <p>Only mana that lands in the plain pool is counted. A source whose mana pays into a restricted
 * bucket — Cavern of Souls' chosen creature type, Ancient Ziggurat's creature spells, the
 * flashback/instant-sorcery/artifact buckets — contributes nothing, because a caller measuring a
 * generic cost against this pool would otherwise be promised mana that cost can never spend.
 * {@code GameActionAvailabilityService.getPotentialPlayableCardIndices} closes that gap the honest
 * way, by unioning with the strictly-affordable indices computed from the real pool.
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
        return buildVirtualManaPool(gameData, playerId, excludedPermanentId, false, null);
    }

    /**
     * As {@link #buildVirtualManaPool(GameData, UUID)}, leaving out the mana of every permanent of
     * {@code excludedPermanentIds}: one tapped for convoke or improvise can't be tapped for mana too
     * (CR 702.51a, 702.126a).
     */
    public VirtualManaPool buildVirtualManaPoolWithout(GameData gameData, UUID playerId,
                                                       Set<UUID> excludedPermanentIds) {
        return gameQueryService.withQueryScope(gameData, () -> buildVirtualManaPoolInScope(
                gameData, playerId, excludedPermanentIds, false, null));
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
        return gameQueryService.withQueryScope(gameData, () -> {
            SourceChecks checks = new SourceChecks(true);
            VirtualManaPool virtual = buildVirtualManaPoolInScope(gameData, playerId, excludedPermanentIds, false,
                    checks);
            addOtherManaAbilities(virtual, gameData, playerId, excludedPermanentIds, false, checks, more);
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
        return buildVirtualManaPool(gameData, playerId, excludedPermanentId, false, checks);
    }

    /**
     * Includes mana that is only barred from casting (nonartifact) spells, such as Powerstone mana,
     * which may pay for a special action.
     */
    public VirtualManaPool buildVirtualManaPoolForSpecialAction(GameData gameData, UUID playerId) {
        return buildVirtualManaPool(gameData, playerId, null, true, null);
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
        return buildManaWindowPool(gameData, playerId, false);
    }

    /**
     * As {@link #buildManaWindowPool}, with the mana only barred from casting (nonartifact) spells, such as Powerstone
     * mana, which a resolution-time cost or a special action may spend
     * ({@link #buildVirtualManaPoolForSpecialAction}).
     */
    public VirtualManaPool buildManaWindowPoolForSpecialAction(GameData gameData, UUID playerId) {
        return buildManaWindowPool(gameData, playerId, true);
    }

    private VirtualManaPool buildManaWindowPool(GameData gameData, UUID playerId, boolean specialAction) {
        if (gameData.isPlayingWordOfCommandCard(playerId)) {
            return buildLandManaPool(gameData, playerId);
        }
        return gameQueryService.withQueryScope(gameData, () -> {
            SourceChecks checks = new SourceChecks();
            VirtualManaPool virtual = buildVirtualManaPoolInScope(gameData, playerId, Set.of(), specialAction, checks);
            addOtherManaAbilities(virtual, gameData, playerId, Set.of(), specialAction, checks, ability -> true);
            return virtual;
        });
    }

    /**
     * Adds the mana of {@code playerId}'s mana abilities that {@code counted} accepts and that
     * {@link #buildVirtualManaPoolInScope} leaves out: those that don't tap their source, cost mana, or give an X.
     */
    private void addOtherManaAbilities(VirtualManaPool virtual, GameData gameData, UUID playerId,
                                       Set<UUID> excludedPermanentIds, boolean specialAction, SourceChecks checks,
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
            boolean isCreature = gameQueryService.isCreature(gameData, permanent);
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
                        conversions.add(new ManaConversion(permanent, isCreature, abilities, List.of(abilityIndex)));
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
                List<EnumMap<ManaColor, Integer>> options = manaOptionsFor(ability, permanent, gameData, playerId,
                        specialAction, mostX);
                for (int activation = activationsPayable(gameData, playerId, permanent, ability);
                     activation > 0; activation--) {
                    virtual.markUpperBound();
                    addOneActivationToVirtualPool(virtual, gameData, permanent, isCreature, options);
                }
            }
            if (!paidTapAbilities.isEmpty()) {
                conversions.add(new ManaConversion(permanent, isCreature, abilities, paidTapAbilities));
            }
        }
        // One conversion may pay for another (a Signet's mana for a filter land), so they are tried until none is
        // payable any more.
        boolean converted = !conversions.isEmpty();
        while (converted) {
            converted = conversions.removeIf(conversion ->
                    addConversionToVirtualPool(virtual, gameData, playerId, conversion, specialAction, checks));
        }
    }

    /**
     * The mana abilities of {@code source} at {@code abilityIndexes} of its {@code abilities} that cost mana, or that
     * tap it for an X their other costs give them, of which one can be used: all that tap it, or a single one that
     * doesn't.
     */
    private record ManaConversion(Permanent source, boolean isCreature, List<ActivatedAbility> abilities,
                                  List<Integer> abilityIndexes) {
    }

    /**
     * Adds the mana {@code conversion} could make of the pool's other mana ("{1}, {T}: Add one mana of any color"),
     * with its source's traits, and returns whether any of its abilities can be paid for. The mana spent on it and, for
     * a source it taps, the mana the source's own free ability would add are recorded as an over-count, so the total
     * rises only by what the conversion gains and never falls: it need not be used.
     */
    private boolean addConversionToVirtualPool(VirtualManaPool virtual, GameData gameData, UUID playerId,
                                               ManaConversion conversion, boolean specialAction, SourceChecks checks) {
        Permanent source = conversion.source();
        VirtualManaPool ownFreeMana = new VirtualManaPool();
        EnumMap<ManaColor, Integer> totalByColor = new EnumMap<>(ManaColor.class);
        EnumMap<ManaColor, Integer> maxByColor = new EnumMap<>(ManaColor.class);
        int added = 0;
        int most = 0;
        int gain = 0;
        List<EnumMap<ManaColor, Integer>> outputs = new ArrayList<>();
        for (int abilityIndex : conversion.abilityIndexes()) {
            ActivatedAbility ability = conversion.abilities().get(abilityIndex);
            if (!abilityActivationService.canActivateAbility(gameData, playerId, source, abilityIndex, virtual)) {
                continue;
            }
            int price = Math.max(0, (ability.getManaCost() == null ? 0
                    : new ManaCost(ability.getManaCost()).getManaValue())
                    + abilityActivationService.getActivatedAbilityAdditionalGenericCost(gameData, playerId, source,
                    abilityIndex, null, null));
            int activations = 1;
            if (ability.isRequiresTap()) {
                if (ownFreeMana.getTotal() == 0) {
                    addSourceToVirtualPool(ownFreeMana, gameData, playerId, source, specialAction, checks);
                }
                if (ownFreeMana.getTotal() > 0 && virtual.getTotal() - ownFreeMana.getTotal() < price) {
                    continue;
                }
            } else {
                activations = activationsPayable(gameData, playerId, source, ability,
                        price == 0 ? 1 : virtual.getTotal() / price);
            }
            for (EnumMap<ManaColor, Integer> option : landReplacedOptions(gameData, playerId, source, ability,
                    manaOptionsFor(ability, source, gameData, playerId, specialAction,
                            abilityActivationService.mostXOfCosts(gameData, playerId, source, ability)))) {
                int optionTotal = 0;
                EnumMap<ManaColor, Integer> output = new EnumMap<>(ManaColor.class);
                for (Map.Entry<ManaColor, Integer> mana : option.entrySet()) {
                    int amount = mana.getValue() * activations;
                    output.put(mana.getKey(), amount);
                    totalByColor.merge(mana.getKey(), amount, Integer::sum);
                    maxByColor.merge(mana.getKey(), amount, Integer::max);
                    optionTotal += amount;
                }
                outputs.add(output);
                added += optionTotal;
                most = Math.max(most, optionTotal);
                gain = Math.max(gain, optionTotal - price * activations - ownFreeMana.getTotal());
            }
        }
        if (added == 0) {
            return false;
        }
        virtual.markUpperBound();
        for (EnumMap<ManaColor, Integer> output : outputs) {
            output.forEach((color, amount) ->
                    addManaToVirtualPool(virtual, gameData, source, color, amount, conversion.isCreature()));
        }
        virtual.addFlexibleOvercount(added - gain);
        totalByColor.forEach((color, amount) -> {
            int own = ownFreeMana.get(color);
            virtual.addPerColorOvercount(color, own + amount - Math.max(own, maxByColor.get(color)));
        });
        if (conversion.isCreature()) {
            virtual.addCreatureManaOvercount(added - most);
        }
        return true;
    }

    /** {@code options} of {@code ability} as the land-mana replacements make them when it taps a land for mana. */
    private List<EnumMap<ManaColor, Integer>> landReplacedOptions(GameData gameData, UUID playerId, Permanent source,
                                                                  ActivatedAbility ability,
                                                                  List<EnumMap<ManaColor, Integer>> options) {
        int amount = options.isEmpty() ? 0
                : options.getFirst().values().stream().mapToInt(Integer::intValue).sum();
        LandManaReplacementService.Preview preview = ability.isRequiresTap()
                ? landManaAbilityPreview(gameData, playerId, source, ability.getEffects(), amount) : null;
        if (preview == null) {
            return options;
        }
        List<EnumMap<ManaColor, Integer>> replaced = new ArrayList<>();
        for (ManaColor color : preview.colors()) {
            EnumMap<ManaColor, Integer> option = new EnumMap<>(ManaColor.class);
            if (preview.amount() > 0) {
                option.put(color, preview.amount());
            }
            replaced.add(option);
        }
        return replaced;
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
     * Adds the mana one activation could yield, given as its mutually exclusive {@code options}, recording the
     * over-count of offering every option so the pool still holds the single outcome the activation produces.
     */
    private void addOneActivationToVirtualPool(VirtualManaPool virtual, GameData gameData, Permanent permanent,
                                               boolean isCreature, List<EnumMap<ManaColor, Integer>> options) {
        EnumMap<ManaColor, Integer> totalByColor = new EnumMap<>(ManaColor.class);
        EnumMap<ManaColor, Integer> maxByColor = new EnumMap<>(ManaColor.class);
        int total = 0;
        int maxOption = 0;
        for (EnumMap<ManaColor, Integer> option : options) {
            int optionTotal = 0;
            for (Map.Entry<ManaColor, Integer> e : option.entrySet()) {
                addManaToVirtualPool(virtual, gameData, permanent, e.getKey(), e.getValue(), isCreature);
                totalByColor.merge(e.getKey(), e.getValue(), Integer::sum);
                maxByColor.merge(e.getKey(), e.getValue(), Integer::max);
                optionTotal += e.getValue();
            }
            total += optionTotal;
            maxOption = Math.max(maxOption, optionTotal);
        }
        if (total > maxOption) {
            virtual.addFlexibleOvercount(total - maxOption);
        }
        totalByColor.forEach((color, amount) -> {
            int overcount = amount - maxByColor.getOrDefault(color, 0);
            if (overcount > 0) {
                virtual.addPerColorOvercount(color, overcount);
            }
        });
        if (isCreature) {
            virtual.addCreatureManaOvercount(total - maxOption);
        }
    }

    /**
     * Every source check below is a read-only layered query, so the whole walk shares one query
     * scope: unscoped, each per-permanent check (summoning sickness, mana-ability activation, land
     * overrides) re-fingerprints the board, making one pool cost O(n^2) in the battlefield size.
     */
    private VirtualManaPool buildVirtualManaPool(GameData gameData, UUID playerId, UUID excludedPermanentId,
                                                 boolean specialAction, SourceChecks checks) {
        return gameQueryService.withQueryScope(gameData, () -> buildVirtualManaPoolInScope(
                gameData, playerId, excludedPermanentId == null ? Set.of() : Set.of(excludedPermanentId),
                specialAction, checks));
    }

    private VirtualManaPool buildVirtualManaPoolInScope(GameData gameData, UUID playerId,
                                                        Set<UUID> excludedPermanentIds, boolean specialAction,
                                                        SourceChecks checks) {
        VirtualManaPool virtual = new VirtualManaPool();

        ManaPool current = gameData.playerManaPools.get(playerId);
        if (current != null) {
            current.getUnits().forEach(virtual::add);
        }

        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield != null) {
            for (Permanent perm : battlefield) {
                if (!excludedPermanentIds.contains(perm.getId())) {
                    addSourceToVirtualPool(virtual, gameData, playerId, perm, specialAction, checks);
                }
            }
        }

        return virtual;
    }

    /** Adds the mana tapping {@code perm} for free could produce now, none when it can't be tapped for mana. */
    private void addSourceToVirtualPool(VirtualManaPool virtual, GameData gameData, UUID playerId, Permanent perm,
                                        boolean specialAction, SourceChecks checks) {
        if (perm.isTapped()) {
            return;
        }
        boolean isCreature = gameQueryService.isCreature(gameData, perm);
        if (gameQueryService.isSummoningSickForTapCost(gameData, perm, playerId)
                || !canActivateManaAbility(gameData, perm, checks)) {
            return;
        }
        // Check for land type overrides (e.g. Evil Presence / Lush Growth)
        List<ManaColor> overriddenColors = gameQueryService.getOverriddenLandManaColors(gameData, perm);
        ManaColor overriddenColor = overriddenColors.size() == 1 ? overriddenColors.getFirst() : null;
        LandManaReplacementService.Preview landPreview = landManaPreview(gameData, playerId, perm);
        if (landPreview != null) {
            addLandPreviewToVirtualPool(virtual, gameData, perm, landPreview, isCreature);
        } else if (overriddenColors.size() > 1) {
            addTwistedManaToVirtualPool(virtual, new LinkedHashSet<>(overriddenColors), 1, isCreature,
                    isBasicLandSource(gameData, perm));
        } else if (overriddenColor != null) {
            addManaToVirtualPool(virtual, gameData, perm, overriddenColor, 1, isCreature);
        } else if (!gameQueryService.intrinsicBasicLandManaColors(gameData, perm).isEmpty()) {
            addIntrinsicBasicLandManaToVirtualPool(virtual, gameData, playerId, perm, isCreature);
        } else {
            // Check activated mana abilities (dual lands, pain lands, utility lands)
            addActivatedManaAbilitiesToVirtualPool(perm.getCard(), virtual, isCreature, perm, gameData, playerId,
                    specialAction, checks, false);
        }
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

        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield != null) {
            for (Permanent perm : battlefield) {
                if (perm.isTapped()) {
                    continue;
                }
                boolean isCreature = gameQueryService.isCreature(gameData, perm);
                // Skip creatures — they will be tapped from attacking — or, for lands, anything but a land.
                if (lands ? !gameQueryService.isLand(gameData, perm) : isCreature) {
                    continue;
                }
                if (!gameQueryService.canActivateManaAbility(gameData, perm)) {
                    continue;
                }
                List<ManaColor> overriddenColors = gameQueryService.getOverriddenLandManaColors(gameData, perm);
                ManaColor overriddenColor = overriddenColors.size() == 1 ? overriddenColors.getFirst() : null;
                LandManaReplacementService.Preview landPreview = landManaPreview(gameData, playerId, perm);
                if (landPreview != null) {
                    addLandPreviewToVirtualPool(virtual, gameData, perm, landPreview, isCreature);
                } else if (overriddenColors.size() > 1) {
                    addTwistedManaToVirtualPool(virtual, new LinkedHashSet<>(overriddenColors), 1, false,
                            isBasicLandSource(gameData, perm));
                } else if (overriddenColor != null) {
                    addManaToVirtualPool(virtual, gameData, perm, overriddenColor, 1, false);
                } else if (!gameQueryService.intrinsicBasicLandManaColors(gameData, perm).isEmpty()) {
                    addIntrinsicBasicLandManaToVirtualPool(virtual, gameData, playerId, perm, false);
                } else {
                    addActivatedManaAbilitiesToVirtualPool(perm.getCard(), virtual, false, perm, gameData, playerId,
                            false, new SourceChecks(true), false);
                }
            }
        }

        return virtual;
    }

    /**
     * Returns whether tapping this source for mana would open a choice interaction. Combat-cost
     * payment must remain inside its existing declaration prompt, so the AI excludes these sources
     * rather than replacing that prompt before the declaration is submitted.
     */
    public boolean wouldTapForManaOpenChoice(GameData gameData, Permanent permanent) {
        if (hasAttachedManaChoiceTrigger(gameData, permanent)) {
            return true;
        }

        List<ManaColor> overriddenColors = gameQueryService.getOverriddenLandManaColors(gameData, permanent);
        if (permanent.getCard().hasType(CardType.LAND)) {
            LandManaReplacementService.Preview landPreview = landManaPreview(gameData,
                    gameQueryService.findPermanentController(gameData, permanent.getId()), permanent);
            if (landPreview != null) {
                return landPreview.opensChoice();
            }
            if (overriddenColors.size() > 1) {
                return true;
            }
        }
        if (overriddenColors.size() == 1) {
            return false;
        }

        List<ActivatedAbility> abilities = activatedAbilitiesFor(gameData, permanent, permanent.getCard());
        return wouldManaAbilityTriggerChoice(abilities) || wouldAskHowManyCountersToRemove(abilities, permanent);
    }

    /**
     * The mana one mana ability of {@code land} would produce for {@code playerId} once the
     * land-mana replacements are applied, or {@code null} when none changes its type or lowers its
     * amount. Mirrors {@code ActivatedAbilityExecutionService}, which runs each land mana ability's
     * own mana through the replacements — fixed colors as they are, "any color" mana as every color
     * — so a granted ability (Overlaid Terrain's "two mana of any one color") under Damping Sphere
     * is planned as the single {C} the engine adds, not as two colored mana.
     */
    public LandManaReplacementService.Preview landManaAbilityPreview(GameData gameData, UUID playerId,
                                                                     Permanent land, List<CardEffect> effects,
                                                                     int amount) {
        if (landManaReplacementService == null || playerId == null || amount <= 0
                || !gameQueryService.isLand(gameData, land)) {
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
    public LandManaReplacementService.Preview landManaPreview(GameData gameData, UUID playerId, Permanent land) {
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
            return amount > 0 ? new LandManaReplacementService.Preview(Set.of(fixedColor), amount, false) : null;
        }
        if (gameQueryService.landManaProducesColorOfChoice(gameData, land)) {
            return amount > 0 ? new LandManaReplacementService.Preview(Set.copyOf(ManaColor.COLORS), amount, true) : null;
        }
        Set<ManaColor> twisted = gameQueryService.twistedLandManaColors(gameData, land);
        return twisted.isEmpty() ? null : new LandManaReplacementService.Preview(twisted, 1, twisted.size() > 1);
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

    private void addLandPreviewToVirtualPool(ManaPool virtual, GameData gameData, Permanent land,
                                             LandManaReplacementService.Preview preview, boolean isCreature) {
        Set<ManaColor> colors = preview.colors();
        if (colors.size() == 1) {
            ManaColor color = colors.iterator().next();
            addManaToVirtualPool(virtual, gameData, land, color, preview.amount(), isCreature);
        } else if (colors.containsAll(ManaColor.COLORS)) {
            addAnyColorManaToVirtualPool(virtual, preview.amount(), isCreature, isBasicLandSource(gameData, land));
        } else {
            addTwistedManaToVirtualPool(virtual, colors, preview.amount(), isCreature, isBasicLandSource(gameData, land));
        }
    }

    private static boolean hasAttachedManaChoiceTrigger(GameData gameData, Permanent manaSource) {
        boolean[] found = {false};
        gameData.forEachPermanent((controllerId, attachment) -> {
            if (found[0] || !attachment.isAttached()
                    || !manaSource.getId().equals(attachment.getAttachedTo())) {
                return;
            }
            found[0] = WatchedAbilities.rawEffects(WatchedAbilities.printed(attachment.getCard(),
                    Triggers.playerTapsLandForMana(), Zone.BATTLEFIELD)).stream()
                    .filter(AddManaOnEnchantedLandTapEffect.class::isInstance)
                    .map(AddManaOnEnchantedLandTapEffect.class::cast)
                    .map(AddManaOnEnchantedLandTapEffect::mana)
                    .anyMatch(PotentialManaService::manaEffectOpensChoice);
        });
        return found[0];
    }

    private static boolean manaEffectOpensChoice(CardEffect effect) {
        return effect instanceof AwardAnyColorManaEffect
                || (effect instanceof AwardManaOfColorsEffect ofColors && ofColors.colors().size() > 1)
                || effect instanceof AwardManaOfColorsLandsCouldProduceEffect;
    }

    /**
     * Builds a virtual mana pool excluding sources whose mana tap would open an interactive
     * choice, whether from the source itself, a replacement, or an attached mana trigger.
     * Used when computing affordable attackers for attack tax, to keep the declaration prompt
     * active while mana abilities are activated.
     */
    public VirtualManaPool buildSafeVirtualManaPool(GameData gameData, UUID playerId) {
        return gameQueryService.withQueryScope(gameData, () -> buildSafeVirtualManaPoolInScope(gameData, playerId));
    }

    private VirtualManaPool buildSafeVirtualManaPoolInScope(GameData gameData, UUID playerId) {
        VirtualManaPool virtual = new VirtualManaPool();

        ManaPool current = gameData.playerManaPools.get(playerId);
        if (current != null) {
            current.getUnits().forEach(virtual::add);
        }

        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield != null) {
            for (Permanent perm : battlefield) {
                if (perm.isTapped()) {
                    continue;
                }
                if (wouldTapForManaOpenChoice(gameData, perm)) {
                    continue;
                }
                boolean isCreature = gameQueryService.isCreature(gameData, perm);
                if (gameQueryService.isSummoningSickForTapCost(gameData, perm, playerId)) {
                    continue;
                }
                if (!gameQueryService.canActivateManaAbility(gameData, perm)) {
                    continue;
                }
                List<ManaColor> overriddenColors = gameQueryService.getOverriddenLandManaColors(gameData, perm);
                ManaColor overriddenColor = overriddenColors.size() == 1 ? overriddenColors.getFirst() : null;
                LandManaReplacementService.Preview landPreview = landManaPreview(gameData, playerId, perm);
                if (landPreview != null) {
                    addLandPreviewToVirtualPool(virtual, gameData, perm, landPreview, isCreature);
                } else if (overriddenColor != null) {
                    addManaToVirtualPool(virtual, gameData, perm, overriddenColor, 1, isCreature);
                } else if (overriddenColors.size() > 1) {
                    // Multi-type land override prompts for a color — skip in the safe pool.
                } else if (!gameQueryService.intrinsicBasicLandManaColors(gameData, perm).isEmpty()) {
                    addIntrinsicBasicLandManaToVirtualPool(virtual, gameData, playerId, perm, isCreature);
                } else {
                    // Skip activated mana abilities that would trigger a color choice
                    if (!wouldManaAbilityTriggerChoice(perm.getCard())) {
                        addActivatedManaAbilitiesToVirtualPool(perm.getCard(), virtual, isCreature, perm, gameData, playerId);
                    }
                }
            }
        }

        return virtual;
    }

    /**
     * Adds mana from activated mana abilities to the virtual pool.
     * For permanents with multiple free-tap mana abilities (e.g. dual lands, pain lands),
     * all possible colors are added but the source can only be tapped once. The total
     * and per-color inflation is recorded on the {@link VirtualManaPool} so
     * {@code canPay} sees the actual realizable mana.
     *
     * @param permanent the permanent on the battlefield (null for hypothetical card evaluation)
     */
    public void addActivatedManaAbilitiesToVirtualPool(Card card, ManaPool virtual, boolean isCreature, Permanent permanent,
                                                       GameData gameData, UUID playerId) {
        addActivatedManaAbilitiesToVirtualPool(card, virtual, isCreature, permanent, gameData, playerId, false, null,
                false);
    }

    /**
     * Adds the mana {@code card}'s activated mana abilities could produce were it an untapped permanent, for
     * hypothetical card evaluation: as a basic land's mana when {@code basicLandSource}.
     */
    public void addHypotheticalManaAbilitiesToVirtualPool(Card card, ManaPool virtual, boolean basicLandSource) {
        addActivatedManaAbilitiesToVirtualPool(card, virtual, false, null, null, null, false, null, basicLandSource);
    }

    private void addActivatedManaAbilitiesToVirtualPool(Card card, ManaPool virtual, boolean isCreature, Permanent permanent,
                                                        GameData gameData, UUID playerId, boolean specialAction,
                                                        SourceChecks checks, boolean basicLandSource) {
        EnumMap<ManaColor, Integer> totalByColor = new EnumMap<>(ManaColor.class);
        EnumMap<ManaColor, Integer> maxPerAbilityByColor = new EnumMap<>(ManaColor.class);
        int totalAdded = 0;
        int maxAbilityTotal = 0;

        int creatureManaAdded = 0;
        int maxCreatureManaOption = 0;

        List<ActivatedAbility> abilities = activatedAbilitiesFor(gameData, permanent, card);
        for (int abilityIndex = 0; abilityIndex < abilities.size(); abilityIndex++) {
            ActivatedAbility ability = abilities.get(abilityIndex);
            if (!canTapForManaNow(ability, abilityIndex, permanent, gameData, playerId, checks)) {
                continue;
            }

            if (virtual instanceof VirtualManaPool bounded && takesLife(ability)) {
                bounded.markUpperBound();
            }
            for (EnumMap<ManaColor, Integer> abilityByColor : manaOptionsFor(ability, permanent, gameData, playerId, specialAction)) {
                int abilityTotal = 0;
                for (Map.Entry<ManaColor, Integer> e : abilityByColor.entrySet()) {
                    ManaColor color = e.getKey();
                    int amount = e.getValue();
                    addManaToVirtualPool(virtual, gameData, permanent, color, amount,
                            virtualProvenance(isCreature, basicLandSource));
                    totalByColor.merge(color, amount, Integer::sum);
                    maxPerAbilityByColor.merge(color, amount, Integer::max);
                    abilityTotal += amount;
                }
                totalAdded += abilityTotal;
                if (abilityTotal > maxAbilityTotal) {
                    maxAbilityTotal = abilityTotal;
                }
                if (isCreature) {
                    creatureManaAdded += abilityTotal;
                    maxCreatureManaOption = Math.max(maxCreatureManaOption, abilityTotal);
                }
            }
        }

        // The source can only be tapped once, but we added mana for every ability.
        // Correct the over-counting on the virtual pool:
        //   flexibleOvercount (total)     = totalAdded - maxAbilityTotal
        //   perColorOvercount[c] (each c) = sum of c across abilities - max c in any single ability
        if (virtual instanceof VirtualManaPool vmp) {
            int totalOvercount = totalAdded - maxAbilityTotal;
            if (totalOvercount > 0) {
                vmp.addFlexibleOvercount(totalOvercount);
            }
            for (Map.Entry<ManaColor, Integer> e : totalByColor.entrySet()) {
                int perColorOvercount = e.getValue() - maxPerAbilityByColor.getOrDefault(e.getKey(), 0);
                if (perColorOvercount > 0) {
                    vmp.addPerColorOvercount(e.getKey(), perColorOvercount);
                }
            }
            vmp.addCreatureManaOvercount(creatureManaAdded - maxCreatureManaOption);
        }
    }

    /** Whether activating {@code ability} takes life of its player, which runs out though the mana doesn't. */
    private static boolean takesLife(ActivatedAbility ability) {
        return ability.getEffects().stream().anyMatch(effect -> effect instanceof PayLifeCost
                || effect instanceof DealDamageEffect damage && damage.players() instanceof PlayerSubject.You);
    }

    /**
     * The mutually exclusive mana outputs one activation of a mana ability with {@code effects} could yield that an
     * ordinary cost can spend, each a color→amount map, for a planner that needs every one: unlike the pools, which cap
     * what the single-color outputs overlap to, it also gets the mixes of an ability whose mana is chosen one by one
     * (Axebane Guardian's "in any combination of colors"), up to {@link #MAX_MIXED_OUTPUTS} of them. The same outputs
     * the pools count, so a payment the pools promise can be planned.
     */
    public List<EnumMap<ManaColor, Integer>> manaOutputs(List<CardEffect> effects, ScopedChoices choices,
                                                         Permanent permanent, GameData gameData, UUID playerId) {
        List<EnumMap<ManaColor, Integer>> outputs = new ArrayList<>(
                manaOptionsFor(effects, choices, permanent, gameData, playerId, false, 0));
        outputs.removeIf(Map::isEmpty);
        List<ManaProducingEffect> producers = effects.stream()
                .filter(ManaProducingEffect.class::isInstance).map(ManaProducingEffect.class::cast).toList();
        if (outputs.isEmpty() || producers.size() != 1 || !producers.getFirst().estimatedColorChosenPerMana()) {
            return outputs;
        }
        int amount = outputs.getFirst().values().stream().mapToInt(Integer::intValue).sum();
        List<ManaColor> colors = outputs.stream().flatMap(output -> output.keySet().stream()).distinct().toList();
        List<EnumMap<ManaColor, Integer>> mixes = new ArrayList<>();
        if (amount > 1 && addMixes(colors, 0, amount, new EnumMap<>(ManaColor.class), mixes)) {
            if (producers.getFirst() instanceof AwardAnyColorManaEffect anyColor && anyColor.differentColors()) {
                mixes.removeIf(mix -> mix.values().stream().anyMatch(count -> count > 1));
            }
            return mixes;
        }
        return outputs;
    }

    /**
     * Adds to {@code mixes} every way to divide {@code left} mana among {@code colors} from {@code index} on, besides
     * what {@code chosen} holds; false when there are more than {@link #MAX_MIXED_OUTPUTS}.
     */
    private static boolean addMixes(List<ManaColor> colors, int index, int left, EnumMap<ManaColor, Integer> chosen,
                                    List<EnumMap<ManaColor, Integer>> mixes) {
        if (left == 0 || index == colors.size() - 1) {
            EnumMap<ManaColor, Integer> mix = new EnumMap<>(chosen);
            if (left > 0) {
                mix.put(colors.get(index), left);
            }
            mixes.add(mix);
            return mixes.size() <= MAX_MIXED_OUTPUTS;
        }
        for (int count = left; count >= 0; count--) {
            EnumMap<ManaColor, Integer> next = new EnumMap<>(chosen);
            if (count > 0) {
                next.put(colors.get(index), count);
            }
            if (!addMixes(colors, index + 1, left - count, next, mixes)) {
                return false;
            }
        }
        return true;
    }

    private List<EnumMap<ManaColor, Integer>> manaOptionsFor(ActivatedAbility ability, Permanent permanent,
                                                             GameData gameData, UUID playerId, boolean specialAction) {
        return manaOptionsFor(ability, permanent, gameData, playerId, specialAction, 0);
    }

    private List<EnumMap<ManaColor, Integer>> manaOptionsFor(ActivatedAbility ability, Permanent permanent,
                                                             GameData gameData, UUID playerId, boolean specialAction,
                                                             int xValue) {
        return manaOptionsFor(ability.getEffects(),
                permanent == null ? null : permanent.choicesFor(ability.getGainLink()),
                permanent, gameData, playerId, specialAction, xValue);
    }

    /**
     * The mutually exclusive mana outputs one activation of a mana ability with {@code effects} could yield, as one
     * color→amount map per outcome. Fixed producers have a single outcome; "add one mana of any
     * color" ({@link ManaProducingEffect#estimatedCountsAllColors()}) has five, one per color,
     * which is what lets it pay a colored pip of any color. Booking it as colorless instead would
     * cover generic costs but no colored pip at all, so a Birds of Paradise would never mark a
     * {@code {G}} spell castable. "Add X mana in any combination of" some colors has one per color too, the full amount
     * of it: together they cover every mix, since the total is capped to a single one's. Since the source still taps only once, the caller's over-count
     * bookkeeping collapses the five outcomes back to the single mana it really produces.
     */
    private List<EnumMap<ManaColor, Integer>> manaOptionsFor(List<CardEffect> effects, ScopedChoices choices,
                                                             Permanent permanent, GameData gameData, UUID playerId,
                                                             boolean specialAction, int xValue) {
        EnumMap<ManaColor, Integer> fixed = new EnumMap<>(ManaColor.class);
        int anyColorAmount = 0;
        List<EnumMap<ManaColor, Integer>> conditionalOptions = new ArrayList<>();
        for (CardEffect effect : effects) {
            if (effect instanceof AwardManaEffect manaEffect) {
                int amount = estimateManaAmount(manaEffect.amount(), permanent, gameData, xValue);
                if (amount > 0) {
                    fixed.merge(manaEffect.color(), amount, Integer::sum);
                }
            } else if (effect instanceof AwardAnyColorManaEffect anyColor
                    && anyColor.restriction() == ManaSpendRestriction.CHOSEN_COLORS) {
                int amount = estimateManaAmount(anyColor.amount(), permanent, gameData, xValue);
                if (amount > 0 && permanent != null) {
                    for (ManaColor color : ManaColor.COLORS) {
                        if (permanent.getChosenColors().contains(CardColor.valueOf(color.name()))) {
                            EnumMap<ManaColor, Integer> option = new EnumMap<>(ManaColor.class);
                            option.put(color, amount);
                            conditionalOptions.add(option);
                        }
                    }
                }
            } else if (effect instanceof AwardAnyColorManaEffect anyColor
                    && anyColor.restriction().readsObjectColors()) {
                // One of the colours its objects have now (the source's, a graveyard's cards'), none when they have
                // none (CR 106.5).
                int amount = estimateManaAmount(anyColor.amount(), permanent, gameData, xValue);
                if (amount > 0 && permanent != null && gameData != null) {
                    for (ManaColor color : AnyColorManaChoiceSupport.objectColors(
                            gameQueryService, gameData, playerId, anyColor, permanent)) {
                        EnumMap<ManaColor, Integer> option = new EnumMap<>(ManaColor.class);
                        option.put(color, amount);
                        conditionalOptions.add(option);
                    }
                }
            } else if (effect instanceof AwardAnyColorManaEffect anyColor
                    && anyColor.restriction() == ManaSpendRestriction.COMMANDER_COLOR_IDENTITY) {
                int amount = estimateManaAmount(anyColor.amount(), permanent, gameData, xValue);
                if (amount > 0) {
                    List<ManaColor> colors = ManaProductionSupport.commanderColorIdentity(gameData, playerId);
                    for (ManaColor color : colors) {
                        EnumMap<ManaColor, Integer> option = new EnumMap<>(ManaColor.class);
                        option.put(color, amount);
                        conditionalOptions.add(option);
                    }
                }
            } else if (specialAction && effect instanceof AwardRestrictedManaEffect restricted
                    && (restricted.restriction() instanceof ManaRestriction.Powerstone
                    || restricted.restriction() instanceof ManaRestriction.NonartifactSpellsProhibited
                    || restricted.restriction() instanceof ManaRestriction.SpellsProhibited)) {
                int amount = estimateManaAmount(restricted.amount(), permanent, gameData, xValue);
                if (amount > 0) fixed.merge(restricted.color(), amount, Integer::sum);
            } else if (effect instanceof ManaProducingEffect mana
                    && !mana.estimatedMutuallyExclusiveManaColors().isEmpty()) {
                DynamicAmount amountDefinition = mana.estimatedManaAmount();
                if (amountDefinition != null) {
                    int amount = estimateManaAmount(amountDefinition, permanent, gameData, xValue);
                    if (amount > 0) {
                        List<ManaColor> availableColors = mana.estimatedMutuallyExclusiveManaColors();
                        ManaAbilityEffectHandler handler = manaAbilityEffectHandlerRegistry == null
                                ? null
                                : manaAbilityEffectHandlerRegistry.getHandler(effect);
                        if (handler != null) {
                            List<ManaColor> currentColors = handler.availableManaColors(
                                    gameData, playerId, permanent, effect);
                            if (!currentColors.isEmpty()) {
                                availableColors = currentColors;
                            }
                        }
                        for (ManaColor color : availableColors) {
                            EnumMap<ManaColor, Integer> option = new EnumMap<>(ManaColor.class);
                            option.put(color, amount);
                            conditionalOptions.add(option);
                        }
                    }
                }
            } else if (effect instanceof ManaProducingEffect mana && mana.estimatedCountsAllColors()) {
                anyColorAmount += permanent == null || gameData == null
                        ? mana.estimatedWildcardMana()
                        : estimateManaAmount(mana.estimatedManaAmount(), permanent, gameData, xValue);
            } else if (effect instanceof AwardChosenColorManaEffect chosen
                    && chosen.restriction() == null && choices != null && choices.color() != null) {
                fixed.merge(ManaColor.valueOf(choices.color().name()), 1, Integer::sum);
            }
        }
        List<EnumMap<ManaColor, Integer>> baseOptions;
        if (conditionalOptions.isEmpty()) {
            baseOptions = List.of(fixed);
        } else {
            baseOptions = conditionalOptions.stream().map(option -> {
                EnumMap<ManaColor, Integer> merged = new EnumMap<>(fixed);
                option.forEach((color, amount) -> merged.merge(color, amount, Integer::sum));
                return merged;
            }).toList();
        }
        if (anyColorAmount == 0) {
            return withEffectiveColors(gameData, playerId, permanent, baseOptions);
        }
        List<EnumMap<ManaColor, Integer>> options = new ArrayList<>();
        for (EnumMap<ManaColor, Integer> baseOption : baseOptions) {
            for (ManaColor color : ManaColor.COLORS) {
                EnumMap<ManaColor, Integer> option = new EnumMap<>(baseOption);
                option.merge(color, anyColorAmount, Integer::sum);
                options.add(option);
            }
        }
        return withEffectiveColors(gameData, playerId, permanent, options);
    }

    /** {@code options} in the colors an effect changing the mana the player's sources add (False Dawn) makes them. */
    private static List<EnumMap<ManaColor, Integer>> withEffectiveColors(GameData gameData, UUID playerId,
                                                                         Permanent permanent,
                                                                         List<EnumMap<ManaColor, Integer>> options) {
        if (gameData == null || options.stream().allMatch(option -> option.keySet().stream().allMatch(color ->
                ManaProductionSupport.effectiveColor(gameData, playerId, permanent, color) == color))) {
            return options;
        }
        Set<EnumMap<ManaColor, Integer>> effective = new LinkedHashSet<>();
        for (EnumMap<ManaColor, Integer> option : options) {
            EnumMap<ManaColor, Integer> changed = new EnumMap<>(ManaColor.class);
            option.forEach((color, amount) -> changed.merge(
                    ManaProductionSupport.effectiveColor(gameData, playerId, permanent, color), amount, Integer::sum));
            effective.add(changed);
        }
        return List.copyOf(effective);
    }

    /**
     * Adds a "one mana of any color" producer to a virtual pool: every color is offered, and the
     * inflation of the total is recorded so the source still counts as the single mana one tap
     * yields. Mirrors {@link #manaOptionsFor} for {@code AiManaManager.addCardManaToPool}'s
     * hypothetical land evaluation, which has no per-ability bookkeeping.
     */
    public static void addAnyColorManaToVirtualPool(ManaPool virtual, int amount, boolean isCreature) {
        addAnyColorManaToVirtualPool(virtual, amount, isCreature, false);
    }

    public static void addAnyColorManaToVirtualPool(ManaPool virtual, int amount, boolean isCreature,
                                                    boolean basicLandSource) {
        if (amount <= 0) {
            return;
        }
        for (ManaColor color : ManaColor.COLORS) {
            virtual.add(color, amount, virtualProvenance(isCreature, basicLandSource));
        }
        if (virtual instanceof VirtualManaPool vmp) {
            int overcount = amount * (ManaColor.COLORS.size() - 1);
            vmp.addFlexibleOvercount(overcount);
            if (isCreature) {
                vmp.addCreatureManaOvercount(overcount);
            }
        }
    }

    /**
     * Adds {@code amount} mana of {@code color} {@code source} could produce, as the source makes it: snow mana from a
     * snow source, basic-land mana from a basic one, creature mana when {@code isCreature}.
     */
    private void addManaToVirtualPool(ManaPool virtual, GameData gameData, Permanent source,
                                      ManaColor color, int amount, boolean isCreature) {
        addManaToVirtualPool(virtual, gameData, source, color, amount, virtualProvenance(isCreature, false));
    }

    /**
     * As {@link #addManaToVirtualPool(ManaPool, GameData, Permanent, ManaColor, int, boolean)}, with the mana
     * recording {@code traits} as well.
     */
    private void addManaToVirtualPool(ManaPool virtual, GameData gameData, Permanent source,
                                      ManaColor color, int amount, ManaProvenance traits) {
        color = ManaProductionSupport.effectiveColor(gameData, null, source, color);
        virtual.add(color, amount, traits
                .withIf(source != null && gameQueryService.hasEffectiveSupertype(gameData, source, CardSupertype.SNOW),
                        ManaSourceTrait.SNOW)
                .withIf(source != null && gameQueryService.hasEffectiveSupertype(gameData, source, CardSupertype.BASIC),
                        ManaSourceTrait.BASIC_LAND));
    }

    /**
     * The mana the player could still produce right now that may be spent only on costs containing
     * {X} (Rosheen Meanderer). It is left out of {@link #buildVirtualManaPool} because it can't pay
     * ordinary costs; a pay-{X} ability that can use it adds it on top.
     */
    public int potentialXCostOnlyMana(GameData gameData, UUID playerId) {
        int total = 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return 0;
        }
        for (Permanent perm : battlefield) {
            if (perm.isTapped()) {
                continue;
            }
            List<ActivatedAbility> abilities = activatedAbilitiesFor(gameData, perm, perm.getCard());
            int best = 0;
            for (int i = 0; i < abilities.size(); i++) {
                ActivatedAbility ability = abilities.get(i);
                if (!canTapForManaNow(ability, i, perm, gameData, playerId)) {
                    continue;
                }
                for (CardEffect effect : ability.getEffects()) {
                    if (effect instanceof AwardRestrictedManaEffect restricted
                            && restricted.restriction() instanceof ManaRestriction.XCosts) {
                        best = Math.max(best, estimateManaAmount(restricted.amount(), perm, gameData));
                    }
                }
            }
            total += best;
        }
        return total;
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
     * Returns true if the card's activated mana abilities would trigger an interactive
     * color choice prompt (e.g. AwardAnyColorManaEffect on Birds of Paradise,
     * AwardManaOfColorsEffect with multiple colors, or AwardManaOfColorsLandsCouldProduceEffect on
     * Fellwar Stone).
     */
    public static boolean wouldManaAbilityTriggerChoice(Card card) {
        return wouldManaAbilityTriggerChoice(card.getActivatedAbilities(Zone.BATTLEFIELD));
    }

    private static boolean wouldManaAbilityTriggerChoice(List<ActivatedAbility> abilities) {
        for (ActivatedAbility ability : abilities) {
            if (!isFreeTapManaAbility(ability)) {
                continue;
            }
            for (CardEffect effect : ability.getEffects()) {
                if (manaEffectOpensChoice(effect)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Whether a free tap mana ability of {@code permanent} would ask how many counters to remove (the Mana Batteries,
     * the storage lands). With none of those counters on it there is nothing to choose, so nothing is asked.
     */
    private static boolean wouldAskHowManyCountersToRemove(List<ActivatedAbility> abilities, Permanent permanent) {
        return abilities.stream()
                .filter(PotentialManaService::isFreeTapManaAbility)
                .flatMap(ability -> ability.getEffects().stream())
                .anyMatch(effect -> effect instanceof RemoveCountersForManaEffect remove
                        && permanent.getCounterCount(remove.counterType()) > 0);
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
                ? estimateManaAmount(amount, permanent, gameData)
                : manaEffect.estimatedWildcardMana();
    }

    /**
     * The mana quantity a mana ability of {@code permanent} adding {@code amount} would produce now, evaluated as the
     * ability's resolution evaluates it. A flat {@link Fixed} amount and those read from the permanent alone —
     * counters ({@link CountersOnSource}) and power ({@link SourcePower}) — are answered without the evaluator, since
     * mana is estimated often. An X the cost chooses counts {@code xValue}, 0 when not given, and
     * {@code null} permanent/game data (hypothetical card evaluation) yields the fixed value or 0.
     */
    public int estimateManaAmount(DynamicAmount amount, Permanent permanent, GameData gameData) {
        return estimateManaAmount(amount, permanent, gameData, 0);
    }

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

    /** What mana a creature (when {@code isCreature}) or a basic land (when {@code basicLandSource}) adds records. */
    private static ManaProvenance virtualProvenance(boolean isCreature, boolean basicLandSource) {
        return ManaProvenance.NONE
                .withIf(basicLandSource, ManaSourceTrait.BASIC_LAND)
                .withIf(isCreature, ManaSourceTrait.CREATURE);
    }

    /**
     * Reality Twist virtual-pool contribution: single remapped color is exact; multiple options
     * are recorded like dual lands (all colors + flexible overcount).
     */
    private static void addTwistedManaToVirtualPool(ManaPool virtual, Set<ManaColor> twisted,
                                                    int amount, boolean isCreature) {
        addTwistedManaToVirtualPool(virtual, twisted, amount, isCreature, false);
    }

    private static void addTwistedManaToVirtualPool(ManaPool virtual, Set<ManaColor> twisted,
                                                    int amount, boolean isCreature,
                                                    boolean basicLandSource) {
        if (twisted.size() == 1) {
            ManaColor color = twisted.iterator().next();
            virtual.add(color, amount, virtualProvenance(isCreature, basicLandSource));
            return;
        }
        for (ManaColor color : twisted) {
            virtual.add(color, amount, virtualProvenance(isCreature, basicLandSource));
        }
        if (virtual instanceof VirtualManaPool vmp && twisted.size() > 1) {
            // Only the total is inflated. Each colour is offered by exactly one of the mutually
            // exclusive options, so its per-colour maximum equals its per-colour sum and the
            // per-colour over-count is zero — subtracting `amount` per colour instead drove
            // get(colour) to 0 for every option, leaving the land unable to pay any pip at all.
            vmp.addFlexibleOvercount(amount * (twisted.size() - 1));
            if (isCreature) {
                vmp.addCreatureManaOvercount(amount * (twisted.size() - 1));
            }
        }
    }

    private boolean isBasicLandSource(GameData gameData, Permanent permanent) {
        return permanent != null
                && gameQueryService.hasEffectiveSupertype(gameData, permanent, CardSupertype.BASIC);
    }

    /**
     * Adds the mana of {@code permanent}'s basic land types: each type is a tap ability of its own (CR 305.6), so a
     * land with several still makes the mana of only one of them.
     */
    private void addIntrinsicBasicLandManaToVirtualPool(VirtualManaPool virtual, GameData gameData, UUID playerId,
                                                         Permanent permanent, boolean isCreature) {
        List<EnumMap<ManaColor, Integer>> options = new ArrayList<>();
        for (ManaColor color : gameQueryService.intrinsicBasicLandManaColors(gameData, permanent)) {
            options.add(new EnumMap<>(Map.of(color, 1)));
        }
        addOneActivationToVirtualPool(virtual, gameData, permanent, isCreature,
                withEffectiveColors(gameData, playerId, permanent, options));
    }

}
