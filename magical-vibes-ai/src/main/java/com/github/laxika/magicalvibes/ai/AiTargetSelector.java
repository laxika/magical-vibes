package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.service.target.GraveyardTargetGroups;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.rules.BlockHistory;
import com.github.laxika.magicalvibes.model.rules.CombatHistory;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TriggerChoices;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.OwnedPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.effect.AddManaOnEnchantedLandTapEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreatureBoostEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DamageDealingEffect;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.DivisionMode;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ExtraTurnEffect;
import com.github.laxika.magicalvibes.model.effect.GiftEffect;
import com.github.laxika.magicalvibes.model.condition.GiftPromised;
import com.github.laxika.magicalvibes.model.effect.RegenerationEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.KeywordGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.LifeGainEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventedAmount;
import com.github.laxika.magicalvibes.model.effect.PutCardFromOpponentGraveyardOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.TargetType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.CollectEvidenceCostPaid;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.TargetValidationContext;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.TargetPredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetSource;
import com.github.laxika.magicalvibes.service.target.TargetabilityService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import com.github.laxika.magicalvibes.service.trigger.TriggerTargetCollector;
import com.github.laxika.magicalvibes.service.spell.CastTargetSupport;
import com.github.laxika.magicalvibes.service.trigger.TriggerTargetLegality;
import com.github.laxika.magicalvibes.service.trigger.WatchedAbilities;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Shared target selection logic for AI spell casting.
 */
class AiTargetSelector {

    record SpellTargetSelection(UUID targetId, List<UUID> targetIds) {
        SpellTargetSelection {
            targetIds = targetIds == null ? List.of() : List.copyOf(targetIds);
        }
    }

    /**
     * X and the targets chosen for a spell whose target count scales with X. For a spell that
     * divides an amount among those targets (Meteor Swarm), {@code damageAssignments} is the
     * assignment refitted to exactly X objects; otherwise it is {@code null}.
     */
    record XScaledTargetSelection(int xValue, List<UUID> targetIds, Map<UUID, Integer> damageAssignments) {
        XScaledTargetSelection {
            targetIds = List.copyOf(targetIds);
            damageAssignments = damageAssignments == null
                    ? null : Collections.unmodifiableMap(new LinkedHashMap<>(damageAssignments));
        }

        XScaledTargetSelection(int xValue, List<UUID> targetIds) {
            this(xValue, targetIds, null);
        }
    }

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TargetValidationService targetValidationService;
    private final TargetLegalityService targetLegalityService;
    private final TargetabilityService targetabilityService;
    private final ValidTargetService validTargetService;
    private final AmountEvaluationService amountEvaluationService;
    private final GraveyardTargetGroups graveyardTargetGroups;
    private final TriggerTargetLegality triggerTargetLegality;
    private final CastTargetSupport castTargetSupport;
    private final TargetPolarityClassifier polarityClassifier;
    private final BoardEvaluator boardEvaluator;
    private final SizeGatedRemovalPump sizeGatedRemovalPump;

    AiTargetSelector(GameQueryService gameQueryService, TargetValidationService targetValidationService,
                     TargetLegalityService targetLegalityService) {
        this(gameQueryService, targetValidationService, targetLegalityService, null);
    }

