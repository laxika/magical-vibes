package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;

import com.github.laxika.magicalvibes.model.*;
import com.github.laxika.magicalvibes.model.effect.*;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastCandidate;
import com.github.laxika.magicalvibes.service.cast.CastLegality;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.service.cast.LandPlayLegality;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.effect.HandCastCardCharacteristicsService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.service.ability.ActivationLegality;
import com.github.laxika.magicalvibes.service.ability.ActivationSources;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.*;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;
import com.github.laxika.magicalvibes.service.spell.SplitCards;

/**
 * Pure rules query for actions a player can legally take from the current authoritative state.
 *
 * <p>This service constructs no networking views and performs no mutation. It is shared by
 * engine action validation, AI planning, and the human player-view projector.
 */
@Service
public class GameActionAvailabilityService {

    private final GameQueryService gameQueryService;
    private final CastingCostService castingCostService;
    private final CastingPermissionService castingPermissionService;
    private final PotentialManaService potentialManaService;
    private final AdditionalSpellCostService additionalSpellCostService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ManaSpendRules manaSpendRules;
    private final CastLegality castLegality;
    private final LandPlayLegality landPlayLegality;

    /**
     * Who may activate a permanent's ability and the prohibitions on it, as an activation asks them. Injected
     * {@code @Lazy} for the construction cycle {@link PotentialManaService} breaks: the activation reaches back here.
     */
    @Autowired
    @Lazy
    private ActivationLegality activationLegality;

    /** A permanent as the object its abilities are activated from. */
    @Autowired
    @Lazy
    private ActivationSources activationSources;

    @Autowired
    public GameActionAvailabilityService(GameQueryService gameQueryService,
                                         CastingCostService castingCostService,
                                         CastingPermissionService castingPermissionService,
                                         PotentialManaService potentialManaService,
                                         AdditionalSpellCostService additionalSpellCostService,
                                         PredicateEvaluationService predicateEvaluationService,
                                         ManaSpendRules manaSpendRules,
                                         CastLegality castLegality,
                                         LandPlayLegality landPlayLegality) {
        this.gameQueryService = gameQueryService;
        this.castingCostService = castingCostService;
        this.castingPermissionService = castingPermissionService;
        this.potentialManaService = potentialManaService;
        this.additionalSpellCostService = additionalSpellCostService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.manaSpendRules = manaSpendRules;
        this.castLegality = castLegality;
        this.landPlayLegality = landPlayLegality;
    }

    /**
     * Compatibility constructor for focused service tests that predate additional-cost queries: the additional costs
     * are judged through {@code costHandlerRegistry}.
     */
    public GameActionAvailabilityService(GameQueryService gameQueryService,
                                         ValidTargetService validTargetService,
                                         CastingCostService castingCostService,
                                         CastingPermissionService castingPermissionService,
                                         PotentialManaService potentialManaService,
                                         PredicateEvaluationService predicateEvaluationService,
                                         CostHandlerRegistry costHandlerRegistry) {
        this(gameQueryService, castingCostService, castingPermissionService,
                potentialManaService, new AdditionalSpellCostService(gameQueryService, predicateEvaluationService,
                        costHandlerRegistry),
                predicateEvaluationService,
                new ManaSpendRules(gameQueryService, predicateEvaluationService, castingPermissionService),
                compatibilityCastLegality(gameQueryService, validTargetService, castingCostService,
                        castingPermissionService, predicateEvaluationService, costHandlerRegistry),
                compatibilityLandPlayLegality(gameQueryService, castingPermissionService, predicateEvaluationService));
    }

    private static LandPlayLegality compatibilityLandPlayLegality(GameQueryService gameQueryService,
                                                                  CastingPermissionService castingPermissionService,
                                                                  PredicateEvaluationService predicateEvaluationService) {
        return new LandPlayLegality(castingPermissionService, gameQueryService,
                new ManaSpendRules(gameQueryService, predicateEvaluationService, castingPermissionService));
    }

    private static CastLegality compatibilityCastLegality(GameQueryService gameQueryService,
                                                          ValidTargetService validTargetService,
                                                          CastingCostService castingCostService,
                                                          CastingPermissionService castingPermissionService,
                                                          PredicateEvaluationService predicateEvaluationService,
                                                          CostHandlerRegistry costHandlerRegistry) {
        return new CastLegality(castingPermissionService, gameQueryService, validTargetService, castingCostService,
                new AdditionalSpellCostService(gameQueryService, predicateEvaluationService, costHandlerRegistry),
                predicateEvaluationService,
                new ManaSpendRules(gameQueryService, predicateEvaluationService, castingPermissionService),
                compatibilityLandPlayLegality(gameQueryService, castingPermissionService, predicateEvaluationService));
    }

    /** The additional spell cost rules the availability checks use. */
    public AdditionalSpellCostService additionalSpellCostService() {
        return additionalSpellCostService;
    }

    /**
     * The potential-mana model this service answers playability with. Exposed so AI planning shares
     * the one instance rather than building a second: a planner that disagrees with this service
     * about what can be tapped disagrees with the server about what can be cast.
     */
    public PotentialManaService potentialManaService() {
        return potentialManaService;
    }

    /** Whether a land may be played now, which the views of lands in other zones ask as this service does. */
    public LandPlayLegality landPlayLegality() {
        return landPlayLegality;
    }

    /** Whether a card may be cast or a land played now, which this service's hand and command zone queries ask. */
    public CastLegality castLegality() {
        return castLegality;
    }

    /** The rules this service judges what mana a payment may spend by, shared with AI planning like the mana model. */
    public ManaSpendRules manaSpendRules() {
        return manaSpendRules;
    }

    public List<Integer> getPlayableCardIndices(GameData gameData, UUID playerId) {
        return getPlayableCardIndices(gameData, playerId, 0);
    }

    /**
     * Indices of the cards {@code playerId} could cast or play right now with their current mana pool from the hand
     * (or command zone) they cast from now ({@link #currentHandSide}), counting {@code extraConvokeMana} creatures or
     * artifacts the cast taps for convoke or improvise when positive: {@link CastLegality#legalCasts}.
     */
    public List<Integer> getPlayableCardIndices(GameData gameData, UUID playerId, int extraConvokeMana) {
        HandSide side = currentHandSide(gameData, playerId);
        return indicesOf(castLegality.legalCasts(gameData, playerId, side.zone(), side.ownerId(),
                gameData.playerManaPools.get(playerId), extraConvokeMana));
    }

