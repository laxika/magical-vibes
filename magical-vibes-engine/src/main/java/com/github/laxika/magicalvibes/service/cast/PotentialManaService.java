package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.FixedIfCondition;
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
import com.github.laxika.magicalvibes.model.effect.ManaProducingEffect;
import com.github.laxika.magicalvibes.model.effect.ManaSpendRestriction;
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
     * abilities that neither tap nor cost mana and can be activated now, such as a sacrifice-for-mana ability (Blood
     * Pet, Ashnod's Altar). A question bounded by this pool never leaves out mana the player could make. An ability
     * whose cost sacrifices other permanents counts once for each set of permanents the cost could take. The pool may
     * overcount (a creature fed to two such abilities, or sacrificed after its own mana was counted); the payment
     * itself is checked against the real pool.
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
        return gameQueryService.withQueryScope(gameData, () -> {
            VirtualManaPool virtual = buildVirtualManaPoolInScope(gameData, playerId, null, specialAction, null);
            for (Permanent permanent : List.copyOf(gameData.playerBattlefields.getOrDefault(playerId, List.of()))) {
                if (!gameQueryService.canActivateManaAbility(gameData, permanent)) {
                    continue;
                }
                boolean isCreature = gameQueryService.isCreature(gameData, permanent);
                List<ActivatedAbility> abilities = activatedAbilitiesFor(gameData, permanent, permanent.getCard());
                for (int abilityIndex = 0; abilityIndex < abilities.size(); abilityIndex++) {
                    ActivatedAbility ability = abilities.get(abilityIndex);
                    if (ability.isRequiresTap() || ability.getManaCost() != null
                            || !AbilityActivationService.isManaAbility(ability)
                            || !abilityActivationService.canActivateAbility(
                            gameData, playerId, permanent, abilityIndex, NO_MANA_AVAILABLE)) {
                        continue;
                    }
                    List<EnumMap<ManaColor, Integer>> options = manaOptionsFor(ability, permanent, gameData, playerId,
                            specialAction);
                    for (int activation = activationsPayable(gameData, playerId, permanent, ability);
                         activation > 0; activation--) {
                        addOneActivationToVirtualPool(virtual, gameData, permanent, isCreature, options);
                    }
                }
            }
            return virtual;
        });
    }

    /**
     * How many times in a row {@code ability}, legal to activate now, could be activated for its costs: once when it
     * sacrifices its source or pays any other cost, else once for each set of permanents its exact-count
     * {@link SacrificePermanentCost} could take.
     */
    private int activationsPayable(GameData gameData, UUID playerId, Permanent source, ActivatedAbility ability) {
        int activations = Integer.MAX_VALUE;
        for (CardEffect effect : ability.getEffects()) {
            if (effect instanceof SacrificePermanentCost cost && cost.exactCount()
                    && predicateEvaluationService != null) {
                FilterContext context = FilterContext.of(gameData).withSourcePermanentId(source.getId());
                long candidates = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                        .filter(permanent -> !cost.excludeSource() || !permanent.getId().equals(source.getId()))
                        .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                                permanent, cost.filter(), context))
                        .filter(permanent -> gameQueryService.canChooseToSacrificeForCosts(
                                gameData, permanent, cost.filter()))
                        .count();
                activations = Math.min(activations, (int) (candidates / cost.count()));
            }
        }
        return activations == Integer.MAX_VALUE ? 1 : Math.max(1, activations);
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
                addManaToVirtualPool(virtual, gameData, permanent, e.getKey(), e.getValue());
                if (isCreature) {
                    virtual.addCreatureMana(e.getKey(), e.getValue());
                }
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
                gameData, playerId, excludedPermanentId, specialAction, checks));
    }

    private VirtualManaPool buildVirtualManaPoolInScope(GameData gameData, UUID playerId, UUID excludedPermanentId,
                                                        boolean specialAction, SourceChecks checks) {
        VirtualManaPool virtual = new VirtualManaPool();

        ManaPool current = gameData.playerManaPools.get(playerId);
        if (current != null) {
            if (specialAction) virtual.addPowerstoneOnlyColorless(current.getPowerstoneOnlyColorless());
            for (ManaColor color : ManaColor.values()) {
                virtual.add(color, current.get(color));
                virtual.addSnowManaTag(color, current.getSnowMana(color));
                virtual.addBasicLandManaTag(color, current.getBasicLandMana(color));
                virtual.addCreatureMana(color, current.getCreatureMana(color));
                int spellProhibited = current.getSpellProhibitedMana(color);
                virtual.addAbilityOnlyMana(color, current.getAbilityOnlyMana(color) - spellProhibited);
                virtual.addSpellProhibitedMana(color, spellProhibited);
                if (specialAction) {
                    virtual.addNonartifactSpellProhibitedMana(color, current.getNonartifactSpellProhibitedMana(color));
                }
                virtual.addLandAbilityOnlyMana(color, current.getLandAbilityOnlyMana(color));
                virtual.addPowerUpAbilityOnlyMana(color, current.getPowerUpAbilityOnlyMana(color));
            }
        }

        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield != null) {
            for (Permanent perm : battlefield) {
                if (perm.isTapped() || perm.getId().equals(excludedPermanentId)) {
                    continue;
                }
                boolean isCreature = gameQueryService.isCreature(gameData, perm);
                if (gameQueryService.isSummoningSickForTapCost(gameData, perm, playerId)) {
                    continue;
                }
                if (!canActivateManaAbility(gameData, perm, checks)) {
                    continue;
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
                    addManaToVirtualPool(virtual, gameData, perm, overriddenColor, 1);
                    if (isCreature) {
                        virtual.addCreatureMana(overriddenColor, 1);
                    }
                } else if (!gameQueryService.intrinsicBasicLandManaColors(gameData, perm).isEmpty()) {
                    addIntrinsicBasicLandManaToVirtualPool(virtual, gameData, perm, isCreature);
                } else {
                    // Check activated mana abilities (dual lands, pain lands, utility lands)
                    addActivatedManaAbilitiesToVirtualPool(perm.getCard(), virtual, isCreature, perm, gameData, playerId,
                            specialAction, checks);
                }
            }
        }

        return virtual;
    }

    /**
     * Builds a virtual mana pool from non-creature mana sources only (lands, artifacts, etc.).
     * Used to estimate mana available after an alpha strike where all creatures will be
     * tapped from attacking. Includes mana already in the pool plus untapped non-creature
     * permanents with mana abilities.
     */
    public VirtualManaPool buildLandOnlyVirtualManaPool(GameData gameData, UUID playerId) {
        return gameQueryService.withQueryScope(gameData, () -> buildLandOnlyVirtualManaPoolInScope(gameData, playerId));
    }

    private VirtualManaPool buildLandOnlyVirtualManaPoolInScope(GameData gameData, UUID playerId) {
        VirtualManaPool virtual = new VirtualManaPool();

        ManaPool current = gameData.playerManaPools.get(playerId);
        if (current != null) {
            for (ManaColor color : ManaColor.values()) {
                virtual.add(color, current.get(color));
                virtual.addSnowManaTag(color, current.getSnowMana(color));
                virtual.addBasicLandManaTag(color, current.getBasicLandMana(color));
            }
        }

        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield != null) {
            for (Permanent perm : battlefield) {
                if (perm.isTapped()) {
                    continue;
                }
                boolean isCreature = gameQueryService.isCreature(gameData, perm);
                // Skip creatures — they will be tapped from attacking
                if (isCreature) {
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
                    addManaToVirtualPool(virtual, gameData, perm, overriddenColor, 1);
                } else if (!gameQueryService.intrinsicBasicLandManaColors(gameData, perm).isEmpty()) {
                    addIntrinsicBasicLandManaToVirtualPool(virtual, gameData, perm, false);
                } else {
                    addActivatedManaAbilitiesToVirtualPool(perm.getCard(), virtual, false, perm, gameData, playerId);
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

        return wouldManaAbilityTriggerChoice(activatedAbilitiesFor(gameData, permanent, permanent.getCard()));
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
            addManaToVirtualPool(virtual, gameData, land, color, preview.amount());
            if (isCreature) {
                virtual.addCreatureMana(color, preview.amount());
            }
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
            for (ManaColor color : ManaColor.values()) {
                virtual.add(color, current.get(color));
                virtual.addSnowManaTag(color, current.getSnowMana(color));
                virtual.addBasicLandManaTag(color, current.getBasicLandMana(color));
                virtual.addCreatureMana(color, current.getCreatureMana(color));
            }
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
                    addManaToVirtualPool(virtual, gameData, perm, overriddenColor, 1);
                    if (isCreature) {
                        virtual.addCreatureMana(overriddenColor, 1);
                    }
                } else if (overriddenColors.size() > 1) {
                    // Multi-type land override prompts for a color — skip in the safe pool.
                } else if (!gameQueryService.intrinsicBasicLandManaColors(gameData, perm).isEmpty()) {
                    addIntrinsicBasicLandManaToVirtualPool(virtual, gameData, perm, isCreature);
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
        addActivatedManaAbilitiesToVirtualPool(card, virtual, isCreature, permanent, gameData, playerId, false, null);
    }

    private void addActivatedManaAbilitiesToVirtualPool(Card card, ManaPool virtual, boolean isCreature, Permanent permanent,
                                                        GameData gameData, UUID playerId, boolean specialAction,
                                                        SourceChecks checks) {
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

            for (EnumMap<ManaColor, Integer> abilityByColor : manaOptionsFor(ability, permanent, gameData, playerId, specialAction)) {
                int abilityTotal = 0;
                for (Map.Entry<ManaColor, Integer> e : abilityByColor.entrySet()) {
                    ManaColor color = e.getKey();
                    int amount = e.getValue();
                    addManaToVirtualPool(virtual, gameData, permanent, color, amount);
                    if (isCreature) {
                        virtual.addCreatureMana(color, amount);
                    }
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

    /**
     * The mutually exclusive mana outputs one activation of {@code ability} could yield, as one
     * color→amount map per outcome. Fixed producers have a single outcome; "add one mana of any
     * color" ({@link ManaProducingEffect#estimatedCountsAllColors()}) has five, one per color,
     * which is what lets it pay a colored pip of any color. Booking it as colorless instead would
     * cover generic costs but no colored pip at all, so a Birds of Paradise would never mark a
     * {@code {G}} spell castable. Since the source still taps only once, the caller's over-count
     * bookkeeping collapses the five outcomes back to the single mana it really produces.
     */
    private List<EnumMap<ManaColor, Integer>> manaOptionsFor(ActivatedAbility ability, Permanent permanent,
                                                             GameData gameData, UUID playerId, boolean specialAction) {
        EnumMap<ManaColor, Integer> fixed = new EnumMap<>(ManaColor.class);
        int anyColorAmount = 0;
        List<EnumMap<ManaColor, Integer>> conditionalOptions = new ArrayList<>();
        for (CardEffect effect : ability.getEffects()) {
            if (effect instanceof AwardManaEffect manaEffect) {
                int amount = estimateManaAmount(manaEffect.amount(), permanent, gameData);
                if (amount > 0) {
                    fixed.merge(ManaProductionSupport.effectiveColor(gameData, null, permanent,
                            manaEffect.color()), amount, Integer::sum);
                }
            } else if (effect instanceof AwardAnyColorManaEffect anyColor
                    && anyColor.restriction() == ManaSpendRestriction.CHOSEN_COLORS) {
                int amount = estimateManaAmount(anyColor.amount(), permanent, gameData);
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
                int amount = estimateManaAmount(anyColor.amount(), permanent, gameData);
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
                int amount = estimateManaAmount(anyColor.amount(), permanent, gameData);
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
                int amount = estimateManaAmount(restricted.amount(), permanent, gameData);
                if (amount > 0) fixed.merge(restricted.color(), amount, Integer::sum);
            } else if (effect instanceof ManaProducingEffect mana
                    && !mana.estimatedMutuallyExclusiveManaColors().isEmpty()) {
                DynamicAmount amountDefinition = mana.estimatedManaAmount();
                if (amountDefinition != null) {
                    int amount = estimateManaAmount(amountDefinition, permanent, gameData);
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
                anyColorAmount += Math.max(1, mana.estimatedWildcardMana());
            } else if (effect instanceof AwardChosenColorManaEffect chosen
                    && chosen.restriction() == null
                    && permanent != null && permanent.getChosenColor() != null) {
                fixed.merge(ManaColor.valueOf(permanent.getChosenColor().name()), 1, Integer::sum);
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
            return baseOptions;
        }
        List<EnumMap<ManaColor, Integer>> options = new ArrayList<>();
        for (EnumMap<ManaColor, Integer> baseOption : baseOptions) {
            for (ManaColor color : ManaColor.COLORS) {
                EnumMap<ManaColor, Integer> option = new EnumMap<>(baseOption);
                option.merge(color, anyColorAmount, Integer::sum);
                options.add(option);
            }
        }
        return options;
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
            virtual.add(color, amount);
            if (basicLandSource) {
                virtual.addBasicLandManaTag(color, amount);
            }
            if (isCreature) {
                virtual.addCreatureMana(color, amount);
            }
        }
        if (virtual instanceof VirtualManaPool vmp) {
            int overcount = amount * (ManaColor.COLORS.size() - 1);
            vmp.addFlexibleOvercount(overcount);
            if (isCreature) {
                vmp.addCreatureManaOvercount(overcount);
            }
        }
    }

    private void addManaToVirtualPool(ManaPool virtual, GameData gameData, Permanent source,
                                      ManaColor color, int amount) {
        color = ManaProductionSupport.effectiveColor(gameData, null, source, color);
        if (source != null && gameQueryService.hasEffectiveSupertype(gameData, source, CardSupertype.SNOW)) {
            virtual.addSnowMana(color, amount);
        } else {
            virtual.add(color, amount);
        }
        if (source != null && gameQueryService.hasEffectiveSupertype(gameData, source, CardSupertype.BASIC)) {
            virtual.addBasicLandManaTag(color, amount);
        }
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
     * {@code AbilityActivationService.validateActivationLegality}, the same check the engine runs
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

    private boolean canTapForManaNow(ActivatedAbility ability, int abilityIndex, Permanent permanent,
                                     GameData gameData, UUID playerId, SourceChecks checks) {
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
     * Returns true if an activated ability is a free tap-based mana ability:
     * requires tap, has no mana cost, and produces mana.
     */
    /**
     * Whether the card has a "{T}: Add …" ability that costs no mana: a land's (printed or from its basic land types,
     * CR 305.6), a mana creature's or a mana rock's.
     */
    public static boolean hasFreeTapManaAbility(Card card) {
        return ManaAbilities.withIntrinsic(card).stream().anyMatch(PotentialManaService::isFreeTapManaAbility);
    }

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
     * Estimates the integer mana quantity an {@link AwardManaEffect} would produce for a
     * virtual mana pool. A flat {@link Fixed} amount is exact; source-relative amounts that can
     * be resolved from the permanent alone — charge counters ({@link CountersOnSource}) and source power
     * ({@link SourcePower}) — are computed directly. Conditional fixed amounts use the shared
     * amount evaluator against the live board. Other dynamic amounts (e.g. per-permanent
     * counts) aren't estimated here (they contribute 0); {@code null} permanent/game data
     * (hypothetical card evaluation) yields the fixed value or 0.
     */
    public int estimateManaAmount(DynamicAmount amount, Permanent permanent, GameData gameData) {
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
        if (amount instanceof FixedIfCondition) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
            return amountEvaluationService.evaluate(gameData, amount,
                    AmountContext.forStaticEffect(permanent, controllerId));
        }
        return 0;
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
            virtual.add(color, amount);
            if (basicLandSource) {
                virtual.addBasicLandManaTag(color, amount);
            }
            if (isCreature) {
                virtual.addCreatureMana(color, amount);
            }
            return;
        }
        for (ManaColor color : twisted) {
            virtual.add(color, amount);
            if (basicLandSource) {
                virtual.addBasicLandManaTag(color, amount);
            }
            if (isCreature) {
                virtual.addCreatureMana(color, amount);
            }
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

    private void addIntrinsicBasicLandManaToVirtualPool(VirtualManaPool virtual, GameData gameData,
                                                         Permanent permanent, boolean isCreature) {
        for (ManaColor color : gameQueryService.intrinsicBasicLandManaColors(gameData, permanent)) {
            addManaToVirtualPool(virtual, gameData, permanent, color, 1);
            if (isCreature) {
                virtual.addCreatureMana(color, 1);
            }
        }
    }

}