    AiTargetSelector(GameQueryService gameQueryService, TargetValidationService targetValidationService,
                     TargetLegalityService targetLegalityService, BoardEvaluator boardEvaluator) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = new PredicateEvaluationService(gameQueryService);
        this.targetValidationService = targetValidationService;
        this.targetLegalityService = targetLegalityService;
        this.targetabilityService = new TargetabilityService(gameQueryService);
        this.validTargetService = new ValidTargetService(gameQueryService, predicateEvaluationService,
                targetLegalityService, targetabilityService, targetValidationService,
                new TargetPredicateEvaluationService(predicateEvaluationService, targetLegalityService));
        this.amountEvaluationService = new AmountEvaluationService(predicateEvaluationService, gameQueryService);
        this.graveyardTargetGroups = new GraveyardTargetGroups(gameQueryService, predicateEvaluationService,
                amountEvaluationService);
        this.triggerTargetLegality = new TriggerTargetLegality(new TriggerTargetCollector(gameQueryService,
                predicateEvaluationService, targetLegalityService, targetabilityService, targetValidationService),
                gameQueryService, predicateEvaluationService, validTargetService, targetLegalityService,
                amountEvaluationService);
        this.castTargetSupport = new CastTargetSupport(gameQueryService, targetLegalityService,
                predicateEvaluationService, validTargetService);
        this.polarityClassifier = new TargetPolarityClassifier(amountEvaluationService);
        this.boardEvaluator = boardEvaluator;
        this.sizeGatedRemovalPump = new SizeGatedRemovalPump(gameQueryService, amountEvaluationService);
    }

    /**
     * The engine's target enumeration this selector asks, shared with the AI's other judges of targetability
     * ({@link SpellEvaluator}) so they all see one engine instance.
     */
    ValidTargetService validTargetService() {
        return validTargetService;
    }

    /** The engine's judge of the target cards in graveyards a spell takes. */
    GraveyardTargetGroups graveyardTargetGroups() {
        return graveyardTargetGroups;
    }

    /**
     * The target the AI casts {@code card} with, or {@code null} when it wants none of the legal ones. When an
     * opponent's permanent makes the spell target a Flagbearer if able, that is a Flagbearer on the side of the
     * target the AI would otherwise pick: it doesn't cast a spell that could only help or hurt the wrong side.
     */
    UUID chooseTarget(GameData gameData, Card card, UUID aiPlayerId) {
        UUID preferred = choosePreferredTarget(gameData, card, aiPlayerId);
        if (preferred == null || mayTargetBesideFlagbearers(gameData, card, preferred, aiPlayerId)) {
            return preferred;
        }
        boolean ownSide = isOnSideOf(gameData, preferred, aiPlayerId);
        ValidTargetsResponse legalTargets = validTargetService.computeValidTargetsForSpell(
                gameData, card, aiPlayerId, List.of(), null, false);
        return Stream.concat(legalTargets.validPermanentIds().stream(), legalTargets.validPlayerIds().stream())
                .filter(id -> isFlagbearer(gameData, id) && isOnSideOf(gameData, id, aiPlayerId) == ownSide)
                .findFirst().orElse(null);
    }

    /**
     * The permanents, players and cards in graveyards {@code card} may be cast with as its only target. The legal
     * first targets of a spell that takes any number of them (Comet Storm, Fireball) include ones that need a
     * Flagbearer chosen after them; those aren't legal alone while a Flagbearer could be chosen instead.
     */
    List<UUID> legalOnlyTargets(GameData gameData, Card card, UUID aiPlayerId) {
        ValidTargetsResponse legal = validTargetService.computeValidTargetsForSpell(
                gameData, card, aiPlayerId, List.of(), null, false);
        return Stream.of(legal.validPermanentIds(), legal.validPlayerIds(), legal.validGraveyardCardIds())
                .flatMap(List::stream)
                .filter(id -> mayTargetBesideFlagbearers(gameData, card, id, aiPlayerId))
                .toList();
    }

    /** Whether {@code targetId}, a permanent or player, is a Flagbearer. */
    boolean isFlagbearer(GameData gameData, UUID targetId) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, targetId);
        return permanent != null
                ? gameQueryService.isFlagbearer(gameData, permanent)
                : gameQueryService.isFlagbearer(gameData, targetId);
    }

    private boolean mayTargetBesideFlagbearers(GameData gameData, Card card, UUID targetId, UUID aiPlayerId) {
        return targetLegalityService.checkFlagbearerTargetChoiceForSpellCast(gameData, card,
                card.getCastingCostsAndSpellEffects(), targetId, List.of(), aiPlayerId, 0, false).isEmpty();
    }

    private boolean mayTargetBesideFlagbearers(GameData gameData, Card card, List<UUID> targetIds, UUID aiPlayerId,
                                               Integer xValue) {
        return targetLegalityService.checkFlagbearerTargetChoiceForSpellCast(gameData, card,
                card.getCastingCostsAndSpellEffects(), null, targetIds, aiPlayerId,
                xValue != null ? xValue : 0, false).isEmpty();
    }

    private boolean isOnSideOf(GameData gameData, UUID targetId, UUID playerId) {
        return playerId.equals(targetId)
                || playerId.equals(gameQueryService.findPermanentController(gameData, targetId));
    }

    /** The target the AI likes best for {@code card}, before any requirement to target a Flagbearer. */
    private UUID choosePreferredTarget(GameData gameData, Card card, UUID aiPlayerId) {
        UUID opponentId = AiUtils.getOpponentId(gameData, aiPlayerId);

        // Handle player-only targeting (e.g. Haunting Echoes, Mind Rot)
        // Use base-mode targeting since AI never kicks spells
        Set<TargetType> allowedTargets = computeBaseAllowedTargets(card);
        ValidTargetsResponse legalTargets = validTargetService.computeValidTargetsForSpell(
                gameData, card, aiPlayerId, List.of(), null, false);
        if (!allowedTargets.contains(TargetType.PLAYER)
                && legalTargets.validPermanentIds().isEmpty()
                && legalTargets.validGraveyardCardIds().isEmpty()
                && legalTargets.validExiledCardIds().isEmpty()
                && !legalTargets.validPlayerIds().isEmpty()) {
            return legalTargets.validPlayerIds().contains(opponentId)
                    ? opponentId
                    : legalTargets.validPlayerIds().getFirst();
        }
        if (allowedTargets.contains(TargetType.PLAYER) && !allowedTargets.contains(TargetType.PERMANENT)) {
            // "Target player gains 7 life and draws two cards", "target player takes an extra turn": the AI's own gain.
            if (card.getCastingCostsAndSpellEffects().stream().anyMatch(AiTargetSelector::benefitsItsTargetPlayer)
                    && legalTargets.validPlayerIds().contains(aiPlayerId)) {
                return aiPlayerId;
            }
            return legalTargets.validPlayerIds().contains(opponentId) ? opponentId : null;
        }

        // Handle graveyard targeting (e.g. Unburial Rites, Gruesome Encore)
        if (allowedTargets.contains(TargetType.GRAVEYARD)) {
            List<Card> candidates = findValidGraveyardTargets(gameData, card, aiPlayerId);
            if (candidates.isEmpty()) return null;
            // Pick the highest mana value card (best reanimation/value target)
            return candidates.stream()
                    .max(Comparator.comparingInt((Card ranked) -> gameData.manaValueOf(ranked)))
                    .map(Card::getId)
                    .orElse(null);
        }

        // Harmful shapes must not fall into the general fallback below — its
        // own-battlefield-first search would aim them at the AI's own permanents (e.g.
        // Quicksilver Geyser bouncing the AI's own artifact, Stun tapping the AI's own
        // blocker). TargetPolarityClassifier is the single source of truth for which
        // shapes are harmful; a guard test keeps it exhaustive over the card pool.
        // Removal and damage route here, before the aura branches (as they always have);
        // other harm routes after them so aura-specific handling keeps precedence.
        TargetPolarity polarity = polarityClassifier.classifyCard(gameData, card, aiPlayerId);
        if (polarity == TargetPolarity.HARMFUL_REMOVAL) {
            return chooseRemovalTarget(gameData, card, aiPlayerId, opponentId);
        }
        if (polarity == TargetPolarity.HARMFUL_DAMAGE) {
            return chooseHarmfulPermanentTarget(gameData, card, aiPlayerId, opponentId,
                    legalTargets.validPlayerIds().contains(opponentId));
        }

        // Controller-beneficial land auras (mana ramp like Wild Growth / Fertile Ground) help
        // whoever controls the enchanted land, so enchant one of the AI's own lands rather than
        // handing the opponent extra mana.
        if (isControllerBeneficialLandAura(card)) {
            return chooseOwnLandAuraTarget(gameData, card, aiPlayerId);
        }

        boolean isBeneficial = false;
        if (card.isAura()) {
            for (CardEffect effect : card.getStaticEffects()) {
                PermanentSubject boosted = StaticBoostReading.boostSubject(effect);
                if ((boosted != null && GrantSubjectShapes.namesAttachedCreature(boosted))
                        || (effect instanceof KeywordGrantingEffect grant
                        && GrantSubjectShapes.namesAttachedCreature(grant.subject()))) {
                    isBeneficial = true;
                    break;
                }
            }
        }

        if (isBeneficial) {
            // Target own creature with highest toughness
            List<Permanent> ownBattlefield = gameData.playerBattlefields.get(aiPlayerId);
            if (ownBattlefield != null) {
                UUID target = ownBattlefield.stream()
                        .filter(p -> gameQueryService.isCreature(gameData, p))
                        .filter(validPermanentTargets(gameData, card, aiPlayerId))
                        .max(Comparator.comparingInt(p -> gameQueryService.getEffectiveToughness(gameData, p)))
                        .map(Permanent::getId)
                        .orElse(null);
                if (target != null) return target;
            }
            return null; // Aura was handled by specific logic — don't fall through
        } else if (card.isAura()) {
            // Detrimental aura — target opponent's most threatening creature that doesn't already have this effect
            List<Permanent> oppBattlefield = gameData.playerBattlefields.get(opponentId);
            if (oppBattlefield != null) {
                List<Class<? extends CardEffect>> auraEffectClasses = card.getStaticEffects().stream()
                        .map(CardEffect::getClass)
                        .toList();
                UUID target = oppBattlefield.stream()
                        .filter(p -> gameQueryService.isCreature(gameData, p))
                        .filter(validPermanentTargets(gameData, card, aiPlayerId))
                        .filter(p -> auraEffectClasses.stream().noneMatch(ec -> gameQueryService.hasAuraWithEffect(gameData, p, ec)))
                        .max(Comparator.comparingDouble(p -> threatScore(gameData, p, opponentId, aiPlayerId)))
                        .map(Permanent::getId)
                        .orElse(null);
                if (target != null) return target;
            }
            return null; // Aura was handled by specific logic — don't fall through
        }

        // Other harm (tap-downs, untap-step locks, "can't block", -1/-1 counters, debuffs,
        // forced attacks, control steal) aims at the opponent's board; see the polarity
        // routing comment above.
        if (polarity == TargetPolarity.HARMFUL) {
            return chooseHarmfulPermanentTarget(gameData, card, aiPlayerId, opponentId,
                    legalTargets.validPlayerIds().contains(opponentId));
        }

        // Beneficial non-aura spells (Fit of Rage, Giant Growth, …) — own board by default.
        // Exception: pump an undersized opponent creature so a size-gated removal
        // (Smite the Monstrous, etc.) becomes legal — that kill line beats a self-pump.
        if (polarity == TargetPolarity.BENEFICIAL) {
            List<Permanent> enableKill = sizeGatedRemovalPump.findEnabledOpponentCreatures(
                    gameData, card, aiPlayerId, opponentId);
            UUID killSetupTarget = enableKill.stream()
                    .filter(validPermanentTargets(gameData, card, aiPlayerId))
                    .max(Comparator.comparingDouble(p -> threatScore(gameData, p, opponentId, aiPlayerId)))
                    .map(Permanent::getId)
                    .orElse(null);
            if (killSetupTarget != null) {
                return killSetupTarget;
            }
            return gameData.playerBattlefields.getOrDefault(aiPlayerId, List.of()).stream()
                    .filter(validPermanentTargets(gameData, card, aiPlayerId))
                    .max(Comparator.comparingInt(p -> {
                        if (!gameQueryService.isCreature(gameData, p)) {
                            return 0;
                        }
                        return gameQueryService.getEffectivePower(gameData, p)
                                + gameQueryService.getEffectiveToughness(gameData, p);
                    }))
                    .map(Permanent::getId)
                    .orElse(null);
        }

        // General fallback: find any valid target using target filter + effect validators
        // Search own battlefield first (for beneficial ETB effects like Awakener Druid)
        List<Permanent> ownBattlefield = gameData.playerBattlefields.getOrDefault(aiPlayerId, List.of());
        Predicate<Permanent> validTargets = validPermanentTargets(gameData, card, aiPlayerId);
        for (Permanent p : ownBattlefield) {
            if (validTargets.test(p)) {
                return p.getId();
            }
        }
        // Then search opponent battlefield — prefer the most threatening valid target so that
        // any remaining unclassified disruption shape still attacks the real threat
        // (e.g. a 2/2 lord pumping four other creatures) rather than whichever creature happens
        // to come first in the battlefield list.
        List<Permanent> oppBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());
        UUID oppTarget = oppBattlefield.stream()
                .filter(validPermanentTargets(gameData, card, aiPlayerId))
                .max(Comparator.comparingDouble(p -> generalTargetPriority(gameData, p, opponentId, aiPlayerId)))
                .map(Permanent::getId)
                .orElse(null);
        if (oppTarget != null) {
            return oppTarget;
        }

        // No valid permanent targets — fall back to targeting the opponent if the spell allows it
        if (allowedTargets.contains(TargetType.PLAYER)) {
            return opponentId;
        }

        return null;
    }

    /**
     * A triggered ability's permanent target, chosen as the ability is put on the stack (CR 603.3d) from among
     * {@code validIds}. The ability's own effects decide its direction: when they aim the other way than the card's
     * spell and "when this enters" abilities do (an attack trigger's "target creature can't block this turn" on a
     * creature with no harmful entry), a harmful ability takes the most threatening opposing permanent and a
     * beneficial one the AI's most valuable, and with none on that side the other side's least valuable; otherwise
     * the card's own judgement ({@link #choosePreferredTarget}) picks. Null when nothing fits.
     *
     * <p>Damage isn't aimed at a permanent that prevents it while anything else can be chosen
     * ({@link #chooseBesidesDamagePreventers}).
     */
    UUID chooseTriggeredAbilityTarget(GameData gameData, Card card, List<CardEffect> effects,
                                      Collection<UUID> validIds, UUID aiPlayerId) {
        UUID damageable = onlyDamagesItsTarget(effects)
                ? chooseBesidesDamagePreventers(gameData, validIds, aiPlayerId) : null;
        if (damageable != null) {
            return damageable;
        }
        TargetPolarity own = effects == null ? null : polarityClassifier.classifyGroup(gameData, effects, aiPlayerId);
        TargetPolarity cards = polarityClassifier.classifyCard(gameData, card, aiPlayerId);
        boolean directional = own != null && own != TargetPolarity.NEUTRAL;
        if (!directional || cards != null && cards != TargetPolarity.NEUTRAL && cards.isHarmful() == own.isHarmful()) {
            return choosePreferredTarget(gameData, card, aiPlayerId);
        }
        boolean harmful = own.isHarmful();
        UUID preferred = pickTriggeredTarget(gameData, validIds, aiPlayerId, !harmful, true);
        // Forced onto the other side: the least valuable permanent there.
        return preferred != null ? preferred : pickTriggeredTarget(gameData, validIds, aiPlayerId, harmful, false);
    }

    /** Whether the targets of {@code effects} are only dealt damage, by the source of the ability. */
    private static boolean onlyDamagesItsTarget(List<CardEffect> effects) {
        if (effects == null) {
            return false;
        }
        List<CardEffect> targeting = effects.stream()
                .filter(effect -> effect.targetSpec().declaredTarget() != null).toList();
        return !targeting.isEmpty() && targeting.stream()
                .allMatch(effect -> effect instanceof DealDamageEffect damage && damage.dealers() == null);
    }

    /**
     * The target of a triggered ability's damage when some of {@code validIds} prevent all damage dealt to them: the best
     * other opposing permanent, else an opponent, else the AI's own worst other permanent, else the AI. {@code null} when
     * none of them does or there is nothing else. Aiming at such a permanent isn't just a bad play: Phyrexian Vindicators
     * of two players would deal the same damage to each other forever, and that is no draw as each target was a choice
     * between several (CR 104.4b), but a loop a player has to break by choosing differently (CR 733.3).
     */
    private UUID chooseBesidesDamagePreventers(GameData gameData, Collection<UUID> validIds, UUID aiPlayerId) {
        if (!gameQueryService.isDamagePreventable(gameData)) {
            return null;
        }
        List<UUID> others = validIds.stream().filter(id -> !preventsAllDamageToItself(gameData, id)).toList();
        if (others.size() == validIds.size()) {
            return null;
        }
        UUID opposing = pickTriggeredTarget(gameData, others, aiPlayerId, false, true);
        if (opposing != null) {
            return opposing;
        }
        UUID opponent = gameData.orderedPlayerIds.stream()
                .filter(playerId -> !playerId.equals(aiPlayerId) && others.contains(playerId))
                .findFirst().orElse(null);
        if (opponent != null) {
            return opponent;
        }
        UUID own = pickTriggeredTarget(gameData, others, aiPlayerId, true, false);
        return own != null ? own : others.stream().findFirst().orElse(null);
    }

    /** Whether {@code id} is a permanent with "prevent all damage that would be dealt to this", whatever it does then. */
    private boolean preventsAllDamageToItself(GameData gameData, UUID id) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, id);
        return permanent != null && !gameData.removesOwnStaticAbility(id, PreventDamageEffect.class)
                && gameQueryService.getActiveStaticEffects(gameData, permanent).stream()
                .anyMatch(effect -> effect instanceof PreventDamageEffect prevention
                        && prevention.amount() instanceof PreventedAmount.All
                        && prevention.damage().equals(PreventDamageEffect.to(Subjects.source()).damage()));
    }

    /**
     * The answer to a triggered ability's choice of a mode among {@code options}: the first one that need not be aimed
     * at the wrong side, which may be to choose no mode or no more modes. The first option when each is a mode that must
     * be aimed there. Taking an optional mode that can only hurt the AI's own side isn't just a bad play: returning its
     * own mana rock each time it casts another one (Hullbreaker Horror) would go on forever, and a loop with an optional
     * action doesn't end the game (CR 104.4b).
     */
    String chooseTriggeredMode(GameData gameData, StackEntry trigger, List<String> options, UUID aiPlayerId) {
        List<ChooseOneEffect.ChooseOneOption> modes = TriggerChoices.of(trigger).modal().options();
        return options.stream()
                .filter(option -> modes.stream().noneMatch(mode -> mode.label().equals(option)
                        && targetsOnlyTheWrongSide(gameData, trigger, mode, aiPlayerId)))
                .findFirst().orElseGet(options::getFirst);
    }

    /**
     * Whether {@code mode} of {@code trigger} must target, and can only target the AI or its permanents though it is
     * harmful, or only other players or their permanents though it is beneficial. A mode with a filter for each of its
     * targets may aim them at different sides, so it never counts as one.
     */
    private boolean targetsOnlyTheWrongSide(GameData gameData, StackEntry trigger,
                                            ChooseOneEffect.ChooseOneOption mode, UUID aiPlayerId) {
        if (mode.targetFilters() != null || mode.minTargets() == 0) {
            return false;
        }
        List<CardEffect> effects = mode.effectsForSelection();
        TargetPolarity polarity = polarityClassifier.classifyGroup(gameData, effects, aiPlayerId);
        if (polarity == null || polarity == TargetPolarity.NEUTRAL) {
            return false;
        }
        List<UUID> candidates = triggerTargetLegality.candidates(gameData, trigger, effects, mode.targetFilter()).ids();
        return !candidates.isEmpty() && candidates.stream()
                .allMatch(id -> (gameData.playerIds.contains(id)
                        || gameQueryService.findPermanentController(gameData, id) != null)
                        && isOnSideOf(gameData, id, aiPlayerId) == polarity.isHarmful());
    }

    /**
     * The answer to "up to one target" of a triggered ability with {@code effects}, among {@code validIds}: a harmful
     * ability takes the most threatening opposing permanent, else an opponent; a beneficial one the AI's most valuable
     * permanent, else the AI; and either targets nothing (an empty list) rather than the wrong side. {@code null} when
     * the effects don't tell which side to aim at, or other objects than permanents and players can be chosen.
     */
    List<UUID> chooseOptionalTriggeredAbilityTarget(GameData gameData, Card card, List<CardEffect> effects,
                                                    Collection<UUID> validIds, UUID aiPlayerId) {
        TargetPolarity polarity = polarityClassifier.classifyGroup(gameData, effects, aiPlayerId);
        if (polarity == null || polarity == TargetPolarity.NEUTRAL) {
            UUID target = chooseTriggeredAbilityTarget(gameData, card, effects, validIds, aiPlayerId);
            return target != null && validIds.contains(target) ? List.of(target) : null;
        }
        UUID preferred = pickTriggeredTarget(gameData, validIds, aiPlayerId, !polarity.isHarmful(), true);
        if (preferred == null) {
            preferred = gameData.orderedPlayerIds.stream()
                    .filter(playerId -> playerId.equals(aiPlayerId) != polarity.isHarmful())
                    .filter(validIds::contains)
                    .findFirst().orElse(null);
        }
        if (preferred != null) {
            return List.of(preferred);
        }
        return validIds.stream().allMatch(id -> gameData.playerIds.contains(id)
                || gameData.playerBattlefields.values().stream().flatMap(List::stream)
                .anyMatch(permanent -> permanent.getId().equals(id))) ? List.of() : null;
    }

    /**
     * The answer to one of a triggered ability's choices of targets among {@code validIds}: those of the targets planned
     * for the whole ability that can be chosen together, then others while {@code minTargets} aren't reached, opposing
     * permanents first. When those chosen so leave no legal partner for the rest ("two target permanents that share a
     * card type", one of them the only planeswalker), it takes the best ones that do make {@code minTargets} together.
     * It takes as many cards in graveyards as it may, but only the permanents and players it must. {@code null} when no
     * answer is legal.
     */
    List<UUID> chooseTriggeredAbilityTargets(GameData gameData, StackEntry trigger, Collection<UUID> validIds,
                                             int minTargets, int maxTargets, UUID aiPlayerId) {
        List<UUID> plan = choosePreferredMultiTargets(
                gameData, trigger.getCard(), aiPlayerId, trigger.getXValue(), null);
        Predicate<List<UUID>> legal = ids -> triggerTargetLegality.refusal(gameData, trigger, ids).isEmpty();
        List<UUID> planned = new ArrayList<>();
        if (plan != null) {
            TriggerChoices.of(trigger).allTargets().forEach(plan::remove);
            plan.stream().filter(validIds::contains).forEach(planned::add);
        }
        List<UUID> chosen = new ArrayList<>();
        AiUtils.addLegalTargets(planned, maxTargets, chosen, legal);
        boolean cards = validIds.stream().allMatch(id -> gameQueryService.findGraveyardOwnerById(gameData, id) != null);
        List<UUID> ranked = cards ? largestGraveyardFirst(gameData, validIds)
                : opposingFirst(gameData, validIds, aiPlayerId);
        int wanted = cards ? maxTargets : minTargets;
        AiUtils.addLegalTargets(ranked, wanted, chosen, legal);
        if (chosen.size() < minTargets) {
            chosen.clear();
            if (!AiUtils.completeLegalTargets(Stream.concat(planned.stream(), ranked.stream()).distinct().toList(),
                    minTargets, chosen, legal)) {
                return null;
            }
            AiUtils.addLegalTargets(ranked, wanted, chosen, legal);
        }
        return chosen;
    }

    /**
     * The answer to a cast's choice of the targets of {@code group} among {@code validIds}, for a spell that restricts
     * which targets may be chosen together: those it would plan for the whole spell, then others, opposing permanents
     * first, while {@code group}'s least number isn't reached or, when the spell takes a target for each player, while
     * a player has none. It takes as many cards in graveyards as it may. {@code null} when these make no legal answer.
     */
    List<UUID> chooseCastTargetGroup(GameData gameData, MultiPermanentChoiceContext.FreeCastTargetGroup group,
                                     Collection<UUID> validIds, int maxTargets, UUID aiPlayerId) {
        PermanentChoiceContext.FreeCastTargets progress = group.progress();
        Card card = progress.card();
        Predicate<List<UUID>> legal = ids -> castTargetSupport.canChooseTogether(gameData, group, ids);
        List<UUID> plan = choosePreferredMultiTargets(gameData, card, aiPlayerId, progress.xValue(), null);
        List<UUID> chosen = new ArrayList<>();
        if (plan != null) {
            List<UUID> left = new ArrayList<>(plan);
            progress.chosenTargets().forEach(left::remove);
            AiUtils.addLegalTargets(left.stream().filter(validIds::contains).toList(), maxTargets, chosen, legal);
        }
        boolean cards = validIds.stream().allMatch(id -> gameQueryService.findGraveyardOwnerById(gameData, id) != null);
        boolean asManyAsLegal = cards || requiresTargetFromEachBoard(card.getMultiTargetConstraint());
        AiUtils.addLegalTargets(cards ? largestGraveyardFirst(gameData, validIds)
                        : opposingFirst(gameData, validIds, aiPlayerId),
                asManyAsLegal ? maxTargets : group.minTargets(), chosen, legal);
        return chosen.size() < group.minTargets() ? null : chosen;
    }

    /** {@code cardIds} by graveyard, the one with the most of them first ("from a single graveyard" then takes the most). */
    private List<UUID> largestGraveyardFirst(GameData gameData, Collection<UUID> cardIds) {
        Map<UUID, List<UUID>> byOwner = new LinkedHashMap<>();
        cardIds.forEach(id -> byOwner.computeIfAbsent(gameQueryService.findGraveyardOwnerById(gameData, id),
                owner -> new ArrayList<>()).add(id));
        return byOwner.values().stream().sorted(Comparator.comparingInt((List<UUID> ids) -> -ids.size()))
                .flatMap(List::stream).toList();
    }

    /** {@code ids} with the opposing permanents first, the best of them leading, and the AI's own best ones last. */
    private List<UUID> opposingFirst(GameData gameData, Collection<UUID> ids, UUID aiPlayerId) {
        List<UUID> rest = new ArrayList<>(ids);
        List<UUID> opposing = takeRanked(gameData, rest, aiPlayerId, false);
        List<UUID> own = takeRanked(gameData, rest, aiPlayerId, true);
        return Stream.of(opposing, rest, own).flatMap(List::stream).toList();
    }

    /** Takes one side's permanents out of {@code ids}: an opponent's best first, or the AI's own worst first. */
    private List<UUID> takeRanked(GameData gameData, List<UUID> ids, UUID aiPlayerId, boolean ownSide) {
        List<UUID> ranked = new ArrayList<>();
        for (UUID id = pickTriggeredTarget(gameData, ids, aiPlayerId, ownSide, !ownSide); id != null;
             id = pickTriggeredTarget(gameData, ids, aiPlayerId, ownSide, !ownSide)) {
            ids.remove(id);
            ranked.add(id);
        }
        return ranked;
    }

    /**
     * Among {@code validIds}, the AI's own ({@code ownSide}) or an opponent's permanent ranked highest
     * ({@code best}) or lowest by {@link #generalTargetPriority}; null when that side has none.
     */
    private UUID pickTriggeredTarget(GameData gameData, Collection<UUID> validIds, UUID aiPlayerId,
                                     boolean ownSide, boolean best) {
        UUID pick = null;
        double pickScore = 0;
        for (Map.Entry<UUID, List<Permanent>> side : gameData.playerBattlefields.entrySet()) {
            if (side.getKey().equals(aiPlayerId) != ownSide) {
                continue;
            }
            UUID rival = ownSide ? AiUtils.getOpponentId(gameData, aiPlayerId) : aiPlayerId;
            for (Permanent p : side.getValue()) {
                if (!validIds.contains(p.getId())) {
                    continue;
                }
                double score = generalTargetPriority(gameData, p, side.getKey(), rival);
                if (pick == null || (best ? score > pickScore : score < pickScore)) {
                    pick = p.getId();
                    pickScore = score;
                }
            }
        }
        return pick;
    }

    /**
     * True for an aura whose only benefit accrues to the controller of the enchanted land — a
     * mana-ramp land aura like Wild Growth, Fertile Ground, or Overgrowth (an
     * {@link AddManaOnEnchantedLandTapEffect} in the land-tap slot), or one that grants the enchanted
     * land a mana ability (Grafted Growth). Such auras must be attached to one of the AI's own
     * lands; enchanting the opponent's land would ramp the opponent.
     */
    static boolean isControllerBeneficialLandAura(Card card) {
        return card.isAura() && (WatchedAbilities.rawEffects(
                WatchedAbilities.printed(card, Triggers.playerTapsLandForMana(), Zone.BATTLEFIELD)).stream()
                .anyMatch(AddManaOnEnchantedLandTapEffect.class::isInstance)
                || card.getStaticEffects().stream().anyMatch(GrantSubjectShapes::grantsManaAbilityToAttached));
    }

    /**
     * Picks the AI's own best land for a controller-beneficial land aura, preferring an untapped
     * land so the extra mana is usable this turn. Returns null if the AI controls no legal land.
     */
    private UUID chooseOwnLandAuraTarget(GameData gameData, Card card, UUID aiPlayerId) {
        return gameData.playerBattlefields.getOrDefault(aiPlayerId, List.of()).stream()
                .filter(validPermanentTargets(gameData, card, aiPlayerId))
                .max(Comparator.comparing((Permanent p) -> !p.isTapped()))
                .map(Permanent::getId)
                .orElse(null);
    }

    /**
     * Selects the best spell on the stack to counter. Examines all opponent spells on the stack
     * and picks the one with the highest mana value (most impactful). Respects the counterspell's
     * target filter (e.g. Essence Scatter only targets creature spells, Negate only non-creature).
     * Skips uncounterable spells and the AI's own spells.
     *
     * @return the card ID of the targeted spell, or null if no valid target exists
     */
    UUID chooseSpellTarget(GameData gameData, Card counterSpell, UUID aiPlayerId) {
        return chooseSpellTarget(gameData, counterSpell.getTargetFilter(), aiPlayerId);
    }

    /**
     * Overload for activated abilities that target spells (e.g. Spiketail Hatchling).
     * Accepts a TargetFilter directly instead of extracting it from a Card.
     */
    UUID chooseSpellTarget(GameData gameData, TargetFilter targetFilter, UUID aiPlayerId) {
        StackEntry bestTarget = null;
        double bestValue = 0;

        for (StackEntry entry : gameData.stack) {
            // Skip abilities — counterspells only target spells
            if (entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                    || entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY) {
                continue;
            }
            // Don't counter our own spells
            if (entry.getControllerId().equals(aiPlayerId)) {
                continue;
            }
            // Skip uncounterable spells
            if (gameQueryService.isUncounterable(gameData, entry.getCard())) {
                continue;
            }
            // Validate against the counterspell's target filter (e.g. creature-only, non-creature-only)
            if (targetLegalityService.checkSpellTargetOnStack(gameData, entry.getCard().getId(),
                    targetFilter, aiPlayerId).isPresent()) {
                continue;
            }
            // Evaluate how valuable this spell is — higher mana value = bigger threat
            double value = evaluateSpellOnStack(gameData, entry);
            if (value > bestValue) {
                bestValue = value;
                bestTarget = entry;
            }
        }

        return bestTarget != null ? bestTarget.getCard().getId() : null;
    }

    /**
     * Evaluates how valuable/threatening a spell on the stack is. Used to decide which
     * spell is most worth countering. Creatures are scored by their combat stats plus
     * mana value, non-creature spells by mana value as a proxy for impact.
     */
    private double evaluateSpellOnStack(GameData gameData, StackEntry entry) {
        Card card = entry.getCard();
        double manaValueScore = gameData.manaValueOf(card) * 3.0;

        if (entry.getEntryType() == StackEntryType.CREATURE_SPELL) {
            int power = card.getPower() != null ? card.getPower() : 0;
            int toughness = card.getToughness() != null ? card.getToughness() : 0;
            return manaValueScore + power * 3.0 + toughness * 1.5;
        }

        return manaValueScore;
    }

    /**
     * True when the spell must go through {@link #chooseMultiTargets} instead of the
     * single-target {@link #chooseTarget}: either it declares several target groups, or its
     * one group accepts more than one target ("up to N" spells like Feeling of Dread, which
     * previously took the single-target path and always submitted just one target).
     * X-scaled targeting (target count decided with X elsewhere), the assignment group of a
     * divided-damage spell, and stack-targeting spells keep their existing paths. A divided-damage
     * spell whose separate group accepts multiple targets still uses this path for that group.
     *
     * <p>So does a spell that charges mana per extra target (Fireball's {@code
     * additionalCostPerExtraTarget} or Setessan Tactics's {@code additionalManaCostPerExtraTarget}):
     * the AI's affordability check prices a cast by its mana cost and X alone, so every target past
     * the first would be mana it never taps and the engine would reject the cast. Those spells take
     * the single-target line — one target, no extra cost, and for an evenly divided burn spell the
     * hardest hit available.
     *
     * <p>A spell whose one group exists only for its own alternative cost (Planar Outburst's awaken
     * land) also takes this path: {@link #chooseMultiTargets} gives that group no targets, while the
     * single-target line would offer its land and the engine would reject the cast.
     *
     * <p>So does a gift spell that allows fewer targets when the gift isn't promised (Sazacap's Brew's
     * "if the gift was promised, target creature you control", Wear Down's second artifact): the AI
     * never promises a gift, and the group-by-group line leaves those targets unchosen.
     */
    boolean needsMultiTargetSelection(Card card) {
        return !EffectResolution.isTargetlessPermanentSpell(card) && selectsTargetsGroupByGroup(card);
    }

    /**
     * Whether a permanent spell whose only targets belong to its ETB abilities is worth casting now.
     * Those abilities pick their targets as they trigger (CR 603.3d); this previews that pick, so the
     * AI still holds back a creature whose targeted ETB would have nothing worth targeting.
     */
    boolean hasWorthwhileEtbTargets(GameData gameData, Card card, UUID aiPlayerId) {
        if (!EffectResolution.targetsOnlyWithEtbAbilities(card) || targetsOnlyForUnpaidCosts(card)) {
            return true;
        }
        if (selectsTargetsGroupByGroup(card)) {
            return choosePreferredMultiTargets(gameData, card, aiPlayerId, null, null) != null;
        }
        if (EffectResolution.needsTarget(card.getCastingCostsAndSpellEffects(),
                card.getOwnEntryEffectsSureToTrigger(), false, false)) {
            return chooseTarget(gameData, card, aiPlayerId) != null;
        }
        return true;
    }

    /**
     * Whether a spell with X returning "up to" a number of target cards from its caster's graveyard to the battlefield
     * finds one with this X, as the AI doesn't cast it for nothing. True for any other spell.
     */
    boolean findsCardsToReturn(GameData gameData, Card card, UUID aiPlayerId, int xValue) {
        return card.getSpellEffects().stream()
                .filter(ReturnTargetCardsFromGraveyardToBattlefieldEffect.class::isInstance)
                .map(ReturnTargetCardsFromGraveyardToBattlefieldEffect.class::cast)
                .allMatch(returned -> gameQueryService.targetableGraveyardCards(gameData, aiPlayerId, aiPlayerId)
                        .stream().anyMatch(candidate -> predicateEvaluationService.matchesCardPredicate(candidate,
                                returned.filter(), card.getId(), gameData, aiPlayerId, null, null, xValue)));
    }

    /**
     * Whether the card's ETB abilities that need a target trigger only if an optional cost was paid that the AI never
     * pays: "when this enters, if it was kicked, destroy target artifact" won't trigger, so there is no target to wait
     * for.
     */
    private static boolean targetsOnlyForUnpaidCosts(Card card) {
        boolean waitsForUnpaidCost = false;
        for (TriggeredAbility ability : card.getOwnEntryAbilities()) {
            Condition interveningIf = ability.options().interveningIf();
            if (interveningIf instanceof Kicked || interveningIf instanceof CollectEvidenceCostPaid
                    || interveningIf instanceof GiftPromised) {
                waitsForUnpaidCost = true;
            } else if (EffectResolution.needsTarget(List.of(),
                    ability.ownEntryEffects().stream().map(EffectRegistration::effect).toList(), false, false)) {
                return false;
            }
        }
        return waitsForUnpaidCost;
    }

    private boolean selectsTargetsGroupByGroup(Card card) {
        List<TargetGroup> groups = castTimeTargetGroups(card);
        if (groups.size() > 1) {
            return true;
        }
        if (groups.stream().anyMatch(group -> card.isTargetGroupOnlyForAlternateCost(group.getIndex()))) {
            // Planar Outburst's only group is awaken's land: the group-by-group line skips it, so the
            // spell is cast for its mana cost with no target instead of offering that land.
            return true;
        }
        if (maxTargetsWithoutGift(card) < card.getMaxTargets()) {
            // Valley Rally's only group is its gift's creature: unpromised, the spell is cast with no target.
            return true;
        }
        if (groups.size() < card.getTargetGroups().size()) {
            // A spell whose other groups belong to its triggered or reflexive abilities: its one cast-time target
            // (what an Aura enchants) is chosen on the single-target line.
            return false;
        }
        if (groups.size() == 1 && EffectResolution.needsDamageDistribution(card)) {
            TargetGroup group = groups.getFirst();
            boolean separateFromDistribution = findEffectsForTargetGroup(card, group.getIndex()).stream()
                    .noneMatch(this::isAmountDistributionEffect);
            return separateFromDistribution && card.getMaxTargets() > 1;
        }
        return groups.size() == 1
                && card.getMaxTargets() > 1
                && card.getAdditionalCostPerExtraTarget() <= 0
                && (card.getAdditionalManaCostPerExtraTarget() == null
                        || card.getAdditionalManaCostPerExtraTarget().isEmpty())
                && !card.hasXScaledTargets()
                && !EffectResolution.needsDamageDistribution(card)
                && !EffectResolution.needsSpellTarget(card);
    }

    /**
     * The target groups chosen while the card is cast. An Aura spell's target is the one its enchant
     * ability defines (CR 303.4a), its first group; its other groups belong to its triggered abilities
     * (Grafted Growth's "when this Aura enters, put a +1/+1 counter on target creature"), whose targets
     * are chosen as they're put on the stack (CR 603.3d), unless one of its spell effects is bound to them.
     * The engine rejects an Aura spell cast with any of those trigger targets.
     * Nor are an instant's or sorcery's groups that a triggered or reflexive ability chooses the spell's
     * ({@link Card#isTargetGroupOfAnotherAbility}).
     */
    private List<TargetGroup> castTimeTargetGroups(Card card) {
        if (!card.isAura()) {
            return card.getTargetGroups().stream()
                    .filter(group -> !card.isTargetGroupOfAnotherAbility(group.getIndex()))
                    .toList();
        }
        List<CardEffect> spellEffects = card.getCastingCostsAndSpellEffects();
        return card.getTargetGroups().stream()
                .filter(group -> group.getIndex() == 0 || spellEffects.stream()
                        .anyMatch(effect -> card.isEffectBoundToTargetGroup(effect, group.getIndex())))
                .toList();
    }

    /** Whether {@code card} declares no target group and one of its spell effects itself targets a graveyard card. */
    boolean hasUngroupedGraveyardTarget(Card card) {
        return card.getTargetGroups().isEmpty() && card.getCastingCostsAndSpellEffects().stream()
                .anyMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));
    }

    /**
     * Returns whether every declared spell-target group selects graveyard cards. These targets
     * must be recomputed after an X value is chosen because their filters may depend on X.
     */
    boolean hasOnlyGroupedGraveyardTargets(Card card) {
        return !EffectResolution.isTargetlessPermanentSpell(card)
                && !card.getTargetGroups().isEmpty()
                && card.getTargetGroups().stream()
                .allMatch(group -> group.getFilter() instanceof GraveyardCardPredicateTargetFilter);
    }

    boolean needsXScaledTargetSelection(GameData gameData, Card card) {
        ManaCost cost = gameData.manaCostOf(card);
        return !EffectResolution.isTargetlessPermanentSpell(card)
                && card.hasXScaledTargets()
                && cost != null
                && cost.hasX();
    }

    /**
     * Chooses X and the targets of a spell whose target count scales with X. When the spell divides an
     * amount among those X targets, the objects in {@code distributionAssignments} are those targets
     * (CR 601.2d), so X becomes their number — at most {@code preferredXValue}, keeping the first
     * assigned objects that are legal targets at that X and moving the dropped objects' share onto the last one kept.
     */
    XScaledTargetSelection chooseXScaledTargets(GameData gameData, Card card, UUID aiPlayerId,
                                                 int preferredXValue,
                                                 Map<UUID, Integer> distributionAssignments) {
        if (distributionAssignments == null) {
            return chooseXScaledTargets(gameData, card, aiPlayerId, preferredXValue);
        }
        Map<UUID, Integer> fitted = Map.of();
        for (int xValue = Math.min(preferredXValue, distributionAssignments.size()); xValue >= 1; xValue--) {
            int announcedX = xValue;
            Map<UUID, Integer> atX = fitDistributionToTargetCount(distributionAssignments, xValue,
                    targetId -> canTargetAllAtX(gameData, card, aiPlayerId, List.of(targetId), announcedX));
            if (atX.size() == xValue) {
                fitted = atX;
                break;
            }
        }
        if (fitted.isEmpty()) {
            return null;
        }
        List<UUID> otherTargets = chooseMultiTargetsAfterDistribution(gameData, card, aiPlayerId, fitted);
        if (otherTargets == null) {
            return null;
        }
        return new XScaledTargetSelection(fitted.size(), otherTargets, fitted);
    }

    private static Map<UUID, Integer> fitDistributionToTargetCount(Map<UUID, Integer> assignments,
                                                                   int maxTargets, Predicate<UUID> legal) {
        Map<UUID, Integer> fitted = new LinkedHashMap<>();
        UUID lastKept = null;
        int dropped = 0;
        for (Map.Entry<UUID, Integer> entry : assignments.entrySet()) {
            if (fitted.size() < maxTargets && legal.test(entry.getKey())) {
                fitted.put(entry.getKey(), entry.getValue());
                lastKept = entry.getKey();
            } else {
                dropped += entry.getValue();
            }
        }
        if (lastKept != null && dropped > 0) {
            fitted.merge(lastKept, dropped, Integer::sum);
        }
        return fitted;
    }

    /** Whether each payment of {@code card}'s repeatable cost gives the spell one target more (Primitive Justice). */
    boolean paysForMoreTargets(Card card) {
        return card.hasXScaledTargets()
                && card.getCastingCosts().stream().anyMatch(RepeatableAdditionalManaCost.class::isInstance);
    }

    XScaledTargetSelection chooseXScaledTargets(GameData gameData, Card card, UUID aiPlayerId,
                                                 int preferredXValue) {
        int maximumX = paysForMoreTargets(card) ? 1 : preferredXValue;
        for (int xValue = maximumX; xValue >= 1; xValue--) {
            List<UUID> targets = chooseMultiTargets(gameData, card, aiPlayerId, xValue);
            if (targets != null && (!targets.isEmpty() || !EffectResolution.needsTarget(card))) {
                return new XScaledTargetSelection(xValue, targets);
            }
        }
        return null;
    }

    /**
     * Chooses the graveyard card a spell with an {@linkplain #hasUngroupedGraveyardTarget ungrouped graveyard target}
     * is cast with: the one with the greatest mana value, none for "up to one" when there is no legal card; null when
     * the spell must have a target and there is none.
     */
    SpellTargetSelection chooseUngroupedGraveyardTarget(GameData gameData, Card card, UUID aiPlayerId) {
        List<Card> graveyardCandidates = findValidGraveyardTargets(gameData, card, aiPlayerId);
        UUID graveyardTarget = graveyardCandidates.stream()
                .max(Comparator.comparingInt((Card ranked) -> gameData.manaValueOf(ranked)))
                .map(Card::getId)
                .orElse(null);

        boolean graveyardTargetRequired = card.getCastingCostsAndSpellEffects().stream()
                .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD))
                .map(this::unwrapConditionalEffect)
                .anyMatch(effect -> !(effect instanceof ReturnCardFromGraveyardEffect returnEffect)
                        || !returnEffect.upTo());
        return graveyardTarget == null && graveyardTargetRequired ? null
                : new SpellTargetSelection(graveyardTarget, List.of());
    }

    private CardEffect unwrapConditionalEffect(CardEffect effect) {
        return effect instanceof ConditionalEffect conditional ? conditional.wrapped() : effect;
    }

    /**
     * Selects targets for multi-target spells (several target groups, or one group that
     * accepts several targets). Returns the flat target list in group order, or null if
     * a group's mandatory targets cannot be satisfied. A group whose effects all wait on the
     * card's own alternative cost ({@link Card#isTargetGroupOnlyForAlternateCost}) gets no
     * targets: the AI doesn't pay such a cost, so the engine rejects any target in it. The AI never
     * promises a gift either, so a group that exists only for the gift gets no targets and the
     * total stays within what the spell allows without the gift.
     *
     * <p>When an opponent's permanent makes the spell target a Flagbearer if able, the first group that can take one
     * without aiming at the wrong side does, and the result is null when no group can.
     */
    List<UUID> chooseMultiTargets(GameData gameData, Card card, UUID aiPlayerId) {
        return chooseMultiTargets(gameData, card, aiPlayerId, null);
    }

    /**
     * Selects multi-target groups using the announced X for X-dependent target filters and for the mana value the
     * spell will have on the stack (CR 202.3e), which protection from mana values reads: Winter Blast with X 2 can't
     * target Mistmeadow Skulk.
     */
    List<UUID> chooseMultiTargets(GameData gameData, Card card, UUID aiPlayerId, Integer xValue) {
        return xValue == null ? chooseMultiTargetsAtX(gameData, card, aiPlayerId, null)
                : GameQueryService.withSpellCastX(card.getId(), xValue,
                        () -> chooseMultiTargetsAtX(gameData, card, aiPlayerId, xValue));
    }

    /**
     * Whether {@code card}, cast with {@code xValue} announced for X, may target every permanent among
     * {@code targetIds}: X counts toward its mana value on the stack (CR 202.3e), which protection from mana values
     * reads. Whether they are the kind of target it asks for isn't judged.
     */
    boolean canTargetAllAtX(GameData gameData, Card card, UUID aiPlayerId, Collection<UUID> targetIds, int xValue) {
        List<Permanent> targets = targetIds.stream()
                .map(targetId -> gameQueryService.findPermanentById(gameData, targetId))
                .filter(Objects::nonNull)
                .toList();
        if (targets.isEmpty()) {
            return true;
        }
        TargetSource spell = targetabilityService.spell(gameData, card, aiPlayerId);
        return GameQueryService.withSpellCastX(card.getId(), xValue, () -> targets.stream()
                .allMatch(target -> targetabilityService.reason(gameData, target, spell).isEmpty()));
    }

    private List<UUID> chooseMultiTargetsAtX(GameData gameData, Card card, UUID aiPlayerId, Integer xValue) {
        List<UUID> preferred = choosePreferredMultiTargets(gameData, card, aiPlayerId, xValue, null);
        if (preferred == null || mayTargetBesideFlagbearers(gameData, card, preferred, aiPlayerId, xValue)) {
            return preferred;
        }
        for (TargetGroup group : castTimeTargetGroups(card)) {
            List<UUID> targets = choosePreferredMultiTargets(gameData, card, aiPlayerId, xValue, group);
            if (targets != null && !targets.isEmpty()
                    && mayTargetBesideFlagbearers(gameData, card, targets, aiPlayerId, xValue)) {
                return targets;
            }
        }
        return null;
    }

    /**
     * The targets the AI likes best for {@code card}'s groups, whether or not they meet a requirement to target a
     * Flagbearer. {@code flagbearerGroup} takes Flagbearers ahead of better targets; {@code null} for no group.
     */
    private List<UUID> choosePreferredMultiTargets(GameData gameData, Card card, UUID aiPlayerId, Integer xValue,
                                                   TargetGroup flagbearerGroup) {
        return chooseMultiTargets(gameData, card, aiPlayerId, Set.of(), 0, Set.of(), xValue, flagbearerGroup);
    }

    /**
     * Selects the target groups that are not represented by an amount-assignment map. The
     * assignment targets are reserved when cross-group sharing is not allowed, so the ordinary
     * groups remain distinct from them when the engine combines both target channels for validation.
     */
    List<UUID> chooseMultiTargetsAfterDistribution(GameData gameData, Card card, UUID aiPlayerId,
                                                    Map<UUID, Integer> distributionAssignments) {
        Set<UUID> assignedTargets = distributionAssignments == null
                ? Set.of() : distributionAssignments.keySet();
        Set<Integer> assignedTargetGroups = new HashSet<>();
        for (TargetGroup spellTarget : card.getTargetGroups()) {
            if (findEffectsForTargetGroup(card, spellTarget.getIndex()).stream()
                    .anyMatch(this::isAmountDistributionEffect)) {
                assignedTargetGroups.add(spellTarget.getIndex());
            }
        }
        Set<UUID> reservedTargets = card.isAllowSharedTargets() ? Set.of() : assignedTargets;
        return chooseMultiTargets(gameData, card, aiPlayerId, reservedTargets,
                assignedTargets.size(), assignedTargetGroups, null, null);
    }

    /**
     * Selects target groups outside an amount assignment and places them in the channel expected by
     * the engine: one ordinary target uses {@code targetId}, while multiple groups or a group that
     * accepts multiple targets uses {@code targetIds}.
     */
    SpellTargetSelection chooseTargetsAfterDistribution(GameData gameData, Card card, UUID aiPlayerId,
                                                         Map<UUID, Integer> distributionAssignments) {
        List<UUID> selectedTargets = chooseMultiTargetsAfterDistribution(
                gameData, card, aiPlayerId, distributionAssignments);
        if (selectedTargets == null) {
            return null;
        }
        if (needsMultiTargetSelection(card) || selectedTargets.size() > 1) {
            return new SpellTargetSelection(null, selectedTargets);
        }
        UUID targetId = selectedTargets.isEmpty() ? null : selectedTargets.getFirst();
        return new SpellTargetSelection(targetId, List.of());
    }

    private List<UUID> chooseMultiTargets(GameData gameData, Card card, UUID aiPlayerId,
                                           Set<UUID> reservedTargets,
                                           int separatelySelectedTargetCount,
                                           Set<Integer> skippedTargetGroups,
                                           Integer xValue,
                                           TargetGroup flagbearerGroup) {
        UUID opponentId = AiUtils.getOpponentId(gameData, aiPlayerId);
        List<TargetGroup> spellTargets = castTimeTargetGroups(card);
        List<UUID> result = new ArrayList<>();
        Set<UUID> alreadyChosen = new HashSet<>(reservedTargets);
        int maxTargetsAffordable = Math.min(maxTargetsWithoutGift(card),
                maxTargetsAffordableWithAdditionalLife(gameData, card, aiPlayerId));
        int maxAdditionalTargetsAffordable = Math.max(0,
                maxTargetsAffordable - separatelySelectedTargetCount);

        for (TargetGroup st : spellTargets) {
            // The AI never pays an alternative cost that gates a target group's effects (awaken's
            // "target land you control"), and without it the engine allows that group no targets.
            // Likewise for a gift the AI doesn't promise: a spell whose gift wasn't promised ignores the
            // targets only that gift asks for (Sazacap's Brew's "target creature you control").
            if (skippedTargetGroups.contains(st.getIndex())
                    || card.isTargetGroupOnlyForAlternateCost(st.getIndex())
                    || isTargetGroupOnlyWhenGiftPromised(card, st)) {
                continue;
            }
            int effectiveMaxTargets = targetLegalityService.getEffectiveMaxTargetsForGroup(
                    gameData, card, aiPlayerId, null, st, xValue != null ? xValue : 0);
            effectiveMaxTargets = Math.min(effectiveMaxTargets,
                    Math.max(0, maxAdditionalTargetsAffordable - result.size()));
            int effectiveMinTargets = st.isXScaled() && xValue != null
                    ? Math.min(xValue, st.getMinTargets())
                    : st.isXScaled() ? 0 : st.getMinTargets();
            List<CardEffect> groupEffects = findEffectsForTargetGroup(card, st.getIndex());

            boolean wantsPlayer = groupEffects.stream().anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.PLAYER))
                    || targetFilterAllowsPlayer(st.getFilter());
            boolean wantsPermanent = groupEffects.stream().anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.PERMANENT))
                    || targetFilterAllowsPermanent(st.getFilter());

            if (st.getFilter() instanceof GraveyardCardPredicateTargetFilter graveyardFilter) {
                // Cards an X still to be announced limits, and those of a spell that targets nothing else, are
                // chosen as the cast asks for them.
                boolean askedLater = xValue == null && (hasOnlyGroupedGraveyardTargets(card)
                        || gameData.manaCostOf(card) != null && gameData.manaCostOf(card).hasX());
                List<UUID> chosen = askedLater ? List.of()
                        : pickGraveyardTargetsForGroup(
                                gameData, card, aiPlayerId, graveyardFilter, effectiveMaxTargets,
                                alreadyChosen, xValue == null ? 0 : xValue);
                if (chosen.size() < effectiveMinTargets) {
                    return null;
                }
                result.addAll(chosen);
                alreadyChosen.addAll(chosen);
            } else if (wantsPlayer && !wantsPermanent) {
                if (effectiveMaxTargets == 0) {
                    if (effectiveMinTargets > 0) {
                        return null;
                    }
                    continue;
                }
                List<UUID> chosen = new ArrayList<>();
                Set<UUID> unavailable = card.isAllowSharedTargets()
                        ? new HashSet<>()
                        : new HashSet<>(alreadyChosen);
                while (chosen.size() < effectiveMaxTargets) {
                    unavailable.addAll(chosen);
                    UUID player = pickPlayerTargetForGroup(
                            gameData, card, aiPlayerId, opponentId, st.getFilter(), groupEffects,
                            unavailable, false, chosen.size() >= effectiveMinTargets);
                    if (player == null) {
                        break;
                    }
                    chosen.add(player);
                }
                if (chosen.size() < effectiveMinTargets) {
                    return null; // Mandatory targets cannot be satisfied
                }
                result.addAll(chosen);
                alreadyChosen.addAll(chosen);
            } else if (wantsPermanent) {
                List<UUID> chosen = pickPermanentTargetsForGroup(gameData, card, aiPlayerId, opponentId,
                        st, effectiveMaxTargets, alreadyChosen, groupEffects, st == flagbearerGroup);
                if (chosen.size() < effectiveMinTargets && wantsPlayer) {
                    UUID player = pickPlayerTargetForGroup(
                            gameData, card, aiPlayerId, opponentId, st.getFilter(), groupEffects,
                            alreadyChosen, card.isAllowSharedTargets(), false);
                    if (player != null
                            && !chosen.contains(player) && chosen.size() < effectiveMaxTargets) {
                        chosen.add(player);
                    }
                }
                if (st == flagbearerGroup && wantsPlayer && !chosen.isEmpty()
                        && chosen.stream().noneMatch(id -> isFlagbearer(gameData, id))) {
                    UUID player = pickPlayerTargetForGroup(
                            gameData, card, aiPlayerId, opponentId, st.getFilter(), groupEffects,
                            alreadyChosen, card.isAllowSharedTargets(), true);
                    if (player != null && isFlagbearer(gameData, player)) {
                        chosen.set(chosen.size() - 1, player);
                    }
                }
                if (chosen.size() < effectiveMinTargets) {
                    return null; // Mandatory targets cannot be satisfied
                }
                result.addAll(chosen);
                alreadyChosen.addAll(chosen);
            } else if (effectiveMinTargets > 0) {
                return null; // Mandatory target cannot be satisfied
            }
        }

        return result;
    }

    private List<UUID> pickGraveyardTargetsForGroup(
            GameData gameData,
            Card card,
            UUID aiPlayerId,
            GraveyardCardPredicateTargetFilter filter,
            int maxTargets,
            Set<UUID> alreadyChosen,
            Integer xValue) {
        if (maxTargets <= 0 || !gameQueryService.canGraveyardCardsBeTargeted(gameData)) {
            return List.of();
        }

        List<Card> candidates = getGraveyardCandidates(
                gameData, filter.scope(), aiPlayerId, AiUtils.getOpponentId(gameData, aiPlayerId)).stream()
                .filter(candidate -> card.isAllowSharedTargets() || !alreadyChosen.contains(candidate.getId()))
                .filter(candidate -> !gameQueryService.isLandCardTargetRestricted(
                        gameData, candidate, aiPlayerId))
                .filter(candidate -> filter.predicate() == null
                        || predicateEvaluationService.matchesCardPredicate(
                        candidate, filter.predicate(), card.getId(), gameData,
                        gameQueryService.findGraveyardOwnerById(gameData, candidate.getId()),
                        null, null, xValue))
                .sorted(Comparator.comparingInt((Card ranked) -> gameData.manaValueOf(ranked)).reversed())
                .toList();

        return candidates.stream()
                .limit(maxTargets)
                .map(Card::getId)
                .toList();
    }

    private boolean isAmountDistributionEffect(CardEffect effect) {
        if (effect == null) {
            return false;
        }
        if (EffectResolution.distributesAmountsAmongTargets(effect)) {
            return true;
        }
        if (effect instanceof ConditionalReplacementEffect replacement) {
            return replacement.baseEffect() != null
                    && replacement.upgradedEffect() != null
                    && EffectResolution.distributesAmountsAmongTargets(replacement.baseEffect())
                    && EffectResolution.distributesAmountsAmongTargets(replacement.upgradedEffect());
        }
        return false;
    }

    /**
     * Whether the target group exists only for the spell's gift, so a cast without it chooses none:
     * every spell effect bound to it waits on the gift having been promised, and it needs no target
     * otherwise. A group that needs one either way is still chosen, because another effect may use its
     * target (Longstalk Brawl's creature you control gets a counter only with the gift, but always fights).
     */
    private boolean isTargetGroupOnlyWhenGiftPromised(Card card, TargetGroup group) {
        if (group.getMinTargets() > 0) {
            return false;
        }
        List<CardEffect> bound = card.getCastingCostsAndSpellEffects().stream()
                .filter(effect -> card.isEffectBoundToTargetGroup(effect, group.getIndex()))
                .toList();
        return !bound.isEmpty() && bound.stream().allMatch(effect ->
                effect instanceof ConditionalEffect conditional
                        && conditional.condition() instanceof GiftPromised);
    }

    /**
     * The most targets the spell allows when its gift isn't promised — the engine's limit for a cast
     * like the AI's, which never promises one. Unlimited for a spell without gift.
     */
    private int maxTargetsWithoutGift(Card card) {
        return card.getStaticEffects().stream()
                .filter(GiftEffect.class::isInstance)
                .map(GiftEffect.class::cast)
                .mapToInt(GiftEffect::maxTargetsWithoutGift)
                .min()
                .orElse(Integer.MAX_VALUE);
    }

    private int maxTargetsAffordableWithAdditionalLife(GameData gameData, Card card, UUID playerId) {
        int lifeCostPerTarget = card.getAdditionalLifeCostPerTarget();
        if (lifeCostPerTarget <= 0) {
            return Integer.MAX_VALUE;
        }
        return Math.max(0, gameData.getLife(playerId) / lifeCostPerTarget);
    }

    static boolean targetFilterAllowsPlayer(TargetFilter targetFilter) {
        return targetFilter instanceof AnyTargetPredicateTargetFilter
                || targetFilter instanceof PlayerPredicateTargetFilter;
    }

    static boolean targetFilterAllowsPermanent(TargetFilter targetFilter) {
        return targetFilter instanceof AnyTargetPredicateTargetFilter
                || targetFilter instanceof ControlledPermanentPredicateTargetFilter
                || targetFilter instanceof OwnedPermanentPredicateTargetFilter
                || targetFilter instanceof PermanentPredicateTargetFilter;
    }

    /**
     * Returns all effects on the card that are mapped to the given target group index.
     */
    private List<CardEffect> findEffectsForTargetGroup(Card card, int targetIndex) {
        List<CardEffect> result = new ArrayList<>();
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (card.getEffectTargetIndex(effect) == targetIndex) {
                result.add(effect);
            }
        }
        for (CardEffect effect : card.getOwnEntryEffects()) {
            if (card.getEffectTargetIndex(effect) == targetIndex) {
                result.add(effect);
            }
        }
        return result;
    }

    /**
     * Picks a player target for a multi-target group. Targets self for effects that benefit their target player
     * ({@link #benefitsItsTargetPlayer}), opponent for harmful effects. {@code minimumMet} says the group already has
     * its minimum: a beneficial group then takes no opponent ("any number of target players each gain 6 life" targets
     * the AI alone).
     */
    private UUID pickPlayerTargetForGroup(GameData gameData, Card card, UUID aiPlayerId, UUID opponentId,
                                          TargetFilter groupFilter, List<CardEffect> effects,
                                          Set<UUID> alreadyChosen, boolean allowSharedTargets, boolean minimumMet) {
        boolean isBeneficial = effects.stream().anyMatch(AiTargetSelector::benefitsItsTargetPlayer);

        TargetSource spell = targetabilityService.spell(gameData, card, aiPlayerId);
        UUID preferred = isBeneficial ? aiPlayerId : opponentId;
        UUID fallback = isBeneficial ? opponentId : aiPlayerId;

        if (isAvailablePlayerTarget(preferred, alreadyChosen, allowSharedTargets)
                && validTargetService.isValidMultiTargetPlayer(gameData, spell, preferred, groupFilter)) {
            return preferred;
        }
        if (isBeneficial && minimumMet) {
            return null;
        }
        if (isAvailablePlayerTarget(fallback, alreadyChosen, allowSharedTargets)
                && validTargetService.isValidMultiTargetPlayer(gameData, spell, fallback, groupFilter)) {
            return fallback;
        }
        return null;
    }

    /**
     * Whether {@code effect} helps the player it targets, so the AI targets itself with it: an extra turn, or a life
     * gain for a target player.
     */
    static boolean benefitsItsTargetPlayer(CardEffect effect) {
        return effect instanceof ExtraTurnEffect
                || effect instanceof LifeGainEffect gain && !gain.gainsNoLife()
                && gain.lifeGainingPlayer() instanceof PlayerSubject.TargetPlayer;
    }

    private boolean isAvailablePlayerTarget(UUID playerId, Set<UUID> alreadyChosen,
                                            boolean allowSharedTargets) {
        return playerId != null && (allowSharedTargets || !alreadyChosen.contains(playerId));
    }

    /**
     * Picks up to {@code maxTargets} permanents for one multi-target group, using the
     * group's filter. The group's {@link TargetPolarity} decides which board to draw from:
     * harmful (and unclassified) groups take the opponent's most threatening valid
     * permanents, beneficial groups the AI's own best. Optional targets beyond the group's
     * minimum are never padded from the other board — an "up to N" tap spell taps as many
     * opponent creatures as it legally can and stops, instead of filling the quota with the
     * AI's own permanents. Only an unmet minimum forces picks from the other board (best
     * candidate first, e.g. Pounce's own-fighter group choosing the AI's strongest creature).
     * A "for each player" restriction is the other exception: the engine rejects an announcement
     * that leaves out a player who controls a legal target (Guff Rewrites History's "for each
     * player, choose ... target ... that player controls"), so such a group also takes one
     * target from the other board whenever it has one. With {@code flagbearersFirst} the Flagbearers of a board
     * come before its better targets.
     */
    private List<UUID> pickPermanentTargetsForGroup(GameData gameData, Card card, UUID aiPlayerId,
                                                    UUID opponentId, TargetGroup st, int maxTargets,
                                                    Set<UUID> alreadyChosen, List<CardEffect> groupEffects,
                                                    boolean flagbearersFirst) {
        TargetFilter groupFilter = st.getFilter();
        boolean beneficial = polarityClassifier.classifyGroup(gameData, groupEffects, aiPlayerId)
                == TargetPolarity.BENEFICIAL;
        UUID preferredBoard = beneficial ? aiPlayerId : opponentId;
        UUID fallbackBoard = beneficial ? opponentId : aiPlayerId;

        Predicate<Permanent> allowed = choosesCreatureType(groupEffects)
                ? bestCreatureTypeForGroup(gameData, card, aiPlayerId, opponentId, groupFilter, groupEffects,
                        preferredBoard, fallbackBoard, maxTargets, alreadyChosen)
                : permanent -> true;
        List<UUID> chosen = new ArrayList<>();
        takeGroupTargets(gameData, card, aiPlayerId, opponentId, groupFilter, groupEffects, preferredBoard,
                maxTargets, alreadyChosen, chosen, allowed, flagbearersFirst);
        if (requiresTargetFromEachBoard(card.getMultiTargetConstraint())) {
            takeGroupTargets(gameData, card, aiPlayerId, opponentId, groupFilter, groupEffects, fallbackBoard,
                    maxTargets, alreadyChosen, chosen, allowed, flagbearersFirst);
        } else if (chosen.size() < st.getMinTargets()) {
            takeGroupTargets(gameData, card, aiPlayerId, opponentId, groupFilter, groupEffects, fallbackBoard,
                    Math.min(st.getMinTargets(), maxTargets), alreadyChosen, chosen, allowed, flagbearersFirst);
        }
        return chosen;
    }

    /**
     * The test for the creatures of the one type a group's targets are best chosen by, for a spell that has its caster
     * choose a creature type its targets must all have (Selective Snare): the type that gives the group the most
     * targets on the preferred board, and among equals that of the best target. Passes nothing when no legal target
     * has a creature type.
     */
    private Predicate<Permanent> bestCreatureTypeForGroup(GameData gameData, Card card, UUID aiPlayerId,
                                                          UUID opponentId, TargetFilter groupFilter,
                                                          List<CardEffect> groupEffects,
                                                          UUID preferredBoard, UUID fallbackBoard, int maxTargets,
                                                          Set<UUID> alreadyChosen) {
        List<UUID> candidates = new ArrayList<>();
        for (UUID board : Arrays.asList(preferredBoard, fallbackBoard)) {
            takeGroupTargets(gameData, card, aiPlayerId, opponentId, groupFilter, groupEffects, board,
                    Integer.MAX_VALUE, alreadyChosen, candidates, permanent -> true, false);
        }
        Set<CardSubtype> types = new LinkedHashSet<>();
        for (UUID candidate : candidates) {
            gameQueryService.effectiveCreatureSubtypes(gameData,
                            gameQueryService.findPermanentById(gameData, candidate)).stream()
                    .filter(CardSubtype.rulesCreatureTypes()::contains)
                    .sorted()
                    .forEach(types::add);
        }

        Predicate<Permanent> best = permanent -> false;
        int mostTargets = -1;
        for (CardSubtype type : types) {
            Predicate<Permanent> ofType = permanent ->
                    gameQueryService.effectiveCreatureSubtypes(gameData, permanent).contains(type);
            List<UUID> preferred = new ArrayList<>();
            takeGroupTargets(gameData, card, aiPlayerId, opponentId, groupFilter, groupEffects, preferredBoard,
                    maxTargets, alreadyChosen, preferred, ofType, false);
            if (preferred.size() > mostTargets) {
                mostTargets = preferred.size();
                best = ofType;
            }
        }
        return best;
    }

    /**
     * Whether the constraint obliges the announcement to include a target controlled by every
     * player (or every opponent) who controls one. The per-controller check in
     * {@link #satisfiesMultiTargetConstraint} keeps the extra board to a single pick, and the
     * group filter keeps an opponents-only group off the AI's own board.
     */
    private static boolean requiresTargetFromEachBoard(MultiTargetConstraint constraint) {
        return constraint != null && constraint.requiresTargetForEachPlayer();
    }

    /**
     * Appends the given board's valid group targets that pass {@code allowed} to {@code chosen}, best
     * priority first, until it holds {@code limit} targets or the board runs out of legal candidates. With
     * {@code flagbearersFirst} the Flagbearers among them come before all others.
     */
    private void takeGroupTargets(GameData gameData, Card card, UUID aiPlayerId, UUID opponentId,
                                  TargetFilter groupFilter, List<CardEffect> groupEffects, UUID boardOwner,
                                  int limit, Set<UUID> alreadyChosen, List<UUID> chosen, Predicate<Permanent> allowed,
                                  boolean flagbearersFirst) {
        if (boardOwner == null || chosen.size() >= limit) {
            return;
        }
        UUID boardOpponent = boardOwner.equals(aiPlayerId) ? opponentId : aiPlayerId;
        TargetSource spell = targetabilityService.spell(gameData, card, aiPlayerId);
        Comparator<Permanent> bestFirst = Comparator.comparingDouble(
                (Permanent p) -> generalTargetPriority(gameData, p, boardOwner, boardOpponent)).reversed();
        List<Permanent> candidates = gameData.playerBattlefields.getOrDefault(boardOwner, List.of()).stream()
                .filter(p -> (card.isAllowSharedTargets() || !alreadyChosen.contains(p.getId()))
                        && !chosen.contains(p.getId()))
                .filter(allowed)
                .filter(p -> validTargetService.isValidMultiTargetPermanent(gameData, spell, p, groupFilter,
                        groupEffects, null))
                .sorted(flagbearersFirst
                        ? Comparator.comparing((Permanent p) -> !gameQueryService.isFlagbearer(gameData, p))
                                .thenComparing(bestFirst)
                        : bestFirst)
                .toList();
        for (Permanent candidate : candidates) {
            if (chosen.size() >= limit) {
                return;
            }
            // Checked against picks this call already made as well as earlier groups' — the
            // restriction covers the whole chosen set, and a stream filter would only ever see
            // the state the pipeline started with.
            if (!satisfiesMultiTargetConstraint(gameData, card, candidate, alreadyChosen, chosen)) {
                continue;
            }
            chosen.add(candidate.getId());
        }
    }

    /**
     * Whether adding {@code candidate} to the targets chosen so far still satisfies the card's
     * cross-target restriction (CR 601.2c), which the per-position filters can't express. The
     * engine rejects an announcement that violates it, so a candidate failing this check must be
     * passed over rather than submitted.
     */
    private boolean satisfiesMultiTargetConstraint(GameData gameData, Card card, Permanent candidate,
                                                   Set<UUID> alreadyChosen, List<UUID> chosen) {
        MultiTargetConstraint constraint = card.getMultiTargetConstraint();
        if (constraint == null) {
            return true;
        }
        Set<UUID> chosenSoFar = new HashSet<>(alreadyChosen);
        chosenSoFar.addAll(chosen);
        if (constraint == MultiTargetConstraint.AT_MOST_TWO_CREATURES_AND_TWO_LANDS
                || constraint == MultiTargetConstraint.AT_MOST_TWO_CREATURES_AND_TWO_PLAYERS
                || constraint == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_AND_ONE_LAND
                || constraint == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_AND_ONE_PLANESWALKER) {
            List<UUID> trial = new ArrayList<>(chosenSoFar);
            trial.add(candidate.getId());
            return targetLegalityService.checkMultiTargetConstraint(gameData, constraint, trial).isEmpty();
        }
        if (constraint == MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER
                || constraint == MultiTargetConstraint.DIFFERENT_CONTROLLERS
                || constraint == MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE
                || constraint == MultiTargetConstraint.ONE_PER_OPPONENT
                || constraint == MultiTargetConstraint.ONE_PER_OPPONENT_IF_ABLE
                || constraint == MultiTargetConstraint.ONE_PER_PLAYER) {
            UUID candidateControllerId = gameQueryService.findPermanentController(gameData, candidate.getId());
            return chosenSoFar.stream()
                    .map(id -> gameQueryService.findPermanentController(gameData, id))
                    .noneMatch(candidateControllerId::equals);
        }
        for (UUID chosenId : chosenSoFar) {
            Permanent other = gameQueryService.findPermanentById(gameData, chosenId);
            UUID candidateControllerId = gameQueryService.findPermanentController(gameData, candidate.getId());
            if (other == null) {
                // A chosen player target imposes no permanent-to-permanent restriction, except for
                // "controlled by the first target", where that player is the required controller.
                if (constraint == MultiTargetConstraint.CONTROLLED_BY_FIRST_TARGET
                        && !chosenId.equals(candidateControllerId)) {
                    return false;
                }
                continue;
            }
            boolean compatible = switch (constraint) {
                case DISTINCT_TARGETS -> !chosenSoFar.contains(candidate.getId());
                case SHARE_CREATURE_TYPES -> gameQueryService.shareCreatureType(gameData, other, candidate);
                case SHARE_NO_CREATURE_TYPES -> !gameQueryService.shareCreatureType(gameData, other, candidate);
                case SHARE_TOUGHNESS -> gameQueryService.haveEqualToughness(gameData, other, candidate);
                case SHARE_ARTIFACT_CREATURE_OR_LAND_TYPE ->
                        gameQueryService.sharesArtifactCreatureOrLandType(gameData, other, candidate);
                case SHARE_ARTIFACT_OR_CREATURE_TYPE ->
                        gameQueryService.sharesArtifactOrCreatureType(gameData, other, candidate);
                case SHARE_CARD_TYPE -> gameQueryService.sharesCardType(gameData, other, candidate);
                case SHARE_PERMANENT_TYPE -> gameQueryService.sharesPermanentType(gameData, other, candidate);
                case CONTROLLED_BY_FIRST_TARGET -> java.util.Objects.equals(candidateControllerId,
                        gameQueryService.findPermanentController(gameData, other.getId()));
                case CONTROLLED_BY_PLAYER_DAMAGED_BY_FIRST_TARGET_THIS_COMBAT -> CombatHistory
                        .playersDealtCombatDamageBy(gameData.turnHistory(), other.getId())
                        .contains(candidateControllerId);
                case ATTACHED_TO_FIRST_TARGET -> java.util.Objects.equals(other.getId(), candidate.getAttachedTo());
                case BLOCKED_BY_FIRST_TARGET -> BlockHistory.attackersBlockedBy(gameData.turnHistory(), other.getId())
                        .contains(candidate.getId());
                case DIFFERENT_NAMES -> CardNames.allDifferent(List.of(
                        gameQueryService.namesOf(gameData, other), gameQueryService.namesOf(gameData, candidate)));
                case DIFFERENT_MANA_VALUES -> gameQueryService.getPermanentManaValue(gameData, other)
                        != gameQueryService.getPermanentManaValue(gameData, candidate);
                case MANA_VALUE_AT_MOST_FIRST_TARGET ->
                        gameQueryService.getPermanentManaValue(gameData, candidate)
                                <= gameQueryService.getPermanentManaValue(gameData, other);
                case POWER_AT_MOST_FIRST_TARGET -> gameQueryService.getEffectivePower(gameData, candidate)
                        <= gameQueryService.getEffectivePower(gameData, other);
                case AT_MOST_TWO_CREATURES_AND_TWO_LANDS, AT_MOST_TWO_CREATURES_AND_TWO_PLAYERS,
                     AT_MOST_ONE_ARTIFACT_ONE_CREATURE_AND_ONE_LAND, AT_MOST_ONE_PER_CONTROLLER, DIFFERENT_CONTROLLERS,
                     AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_AND_ONE_PLANESWALKER,
                     AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_ONE_PLANESWALKER_AND_ONE_LAND,
                     ONE_PER_CONTROLLER_IF_ABLE, ONE_PER_OPPONENT, ONE_PER_OPPONENT_IF_ABLE, ONE_PER_PLAYER,
                     AT_MOST_ONE_INSTANT_AND_ONE_SORCERY,
                     AT_MOST_ONE_PER_COLOR, SINGLE_GRAVEYARD -> true; // handled above
                case SAME_CREATURE_OR_LAND_TYPE_AS_FIRST_AURA_HOST ->
                        isAnotherPermanentOfAuraHostType(gameData, other, candidate);
            };
            if (!compatible) {
                return false;
            }
        }
        return true;
    }

    private boolean isAnotherPermanentOfAuraHostType(GameData gameData, Permanent aura, Permanent candidate) {
        if (aura == null || candidate == null || !aura.isAttached()) {
            return false;
        }
        Permanent host = gameQueryService.findPermanentById(gameData, aura.getAttachedTo());
        if (host == null || host.getId().equals(candidate.getId())) {
            return false;
        }
        return (gameQueryService.isCreature(gameData, host) && gameQueryService.isCreature(gameData, candidate))
                || (gameQueryService.isLand(gameData, host) && gameQueryService.isLand(gameData, candidate));
    }

    /** The permanents {@code card} could be cast targeting, as a test for a sweep over many of them. */
    Predicate<Permanent> validPermanentTargets(GameData gameData, Card card, UUID aiPlayerId) {
        TargetSource spell = targetabilityService.spell(gameData, card, aiPlayerId);
        return target -> isValidPermanentTarget(gameData, spell, target, null);
    }

    /** Whether {@code spell} could be cast targeting {@code target} with the X announced ({@code null}: not known). */
    private boolean isValidPermanentTarget(GameData gameData, TargetSource spell, Permanent target, Integer xValue) {
        Card card = spell.card();
        // Use the same full validation as the frontend UI (protection, hexproof, shroud,
        // target filter, and "any target" creature/planeswalker restriction)
        if (!validTargetService.isValidSpellPermanentTarget(gameData, spell, target, xValue)) {
            return false;
        }
        // Run the same @ValidatesTarget validators that spell casting uses
        TargetValidationContext ctx = new TargetValidationContext(gameData, target.getId(), null, card,
                xValue != null ? xValue : 0, spell.controllerId(), null);
        if (targetValidationService.checkEffectTargets(card.getCastingCostsAndSpellEffects(), ctx).isPresent()) {
            return false;
        }
        if (targetValidationService.checkEffectTargets(card.getOwnEntryEffects(), ctx).isPresent()) {
            return false;
        }
        return hasPossibleCastTimeCreatureType(gameData, card, target);
    }

    private boolean hasPossibleCastTimeCreatureType(GameData gameData, Card card, Permanent target) {
        if (!choosesCreatureType(card.getSpellEffects())) {
            return true;
        }
        return gameQueryService.isCreature(gameData, target)
                && !gameQueryService.effectiveCreatureSubtypes(gameData, target).isEmpty();
    }

    /** Whether one of {@code effects} has its spell's caster choose a creature type its targets must have. */
    private static boolean choosesCreatureType(List<CardEffect> effects) {
        return effects.stream().anyMatch(CardEffect::choosesTargetsCreatureType);
    }

    boolean isValidModalTarget(GameData gameData, Card card, List<CardEffect> modeEffects,
                               UUID targetId, UUID aiPlayerId) {
        return targetLegalityService.checkSpellTargeting(
                gameData, card, modeEffects, targetId, null, aiPlayerId, true, 0).isEmpty();
    }

    /**
     * Computes allowed target types using only the base (un-kicked) mode of effects.
     * AI never kicks spells, so this prevents including target types that are only
     * valid for the kicked mode (e.g. Fight with Fire's kicked mode can target players,
     * but the base mode only targets creatures).
     */
    Set<TargetType> computeBaseAllowedTargets(Card card) {
        Set<TargetType> result = EnumSet.noneOf(TargetType.class);
        if (card.isAura()) {
            if (card.isEnchantPlayer()) {
                result.add(TargetType.PLAYER);
            } else {
                result.add(TargetType.PERMANENT);
            }
        }
        List<CardEffect> baseSpellEffects = EffectResolution.resolveEffects(
                card.getCastingCostsAndSpellEffects(), false, null);
        for (CardEffect effect : baseSpellEffects) {
            TargetSpec spec = effect.targetSpec();
            if (spec.admits(TargetPredicate.Kind.PLAYER)) result.add(TargetType.PLAYER);
            if (spec.admits(TargetPredicate.Kind.PERMANENT)) result.add(TargetType.PERMANENT);
            if (EffectResolution.targetsSpellOnStack(effect)) result.add(TargetType.SPELL_ON_STACK);
            if (spec.admits(TargetPredicate.Kind.GRAVEYARD_CARD)) result.add(TargetType.GRAVEYARD);
            if (spec.admits(TargetPredicate.Kind.EXILED_CARD)) result.add(TargetType.EXILE);
        }
        List<CardEffect> baseEtbEffects = EffectResolution.resolveEffects(
                card.getOwnEntryEffects(), false, null);
        for (CardEffect effect : baseEtbEffects) {
            TargetSpec spec = effect.targetSpec();
            if (spec.admits(TargetPredicate.Kind.PLAYER)) result.add(TargetType.PLAYER);
            if (spec.admits(TargetPredicate.Kind.PERMANENT)) result.add(TargetType.PERMANENT);
        }
        return result;
    }

    /**
     * Picks a target for a spell or ETB whose effect is harmful to the targeted permanent
     * (damage, tap-down, debuff, forced attack, steal). Aims at the opponent's most
     * threatening legal permanent, then (for any-target damage) the opponent's face. Only a
     * mandatory target with no legal opponent choice (e.g. a damage ETB while the opponent's
     * board is empty) falls onto the AI's own board, giving up the least valuable permanent.
     */
    private UUID chooseHarmfulPermanentTarget(GameData gameData, Card card, UUID aiPlayerId, UUID opponentId,
                                              boolean canTargetOpponent) {
        List<Permanent> oppBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());
        UUID oppTarget = oppBattlefield.stream()
                .filter(validPermanentTargets(gameData, card, aiPlayerId))
                .max(Comparator.comparingDouble(p -> generalTargetPriority(gameData, p, opponentId, aiPlayerId)))
                .map(Permanent::getId)
                .orElse(null);
        if (oppTarget != null) {
            return oppTarget;
        }
        if (canTargetOpponent) {
            return opponentId;
        }
        List<Permanent> ownBattlefield = gameData.playerBattlefields.getOrDefault(aiPlayerId, List.of());
        return findRemovalCandidate(gameData, card, ownBattlefield, aiPlayerId, true);
    }

    private UUID chooseRemovalTarget(GameData gameData, Card card, UUID aiPlayerId, UUID opponentId) {
        // Search opponent's battlefield first
        List<Permanent> oppBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());
        UUID oppTarget = findRemovalCandidate(gameData, card, oppBattlefield, aiPlayerId, false);
        if (oppTarget != null) {
            return oppTarget;
        }

        // No legal opponent target — a mandatory target forces the removal onto the AI's
        // own board, so pick the least valuable legal permanent, not the best one.
        List<Permanent> ownBattlefield = gameData.playerBattlefields.getOrDefault(aiPlayerId, List.of());
        return findRemovalCandidate(gameData, card, ownBattlefield, aiPlayerId, true);
    }

    /**
     * Returns all valid permanent targets for an X spell whose target filter includes a mana-value
     * constraint, filtered to those reachable with an announced X from 1 up to maxAffordableX.
     */
    List<Permanent> findValidPermanentTargetsForManaValueX(GameData gameData, Card card,
                                                            UUID aiPlayerId, int maxAffordableX) {
        UUID opponentId = AiUtils.getOpponentId(gameData, aiPlayerId);
        TargetSource spell = targetabilityService.spell(gameData, card, aiPlayerId);
        List<Permanent> result = new ArrayList<>();
        boolean exactX = AiUtils.hasManaValueEqualsXTarget(card);
        // Search opponent's battlefield first (more likely target for steal effects)
        for (UUID playerId : new UUID[]{opponentId, aiPlayerId}) {
            if (playerId == null) continue;
            for (Permanent p : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
                int x = AiUtils.xForTargetManaValue(card, gameQueryService.getPermanentManaValue(gameData, p));
                if ((!exactX || x >= 1)
                        && x <= maxAffordableX
                        && isValidPermanentTarget(gameData, spell, p, x)
                        && canTargetAllAtX(gameData, card, aiPlayerId, List.of(p.getId()), Math.max(1, x))) {
                    result.add(p);
                }
            }
        }
        return result;
    }

    /**
     * Returns all valid graveyard cards that the given spell can target.
     * Examines the card's SPELL effects to determine the correct graveyard scope and filter.
     */
    List<Card> findValidGraveyardTargets(GameData gameData, Card card, UUID aiPlayerId) {
        return findValidGraveyardTargets(gameData, card, aiPlayerId, Integer.MAX_VALUE);
    }

    /**
     * Returns all valid graveyard cards that the given spell can target,
     * filtering by mana value for requiresManaValueEqualsX effects.
     *
     * @param maxAffordableX the maximum affordable X value — candidates with mana value
     *                       exceeding this are excluded for requiresManaValueEqualsX effects
     */
    List<Card> findValidGraveyardTargets(GameData gameData, Card card, UUID aiPlayerId, int maxAffordableX) {
        UUID opponentId = AiUtils.getOpponentId(gameData, aiPlayerId);
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (!effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD)) continue;

            List<Card> candidates;
            if (effect instanceof ReturnCardFromGraveyardEffect rge) {
                candidates = getGraveyardCandidates(gameData, rge.source(), aiPlayerId, opponentId);
                if (rge.filter() != null) {
                    candidates = candidates.stream()
                            .filter(c -> predicateEvaluationService.matchesCardPredicate(c, rge.filter(), card.getId(), gameData))
                            .toList();
                }
                if (rge.requiresManaValueEqualsX() && maxAffordableX < Integer.MAX_VALUE) {
                    candidates = candidates.stream()
                            .filter(c -> gameData.manaValueOf(c) >= 1 && gameData.manaValueOf(c) <= maxAffordableX)
                            .toList();
                }
                if (rge.requiresManaValueAtMostX() && maxAffordableX < Integer.MAX_VALUE) {
                    candidates = candidates.stream()
                            .filter(c -> gameData.manaValueOf(c) <= maxAffordableX + rge.manaValueXOffset())
                            .toList();
                }
            } else {
                GraveyardSearchScope scope = effect.targetSpec().graveyardScope().orElseThrow();
                candidates = getGraveyardCandidates(gameData, scope, aiPlayerId, opponentId);

                // Apply card-type filters matching what GraveyardTargetValidators enforces
                if (effect instanceof PutCardFromOpponentGraveyardOntoBattlefieldEffect) {
                    candidates = candidates.stream()
                            .filter(c -> c.hasType(CardType.ARTIFACT) || c.hasType(CardType.CREATURE)).toList();
                }
            }

            CardEffect effectToValidate = effect instanceof ConditionalEffect conditional
                    ? conditional.wrapped()
                    : effect;
            candidates = candidates.stream()
                    .filter(candidate -> targetValidationService.checkEffectTargets(
                            List.of(effectToValidate),
                            new TargetValidationContext(gameData, candidate.getId(), Zone.GRAVEYARD,
                                    card, gameData.manaValueOf(candidate))).isEmpty())
                    .toList();

            if (!candidates.isEmpty()) {
                return new ArrayList<>(candidates);
            }
        }
        return List.of();
    }

    private List<Card> getGraveyardCandidates(GameData gameData, GraveyardSearchScope scope,
                                               UUID aiPlayerId, UUID opponentId) {
        List<Card> candidates = new ArrayList<>();
        switch (scope) {
            case CONTROLLERS_GRAVEYARD -> candidates.addAll(
                    gameData.playerGraveyards.getOrDefault(aiPlayerId, List.of()));
            case OPPONENT_GRAVEYARD -> candidates.addAll(
                    gameData.playerGraveyards.getOrDefault(opponentId, List.of()));
            case ALL_GRAVEYARDS, THAT_PLAYERS_GRAVEYARD -> {
                for (UUID playerId : gameData.orderedPlayerIds) {
                    candidates.addAll(gameData.playerGraveyards.getOrDefault(playerId, List.of()));
                }
            }
        }
        return candidates;
    }

    /**
     * Builds the announced division for "distribute X counters among any number of target creatures"
     * (Spoils of War), which rides on the same assignment map as divided damage. All X counters go on
     * a single creature — the AI's biggest for a benign counter, the opponent's biggest for -1/-1.
     * Returns {@code null} when the card has no such effect, or when X is 0 or no creature is legal
     * (in which case the AI simply declines to cast).
     */
    private Map<UUID, Integer> buildCounterDistribution(GameData gameData, Card card, UUID aiPlayerId) {
        DistributeCountersAmongTargetsEffect effect = card.getSpellEffects().stream()
                .filter(e -> e instanceof DistributeCountersAmongTargetsEffect d && d.mode() == DivisionMode.CHOSEN)
                .map(DistributeCountersAmongTargetsEffect.class::cast)
                .findFirst()
                .orElse(null);
        if (effect == null) {
            return null;
        }

        int total = amountEvaluationService.evaluate(gameData, effect.total(), AmountContext.forCasting(aiPlayerId));
        if (total <= 0) {
            return null;
        }

        UUID ownerId = effect.counterType() == CounterType.MINUS_ONE_MINUS_ONE
                ? AiUtils.getOpponentId(gameData, aiPlayerId)
                : aiPlayerId;
        Predicate<Permanent> validTargets = validPermanentTargets(gameData, card, aiPlayerId);
        Permanent best = null;
        for (Permanent p : gameData.playerBattlefields.getOrDefault(ownerId, List.of())) {
            if (!gameQueryService.isCreature(gameData, p) || !validTargets.test(p)) {
                continue;
            }
            if (best == null || gameQueryService.getEffectivePower(gameData, p)
                    > gameQueryService.getEffectivePower(gameData, best)) {
                best = p;
            }
        }
        return best == null ? null : Map.of(best.getId(), total);
    }

    /**
     * Builds a damage assignment map for divided damage spells (e.g. Ignite Disorder, Fight with Fire kicked).
     * Distributes damage to maximize creature kills on the opponent's battlefield.
     * For "any targets" effects, dumps remaining damage on the opponent player if the spell can target them, else on
     * the last creature chosen.
     * Returns null if no valid targets exist.
     */
    Map<UUID, Integer> buildDamageAssignments(GameData gameData, Card card, UUID aiPlayerId) {
        Map<UUID, Integer> counterAssignments = buildCounterDistribution(gameData, card, aiPlayerId);
        if (counterAssignments != null) {
            return counterAssignments;
        }

        // Ignite Disorder: fixed total divided among target creatures (no players).
        DealDividedDamageEffect creaturesEffect = card.getSpellEffects().stream()
                .filter(e -> e instanceof DealDividedDamageEffect d
                        && d.mode() == DivisionMode.CHOSEN && !d.etbAssignments()
                        && !d.canTargetPlayers() && d.totalDamage() instanceof Fixed)
                .map(DealDividedDamageEffect.class::cast)
                .findFirst()
                .orElse(null);

        DealDividedDamageEffect anyTargetEffect = findDividedDamageAnyTargetsEffect(card);

        if (creaturesEffect == null && anyTargetEffect == null) {
            // X-damage divided among attacking creatures — only relevant during combat
            return null;
        }

        int totalDamage;
        boolean canTargetPlayers;
        int maxTargets;
        if (creaturesEffect != null) {
            totalDamage = ((Fixed) creaturesEffect.totalDamage()).value();
            canTargetPlayers = false;
            maxTargets = Math.max(1, card.getMaxTargets());
        } else {
            totalDamage = ((Fixed) anyTargetEffect.totalDamage()).value();
            canTargetPlayers = true;
            // "any number of targets" — no creature target limit
            maxTargets = Integer.MAX_VALUE;
        }
        UUID opponentId = AiUtils.getOpponentId(gameData, aiPlayerId);
        boolean canTargetOpponent = canTargetPlayers && validTargetService.isValidMultiTargetPlayer(
                gameData, targetabilityService.spell(gameData, card, aiPlayerId), opponentId, null);

        // Find valid creature targets on opponent's battlefield
        List<Permanent> validTargets = gameData.playerBattlefields.getOrDefault(opponentId, List.of()).stream()
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .filter(validPermanentTargets(gameData, card, aiPlayerId))
                .collect(Collectors.toCollection(ArrayList::new));

        if (validTargets.isEmpty()) {
            // No creatures to kill — send all damage to the opponent
            return canTargetOpponent ? Map.of(opponentId, totalDamage) : null;
        }

        // Sort by lethal damage needed (ascending) to maximize kills
        validTargets.sort(Comparator.comparingInt(p ->
                gameQueryService.getEffectiveToughness(gameData, p) - p.getMarkedDamage()));

        if (validTargets.size() > maxTargets) {
            validTargets = new ArrayList<>(validTargets.subList(0, maxTargets));
        }

        // Distribute damage greedily: assign lethal damage to weakest targets first
        Map<UUID, Integer> assignments = new LinkedHashMap<>();
        int remaining = totalDamage;

        for (Permanent target : validTargets) {
            if (remaining <= 0) break;
            int lethal = gameQueryService.getEffectiveToughness(gameData, target) - target.getMarkedDamage();
            int dmg = Math.min(remaining, Math.max(1, lethal));
            assignments.put(target.getId(), dmg);
            remaining -= dmg;
        }

        // Dump remaining damage on the opponent (if allowed) or the last assigned target
        if (remaining > 0) {
            if (canTargetOpponent) {
                assignments.put(opponentId, remaining);
            } else if (!assignments.isEmpty()) {
                UUID lastKey = null;
                for (UUID key : assignments.keySet()) {
                    lastKey = key;
                }
                assignments.merge(lastKey, remaining, Integer::sum);
            }
        }

        return assignments;
    }

    /**
     * Searches for a CHOSEN "any targets" DealDividedDamageEffect in the card's spell effects,
     * including inside kicker replacement wrappers.
     */
    private DealDividedDamageEffect findDividedDamageAnyTargetsEffect(Card card) {
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (isChosenAnyTargets(effect)) {
                return (DealDividedDamageEffect) effect;
            }
            if (effect instanceof ConditionalReplacementEffect replacement
                    && isChosenAnyTargets(replacement.upgradedEffect())) {
                return (DealDividedDamageEffect) replacement.upgradedEffect();
            }
        }
        return null;
    }

    private boolean isChosenAnyTargets(CardEffect effect) {
        return effect instanceof DealDividedDamageEffect d
                && d.mode() == DivisionMode.CHOSEN && !d.etbAssignments()
                && d.canTargetPlayers() && d.totalDamage() instanceof Fixed;
    }

    private UUID findRemovalCandidate(GameData gameData, Card card, List<Permanent> battlefield,
                                      UUID aiPlayerId, boolean pickLeastValuable) {
        List<Permanent> candidates = battlefield.stream()
                .filter(validPermanentTargets(gameData, card, aiPlayerId))
                .toList();

        if (candidates.isEmpty()) {
            return null;
        }

        UUID controllerId = gameQueryService.findPermanentController(gameData, candidates.getFirst().getId());
        UUID opponentOfController = controllerId != null
                ? AiUtils.getOpponentId(gameData, controllerId)
                : null;

        if (pickLeastValuable) {
            // Forced self-removal: give up the least valuable legal candidate (weakest
            // creature, or cheapest non-creature) instead of the most threatening one.
            return candidates.stream()
                    .min(Comparator.comparingDouble(p -> generalTargetPriority(gameData, p, controllerId, opponentOfController)))
                    .map(Permanent::getId)
                    .orElse(null);
        }

        // Prefer creature kills when legal, then choose the most threatening one.
        UUID creatureTarget = candidates.stream()
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .max(Comparator.comparingDouble(p -> threatScore(gameData, p, controllerId, opponentOfController)))
                .map(Permanent::getId)
                .orElse(null);
        if (creatureTarget != null) {
            return creatureTarget;
        }

        return candidates.getFirst().getId();
    }

    /**
     * Returns the contextual threat score for a creature if a BoardEvaluator is available,
     * otherwise falls back to effective power.
     */
    private double threatScore(GameData gameData, Permanent perm, UUID controllerId, UUID opponentId) {
        if (boardEvaluator != null) {
            return boardEvaluator.creatureThreatScore(gameData, perm, controllerId, opponentId);
        }
        return gameQueryService.getEffectivePower(gameData, perm);
    }

    /**
     * General-purpose target priority for picking an opponent's permanent when the spell's
     * effect type is unknown. Creatures are ranked by contextual threat (lord bonuses,
     * activated abilities, evasion, growth); non-creatures fall back to their mana value
     * as a simple proxy for board impact.
     */
    private double generalTargetPriority(GameData gameData, Permanent perm, UUID controllerId, UUID opponentId) {
        if (gameQueryService.isCreature(gameData, perm)) {
            return threatScore(gameData, perm, controllerId, opponentId);
        }
        return gameQueryService.getPermanentManaValue(gameData, perm);
    }

    // ===== Activated Ability Targeting =====

    /**
     * Selects the best target for an activated ability. Determines whether the ability
     * is beneficial (targets own permanents) or harmful (targets opponent's permanents)
     * based on its non-cost effects, then finds the best valid target.
     *
     * @return the target UUID, or null if no valid target exists
     */
    UUID chooseAbilityTarget(GameData gameData, ActivatedAbility ability, UUID aiPlayerId, Permanent source) {
        UUID opponentId = AiUtils.getOpponentId(gameData, aiPlayerId);
        List<CardEffect> nonCostEffects = ability.getEffects().stream()
                .filter(e -> !(e instanceof CostEffect))
                .toList();

        boolean effectsDeclareTarget = nonCostEffects.stream()
                .anyMatch(e -> e.targetSpec().declaredTarget() != null);
        boolean effectsCanTargetPlayer = nonCostEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.PLAYER));
        boolean effectsCanTargetPermanent = nonCostEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.PERMANENT));
        TargetFilter targetFilter = ability.getTargetFilter();
        boolean canTargetPlayer = targetFilter == null
                ? effectsCanTargetPlayer
                : targetFilterAllowsPlayer(targetFilter)
                && (effectsCanTargetPlayer || !effectsDeclareTarget);
        boolean canTargetPermanent = targetFilter == null
                ? effectsCanTargetPermanent
                : targetFilterAllowsPermanent(targetFilter)
                && (effectsCanTargetPermanent || !effectsDeclareTarget);

        // Classify: is this ability beneficial to the target or harmful? The polarity classifier decides when it
        // gives a direction (a modal ability's modes, an untap, a counter, a wrapped pump); otherwise a pump,
        // regeneration or keyword grant is beneficial and anything else harmful. A target the filter keeps to the
        // AI's own permanents ("target Saga you control", Sigurd) with no harm in the effects is its own.
        TargetPolarity polarity = polarityClassifier.classifyGroup(gameData, nonCostEffects, aiPlayerId);
        boolean isBeneficial = polarity != null && polarity != TargetPolarity.NEUTRAL
                ? polarity == TargetPolarity.BENEFICIAL
                : nonCostEffects.stream().anyMatch(e ->
                        (CreatureBoostEffect.targetedBoost(e) instanceof CreatureBoostEffect boost
                                && amountEvaluationService.evaluate(gameData, boost.powerBoost(),
                                AmountContext.forEstimation(aiPlayerId)) >= 0)
                                || e instanceof RegenerationEffect
                                || (e instanceof KeywordGrantingEffect grant
                                && GrantSubjectShapes.grantsToItsTarget(grant)))
                || targetFilter instanceof ControlledPermanentPredicateTargetFilter;

        if (canTargetPermanent) {
            if (isBeneficial) {
                // Target own best creature
                UUID target = findBestOwnCreatureTarget(gameData, ability, aiPlayerId, source);
                if (target != null) return target;
                target = findBestOwnPermanentTarget(gameData, ability, aiPlayerId, opponentId, source);
                if (target != null) return target;
            } else {
                // Target opponent's best creature (for damage, destruction, bounce, tap, etc.)
                UUID target = findBestOpponentTarget(gameData, ability, aiPlayerId, opponentId, nonCostEffects, source);
                if (target != null) return target;
            }
        }

        if (canTargetPlayer) {
            UUID target = findBestPlayerTarget(gameData, ability, aiPlayerId, opponentId, isBeneficial, source);
            if (target != null) return target;
        }

        return null;
    }

    private UUID findBestOwnCreatureTarget(GameData gameData, ActivatedAbility ability,
                                           UUID aiPlayerId, Permanent source) {
        List<Permanent> ownBattlefield = gameData.playerBattlefields.getOrDefault(aiPlayerId, List.of());
        return ownBattlefield.stream()
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .filter(p -> !p.getId().equals(source.getId())) // Self-targeting is handled separately
                .filter(p -> isValidAbilityPermanentTarget(gameData, ability, p, aiPlayerId, source))
                .max(Comparator.comparingInt(p -> gameQueryService.getEffectivePower(gameData, p)
                        + gameQueryService.getEffectiveToughness(gameData, p)))
                .map(Permanent::getId)
                .orElse(null);
    }

    private UUID findBestOwnPermanentTarget(GameData gameData, ActivatedAbility ability,
                                            UUID aiPlayerId, UUID opponentId, Permanent source) {
        List<Permanent> ownBattlefield = gameData.playerBattlefields.getOrDefault(aiPlayerId, List.of());
        return ownBattlefield.stream()
                .filter(p -> !p.getId().equals(source.getId()))
                .filter(p -> isValidAbilityPermanentTarget(gameData, ability, p, aiPlayerId, source))
                .max(Comparator.comparingDouble(p -> generalTargetPriority(gameData, p, aiPlayerId, opponentId)))
                .map(Permanent::getId)
                .orElse(null);
    }

    private UUID findBestOpponentTarget(GameData gameData, ActivatedAbility ability,
                                        UUID aiPlayerId, UUID opponentId,
                                        List<CardEffect> effects, Permanent source) {
        List<Permanent> oppBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());

        // For damage abilities, prefer creatures we can kill. Amounts evaluate with the
        // ability's source permanent in context (e.g. power/counter-based damage).
        AmountContext amountCtx = new AmountContext(aiPlayerId, source, null, 0, 0);
        for (CardEffect effect : AiUtils.withEffectsDelayedAboutTheTarget(effects)) {
            final int damage;
            // Creature-hitting damage (target-creature or any-target); player-only damage
            // (canDamageCreatures() == false) contributes no kill-target search.
            if (effect instanceof DamageDealingEffect dmg && dmg.canDamageCreatures())
                damage = amountEvaluationService.evaluate(gameData, dmg.damageAmount(), amountCtx);
            else damage = 0;

            if (damage > 0) {
                // First try to find a creature we can kill — pick the highest-threat one
                UUID killTarget = oppBattlefield.stream()
                        .filter(p -> gameQueryService.isCreature(gameData, p))
                        .filter(p -> isValidAbilityPermanentTarget(gameData, ability, p, aiPlayerId, source))
                        .filter(p -> gameQueryService.getEffectiveToughness(gameData, p) - p.getMarkedDamage() <= damage)
                        .max(Comparator.comparingDouble(p -> threatScore(gameData, p, opponentId, aiPlayerId)))
                        .map(Permanent::getId)
                        .orElse(null);
                if (killTarget != null) return killTarget;
            }
        }

        // General case: target opponent's highest-threat creature
        UUID creatureTarget = oppBattlefield.stream()
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .filter(p -> isValidAbilityPermanentTarget(gameData, ability, p, aiPlayerId, source))
                .max(Comparator.comparingDouble(p -> threatScore(gameData, p, opponentId, aiPlayerId)))
                .map(Permanent::getId)
                .orElse(null);
        if (creatureTarget != null) return creatureTarget;

        return oppBattlefield.stream()
                .filter(p -> isValidAbilityPermanentTarget(gameData, ability, p, aiPlayerId, source))
                .max(Comparator.comparingDouble(p -> generalTargetPriority(gameData, p, opponentId, aiPlayerId)))
                .map(Permanent::getId)
                .orElse(null);
    }

    private UUID findBestPlayerTarget(GameData gameData, ActivatedAbility ability,
                                      UUID aiPlayerId, UUID opponentId, boolean beneficial, Permanent source) {
        List<UUID> candidates = new ArrayList<>();
        addPlayerCandidate(candidates, beneficial ? aiPlayerId : opponentId);
        addPlayerCandidate(candidates, beneficial ? opponentId : aiPlayerId);
        for (UUID playerId : gameData.orderedPlayerIds) {
            addPlayerCandidate(candidates, playerId);
        }
        return candidates.stream()
                .filter(targetId -> isValidAbilityTarget(gameData, ability, targetId, aiPlayerId, source))
                .findFirst()
                .orElse(null);
    }

    private void addPlayerCandidate(List<UUID> candidates, UUID playerId) {
        if (playerId != null && !candidates.contains(playerId)) {
            candidates.add(playerId);
        }
    }

    /**
     * Target pre-filter for activated abilities: runs the engine's own full targeting
     * validation ({@code TargetLegalityService}) against the candidate, so the AI's idea
     * of a legal ability target can never drift from the server's.
     */
    private boolean isValidAbilityPermanentTarget(GameData gameData, ActivatedAbility ability,
                                                  Permanent target, UUID aiPlayerId, Permanent source) {
        return isValidAbilityTarget(gameData, ability, target.getId(), aiPlayerId, source);
    }

    /** {@link #isValidAbilityPermanentTarget} for any target id, permanent or player. */
    private boolean isValidAbilityTarget(GameData gameData, ActivatedAbility ability,
                                         UUID targetId, UUID aiPlayerId, Permanent source) {
        Integer x = AiCostPayment.greatestX(source, ability);
        return targetLegalityService.checkActivatedAbilityTargeting(gameData, aiPlayerId, ability,
                ability.getEffects(), targetId, null, source.getCard(), x == null ? 0 : x).isEmpty();
    }
}