    /**
     * Indices of {@code handOwnerId}'s hand that {@code playerId} could play right now with their current mana pool,
     * while Sen Triplets lets them play lands and cast spells from that hand. Empty when they have no such
     * permission.
     */
    public List<Integer> getPlayableIndicesFromHandOf(GameData gameData, UUID playerId, UUID handOwnerId) {
        if (!gameData.canPlayFromHandOf(playerId, handOwnerId)) {
            return List.of();
        }
        return indicesOf(castLegality.legalCasts(gameData, playerId, Zone.HAND, handOwnerId,
                gameData.playerManaPools.get(playerId), 0));
    }

    /**
     * Like {@link #getPlayableIndicesFromHandOf}, also counting the mana the player could add by tapping their
     * untapped mana sources.
     */
    public List<Integer> getPotentialPlayableIndicesFromHandOf(GameData gameData, UUID playerId, UUID handOwnerId) {
        if (!gameData.canPlayFromHandOf(playerId, handOwnerId)) {
            return List.of();
        }
        return gameQueryService.withQueryScope(gameData, () -> potentialIndices(gameData, playerId,
                new HandSide(Zone.HAND, handOwnerId), getPlayableIndicesFromHandOf(gameData, playerId, handOwnerId)));
    }

    /**
     * A hand or the command zone a player casts from: their own hand, another player's hand while Sen Triplets lets
     * them play from it, or their command zone.
     */
    private record HandSide(Zone zone, UUID ownerId) {
    }

    /**
     * The hand or command zone {@code playerId} casts from now: their command zone while they cast a commander from
     * it, the hand Sen Triplets lets them play from while they play from it, otherwise their own hand. A cast in
     * progress names it ({@link GameData#commandCastPlayerId}, {@link GameData#foreignHandPlayPlayerId}); this only
     * reads them.
     */
    private static HandSide currentHandSide(GameData gameData, UUID playerId) {
        if (playerId.equals(gameData.commandCastPlayerId)) {
            return new HandSide(Zone.COMMAND, playerId);
        }
        if (gameData.isForeignHandPlay(playerId)) {
            return new HandSide(Zone.HAND, gameData.foreignHandOwnerId);
        }
        return new HandSide(Zone.HAND, playerId);
    }

    /** {@code card} as {@code playerId} would cast it from the hand or command zone they cast from now. */
    private static CastCandidate currentCandidate(GameData gameData, UUID playerId, Card card) {
        HandSide side = currentHandSide(gameData, playerId);
        return new CastCandidate(playerId, card, side.zone(), side.ownerId());
    }

    /** The distinct zone indices of {@code options}, in order. */
    private static List<Integer> indicesOf(List<CastOption> options) {
        List<Integer> indices = new ArrayList<>();
        for (CastOption option : options) {
            if (!indices.contains(option.index())) {
                indices.add(option.index());
            }
        }
        indices.sort(Integer::compareTo);
        return indices;
    }

    public List<Integer> getPlayableForetellIndices(GameData gameData, UUID playerId) {
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()
                || !playerId.equals(gameQueryService.getPriorityPlayerId(gameData))
                || (!playerId.equals(gameData.activePlayerId)
                && !castingCostService.canForetellDuringAnyTurn(gameData, playerId))) {
            return List.of();
        }
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        ManaPool pool = gameData.playerManaPools.get(playerId);
        if (pool == null) return List.of();
        ManaCost actionCost = castingCostService.getForetellActionCost(gameData, playerId);
        List<Integer> playable = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            if (castingCostService.canForetellCard(gameData, playerId, hand.get(i))
                    && canPayForetellAction(gameData, playerId, pool, actionCost)) {
                playable.add(i);
            }
        }
        return playable;
    }

    /**
     * Whether {@code pool} can pay {@code cost} to foretell a card, a special action (CR 116.2h) that may spend the
     * restricted mana foretelling meets.
     */
    private boolean canPayForetellAction(GameData gameData, UUID playerId, ManaPool pool, ManaCost cost) {
        return cost.canPayForSpecialAction(pool,
                manaSpendRules.contextFor(gameData, playerId, pool, ManaPaidFor.foretell()));
    }

    /**
     * Hand indices castable right now if the player also taps their untapped mana sources
     * (MTGO-style click-to-cast). Checked against the potential pool from
     * {@link PotentialManaService#buildVirtualManaPool}, then unioned with the strictly
     * affordable indices (restricted-bucket mana such as artifact-only colorless isn't
     * carried into the virtual pool, so the strict list isn't always a subset).
     */
    public List<Integer> getPotentialPlayableCardIndices(GameData gameData, UUID playerId, List<Integer> strictIndices) {
        return gameQueryService.withQueryScope(gameData,
                () -> getPotentialPlayableCardIndicesWithinQueryScope(
                        gameData, playerId, strictIndices));
    }

    private List<Integer> getPotentialPlayableCardIndicesWithinQueryScope(
            GameData gameData, UUID playerId, List<Integer> strictIndices) {
        return potentialIndices(gameData, playerId, currentHandSide(gameData, playerId), strictIndices);
    }

    /**
     * The indices of {@code side}'s cards {@code playerId} could cast or play with the mana their untapped sources
     * could add, unioned with {@code strictIndices}. Skips building that mana for a player who can't act now.
     */
    private List<Integer> potentialIndices(GameData gameData, UUID playerId, HandSide side,
                                           List<Integer> strictIndices) {
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()
                || !playerId.equals(gameQueryService.getPriorityPlayerId(gameData))) {
            return new ArrayList<>(strictIndices);
        }
        List<Integer> potential = indicesOf(castLegality.legalCasts(gameData, playerId, side.zone(), side.ownerId(),
                potentialManaService.buildVirtualManaPool(gameData, playerId), 0));
        for (Integer i : strictIndices) {
            if (!potential.contains(i)) {
                potential.add(i);
            }
        }
        potential.sort(Integer::compareTo);
        return potential;
    }

    /** Total mana the player could have available after tapping every untapped mana source. */
    public int getPotentialManaTotal(GameData gameData, UUID playerId) {
        int potential = potentialManaService.buildVirtualManaPool(gameData, playerId).getTotal();
        ManaPool current = gameData.playerManaPools.get(playerId);
        return potential + (current == null ? 0 : current.getRestrictedManaTotal(restriction ->
                restriction instanceof ManaRestriction.Spells
                        || restriction instanceof ManaRestriction.Abilities
                        || restriction instanceof ManaRestriction.SpellsProhibited
                        || restriction instanceof ManaRestriction.LandAbilities));
    }

    /**
     * Ability indices per battlefield permanent whose mana cost the player could cover after
     * tapping every untapped mana source — the activated-ability counterpart of
     * {@link #getPotentialPlayableCardIndices} for the MTGO-style payment flow. Only mana
     * affordability and the source's own counter gate are checked (the client already gates tap
     * state, summoning sickness and loyalty); abilities without a mana cost are omitted, and X is
     * priced at 0 like the card list does. For a {T}-cost ability the source's own mana production
     * is excluded, since it can't be tapped both for mana and for the ability's tap cost. The full
     * pool and those without a source share one {@link PotentialManaService.SourceChecks}: nothing
     * changes between the builds, so each source is judged once rather than once per pool. Other
     * players' permanents are listed with only the abilities the player may activate on them
     * ("any player may activate this ability"), keyed by permanent ID like the player's own.
     */
    public Map<UUID, List<Integer>> getPotentialPayableAbilityIndices(GameData gameData, UUID playerId) {
        // Same gating as getPotentialPlayableCardIndices — skip the virtual-pool build for the
        // player who could not act anyway.
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()
                || !playerId.equals(gameQueryService.getPriorityPlayerId(gameData))) {
            return Map.of();
        }
        List<Permanent> candidates = new ArrayList<>();
        for (Map.Entry<UUID, List<Permanent>> entry : gameData.playerBattlefields.entrySet()) {
            boolean own = entry.getKey().equals(playerId);
            for (Permanent perm : entry.getValue()) {
                if (own || perm.getCard().getActivatedAbilities(Zone.BATTLEFIELD).stream()
                        .anyMatch(ActivatedAbility::isActivatableByAnyPlayer)) {
                    candidates.add(perm);
                }
            }
        }
        if (candidates.isEmpty()) {
            return Map.of();
        }
        PotentialManaService.SourceChecks sourceChecks = new PotentialManaService.SourceChecks();
        VirtualManaPool fullPool = potentialManaService.buildVirtualManaPool(gameData, playerId, null, sourceChecks);
        Map<UUID, List<Integer>> result = new HashMap<>();
        List<Permanent> ownBattlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        for (Permanent perm : candidates) {
            if (perm.isFaceDown()) {
                continue;
            }
            boolean own = ownBattlefield.contains(perm);
            List<ActivatedAbility> abilities = perm.getCard().getActivatedAbilities(Zone.BATTLEFIELD);
            ActivationSources.ResolvedSource source = null;
            List<Integer> payable = new ArrayList<>();
            VirtualManaPool poolWithoutSource = null;
            VirtualManaPool specialActionPool = null;
            ManaSpendContext specialActionContext = null;
            for (int i = 0; i < abilities.size(); i++) {
                ActivatedAbility ability = abilities.get(i);
                if (!own && !ability.isActivatableByAnyPlayer()) {
                    continue;
                }
                String abilityManaCost = effectiveAbilityManaCost(gameData, perm, ability);
                if (abilityManaCost == null
                        || !PotentialManaService.meetsRequiredSourceCounters(ability, perm)) {
                    continue;
                }
                if (source == null) {
                    source = activationSources.ofPermanent(gameData, perm);
                }
                // Who may activate it and the prohibitions on it, as an activation asks them (CR 602.2, 602.5).
                if (activationLegality.refusal(gameData, playerId, source, ability) != null) {
                    continue;
                }
                if (castingCostService.paysZeroRatherThanAbilityCost(gameData, playerId, ability)) {
                    payable.add(i);
                    continue;
                }
                if (ability.isSpecialAction()) {
                    if (specialActionPool == null) {
                        specialActionPool = potentialManaService.buildVirtualManaPoolForSpecialAction(gameData, playerId);
                        specialActionContext = manaSpendRules.contextFor(gameData, playerId, specialActionPool,
                                new ManaPaidFor.SpecialAction());
                    }
                    ManaCost specialActionCost = new ManaCost(abilityManaCost);
                    if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
                        specialActionCost = specialActionCost.withBlackManaAsPhyrexian();
                    }
                    if (specialActionCost.canPayForSpecialAction(specialActionPool, specialActionContext)) {
                        payable.add(i);
                    }
                    continue;
                }
                ManaPool pool = fullPool;
                if (ability.isRequiresTap()) {
                    if (poolWithoutSource == null) {
                        poolWithoutSource = potentialManaService.buildVirtualManaPool(gameData, playerId, perm.getId(),
                                sourceChecks);
                    }
                    pool = poolWithoutSource;
                }
                ManaSpendContext context = manaSpendRules.contextFor(gameData, playerId, pool,
                        ManaPaidFor.ability(perm, ability));
                ManaCost manaCost = new ManaCost(abilityManaCost);
                if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
                    manaCost = manaCost.withBlackManaAsPhyrexian();
                }
                if (manaCost.canPay(pool, context, 0)) {
                    payable.add(i);
                }
            }
            if (!payable.isEmpty()) {
                result.put(perm.getId(), payable);
            }
        }
        return result;
    }

    /**
     * For each battlefield permanent, the indices of the abilities the client offers {@code playerId} that they may
     * not activate because of who may activate them; see {@link ActivationLegality#getBarredAbilityIndices}.
     */
    public Map<UUID, List<Integer>> getBarredAbilityIndices(GameData gameData, UUID playerId) {
        return activationLegality.getBarredAbilityIndices(gameData, playerId);
    }

    private String effectiveAbilityManaCost(GameData gameData, Permanent source, ActivatedAbility ability) {
        if (!ability.isManaCostOfEnchantedPermanent()) {
            return ability.getManaCost();
        }
        if (!source.isAttached()) {
            return null;
        }
        Permanent enchanted = gameQueryService.findPermanentById(gameData, source.getAttachedTo());
        if (enchanted == null) {
            return null;
        }
        Card enchantedCard = enchanted.getCard();
        Card enchantedOriginal = enchanted.getOriginalCard();
        ManaCost enchantedCost = gameData.manaCostOf(enchantedCard,
                enchantedOriginal != null ? enchantedOriginal.getId() : enchantedCard.getId());
        return enchantedCost == null ? null : enchantedCost.toManaCostString();
    }

    /**
     * The commanders {@code playerId} could cast from their command zone right now with their current mana pool
     * ({@link CastLegality#legalCasts}).
     */
    public List<Card> getPlayableCommanders(GameData gameData, UUID playerId) {
        List<Card> commandZone = gameData.playerCommandZones.getOrDefault(playerId, List.of());
        List<Card> playable = new ArrayList<>();
        for (int index : indicesOf(castLegality.legalCasts(gameData, playerId, Zone.COMMAND, playerId,
                gameData.playerManaPools.get(playerId), 0))) {
            playable.add(commandZone.get(index));
        }
        return playable;
    }

    /**
     * One pending "unless [that player] pays [cost] before that step" obligation of a delayed
     * triggered ability that a player may pay off as a special action (CR 116.2c), stopping the
     * ability from triggering.
     *
     * @param obligation the delayed triggered ability the payment removes
     * @param affectedId the player or planeswalker the delayed ability would affect
     */
    public record DelayedTriggerPayment(TemporaryGlobalTriggeredAbility obligation, Card sourceCard, UUID affectedId,
                                        String manaCost) {
    }

    /**
     * Every outstanding delayed-trigger payment {@code playerId} is the one allowed to make, whatever
     * the timing or the mana available: Quenchable Fire's (the damaged player, or the current
     * controller of the damaged planeswalker), Sabertooth Cobra's (the poisoned player) and Nafs Asp's
     * or Glass Asp's (the damaged player, before their next draw step). An obligation stays payable
     * until its step begins and it triggers, which is "before that step". Identical obligations (one
     * source damaging the same player twice) are each listed, and a payment removes only one.
     */
    public List<DelayedTriggerPayment> getDelayedTriggerPaymentsOwedBy(GameData gameData, UUID playerId) {
        List<DelayedTriggerPayment> payments = new ArrayList<>();
        for (TemporaryGlobalTriggeredAbility delayed : List.copyOf(gameData.temporaryGlobalTriggeredAbilities)) {
            if (delayed.payToPrevent() == null) {
                continue;
            }
            UUID affectedId = delayed.watchedPlayerId() != null ? delayed.watchedPlayerId()
                    : delayed.watchedPermanentId();
            UUID payerId = delayed.watchedPlayerId() != null ? delayed.watchedPlayerId()
                    : gameQueryService.findPermanentController(gameData, delayed.watchedPermanentId());
            if (playerId.equals(payerId)) {
                payments.add(new DelayedTriggerPayment(delayed, delayed.sourceCard(), affectedId,
                        delayed.payToPrevent()));
            }
        }
        return payments;
    }

    /**
     * The delayed-trigger payments {@code playerId} can make right now: the game is running, no input
     * is awaited, the player holds priority (CR 116.2c) and the cost is payable from the mana pool
     * or from mana the player could still produce.
     */
    public List<DelayedTriggerPayment> getAvailableDelayedTriggerPayments(GameData gameData, UUID playerId) {
        if (gameData.status != com.github.laxika.magicalvibes.model.GameStatus.RUNNING
                || gameData.interaction.isAwaitingInput()
                || !playerId.equals(gameQueryService.getPriorityPlayerId(gameData))) {
            return List.of();
        }
        List<DelayedTriggerPayment> owed = getDelayedTriggerPaymentsOwedBy(gameData, playerId);
        if (owed.isEmpty()) return List.of();
        ManaPaidFor paidFor = new ManaPaidFor.SpecialAction();
        ManaPool pool = gameData.playerManaPools.get(playerId);
        ManaSpendContext poolContext = pool == null ? null
                : manaSpendRules.contextFor(gameData, playerId, pool, paidFor);
        ManaPool potential = potentialManaService.buildVirtualManaPoolForSpecialAction(gameData, playerId);
        ManaSpendContext potentialContext = manaSpendRules.contextFor(gameData, playerId, potential, paidFor);
        return owed.stream()
                .filter(payment -> {
                    ManaCost cost = new ManaCost(payment.manaCost());
                    return (pool != null && cost.canPayForSpecialAction(pool, poolContext))
                            || cost.canPayForSpecialAction(potential, potentialContext);
                })
                .toList();
    }

    /**
     * Pure single-card playability query: could {@code playerId} legally cast or play {@code card} right now from the
     * hand (or command zone) they cast from now if their mana pool were {@code pool} and the cast cost
     * {@code additionalGenericCost} more generic mana (a targeting tax; 0 when unknown)? It agrees with
     * {@link #getPlayableCardIndices} membership ({@link CastLegality#cardAvailable}) but doesn't ask whose turn it is
     * or who holds priority, so callers such as the AI may judge hypothetical pools. Never mutates game state.
     */
    public boolean isCardPlayable(GameData gameData, UUID playerId, Card card, ManaPool pool, int additionalGenericCost) {
        return castLegality.cardAvailable(gameData, currentCandidate(gameData, playerId, card), pool,
                additionalGenericCost);
    }

    /**
     * {@link #isCardPlayable} for {@code card} in {@code zoneOwnerId}'s {@code zone}, a hand or the command zone,
     * whatever the player casts from now.
     */
    public boolean isCardPlayableFrom(GameData gameData, UUID playerId, Card card, Zone zone, UUID zoneOwnerId,
                                      ManaPool pool, int additionalGenericCost) {
        return castLegality.cardAvailable(gameData, new CastCandidate(playerId, card, zone, zoneOwnerId), pool,
                additionalGenericCost);
    }

    /**
     * Playability of {@code card} exactly as given, without applying hand-cast substitutions from
     * static effects. Used to decide whether an optional "cast as though" characteristic is usable.
     */
    public boolean isCardPlayableAsPrinted(GameData gameData, UUID playerId, Card card,
                                           ManaPool pool, int additionalGenericCost) {
        return castLegality.availableAsPrinted(gameData, currentCandidate(gameData, playerId, card), pool,
                additionalGenericCost);
    }

    public boolean isCardPlayableWithDeclaredTargets(GameData gameData, UUID playerId, Card card,
                                                     ManaPool pool, int additionalGenericCost) {
        card = HandCastCardCharacteristicsService.effectiveCardIfInHand(
                gameData, playerId, card, gameQueryService);
        return castLegality.availableWithDeclaredTargets(gameData, currentCandidate(gameData, playerId, card), pool,
                additionalGenericCost);
    }

    /** {@code playerId}'s payment from {@code pool} for casting {@code card}: the restricted mana units it meets. */
    public ManaSpendContext spellContext(GameData gameData, UUID playerId, ManaPool pool, Card card) {
        return spellContext(gameData, playerId, pool, new ManaPaidFor.Spell(card));
    }

    /**
     * As {@link #spellContext(GameData, UUID, ManaPool, ManaPaidFor.Spell)}, with the spending permissions
     * {@code extra} the permission to cast {@code spell} gives as well (CR 609.4b).
     */
    public ManaSpendContext spellContext(GameData gameData, UUID playerId, ManaPool pool, ManaPaidFor.Spell spell,
                                         ManaSpendPermissions extra) {
        return manaSpendRules.contextFor(gameData, playerId, pool, spell, extra);
    }

    /**
     * {@code playerId}'s payment from {@code pool} for {@code spell}: it may spend the restricted mana units that
     * spell meets, a face-down spell by its face-down characteristics (CR 708.4), a kicked spell as kicked, and spend
     * mana as the permissions that apply to it let it be (CR 609.4b).
     */
    public ManaSpendContext spellContext(GameData gameData, UUID playerId, ManaPool pool, ManaPaidFor.Spell spell) {
        return spellContext(gameData, playerId, pool, spell, ManaSpendPermissions.NONE);
    }

    private int maximumDelveReductionForGraveyardCast(GameData gameData, UUID playerId, Card card,
                                                       ManaCost cost, int additionalCost) {
        if (castingCostService.maximumDelveReduction(gameData, playerId, card, 0, additionalCost) == 0) {
            return 0;
        }
        int genericDemand = cost.getGenericCost() + additionalCost;
        long availableCards = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .filter(graveyardCard -> !graveyardCard.getId().equals(card.getId()))
                .count();
        return Math.min((int) availableCards, Math.max(0, genericDemand));
    }

    private boolean hasSpellCastingAbilityGrant(GameData gameData, UUID playerId, Card card,
                                                Keyword ability, Zone sourceZone) {
        return gameQueryService.hasSpellCastingAbilityGrant(gameData, playerId, card, ability, sourceZone);
    }

    public List<Integer> getPlayableGraveyardLandIndices(GameData gameData, UUID playerId) {
        List<Integer> playable = new ArrayList<>();
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()) {
            return playable;
        }

        UUID priorityHolder = gameQueryService.getPriorityPlayerId(gameData);
        if (!playerId.equals(priorityHolder)) {
            return playable;
        }

        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        if (graveyard == null) {
            return playable;
        }

        for (int i = 0; i < graveyard.size(); i++) {
            if (graveyardLandFaces(graveyard.get(i)).stream().anyMatch(face ->
                    landPlayLegality.refusal(gameData, new CastCandidate(playerId, face, Zone.GRAVEYARD)) == null)) {
                playable.add(i);
            }
        }

        return playable;
    }

    private List<Card> graveyardLandFaces(Card card) {
        List<Card> faces = new ArrayList<>();
        if (card.hasType(CardType.LAND)) faces.add(card);
        if (card.isModalDoubleFaced() && card.getBackFaceCard() != null
                && card.getBackFaceCard().hasType(CardType.LAND)) {
            Card backFace = card.createRuntimeCopyWithFace(card.getBackFaceCard());
            backFace.setOwnerId(card.getOwnerId());
            faces.add(backFace);
        }
        return faces;
    }

    /**
     * Whether {@code playerId}, holding priority while no choice is pending, may play {@code card}, a land face of a card
     * in a graveyard, from there now ({@link LandPlayLegality}): the play asks this, and the graveyard lands
     * availability lists are the ones it accepts.
     */
    public boolean canPlayGraveyardLand(GameData gameData, UUID playerId, Card card, UUID graveyardOwnerId) {
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()) {
            return false;
        }
        if (!playerId.equals(gameQueryService.getPriorityPlayerId(gameData))) {
            return false;
        }
        return landPlayLegality.refusal(gameData, new CastCandidate(playerId, card, Zone.GRAVEYARD)) == null;
    }

    public List<Integer> getPlayableFlashbackIndices(GameData gameData, UUID playerId) {
        List<Integer> playable = new ArrayList<>();
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()) {
            return playable;
        }

        UUID priorityHolder = gameQueryService.getPriorityPlayerId(gameData);
        if (!playerId.equals(priorityHolder)) {
            return playable;
        }

        // Ashes of the Abhorrent etc.: players can't cast spells from graveyards
        if (!gameQueryService.canPlayerCastSpellsFromZone(gameData, playerId, Zone.GRAVEYARD)) {
            return playable;
        }

        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        if (graveyard == null) {
            return playable;
        }

        boolean isActivePlayer = playerId.equals(gameData.activePlayerId);
        boolean isMainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        boolean stackEmpty = gameData.stack.isEmpty();
        boolean graveyardAbilitiesSuppressed = gameQueryService.graveyardCardsHaveLostAllAbilities(gameData);

        // A split card is playable when either half may be cast, each judged by its own characteristics (CR 709.3a).
        for (GraveyardCastCandidate candidate : graveyardCastCandidates(graveyard)) {
            int i = candidate.index();
            Card card = candidate.card();
            Card graveyardCard = graveyard.get(i);
            if (playable.contains(i)) {
                continue;
            }
            if (!card.hasType(CardType.LAND)
                    && !gameQueryService.canCastSpellFromZone(gameData, card, Zone.GRAVEYARD, playerId)) {
                continue;
            }

            var flashback = graveyardAbilitiesSuppressed
                    ? Optional.<FlashbackCast>empty()
                    : card.effectiveFlashbackCast();
            if (flashback.isPresent()
                    && !castingPermissionService.canUseFlashback(gameData, playerId, flashback.get())) {
                flashback = Optional.empty();
            }
            if (flashback.isPresent() && castingCostService.grantedFlashbackStandsInForPrinted(
                    gameData, playerId, card, flashback.get())) {
                flashback = Optional.empty();
            }
            var disturb = graveyardAbilitiesSuppressed
                    ? Optional.<DisturbCast>empty()
                    : card.getCastingOption(DisturbCast.class);
            boolean grantedAdventure = flashback.isEmpty()
                    && card.getCastingOption(AdventureCast.class).isPresent()
                    && card.getBackFaceCard() != null
                    && (card.getBackFaceCard().hasType(CardType.SORCERY)
                    || card.getBackFaceCard().hasType(CardType.INSTANT))
                    && (castingPermissionService.hasGrantedGraveyardAdventureCastPermission(
                    gameData, card, playerId)
                    || castingPermissionService.canCastTopInstantOrSorceryFromGraveyard(
                    gameData, playerId, card, card.getBackFaceCard()));
            Card castHalf = flashback.isPresent()
                    ? card.graveyardCastHalf()
                    : grantedAdventure ? card.getBackFaceCard() : card;
            if (grantedAdventure && !gameQueryService.canCastSpellFromZone(
                    gameData, castHalf, Zone.GRAVEYARD, playerId)) {
                continue;
            }
            // A disturbed card is cast transformed, judged by its back face (CR 702.146a, 712.8c).
            Card castFace = disturb.isPresent() && flashback.isEmpty() && card.getBackFaceCard() != null
                    ? card.getBackFaceCard() : castHalf;
            if (castingPermissionService.spellProhibition(gameData, playerId, castFace) != null) {
                continue;
            }
            var harmonize = graveyardAbilitiesSuppressed
                    ? Optional.<HarmonizeCast>empty()
                    : card.getCastingOption(HarmonizeCast.class);
            var graveyardCast = card.getCastingOption(GraveyardCast.class);
            if (graveyardAbilitiesSuppressed) {
                graveyardCast = Optional.empty();
            } else if (graveyardCast.isEmpty()) {
                graveyardCast = castingPermissionService.findMayhemCastOption(gameData, playerId, card);
            }
            boolean isDisturb = disturb.isPresent() && flashback.isEmpty();
            Optional<FlashbackCast> grantedFlashbackOption = flashback.isEmpty() && !isDisturb
                    ? castingPermissionService.findGrantedFlashback(gameData, playerId, card)
                    : Optional.empty();
            boolean grantedHarmonize = harmonize.isEmpty() && flashback.isEmpty() && !isDisturb
                    && !graveyardAbilitiesSuppressed
                    && gameData.hasGrantedCardAbility(card.getId(), GrantedCardAbilityEffect.Ability.HARMONIZE);
            boolean isHarmonize = (harmonize.isPresent() && flashback.isEmpty() && !isDisturb) || grantedHarmonize;
            boolean grantedFlashback = flashback.isEmpty()
                    && (!graveyardAbilitiesSuppressed
                    || gameData.hasFlashbackGrantDespiteLostAbilities(card.getId()))
                    && !isDisturb
                    && !isHarmonize
                    && gameData.hasGrantedCardAbility(card.getId(), GrantedCardAbilityEffect.Ability.FLASHBACK);
            boolean staticFlashback = flashback.isEmpty() && !isDisturb && !isHarmonize && !grantedFlashback
                    && !graveyardAbilitiesSuppressed
                    && grantedFlashbackOption.isPresent();
            boolean grantedGraveyardCardCast = flashback.isEmpty()
                    && !isDisturb
                    && !isHarmonize
                    && !grantedFlashback
                    && !staticFlashback
                    && castingPermissionService.hasGrantedGraveyardCardCastPermission(gameData, card, playerId);
            boolean isGrantedGraveyardPlay = flashback.isEmpty()
                    && !isDisturb
                    && !isHarmonize
                    && !grantedFlashback
                    && !staticFlashback
                    && !grantedGraveyardCardCast
                    && castingPermissionService.hasGraveyardPlayPermission(gameData, card, playerId);
            boolean isGraveyardCast = graveyardCast.isPresent()
                    && flashback.isEmpty()
                    && !isDisturb
                    && !isHarmonize
                    && !grantedFlashback
                    && !staticFlashback
                    && !grantedGraveyardCardCast
                    && !isGrantedGraveyardPlay
                    && castingPermissionService.isGraveyardCastAvailable(gameData, playerId, card, graveyardCast.get());

            // Check if this card is castable via a Muldrotha-style graveyard permanent cast effect
            boolean isGrantedGraveyardCast = false;
            if (flashback.isEmpty() && !isDisturb && !isHarmonize && !grantedFlashback && !staticFlashback && !grantedGraveyardCardCast
                    && !isGrantedGraveyardPlay && !isGraveyardCast) {
                isGrantedGraveyardCast = castingPermissionService
                        .findGraveyardCastSourcePermanentId(gameData, playerId, card).isPresent();
            }

            Optional<CastingPermissionService.FilteredGraveyardPermission> filteredGraveyardPermission =
                    flashback.isEmpty()
                    && !isDisturb
                    && !isHarmonize
                    && !grantedFlashback
                    && !staticFlashback
                    && !grantedGraveyardCardCast
                    && !isGrantedGraveyardPlay
                    && !isGraveyardCast
                    && !isGrantedGraveyardCast
                    ? castingPermissionService.findFilteredGraveyardPermission(gameData, playerId, card)
                    : Optional.empty();
            boolean isGrantedCyclingGraveyardCast = filteredGraveyardPermission.isPresent();

            boolean isJumpStart = !graveyardAbilitiesSuppressed
                    && (card.getCastingOption(JumpStartCast.class).isPresent()
                    || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.JUMP_START, Zone.GRAVEYARD)
                    || gameData.hasGrantedCardAbility(card.getId(), GrantedCardAbilityEffect.Ability.JUMP_START))
                    && flashback.isEmpty()
                    && !isDisturb
                    && !isHarmonize
                    && !grantedFlashback
                    && !staticFlashback
                    && !grantedGraveyardCardCast
                    && !isGrantedGraveyardPlay
                    && !isGraveyardCast
                    && !isGrantedGraveyardCast
                    && !isGrantedCyclingGraveyardCast
                    && !gameData.playerHands.getOrDefault(playerId, List.of()).isEmpty();

            // Retrace (CR 702.81): castable from the graveyard for its normal mana cost if the
            // player has a land card in hand to discard as the additional cost.
            boolean isRetrace = !graveyardAbilitiesSuppressed
                    && (card.getCastingOption(Retrace.class).isPresent()
                    || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.RETRACE, Zone.GRAVEYARD))
                    && flashback.isEmpty()
                    && !isDisturb
                    && !isHarmonize
                    && !grantedFlashback
                    && !staticFlashback
                    && !grantedGraveyardCardCast
                    && !isGrantedGraveyardPlay
                    && !isGraveyardCast
                    && !isGrantedGraveyardCast
                    && !isGrantedCyclingGraveyardCast
                    && !isJumpStart
                    && gameData.playerHands.getOrDefault(playerId, List.of()).stream()
                            .anyMatch(c -> c.hasType(CardType.LAND));

            boolean isMayCastTopInstantOrSorcery = flashback.isEmpty()
                    && !isDisturb
                    && !isHarmonize
                    && !grantedFlashback
                    && !staticFlashback
                    && !grantedGraveyardCardCast
                    && !isGrantedGraveyardPlay
                    && !isGraveyardCast
                    && !isGrantedGraveyardCast
                    && !isGrantedCyclingGraveyardCast
                    && !isJumpStart
                    && !isRetrace
                    && castingPermissionService.canCastTopInstantOrSorceryFromGraveyard(gameData, playerId, card);

            if (flashback.isEmpty() && !isDisturb && !isHarmonize && !grantedFlashback && !staticFlashback && !grantedGraveyardCardCast && !isGraveyardCast
                    && !isGrantedGraveyardCast && !isGrantedGraveyardPlay && !isJumpStart && !isRetrace
                    && !isGrantedCyclingGraveyardCast && !isMayCastTopInstantOrSorcery && !grantedAdventure) {
                continue;
            }

            boolean sneakPermission = isGrantedCyclingGraveyardCast
                    && filteredGraveyardPermission.get().permission().sneak();
            if (!sneakPermission && !castingPermissionService.canCastWithTiming(gameData, playerId, castHalf,
                    isActivePlayer, isMainPhase, stackEmpty)) {
                continue;
            }

            // A GraveyardCast or a static permission may override the normal mana cost with an
            // alternate one paid instead (e.g. Worldheart Phoenix or Ninja Teen).
            String graveyardAlternateManaCost = isGraveyardCast
                    ? graveyardCast.map(GraveyardCast::alternateManaCost).orElse(null)
                    : isGrantedCyclingGraveyardCast
                    ? filteredGraveyardPermission.get().permission().alternateManaCost()
                    : null;
            // GraveyardCast, granted flashback, static flashback, granted graveyard cast, and granted
            // graveyard play use the card's mana cost
            String manaCostStr;
            if (graveyardAlternateManaCost != null) {
                manaCostStr = graveyardAlternateManaCost;
            } else if (isDisturb) {
                manaCostStr = disturb.get().getCost(ManaCastingCost.class).map(ManaCastingCost::manaCost).orElse(null);
            } else if (isHarmonize) {
                manaCostStr = harmonize.map(h -> h.getCost(ManaCastingCost.class)
                                .map(ManaCastingCost::manaCost).orElse(null))
                        .orElse(gameData.baseManaCostOf(castHalf) != null
                                ? gameData.baseManaCostOf(castHalf) : gameData.baseManaCostOf(card));
            } else if (staticFlashback) {
                manaCostStr = grantedFlashbackOption.get()
                        .getCost(ManaCastingCost.class).map(ManaCastingCost::manaCost).orElse(null);
            } else if (grantedFlashback) {
                manaCostStr = gameData.grantedFlashbackCost(card.getId());
                if (manaCostStr == null) {
                    manaCostStr = gameData.baseManaCostOf(castHalf) != null
                            ? gameData.baseManaCostOf(castHalf) : gameData.baseManaCostOf(card);
                }
            } else if (isGraveyardCast || grantedFlashback || staticFlashback || grantedGraveyardCardCast
                    || isGrantedGraveyardCast || isGrantedGraveyardPlay || isRetrace
                    || isJumpStart || isGrantedCyclingGraveyardCast || isMayCastTopInstantOrSorcery
                    || grantedAdventure) {
                manaCostStr = gameData.baseManaCostOf(castHalf) != null
                        ? gameData.baseManaCostOf(castHalf) : gameData.baseManaCostOf(card);
            } else {
                manaCostStr = flashback.get().getCost(ManaCastingCost.class).map(ManaCastingCost::manaCost).orElse(null);
            }
            if (manaCostStr == null) {
                // Flashback with no mana cost — e.g. Group Project's "tap three creatures" cost.
                if (flashback.isPresent()
                        && castingCostService.canPayFlashbackLifeCost(gameData, playerId, flashback.get())
                        && castingCostService.canPayFlashbackPermanentCosts(
                        gameData, playerId, flashback.get())) {
                // Flashback with no mana cost — e.g. Group Project's tap cost or Dread Return's
                // sacrifice cost.
                    playable.add(i);
                }
                continue;
            }
            if (flashback.isPresent()
                    && !castingCostService.canPayFlashbackLifeCost(gameData, playerId, flashback.get())) {
                continue;
            }
            if (flashback.isPresent()
                    && (!flashback.get().getCosts(SacrificePermanentsCost.class).isEmpty()
                    || !flashback.get().getCosts(SacrificeXPermanentsCastingCost.class).isEmpty())
                    && !castingCostService.canPayFlashbackSacrificeCost(gameData, playerId, flashback.get())) {
                continue;
            }
            ManaPool pool = gameData.playerManaPools.get(playerId);
            boolean cardHasFlashback = flashback.isPresent() || grantedFlashback || staticFlashback;
            ManaCost reducedCost = castingCostService.applyColoredManaCostReductions(
                    gameData, playerId, card, new ManaCost(manaCostStr), cardHasFlashback);
            ManaCost cost = gameQueryService.canPayBlackManaWithLife(gameData, playerId)
                    ? reducedCost.withBlackManaAsPhyrexian() : reducedCost;
            int baseAdditionalCost = castingCostService.getCastCostModifier(
                    gameData, playerId, card, cardHasFlashback, 0, Zone.GRAVEYARD);
            if (castingPermissionService.flashTimingRequiresAlternateCast(gameData, playerId, card)) continue;
            int additionalCost = baseAdditionalCost
                    + castingPermissionService.flashSurcharge(gameData, playerId, card);
            boolean paysLifeEqualToManaValue = isGrantedCyclingGraveyardCast
                    && filteredGraveyardPermission.get().permission().alternateCost()
                    instanceof PayLifeEqualToSpellManaValueCost;
            // Restricted mana judges the cast from a graveyard, with flashback or disturb when that cost is paid.
            ManaPaidFor.CastMethod castMethod = isDisturb ? ManaPaidFor.CastMethod.DISTURB
                    : cardHasFlashback ? ManaPaidFor.CastMethod.FLASHBACK : ManaPaidFor.CastMethod.NORMAL;
            ManaPool paymentPool = pool;
            if (isGrantedCyclingGraveyardCast
                    && filteredGraveyardPermission.get().permission().requiresLifeLossAbilityMana()) {
                paymentPool = pool.lifeLossAbilityManaPool();
            }
            ManaPool finalPaymentPool = paymentPool;
            ManaSpendContext graveyardContext = spellContext(gameData, playerId, finalPaymentPool,
                    new ManaPaidFor.Spell(castHalf).withCast(new ManaPaidFor.CastFacts(Zone.GRAVEYARD, castMethod)));
            boolean canPayMana = paysLifeEqualToManaValue
                    ? gameData.getLife(playerId) >= gameData.manaValueOf(card)
                    && gameQueryService.canPlayerLoseLife(gameData, playerId)
                    && gameQueryService.canPayLifeForCosts(gameData)
                    && new ManaCost("{0}").canPay(finalPaymentPool, graveyardContext, 0, additionalCost)
                    : card.isRequiresNoMana()
                    ? (card.hasKeyword(Keyword.CONVOKE)
                    || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.CONVOKE, Zone.GRAVEYARD))
                    && cost.canPayWithConvoke(new ManaPool(), additionalCost
                    - maximumDelveReductionForGraveyardCast(gameData, playerId, card, cost, additionalCost),
                    castLegality.availableConvokeContributions(gameData,
                            gameData.playerBattlefields.getOrDefault(playerId, List.of()), 0))
                    : cost.canPay(finalPaymentPool, graveyardContext, 0, additionalCost);
            if (!card.isRequiresNoMana()
                    && !cardHasFlashback && !isDisturb && !isHarmonize && graveyardAlternateManaCost == null) {
                canPayMana |= castingCostService.canPayDiscardAlternativeCostFromBattlefield(
                        gameData, playerId, castHalf);
            }
            if (isHarmonize) {
                canPayMana = canPayMana || gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                        .filter(permanent -> !permanent.isTapped() && gameQueryService.isCreature(gameData, permanent)
                                && !gameQueryService.cantBeChosen(gameData, permanent))
                        .mapToInt(permanent -> Math.max(0, gameQueryService.getEffectivePower(gameData, permanent)))
                        .anyMatch(power -> cost.canPay(finalPaymentPool, graveyardContext, 0,
                                additionalCost - power));
            }
            if (!canPayMana) {
                continue;
            }

            if (isGrantedCyclingGraveyardCast) {
                int escapeExileCount = filteredGraveyardPermission.get().permission().additionalGraveyardExileCount();
                long availableCards = graveyard.stream().filter(c -> c != graveyardCard).count();
                if (availableCards < escapeExileCount) {
                    continue;
                }
            }
            if (grantedGraveyardCardCast) {
                GameData.GraveyardCardCastPermission permission =
                        gameData.graveyardCardCastPermission(card.getId(), playerId).orElse(null);
                int escapeExileCount = permission == null ? 0 : permission.additionalGraveyardExileCount();
                long availableCards = graveyard.stream().filter(c -> c != graveyardCard).count();
                if (availableCards < escapeExileCount) {
                    continue;
                }
            }

            if (flashback.isPresent() && !castingCostService.canPayFlashbackPermanentCosts(
                    gameData, playerId, flashback.get())) {
                continue;
            }

            // For GraveyardCast with ExileCardsFromGraveyardCost, check that enough
            // qualifying cards exist in the graveyard (excluding the card being cast)
            if (isGraveyardCast) {
                ExileCardsFromGraveyardCost exileNCost = card.getCastingCosts().stream()
                        .filter(ExileCardsFromGraveyardCost.class::isInstance)
                        .map(ExileCardsFromGraveyardCost.class::cast)
                        .filter(ExileCardsFromGraveyardCost::exactFromYourGraveyard)
                        .findFirst().orElse(null);
                if (exileNCost != null) {
                    long availableCards = graveyard.stream()
                            .filter(c -> c != graveyardCard)
                            .filter(c -> (exileNCost.requiredType() == null || c.hasType(exileNCost.requiredType()))
                                    && (exileNCost.predicate() == null
                                    || predicateEvaluationService.matchesCardPredicate(c, exileNCost.predicate(), null, gameData)))
                            .count();
                    if (availableCards < exileNCost.count()) {
                        continue;
                    }
                }
            }

            // Aftermath / flashback halves may carry additional cast costs (e.g. Finish's
            // sacrifice a creature) on the cast half, not the parent split card.
            if (!castingCostService.canPayAdditionalSpellCostsFromGraveyard(gameData, playerId, castHalf)) {
                continue;
            }
            if (isGrantedCyclingGraveyardCast
                    && !canPayFilteredGraveyardPermissionCosts(gameData, playerId,
                    filteredGraveyardPermission.get().permission().additionalCosts())) {
                continue;
            }

            playable.add(i);
        }

        return playable;
    }

    /** A card of a graveyard, at {@code index}, with the characteristics it may be cast as. */
    private record GraveyardCastCandidate(int index, Card card) {
    }

    /**
     * Each card of {@code graveyard} with the characteristics it may be cast as: a split card cast for its mana cost
     * as either half, each with its own characteristics ({@link SplitCards#castableHalves}); an aftermath
     * split card, whose graveyard half is cast as its flashback, and any other card as itself.
     */
    private static List<GraveyardCastCandidate> graveyardCastCandidates(List<Card> graveyard) {
        List<GraveyardCastCandidate> candidates = new ArrayList<>();
        for (int i = 0; i < graveyard.size(); i++) {
            Card card = graveyard.get(i);
            List<Card> halves = SplitCards.isSplitCard(card) && !card.isAftermathSplitCard()
                    ? SplitCards.castableHalves(card) : List.of(card);
            for (Card half : halves) {
                candidates.add(new GraveyardCastCandidate(i, half));
            }
        }
        return candidates;
    }

    private boolean canPayFilteredGraveyardPermissionCosts(GameData gameData, UUID playerId,
                                                            List<CastingCost> costs) {
        for (CastingCost cost : costs) {
            if (cost instanceof LifeCastingCost lifeCost) {
                if (!gameQueryService.canPayLifeForCosts(gameData, playerId)
                        || gameData.getLife(playerId) < lifeCost.amount()) {
                    return false;
                }
            } else if (cost instanceof DiscardCardCastingCost) {
                if (gameData.playerHands.getOrDefault(playerId, List.of()).isEmpty()) {
                    return false;
                }
            } else if (cost instanceof ReturnPermanentsCost returnCost) {
                List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
                long matchingCount = battlefield.stream()
                        .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                                gameData, permanent, returnCost.filter()))
                        .count();
                if (matchingCount < returnCost.count()) {
                    return false;
                }
            } else if (cost instanceof SacrificePermanentsCost sacrificeCost) {
                long matchingPermanents = gameData.playerBattlefields
                        .getOrDefault(playerId, List.of())
                        .stream()
                        .filter(permanent -> gameQueryService.canChooseToSacrificeForCosts(gameData, permanent))
                        .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                                permanent, sacrificeCost.filter(),
                                FilterContext.of(gameData).withSourceControllerId(playerId)))
                        .count();
                if (matchingPermanents < sacrificeCost.count()) {
                    return false;
                }
            } else {
                return false;
            }
        }
        return true;
    }
}
