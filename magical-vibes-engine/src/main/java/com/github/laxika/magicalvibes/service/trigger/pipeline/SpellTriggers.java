package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.ResolutionResults;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TextReplacement;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.RepeatedAdditionalCostCount;
import com.github.laxika.magicalvibes.model.condition.RepeatedAdditionalCostPaid;
import com.github.laxika.magicalvibes.model.condition.SpellManaValueEqualsSourceCounters;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CopyControllerActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.CopyControllerCastSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CopyTriggeringSpellEffect;
import com.github.laxika.magicalvibes.model.effect.DemonstrateEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasXInManaCostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValueXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByWatchedPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCouldTargetAnotherPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsCardExiledWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.trigger.AbilityTrigger;
import com.github.laxika.magicalvibes.model.trigger.LandPlayTrigger;
import com.github.laxika.magicalvibes.model.trigger.SpellFilter;
import com.github.laxika.magicalvibes.model.trigger.SpellTrigger;
import com.github.laxika.magicalvibes.model.trigger.Trigger;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerMultiplicity;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.GrantedTriggeredAbilitySupport;
import com.github.laxika.magicalvibes.service.effect.TextChangeTransformer;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityRequest.TriggerRecord;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * Triggers the abilities of a {@link SpellEvent}: a spell cast, copied, countered or countered or fizzled, a spell's
 * card advantage, a land played, an ability activated and a mana ability resolved. The abilities are read as the layers
 * leave them ({@link TriggerIndex#permanentAbilities} for a permanent or a face-up scheme, a printed one through the
 * permanent's text changes, CR 612.1), each judged by its trigger condition (its spell, land or activation filter and
 * its event condition, CR 603.2) and handed whole to the stack door with the record of the event; the door judges its
 * intervening "if" (CR 603.4) and limit and chooses its targets as it goes on the stack (CR 603.3d).
 *
 * <p>A cast triggers, in this order: "whenever a player casts a spell" (permanents, face-up schemes, the abilities a
 * resolution registered, face-up planes), "whenever you cast a spell" (the caster's permanents, a departed mana
 * source's "when you spend this mana" rider, face-up schemes, planes, registered abilities), "whenever an opponent
 * casts a spell" (permanents, face-up schemes, suspended cards), the emblems', the caster's graveyard, hand, exile and
 * command zone cards', and the spell's own "when you cast this spell" abilities. Before them come the caster's
 * creature-spell boons; after them, the copies the
 * cast's payment made ({@link SpellEvent.Cast}: the mana that copies the spell it is spent on, conspire and casualty)
 * and the replicate and demonstrate a grant gave the spell. Their controllers order them all the same (CR 603.3b).
 */
@Slf4j
@Service
public class SpellTriggers {

    private static final Trigger PLAYER_CASTS = Triggers.playerCastsSpell();
    private static final Trigger YOU_CAST = Triggers.youCastSpell();
    private static final Trigger OPPONENT_CASTS = Triggers.opponentCastsSpell();
    private static final Trigger YOU_CAST_THIS = Triggers.youCastThisSpell();
    private static final Trigger YOU_COPY = Triggers.youCopySpell();
    private static final Trigger OPPONENT_COPIES = Triggers.opponentCopiesSpell();
    private static final Trigger YOU_COUNTER = Triggers.youCounterSpell();
    private static final Trigger YOUR_SPELL_COUNTERED = Triggers.yourSpellCountered();
    private static final Trigger THIS_COUNTERED_OR_FIZZLES = Triggers.thisSpellCounteredOrFizzles();
    private static final Trigger CARD_ADVANTAGE = Triggers.yourSpellCausesYouToGainCardAdvantage();
    private static final Trigger YOU_PLAY_LAND = Triggers.youPlayLand();
    private static final Trigger YOU_PLAY_ANOTHER_LAND = Triggers.youPlayAnotherLand();
    private static final Trigger OPPONENT_PLAYS_LAND = Triggers.opponentPlaysLand();
    private static final Trigger THIS_MANA_ABILITY_RESOLVES = Triggers.thisManaAbilityResolves();

    private final TriggerIndex triggerIndex;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameLogService gameLogService;
    private final TargetLegalityService targetLegalityService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final ValidTargetService validTargetService;
    private final GrantedTriggeredAbilitySupport grantedTriggeredAbilitySupport;
    private final TriggeredAbilityStackService triggeredAbilityStackService;

    public SpellTriggers(TriggerIndex triggerIndex, @Lazy GameQueryService gameQueryService,
                         @Lazy PredicateEvaluationService predicateEvaluationService,
                         @Lazy GameLogService gameLogService, @Lazy TargetLegalityService targetLegalityService,
                         @Lazy ConditionEvaluationService conditionEvaluationService,
                         @Lazy ValidTargetService validTargetService,
                         @Lazy GrantedTriggeredAbilitySupport grantedTriggeredAbilitySupport,
                         @Lazy TriggeredAbilityStackService triggeredAbilityStackService) {
        this.triggerIndex = triggerIndex;
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.gameLogService = gameLogService;
        this.targetLegalityService = targetLegalityService;
        this.conditionEvaluationService = conditionEvaluationService;
        this.validTargetService = validTargetService;
        this.grantedTriggeredAbilitySupport = grantedTriggeredAbilitySupport;
        this.triggeredAbilityStackService = triggeredAbilityStackService;
    }

    /** Triggers the abilities {@code event} triggers. */
    public void trigger(GameData gameData, SpellEvent event) {
        switch (event) {
            case SpellEvent.Cast cast -> cast(gameData, cast);
            case SpellEvent.Copied copied -> copied(gameData, copied);
            case SpellEvent.Countered countered -> countered(gameData, countered);
            case SpellEvent.SpellCountered countered -> spellCountered(gameData, countered);
            case SpellEvent.CounteredOrFizzled countered -> counteredOrFizzled(gameData, countered);
            case SpellEvent.CardAdvantage advantage -> cardAdvantage(gameData, advantage);
            case SpellEvent.LandPlayed landPlayed -> landPlayed(gameData, landPlayed);
            case SpellEvent.Activated activated -> activated(gameData, activated);
            case SpellEvent.ManaAbilityResolved resolved -> manaAbilityResolved(gameData, resolved);
            case SpellEvent.AbilityResolved ignored -> {
            }
        }
    }

    /** The abilities a spell becoming cast triggers (CR 601.2i), in the order the class describes. */
    private void cast(GameData gameData, SpellEvent.Cast event) {
        Card spellCard = event.spellCard();
        UUID castingPlayerId = event.castingPlayerId();
        Zone castZone = event.castZone();
        gameData.forEachPermanent((playerId, perm) -> dispatchSpellWatch(gameData, perm, playerId, PLAYER_CASTS,
                event));
        dispatchFaceUpSchemes(gameData, PLAYER_CASTS, event, ownerId -> true);
        dispatchDelayed(gameData, PLAYER_CASTS, event, controllerId -> true);
        if (gameData.planechase != null && gameData.planechase.controllerId != null) {
            for (PlanarObject object : List.copyOf(gameData.planechase.faceUp)) {
                dispatchCardSpellAbilities(gameData, object.getCard(), gameData.planechase.controllerId,
                        PLAYER_CASTS, Zone.BATTLEFIELD, event, object);
            }
        }

        gameData.forEachPermanent((playerId, perm) -> {
            if (playerId.equals(castingPlayerId)) {
                dispatchSpellWatch(gameData, perm, playerId, YOU_CAST, event);
            }
        });
        dispatchDepartedManaSourceSpellCastTriggers(gameData, spellCard, castingPlayerId, event);
        dispatchFaceUpSchemes(gameData, YOU_CAST, event, castingPlayerId::equals);
        if (gameData.planechase != null && castingPlayerId.equals(gameData.planechase.controllerId)) {
            for (PlanarObject object : List.copyOf(gameData.planechase.faceUp)) {
                dispatchCardSpellAbilities(gameData, object.getCard(), castingPlayerId, YOU_CAST, Zone.BATTLEFIELD,
                        event, object);
            }
        }
        dispatchDelayed(gameData, YOU_CAST, event, castingPlayerId::equals);

        gameData.forEachPermanent((playerId, perm) -> {
            if (!playerId.equals(castingPlayerId)) {
                dispatchSpellWatch(gameData, perm, playerId, OPPONENT_CASTS, event);
            }
        });
        dispatchFaceUpSchemes(gameData, OPPONENT_CASTS, event, ownerId -> !ownerId.equals(castingPlayerId));
        dispatchDelayed(gameData, OPPONENT_CASTS, event, controllerId -> !controllerId.equals(castingPlayerId));
        dispatchSuspendedExiledCardSpellCastTriggers(gameData, castingPlayerId, event);

        // The emblems' cast abilities (Ajani, Jace, Telepath Unbound, Ral, Garruk, Caller of Beasts, Venser, ...),
        // functioning in the command zone (CR 114.4), read by the watches the permanents' are.
        dispatchEmblems(gameData, PLAYER_CASTS, event, controllerId -> true);
        dispatchEmblems(gameData, YOU_CAST, event, castingPlayerId::equals);
        dispatchEmblems(gameData, OPPONENT_CASTS, event, controllerId -> !controllerId.equals(castingPlayerId));

        // The spell as it is on the stack, its mana spent recorded as it became cast: the graveyard and hand abilities
        // below judge their intervening "if" on it and keep it as their triggering spell for the check as they
        // resolve.
        StackEntry castSpellEntry = findStackEntryForCard(gameData, spellCard.getId());
        // "Whenever you cast a spell" abilities of cards in the caster's graveyard (Lingering Phantom: "Whenever you
        // cast a historic spell, you may pay {B}. If you do, return this card from your graveyard to your hand.").
        for (Card card : new ArrayList<>(gameData.playerGraveyards.getOrDefault(castingPlayerId, List.of()))) {
            for (TriggeredAbility ability : triggerIndex.graveyardAbilities(gameData, card)) {
                SpellFilter filter = watchedSpellFilter(ability, YOU_CAST, Zone.GRAVEYARD, false);
                if (filter == null) continue;
                requireOnlyInterveningIf(ability, card);
                if (!zoneCastFilterMatches(gameData, card, filter, event)) continue;
                // The intervening "if" (CR 603.4: "if five or more mana was spent to cast it", Covercast) is judged
                // by the stack door on the spell, which the entry keeps as its triggering spell for the check as it
                // resolves. "If this card is in your graveyard" reads this graveyard incarnation from the entry
                // (CR 400.7), so the ability does nothing if the card has left and returned to the graveyard.
                long sourceEntryVersion = gameData.graveyardEntryVersion(card.getId());
                triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability, card, null,
                        castingPlayerId, card.getName() + "'s ability",
                        ConditionContext.forCard(card, castingPlayerId).withTriggeringSpell(castSpellEntry),
                        entry -> {
                            entry.setTriggeringCardId(spellCard.getId());
                            entry.setSourceGraveyardEntryVersion(sourceEntryVersion);
                            entry.setTriggeringSpell(castSpellEntry);
                        }));
            }
        }

        // Hand-resident cast abilities (Covercast: "Whenever you cast another instant or sorcery spell, if five or
        // more mana was spent to cast it, this card intensifies.").
        for (Card card : new ArrayList<>(gameData.playerHands.getOrDefault(castingPlayerId, List.of()))) {
            if (card.getId().equals(spellCard.getId())) continue;
            for (TriggeredAbility ability : triggerIndex.cardAbilities(gameData, card)) {
                SpellFilter filter = watchedSpellFilter(ability, YOU_CAST, Zone.HAND, false);
                if (filter == null) continue;
                requireOnlyInterveningIf(ability, card);
                if (!zoneCastFilterMatches(gameData, card, filter, event)) continue;
                // The intervening "if" (Covercast's mana spent) is judged by the stack door now and as it resolves,
                // on the entry's triggering spell.
                triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability, card, null,
                        castingPlayerId, card.getName() + "'s ability",
                        ConditionContext.forCard(card, castingPlayerId).withTriggeringSpell(castSpellEntry),
                        entry -> {
                            entry.setTriggeringCardId(spellCard.getId());
                            entry.setTriggeringSpell(castSpellEntry);
                        }));
            }
        }

        // Face-up exiled cards' cast abilities.
        for (ExiledCardEntry exiledEntry : new ArrayList<>(gameData.exiledCards)) {
            if (exiledEntry.faceDown() || !castingPlayerId.equals(exiledEntry.ownerId())) {
                continue;
            }
            dispatchCardSpellAbilities(gameData, exiledEntry.card(), castingPlayerId, YOU_CAST, Zone.EXILE, event,
                    null);
        }

        // Eminence and the other command-zone cast abilities.
        for (Card card : new ArrayList<>(gameData.playerCommandZones.getOrDefault(castingPlayerId, List.of()))) {
            for (TriggeredAbility ability : triggerIndex.cardAbilities(gameData, card)) {
                SpellFilter filter = watchedSpellFilter(ability, YOU_CAST, Zone.COMMAND, false);
                if (filter == null) continue;
                requireNoOptions(ability, card);
                if (!zoneCastFilterMatches(gameData, card, filter, event)) continue;
                triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability, card, null,
                        castingPlayerId, card.getName() + "'s ability",
                        ConditionContext.forCard(card, castingPlayerId), TriggerRecord.NONE));
            }
        }

        // The spell's own "when you cast this spell" abilities and the ones perpetually granted to it.
        StackEntry selfCastSpellEntry = castSpellEntry;
        ConditionContext selfCastContext = selfCastSpellEntry != null
                ? ConditionContext.forStackEntry(selfCastSpellEntry)
                : ConditionContext.forCard(spellCard, castingPlayerId);
        List<TriggeredAbility> ownCastAbilities = new ArrayList<>();
        for (TriggeredAbility ability : spellCard.getTriggeredAbilities()) {
            if (ability.hasWatchedTrigger(YOU_CAST_THIS, Zone.STACK)) {
                requireNoLimit(ability, spellCard);
                ownCastAbilities.add(ability);
            }
        }
        for (Ability granted : gameData.perpetualAbilities(spellCard.getId())) {
            if (granted instanceof TriggeredAbility triggered && triggered.hasTrigger(YOU_CAST_THIS, Zone.STACK)) {
                ownCastAbilities.add(triggered);
            }
        }
        for (TriggeredAbility ability : ownCastAbilities) {
            putSelfCastAbility(gameData, spellCard, castingPlayerId, castZone, selfCastSpellEntry, ability,
                    selfCastContext);
        }
        putManaLinkedSpellCopies(gameData, event, castSpellEntry, event.instantOrSorceryManaCopies());
        putCopyCostAbilities(gameData, event, castSpellEntry, event.conspireCopies(), "Conspire");
        putCopyCostAbilities(gameData, event, castSpellEntry, event.casualtyCopies(), "Casualty");
        putSpellOrAbilityManaCopies(gameData, event, castSpellEntry);
        putGrantedSelfCastAbilities(gameData, event, castSpellEntry, selfCastContext);
    }

    /**
     * One "copy that spell" delayed triggered ability for each mana with "when that mana is spent to cast an instant or
     * sorcery spell, copy that spell" spent to cast it (Primal Wellspring, Pyromancer's Goggles; one each, CR 106.6);
     * the copy may choose new targets.
     */
    private void putManaLinkedSpellCopies(GameData gameData, SpellEvent.Cast event, StackEntry spellEntry, int copies) {
        if (copies <= 0 || spellEntry == null) return;
        Card spellCard = event.spellCard();
        for (int copyNumber = 0; copyNumber < copies; copyNumber++) {
            triggeredAbilityStackService.putDelayed(gameData, TriggeredAbilityStackService.madeAbility(spellCard,
                    event.castingPlayerId(), "Copy " + spellCard.getName(),
                    new ArrayList<>(List.of(new CopyControllerCastSpellEffect(
                            new StackEntry(spellEntry), event.castingPlayerId())))));
        }
        gameLogService.append(gameData, GameLog.cardThen(spellCard, " is copied."));
    }

    /**
     * Conspire's or casualty's "when you cast this spell, if its [conspire / casualty] cost was paid, copy it", the
     * spell's own triggered ability (CR 702.78a, 702.153a), once for each such cost paid: each instance triggers on its
     * own.
     */
    private void putCopyCostAbilities(GameData gameData, SpellEvent.Cast event, StackEntry spellEntry, int copies,
                                      String keyword) {
        if (copies <= 0 || spellEntry == null) return;
        Card spellCard = event.spellCard();
        UUID castingPlayerId = event.castingPlayerId();
        for (int copyNumber = 0; copyNumber < copies; copyNumber++) {
            CopyControllerCastSpellEffect copyEffect =
                    new CopyControllerCastSpellEffect(new StackEntry(spellEntry), castingPlayerId);
            triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(
                    new TriggeredAbility(YOU_CAST_THIS, copyEffect), spellCard, null,
                    castingPlayerId, "Copy " + spellCard.getName() + " (" + keyword + ")",
                    ConditionContext.forCard(spellCard, castingPlayerId), entry -> {
                    }));
        }
        gameLogService.append(gameData, GameLog.cardThen(spellCard, " is copied (" + keyword + ")."));
    }

    /**
     * One "copy that spell" delayed triggered ability of the mana ability that added it for each mana with "when that
     * mana is spent to cast a spell or activate an ability, copy that spell or ability" spent to cast it (Sunken Palace;
     * CR 603.7a), a copy of a permanent spell becoming a token.
     */
    private void putSpellOrAbilityManaCopies(GameData gameData, SpellEvent.Cast event, StackEntry spellEntry) {
        int copies = event.spellOrAbilityManaCopies();
        if (copies <= 0 || spellEntry == null) return;
        Card spellCard = event.spellCard();
        StackEntry snapshot = new StackEntry(spellEntry);
        boolean permanentSpell = switch (spellEntry.getEntryType()) {
            case CREATURE_SPELL, ARTIFACT_SPELL, ENCHANTMENT_SPELL, PLANESWALKER_SPELL, BATTLE_SPELL -> true;
            default -> false;
        };
        for (int i = 0; i < copies; i++) {
            triggeredAbilityStackService.putDelayed(gameData, TriggeredAbilityStackService.madeAbility(spellCard,
                    event.castingPlayerId(), "Copy " + spellCard.getName(),
                    new ArrayList<>(List.of(new CopyControllerCastSpellEffect(
                            snapshot, event.castingPlayerId(), Set.of(), Set.of(), permanentSpell, true)))));
        }
        gameLogService.append(gameData, GameLog.cardThen(spellCard, " is copied."));
    }

    /**
     * The keyword "when you cast this spell" abilities a grant to the spell gave it as it was cast, each one object
     * (CR 603.3), recorded as {@link #putSelfCastAbility} records one: a granted replicate (CR 702.56a), its intervening
     * "if" wrapped around its copy; the spell's own replicate with the same cost counts the same payments, so it
     * triggers alone; and each granted instance of demonstrate (CR 702.144a), a "you may" asked as it resolves
     * (CR 603.5).
     */
    private void putGrantedSelfCastAbilities(GameData gameData, SpellEvent.Cast event, StackEntry spellEntry,
                                             ConditionContext context) {
        Card spellCard = event.spellCard();
        UUID castingPlayerId = event.castingPlayerId();
        Zone castZone = event.castZone();
        List<CardEffect> abilities = new ArrayList<>();
        ManaCost ownManaCost = gameData.manaCostOf(spellCard);
        if (ownManaCost != null) {
            gameQueryService.getSpellCastingAbilityGrantValues(
                            gameData, castingPlayerId, spellCard, Keyword.REPLICATE, castZone).stream()
                    .map(value -> value > 0 ? "{" + value + "}" : ownManaCost.toManaCostString())
                    .distinct()
                    .filter(replicateCost -> spellCard.getTriggerEffects(YOU_CAST_THIS, Zone.STACK).stream()
                            .noneMatch(effect -> countsReplicatePayments(effect, replicateCost)))
                    .filter(replicateCost -> spellEntry != null
                            && spellEntry.getRepeatedAdditionalCosts().contains(replicateCost))
                    .map(replicateCost -> new ConditionalEffect(new RepeatedAdditionalCostPaid(replicateCost),
                            new CopyTriggeringSpellEffect().withCopies(new RepeatedAdditionalCostCount(replicateCost))))
                    .forEach(abilities::add);
        }
        gameQueryService.getSpellCastingAbilityGrantValues(
                        gameData, castingPlayerId, spellCard, Keyword.DEMONSTRATE, castZone)
                .forEach(grant -> abilities.add(new MayEffect(
                        new DemonstrateEffect(), "Copy " + spellCard.getName() + "?")));
        for (CardEffect effect : abilities) {
            putSelfCastAbility(gameData, spellCard, castingPlayerId, castZone, spellEntry,
                    new TriggeredAbility(YOU_CAST_THIS, effect), context);
        }
    }

    /** Whether {@code effect} is a replicate copy counting the payments of {@code replicateCost}. */
    private static boolean countsReplicatePayments(CardEffect effect, String replicateCost) {
        return switch (effect) {
            case CopyTriggeringSpellEffect copy -> copy.dynamicCopies() instanceof RepeatedAdditionalCostCount count
                    && replicateCost.equals(count.manaCost());
            case ConditionalEffect conditional -> countsReplicatePayments(conditional.wrapped(), replicateCost);
            default -> false;
        };
    }

    /**
     * "Whenever [a player] plays a land" (Search the City, Juju Bubble, Dirtcowl Wurm) of the permanents, the face-up
     * planes and the abilities a resolution registered. A land an effect puts onto the battlefield isn't played.
     */
    private void landPlayed(GameData gameData, SpellEvent.LandPlayed event) {
        UUID playingPlayerId = event.playingPlayerId();
        Card landCard = event.landCard();
        gameData.forEachPermanent((playerId, perm) -> {
            if (playerId.equals(playingPlayerId)) {
                dispatchSpellWatch(gameData, perm, playerId, YOU_PLAY_LAND, event);
                if (!perm.getOriginalCard().getId().equals(landCard.getId())) {
                    dispatchSpellWatch(gameData, perm, playerId, YOU_PLAY_ANOTHER_LAND, event);
                }
            } else {
                dispatchSpellWatch(gameData, perm, playerId, OPPONENT_PLAYS_LAND, event);
            }
        });
        if (gameData.planechase != null && gameData.planechase.controllerId != null) {
            Trigger watched = gameData.planechase.controllerId.equals(playingPlayerId)
                    ? YOU_PLAY_LAND : OPPONENT_PLAYS_LAND;
            for (PlanarObject object : List.copyOf(gameData.planechase.faceUp)) {
                dispatchCardSpellAbilities(gameData, object.getCard(), gameData.planechase.controllerId, watched,
                        Zone.BATTLEFIELD, event, object);
            }
        }
        dispatchDelayed(gameData, YOU_PLAY_LAND, event, playingPlayerId::equals);
        dispatchDelayed(gameData, OPPONENT_PLAYS_LAND, event, controllerId -> !controllerId.equals(playingPlayerId));
    }

    /**
     * The "whenever [a player] activates an ability" abilities an activation triggers, each whole (CR 603.3), once the
     * activated ability is on the stack and its costs are paid (CR 602.2b, 601.2i): a permanent that left the
     * battlefield to pay them has no ability left to trigger. Every activation ability of every permanent, and of every
     * card in a graveyard that has one there, is read the same way whatever its effects are: its event and player are
     * matched against the activation ({@link ActivationAbility#triggersOn}), its filters and payment and its event
     * condition are judged by {@link #activationTriggers}, and its record names the activation
     * ({@link #activationRecord}).
     */
    private void activated(GameData gameData, SpellEvent.Activated activation) {
        putManaLinkedAbilityCopies(gameData, activation);
        int lifePaid = activation.lifePaid();
        gameData.forEachPermanent((ownerId, perm) -> {
            for (ActivationAbility watching : activationAbilities(triggerIndex.permanentAbilities(gameData, perm),
                    Zone.BATTLEFIELD)) {
                if (!watching.triggersOn(activation, ownerId)) continue;
                ConditionContext context = ConditionContext.forPermanent(perm, ownerId)
                        .withTreasureManaSpentToActivate(activation.treasureManaSpent());
                if (!activationTriggers(gameData, perm, ownerId, watching, activation, lifePaid, context)) continue;
                boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(
                        watching.ability(), perm.getCard(), perm, ownerId,
                        FaceDownVisibility.ref(gameData, perm).renderPublic() + "'s ability",
                        context, activationRecord(watching, activation, lifePaid)));
                if (triggered) {
                    gameLogService.append(gameData, GameLog.abilityTriggers(perm.getCard()));
                }
            }
        });
        collectGraveyardActivationTriggers(gameData, activation, lifePaid);
        collectDelayedActivationTriggers(gameData, activation, lifePaid);
    }

    /**
     * One "copy that ability" delayed triggered ability of the mana ability that added it for each mana with "when that
     * mana is spent to cast a spell or activate an ability, copy that spell or ability" spent to activate it (Sunken
     * Palace; CR 603.7a, 106.6).
     */
    private void putManaLinkedAbilityCopies(GameData gameData, SpellEvent.Activated activation) {
        StackEntry abilityEntry = activation.abilityEntry();
        for (int i = 0; i < activation.manaLinkedCopies(); i++) {
            CardEffect copyEffect = new CopyControllerActivatedAbilityEffect(
                    new StackEntry(abilityEntry), activation.ability(), activation.activatingPlayerId());
            triggeredAbilityStackService.putDelayed(gameData, TriggeredAbilityStackService.madeAbility(
                    abilityEntry.getCard(), activation.activatingPlayerId(),
                    abilityEntry.getCard().getName() + "'s ability", new ArrayList<>(List.of(copyEffect))));
            gameLogService.append(gameData,
                    GameLog.textCardText("A copy of ", abilityEntry.getCard(), "'s ability is created."));
        }
    }

    /**
     * The delayed triggered abilities ({@link TriggerIndex#delayedAbilities}) that watch no particular object and
     * trigger on {@code activation} ("when you next activate a loyalty ability this turn, copy that ability"): a
     * delayed ability is no object's own, so it is read as a permanent's activation ability is, from the point of view
     * of its controller, with no source permanent, and its record is the activation's
     * ({@link #activationRecord}) with what the delayed ability records ({@link EventAbilitySupport#delayedRecord}).
     */
    private void collectDelayedActivationTriggers(GameData gameData, SpellEvent.Activated activation, int lifePaid) {
        for (TemporaryGlobalTriggeredAbility delayed : triggerIndex.delayedAbilities(gameData)) {
            if (delayed.watchedPermanentId() != null) continue;
            UUID controllerId = delayed.controllerId();
            for (ActivationAbility watching : activationAbilities(List.of(delayed.ability()), Zone.BATTLEFIELD)) {
                if (!watching.triggersOn(activation, controllerId)) continue;
                ConditionContext context = ConditionContext.forCard(delayed.sourceCard(), controllerId)
                        .withTreasureManaSpentToActivate(activation.treasureManaSpent());
                if (!activationTriggers(gameData, null, controllerId, watching, activation, lifePaid, context)) {
                    continue;
                }
                boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(
                        watching.ability(), delayed.sourceCard(), null, controllerId,
                        delayed.sourceCard().getName() + "'s ability", context,
                        EventAbilitySupport.delayedRecord(delayed, activationRecord(watching, activation, lifePaid))));
                if (triggered) {
                    gameLogService.append(gameData, GameLog.abilityTriggers(delayed.sourceCard()));
                }
            }
        }
    }


    /**
     * "Whenever you copy a spell" and "whenever an opponent copies a spell": a copy of an ability isn't a spell, so it
     * triggers neither.
     */
    private void copied(GameData gameData, SpellEvent.Copied event) {
        StackEntry copiedSpell = event.copy();
        if (copiedSpell.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                || copiedSpell.getEntryType() == StackEntryType.ACTIVATED_ABILITY) {
            return;
        }
        UUID copyingPlayerId = event.copyingPlayerId();
        gameData.forEachPermanent((playerId, permanent) -> dispatchSpellWatch(gameData, permanent, playerId,
                playerId.equals(copyingPlayerId) ? YOU_COPY : OPPONENT_COPIES, event));
    }

    /**
     * Hands {@code ability}, a "when you cast this spell" ability of {@code spellCard} (its own, or one perpetually
     * granted to it), to the stack door: its event condition is judged here (CR 603.2), the door judges its intervening
     * "if" in {@code context}, the spell on the stack, puts it on the stack as one object (CR 603.3) and chooses its
     * targets as it goes there (CR 603.3d). The record names the spell ({@code spellEntry}, its X, kick and the zone it
     * was cast from) as its triggering spell, whatever its effects are; "copy it" reads it as the ability resolves, as
     * it last existed on the stack once it has left (CR 608.2h).
     */
    public void putSelfCastAbility(GameData gameData, Card spellCard, UUID castingPlayerId, Zone castZone,
                                    StackEntry spellEntry, TriggeredAbility ability, ConditionContext context) {
        if (!conditionEvaluationService.eventConditionMet(gameData, ability, context)) {
            return;
        }
        triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability, spellCard, null,
                castingPlayerId, spellCard.getName() + "'s ability", context, entry -> {
                    entry.setSourceZone(castZone);
                    entry.setNonTargeting(true);
                    if (spellEntry != null) {
                        recordTriggeringSpell(gameData, entry, spellEntry);
                        entry.setKicked(spellEntry.wasKicked());
                    }
                }));
    }

    private void dispatchSuspendedExiledCardSpellCastTriggers(GameData gameData, UUID castingPlayerId,
                                                              SpellEvent.Cast context) {
        for (ExiledCardEntry exiledEntry : new ArrayList<>(gameData.exiledCards)) {
            UUID ownerId = exiledEntry.ownerId();
            if (ownerId.equals(castingPlayerId)) {
                continue;
            }
            if (!gameData.isSuspended(exiledEntry.card().getId())) {
                continue;
            }

            Card card = exiledEntry.card();
            for (TriggeredAbility ability : card.getTriggeredAbilities()) {
                if (ability.hasWatchedTrigger(OPPONENT_CASTS, Zone.BATTLEFIELD)) {
                    requireNoLimit(ability, card);
                    collectSuspendedCastAbility(gameData, card, ownerId, context, ability);
                }
            }
        }
    }

    /**
     * Collects {@code ability}, a "whenever an opponent casts a spell" ability of the suspended card {@code card}, for
     * the cast {@code context}: its options are judged as it triggers, and its intervening "if" ("if this card is
     * suspended") stays around each effect and is checked again as it resolves (CR 603.4). The ability goes on the
     * stack as one object of its effects (CR 603.3), the spell's caster as "that player" (the entry's non-targeting
     * target, who decides Pardic Dragon's "that player may put a time counter on it") and the spell as its triggering
     * card.
     */
    private void collectSuspendedCastAbility(GameData gameData, Card card, UUID ownerId,
                                             SpellEvent.Cast context, TriggeredAbility ability) {
        ConditionContext conditionContext = ConditionContext.forCard(card, ownerId);
        if (!conditionEvaluationService.eventConditionMet(gameData, ability, conditionContext)) {
            return;
        }
        boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability, card, null,
                ownerId, card.getName() + "'s ability", conditionContext, entry -> {
                    entry.setTargetId(context.castingPlayerId());
                    entry.setTriggeringCardId(context.spellCard().getId());
                    entry.setNonTargeting(true);
                }));
        if (triggered) {
            gameLogService.append(gameData, GameLog.cardThen(card, "'s ability triggers."));
        }
    }

    /**
     * Whether {@code cast} meets {@code filter}, the spell filter of a "whenever you cast" ability of {@code card} in the
     * caster's graveyard, hand or command zone, judged as {@link #castFilterMatches} judges any cast ability's: the
     * card is its source, the caster its controller. These readers put the card's own ability on the stack once, so a
     * filter giving the ability to the spell ({@link SpellFilter#grantedToTheSpell}) or triggering it once for each
     * kick ({@link SpellFilter.Kicker#EACH_KICK}) fails loudly instead of triggering wrongly.
     */
    private boolean zoneCastFilterMatches(GameData gameData, Card card, SpellFilter filter, SpellEvent.Cast cast) {
        if (filter.grantedToTheSpell() || filter.kicker() == SpellFilter.Kicker.EACH_KICK) {
            throw new IllegalStateException(card.getName() + "'s cast ability has a spell filter its zone's reader "
                    + "doesn't read: " + filter);
        }
        return castFilterMatches(new SpellMatch(gameData, null, cast.castingPlayerId(), card, null, null, null), filter,
                cast);
    }

    /** As {@link #requireNoOptions}, for the graveyard and hand cast readers, which judge an intervening "if" (CR 603.4). */
    private static void requireOnlyInterveningIf(TriggeredAbility ability, Card card) {
        TriggerOptions options = ability.options();
        if (options.limit() != TriggerLimit.NONE || options.multiplicity() != TriggerMultiplicity.EACH
                || options.eventCondition() != null) {
            throw new IllegalStateException(card.getName() + "'s cast ability has options the graveyard reader "
                    + "doesn't judge: " + options);
        }
    }

    /** "Whenever a spell or ability you control counters a spell": the countering player's permanents. */
    private void countered(GameData gameData, SpellEvent.Countered event) {
        UUID counteringPlayerId = event.counteringPlayerId();
        if (counteringPlayerId == null) return;
        gameData.forEachPermanent((playerId, perm) -> {
            if (playerId.equals(counteringPlayerId)) {
                dispatchSpellWatch(gameData, perm, playerId, YOU_COUNTER, event);
            }
        });
    }

    /**
     * The "whenever a spell you control causes you to gain card advantage" abilities (Toofer, Keeper of the Full Grip)
     * of the permanents the spell's controller controls, once the spell finished resolving and gave that player card
     * advantage (the caller judges it). The abilities trigger on the spell's resolution, not its cast, so a spell its
     * controller didn't cast counts, and the source must be on the battlefield only as the spell finishes resolving
     * (CR 603.2).
     */
    private void cardAdvantage(GameData gameData, SpellEvent.CardAdvantage event) {
        UUID controllerId = event.spell().getControllerId();
        if (controllerId == null) return;
        gameData.forEachPermanent((playerId, perm) -> {
            if (playerId.equals(controllerId)) {
                dispatchSpellWatch(gameData, perm, playerId, CARD_ADVANTAGE, event);
            }
        });
    }

    /** "Whenever a spell you control is countered": the spell's controller's permanents. */
    private void spellCountered(GameData gameData, SpellEvent.SpellCountered event) {
        UUID spellControllerId = event.spellControllerId();
        if (spellControllerId == null) return;
        gameData.forEachPermanent((playerId, perm) -> {
            if (playerId.equals(spellControllerId)) {
                dispatchSpellWatch(gameData, perm, playerId, YOUR_SPELL_COUNTERED, event);
            }
        });
    }

    /** An instant or sorcery spell's own "when this spell is countered or doesn't resolve" abilities. */
    private void counteredOrFizzled(GameData gameData, SpellEvent.CounteredOrFizzled event) {
        StackEntry spellEntry = event.spell();
        if (spellEntry == null || spellEntry.getCard() == null || spellEntry.getControllerId() == null
                || (spellEntry.getEntryType() != StackEntryType.INSTANT_SPELL
                && spellEntry.getEntryType() != StackEntryType.SORCERY_SPELL)) return;

        Card spellCard = spellEntry.getCard();
        for (TriggeredAbility ability : spellCard.getTriggeredAbilities()) {
            if (!ability.hasWatchedTrigger(THIS_COUNTERED_OR_FIZZLES, Zone.STACK)) {
                continue;
            }
            requireNoLimit(ability, spellCard);
            ConditionContext conditionContext = ConditionContext.forStackEntry(spellEntry);
            if (!conditionEvaluationService.eventConditionMet(gameData, ability, conditionContext)) {
                continue;
            }
            // The spell's own ability, controlled by the spell's controller, with the spell as it last existed on
            // the stack as its triggering spell ("copy it" copies that, CR 608.2h).
            triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability, spellCard, null,
                    spellEntry.getControllerId(), spellCard.getName() + "'s ability", conditionContext,
                    spellWatchRecord(event, null, null)));
        }
    }

    /**
     * The "whenever a mana ability of this creature resolves" abilities of the mana ability's source, its own and those
     * other permanents grant it (Tyvar the Bellicose), by {@link #collectUnfilteredAbility}: each grant is an instance
     * of its own with its own "triggers only once each turn" (CR 113.2c).
     */
    private void manaAbilityResolved(GameData gameData, SpellEvent.ManaAbilityResolved event) {
        Permanent sourcePermanent = event.source();
        UUID controllerId = event.activatingPlayerId();
        Card card = sourcePermanent.getCard();
        List<TriggeredAbility> abilities = new ArrayList<>(card.getTriggeredAbilities().stream()
                .filter(ability -> ability.hasWatchedTrigger(THIS_MANA_ABILITY_RESOLVES, Zone.BATTLEFIELD))
                .toList());
        abilities.addAll(grantedTriggeredAbilitySupport.grantedTriggeredAbilities(gameData, sourcePermanent, null,
                ability -> ability.hasWatchedTrigger(THIS_MANA_ABILITY_RESOLVES)));
        for (TriggeredAbility ability : abilities) {
            collectUnfilteredAbility(gameData, sourcePermanent, card, controllerId, event, ability,
                    UnaryOperator.identity(), null);
        }
    }

    /**
     * An activation ability ("whenever [a player] activates an ability") of a permanent or of a card in a graveyard,
     * with the trigger condition the activation collector reads it by. The collector judges its event and player
     * ({@link #triggersOn}), its filters ({@link AbilityTrigger#kind()}, {@link AbilityTrigger#source()},
     * {@link AbilityTrigger#stackEntry()}, {@link AbilityTrigger#payment()}) and its options itself.
     */
    private record ActivationAbility(TriggeredAbility ability, AbilityTrigger trigger) {

        /**
         * Whether {@code activation} is an event of this ability's trigger for a watcher {@code watcherControllerId}
         * controls: the activating player is the one the trigger names and the ability is of the event's kind (any
         * ability, one that isn't a mana ability, an exhaust ability, an embalm or eternalize ability).
         */
        boolean triggersOn(SpellEvent.Activated activation, UUID watcherControllerId) {
            boolean activatedByWatcherController = watcherControllerId.equals(activation.activatingPlayerId());
            boolean player = switch (trigger.player()) {
                case ANY -> true;
                case YOU -> activatedByWatcherController;
                case OPPONENT -> !activatedByWatcherController;
            };
            if (!player) {
                return false;
            }
            return switch (trigger.event()) {
                case ACTIVATED -> true;
                case NONMANA_ACTIVATED -> !activation.manaAbility();
                case EXHAUST_ACTIVATED -> activation.ability().isExhaustAbility();
                case ETERNALIZE_OR_EMBALM_ACTIVATED -> activation.ability().isEmbalmOrEternalize();
                case THIS_MANA_ABILITY_RESOLVES -> false;
            };
        }

    }

    /** The watches whose triggers the activation collector reads, in a zone each. */
    private static final Map<Zone, List<Trigger>> ACTIVATION_TRIGGERS = Map.of(
            Zone.BATTLEFIELD, List.of(Triggers.youActivateAbility(), Triggers.opponentActivatesAbility(),
                    Triggers.youActivateNonManaAbility(), Triggers.opponentActivatesNonManaAbility(),
                    Triggers.playerActivatesNonManaAbility(), Triggers.youActivateExhaustAbility(),
                    Triggers.youActivateEternalizeOrEmbalm()),
            Zone.GRAVEYARD, List.of(Triggers.youActivateExhaustAbility()));

    /**
     * The activation abilities among {@code abilities} that function in {@code zone}, in the order they were added:
     * those with a trigger condition that is an activation watch's trigger in that zone, or narrows it.
     */
    private static List<ActivationAbility> activationAbilities(List<TriggeredAbility> abilities, Zone zone) {
        List<ActivationAbility> watching = new ArrayList<>();
        for (TriggeredAbility ability : abilities) {
            for (TriggerCondition condition : ability.conditions()) {
                if (condition.trigger() instanceof AbilityTrigger activation
                        && condition.zones().functionsIn(zone)
                        && ACTIVATION_TRIGGERS.getOrDefault(zone, List.of()).contains(activation.unfiltered())) {
                    watching.add(new ActivationAbility(ability, activation));
                    break;
                }
            }
        }
        return watching;
    }

    /**
     * The activation abilities that function in a graveyard (Afterburner Expert's "whenever you activate an exhaust
     * ability, return this card from your graveyard to the battlefield"), for the cards in every graveyard: their
     * owner is the "you" of the trigger. Such an ability goes to the stack door as written, with the same record as a
     * permanent's ({@link #activationRecord}); one with options, or with a filter judged from a permanent's point of
     * view, throws (no card has one).
     */
    private void collectGraveyardActivationTriggers(GameData gameData, SpellEvent.Activated activation, int lifePaid) {
        for (UUID ownerId : gameData.orderedPlayerIds) {
            List<Card> graveyard = gameData.playerGraveyards.get(ownerId);
            if (graveyard == null) continue;
            for (Card card : new ArrayList<>(graveyard)) {
                List<TriggeredAbility> written = new ArrayList<>(card.getTriggeredAbilities());
                for (Ability granted : gameData.perpetualAbilities(card.getId())) {
                    if (granted instanceof TriggeredAbility triggered) {
                        written.add(triggered);
                    }
                }
                if (activationAbilities(written, Zone.GRAVEYARD).isEmpty()) continue;
                for (ActivationAbility watching : activationAbilities(
                        gameQueryService.getEffectiveGraveyardTriggeredAbilities(gameData, card), Zone.GRAVEYARD)) {
                    if (!watching.triggersOn(activation, ownerId)) continue;
                    AbilityTrigger trigger = watching.trigger();
                    if (trigger.source() != null || trigger.stackEntry() != null) {
                        throw new IllegalStateException(card.getName() + "'s graveyard activation ability has a "
                                + "filter judged from a permanent's point of view: " + watching.ability());
                    }
                    requireNoOptions(watching.ability(), card);
                    if (trigger.kind() != null && !trigger.kind().matches(activation.ability())) continue;
                    if (!activationPaymentMatches(trigger, activation.abilityEntry(), lifePaid)) continue;
                    boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(
                            watching.ability(), card, null, ownerId, card.getName() + "'s ability",
                            ConditionContext.forCard(card, ownerId), activationRecord(watching, activation, lifePaid)));
                    if (triggered) {
                        gameLogService.append(gameData, GameLog.abilityTriggers(card));
                    }
                }
            }
        }
    }

    /**
     * Whether {@code watching}, an ability of {@code watcher} (or a delayed ability, of none), triggers on
     * {@code activation}: the kind of ability ("a
     * loyalty ability", "without {T} in its activation cost"), the permanent whose ability it is ("an ability of an
     * artifact", judged as it last existed and from {@code watcher}'s point of view; an ability of a card that isn't a
     * permanent has none, CR 109.2), the activated ability on the stack with its targets ("that targets only Bill
     * Potts") and what was paid to activate it ("if life was paid to activate it", {@code lifePaid}) must match the
     * trigger's filters, and its event condition (CR 603.2) must be true in {@code context}. The stack door judges its
     * limit (CR 603.2h) and intervening "if" (CR 603.4); "if mana from a Treasure was spent to activate it" is a fact of
     * the activation, which {@code context} carries.
     */
    private boolean activationTriggers(GameData gameData, Permanent watcher, UUID watcherControllerId,
                                       ActivationAbility watching, SpellEvent.Activated activation, int lifePaid,
                                       ConditionContext context) {
        AbilityTrigger trigger = watching.trigger();
        if (trigger.kind() != null && !trigger.kind().matches(activation.ability())) {
            return false;
        }
        if (trigger.source() != null) {
            if (activation.activatedPermanent() == null) return false;
            FilterContext filterContext = watcher == null
                    ? FilterContext.of(gameData).withSourceControllerId(watcherControllerId)
                    : activatedPermanentFilterContext(gameData, watcher, watcherControllerId,
                    activation.activatedPermanent());
            if (!predicateEvaluationService.matchesPermanentPredicate(activation.activatedPermanent(),
                    trigger.source(), filterContext)) {
                return false;
            }
        }
        if (trigger.stackEntry() != null && !targetLegalityService.matchesStackEntryPredicate(
                gameData, activation.abilityEntry(), trigger.stackEntry(), watcherControllerId, watcher, null, null,
                watching.ability().gainLink())) {
            return false;
        }
        if (!activationPaymentMatches(trigger, activation.abilityEntry(), lifePaid)) {
            return false;
        }
        TriggerOptions options = watching.ability().options();
        if (options.multiplicity() != TriggerMultiplicity.EACH) {
            throw new IllegalStateException(watching.ability() + ": an activation ability has a multiplicity "
                    + "the activation collector doesn't judge: " + options);
        }
        return conditionEvaluationService.eventConditionMet(gameData, watching.ability(), context);
    }

    /**
     * The filter context {@code watcher} judges {@code activatedPermanent}, the permanent whose ability was activated,
     * with. An Aura or Equipment that was attached to that permanent when paying the costs took it off the battlefield
     * is attached to nothing as the ability becomes activated (it stays on the battlefield until state-based actions
     * are checked, CR 704.5m and CR 704.5n), so its "an ability of enchanted artifact" or "of equipped creature"
     * names no permanent: it is judged as it is now, unattached, not by the permanent it was last attached to.
     */
    private FilterContext activatedPermanentFilterContext(GameData gameData, Permanent watcher,
                                                          UUID watcherControllerId, Permanent activatedPermanent) {
        if (!activatedPermanent.getId().equals(watcher.getAttachedTo())
                || gameQueryService.findPermanentById(gameData, activatedPermanent.getId()) != null) {
            return watcherFilterContext(gameData, watcher, watcherControllerId);
        }
        Permanent unattached = new Permanent(watcher);
        unattached.setAttachedTo(null);
        return FilterContext.of(gameData)
                .withSourceControllerId(watcherControllerId)
                .withSourcePermanentSnapshot(unattached);
    }

    /**
     * Whether the activation on the stack as {@code abilityEntry} paid what the payment filter of {@code trigger}
     * requires: life ({@code lifePaid}, Verrak, Warped Sengir), or one or more permanents sacrificed for its costs
     * (Ashnod the Uncaring): the entry records every one, the source, the chosen ones and the granting Equipment
     * alike; or two or more loyalty counters removed for its loyalty cost (Way of the Mind Sculptor); true without
     * one.
     */
    private static boolean activationPaymentMatches(AbilityTrigger trigger, StackEntry abilityEntry, int lifePaid) {
        AbilityTrigger.ActivationPayment payment = trigger.payment();
        if (payment == null) {
            return true;
        }
        return switch (payment) {
            case LIFE -> lifePaid > 0;
            case SACRIFICE -> !abilityEntry.getSacrificedCardIds().isEmpty();
            case TWO_OR_MORE_LOYALTY_COUNTERS -> abilityEntry.getActivationLoyaltyCountersRemoved() >= 2;
        };
    }

    /**
     * The record of {@code watching}, an activation ability, for {@code activation}, stamped on its entry whatever its
     * effects are: the activated ability on the stack as its triggering spell and the {@link ActivatedAbility} ("copy
     * that ability" copies it with its targets and X for this ability's controller, CR 707.10), the permanent whose
     * ability it is with its controller ("that artifact's controller", read as the ability resolves or as the
     * permanent last existed, CR 608.2h), the life paid to activate it as its event value ("pay that much life") and
     * the activating player as the non-targeting "that player" of an "an opponent activates" trigger. An effect that acts
     * on "that ability" is aimed at it by the stack door.
     */
    private static TriggerRecord activationRecord(ActivationAbility watching, SpellEvent.Activated activation, int lifePaid) {
        return entry -> {
            entry.setNonTargeting(true);
            if (watching.trigger().player() == com.github.laxika.magicalvibes.model.trigger.PlayerRelation.OPPONENT) {
                entry.setTargetId(activation.activatingPlayerId());
            }
            entry.setTriggeringSpell(activation.abilityEntry());
            entry.setTriggeringActivatedAbility(activation.ability());
            if (lifePaid > 0) {
                entry.setEventValue(lifePaid);
            }
            if (activation.activatedPermanent() != null) {
                entry.setTriggeringPermanentId(activation.activatedPermanent().getId());
            }
            entry.setTriggeringPermanentControllerId(activation.activatedPermanentControllerId());
        };
    }

    /**
     * "When you spend this mana to cast ..." riders on a mana ability are delayed triggers created when the
     * mana is produced (CR 106.6), so they still fire if the producing permanent has left the battlefield
     * by the time the mana is spent. Only those riders are collected from the departed source's
     * last-known information.
     */
    private void dispatchDepartedManaSourceSpellCastTriggers(GameData gameData, Card spellCard,
                                                              UUID castingPlayerId, SpellEvent ctx) {
        for (UUID sourceId : List.copyOf(gameData.spellCastManaSourceIds.getOrDefault(spellCard.getId(), Set.of()))) {
            if (gameQueryService.findPermanentById(gameData, sourceId) != null) continue;
            Permanent departed = gameData.departedPermanentSnapshots.values().stream()
                    .filter(snapshot -> snapshot.getId().equals(sourceId)).findFirst().orElse(null);
            if (departed == null) continue;
            for (TriggeredAbility ability : departed.getCard().getTriggeredAbilities()) {
                SpellFilter filter = watchedSpellFilter(ability, YOU_CAST, Zone.BATTLEFIELD, false);
                if (filter != null && filter.paidWithManaFromThis()) {
                    collectSpellAbility(gameData, departed, departed.getCard(), castingPlayerId,
                            YOU_CAST, ctx, ability, filter, null);
                }
            }
        }
    }

    /**
     * Collects a "whenever [a player] casts a [quality] spell" ability: judges its spell filter and event condition and
     * hands it to the stack door, which judges its intervening "if" and limit, puts it on the stack and chooses its mode
     * and targets as it does (CR 603.3c, 603.3d). {@code perManaFromSource} says whether a "when you spend this mana to
     * cast …" rider is collected once for each mana its source produced that was spent on the spell: such a rider on a
     * mana ability is a separate delayed trigger for each of them (CR 106.6), which the "whenever you cast" collector
     * reads.
     *
     * @return whether the ability triggered
     */
    boolean collectCastAbility(SpellMatch match, CastAbility ability, SpellEvent.Cast sc,
                                      boolean perManaFromSource) {
        int copies = perManaFromSource && ability.filter().paidWithManaFromThis() && match.permanent() != null
                ? match.gameData().getSpellCastManaSourceAmount(sc.spellCard().getId(), match.permanent().getId())
                : 1;
        boolean collected = false;
        for (int i = 0; i < Math.max(1, copies); i++) {
            collected |= handleGenericSpellCastTrigger(match, ability, sc);
        }
        return collected;
    }

    /**
     * Collects a "whenever a spell you control causes you to gain card advantage" ability (Toofer, Keeper of the Full
     * Grip) for the spell {@code event} names, which just finished resolving and gave the ability's controller card
     * advantage: its event condition is judged here and the stack door puts it on the stack as written (CR 603.3), the
     * spell recorded as the entry's triggering spell.
     *
     * @return whether the ability triggered
     */
    boolean collectCardAdvantageAbility(SpellMatch match, TriggeredAbility ability,
                                                SpellEvent.CardAdvantage event) {
        Card sourceCard = match.sourceCard() != null ? match.sourceCard() : match.permanent().getCard();
        ConditionContext context = match.permanent() == null
                ? ConditionContext.forCard(sourceCard, match.controllerId())
                : ConditionContext.forPermanent(match.permanent(), match.controllerId());
        if (!conditionEvaluationService.eventConditionMet(match.gameData(), ability, context)) {
            return false;
        }
        StackEntry spell = event.spell();
        return triggeredAbilityStackService.put(match.gameData(), new TriggeredAbilityRequest(ability, sourceCard,
                match.permanent(), match.controllerId(), abilityDescription(sourceCard), context, entry -> {
                    entry.setNonTargeting(true);
                    entry.setTriggeringCardId(spell.getTargetableId());
                    entry.setTriggeringSpell(spell);
                }));
    }

    private int kickedCount(StackEntry spellEntry) {
        // Only the spell's own kicker kicks it (CR 702.33d): not an optional cost that isn't kicker, nor one perpetually
        // granted to its card (offspring, CR 702.175a).
        boolean ownKickerPaid = spellEntry.getCard().getStaticEffects().stream()
                .filter(com.github.laxika.magicalvibes.model.effect.KickerEffect.class::isInstance)
                .map(com.github.laxika.magicalvibes.model.effect.KickerEffect.class::cast)
                .findFirst().map(com.github.laxika.magicalvibes.model.effect.KickerEffect::countsAsKicker)
                .orElse(false);
        int count = spellEntry.isKicked() && ownKickerPaid
                && !spellEntry.getCard().getKeywords().contains(Keyword.BARGAIN) ? 1 : 0;
        int repeatedMultikickerCount = spellEntry.getCard().getCastingCosts().stream()
                .filter(RepeatableAdditionalManaCost.class::isInstance)
                .map(RepeatableAdditionalManaCost.class::cast)
                .mapToInt(cost -> cost.multikickerPaymentCount(spellEntry.getRepeatedAdditionalCosts()))
                .sum();
        return count + repeatedMultikickerCount;
    }

    /**
     * Collects a "whenever [a player] copies a [quality] spell" ability: judges the copied spell and its stack object
     * against the copy trigger's {@code filter} (a copy isn't cast, so that is all the filter says) and hands the
     * ability to the stack door, the copy recorded as its triggering spell, the copying player as "that player" and the
     * copy's mana value as the event's value, whatever its effects are; its targets are chosen as it goes on the stack
     * (CR 603.3d).
     *
     * @return whether the ability triggered
     */
    boolean collectCopyAbility(SpellMatch match, TriggeredAbility ability, SpellFilter filter,
                                       SpellEvent.Copied copied) {
        StackEntry copy = copied.copy();
        boolean isSpell = switch (copy.getEntryType()) {
            case CREATURE_SPELL, ENCHANTMENT_SPELL, SORCERY_SPELL, INSTANT_SPELL,
                 ARTIFACT_SPELL, PLANESWALKER_SPELL, BATTLE_SPELL -> true;
            default -> false;
        };
        if (!isSpell) {
            return false;
        }
        if (filter.stackEntry() != null
                && !predicateEvaluationService.matchesStackEntryPredicate(
                copy, filter.stackEntry(), match.permanent().getAttachedTo())) {
            return false;
        }
        if (filter.spell() != null
                && !predicateEvaluationService.matchesCardPredicateForAbility(
                copy.getCard(), filter.spell(),
                match.permanent().getOriginalCard().getId(), match.gameData(),
                copied.copyingPlayerId(), null, match.gainLink())) {
            return false;
        }
        ConditionContext context = ConditionContext.forPermanent(match.permanent(), match.controllerId())
                .withTriggeringSpell(copy);
        if (!conditionEvaluationService.eventConditionMet(match.gameData(), ability, context)) {
            return false;
        }
        Card copiedCard = copy.getCard();
        int copiedSpellManaValue = match.gameData().spellManaValueOf(copiedCard, copy.getXValue());
        Card sourceCard = match.permanent().getCard();
        return triggeredAbilityStackService.put(match.gameData(), new TriggeredAbilityRequest(ability, sourceCard,
                match.permanent(), match.controllerId(),
                FaceDownVisibility.ref(match.gameData(), sourceCard).renderPublic() + "'s ability", context, entry -> {
                    entry.setTargetId(copied.copyingPlayerId());
                    entry.setNonTargeting(true);
                    entry.setTriggeringCardId(copiedCard.getId());
                    entry.setTriggeringSpell(copy);
                    entry.setEventValue(copiedSpellManaValue);
                }).withCause(new TriggerCause.SpellCastOrCopied(copy.getCard(), copied.copyingPlayerId())));
    }

    private static boolean mentionsXInManaCost(CardPredicate predicate) {
        return switch (predicate) {
            case null -> false;
            case CardHasXInManaCostPredicate ignored -> true;
            case CardAllOfPredicate allOf -> allOf.predicates().stream()
                    .anyMatch(SpellTriggers::mentionsXInManaCost);
            case CardAnyOfPredicate anyOf -> anyOf.predicates().stream()
                    .anyMatch(SpellTriggers::mentionsXInManaCost);
            case CardNotPredicate not -> mentionsXInManaCost(not.predicate());
            default -> false;
        };
    }

    /**
     * The spell as it exists on the stack: an {@code {X}} in its mana cost is the chosen X value (CR 202.3e),
     * so a mana value filter sees the real total. Returns the card itself when there is no chosen X.
     */
    private static Card adventureHalfOnStack(StackEntry spellEntry, Card spellCard) {
        if (spellEntry == null || !(spellEntry.isCastWithAdventure() || spellEntry.isCastWithOmen())) {
            return spellCard;
        }
        Card physical = spellEntry.getPhysicalCard() != null ? spellEntry.getPhysicalCard() : spellCard;
        // The face's characteristics on the card itself, so its owner ("a spell you don't own") and id stay the card's.
        return physical.getBackFaceCard() != null
                ? physical.createRuntimeCopyWithFace(physical.getBackFaceCard()) : spellCard;
    }

    /**
     * A nonmodal double-faced spell cast transformed has only its back face's characteristics but its front face's
     * mana value (CR 202.3b, 712.6b): {@code spellFace} with that mana value, so a filter on the spell ("a spell with
     * mana value 5 or greater") reads it; any other spell's {@code spellFace} as it is.
     */
    private static Card transformedSpellWithItsManaValue(GameData gameData, StackEntry spellEntry, Card spellFace) {
        if (spellEntry == null || !spellEntry.isCastTransformedNonmodal()) {
            return spellFace;
        }
        Card onStack = spellFace.createRuntimeCopy();
        // The mana the card perpetually incorporated is added again whenever its mana value is read.
        onStack.setCombinedManaValue(0);
        int perpetualIncrease = gameData.manaValueOf(onStack);
        onStack.setCombinedManaValue(gameData.spellManaValueOf(spellEntry) - perpetualIncrease);
        return onStack;
    }

    private static Card spellOnStackWithChosenX(GameData gameData, Card spellCard, Integer chosenX) {
        String manaCost = gameData.baseManaCostOf(spellCard);
        if (chosenX == null || manaCost == null || !manaCost.contains("{X}")) {
            return spellCard;
        }
        Card onStack = spellCard.createRuntimeCopy();
        onStack.setManaCost(manaCost.replace("{X}", "{" + chosenX + "}"));
        return onStack;
    }

    private boolean handleGenericSpellCastTrigger(SpellMatch match, CastAbility trigger, SpellEvent.Cast cast) {
        Card spellCard = cast.spellCard();
        UUID castingPlayerId = cast.castingPlayerId();
        // An ability the source gives the spell ("spells you cast … have cascade, cascade") is the spell's: the spell is
        // its source (CR 113.7) and each instance triggers separately (CR 702.85c). One a resolution gave the next such
        // spell ("the next creature spell you cast this turn has cascade") is used up by the spell it applied to.
        if (trigger.filter().grantedToTheSpell() && match.sourceCard() != spellCard) {
            boolean queued = false;
            SpellMatch spellSourced = new SpellMatch(match.gameData(), null, match.controllerId(), spellCard,
                    match.sourcePlanarObject(), null, null);
            for (EffectRegistration cascade : trigger.ability().effects()) {
                queued |= handleGenericSpellCastTrigger(spellSourced,
                        CastAbility.of(trigger.ability().withEffects(List.of(cascade)), trigger.filter()), cast);
            }
            TemporaryGlobalTriggeredAbility nextSpellGrant = match.delayed();
            if (queued && nextSpellGrant != null && nextSpellGrant.triggersOnce()) {
                match.gameData().temporaryGlobalTriggeredAbilities.removeIf(listed -> listed == nextSpellGrant);
            }
            return queued;
        }
        if (!castFilterMatches(match, trigger.filter(), cast)) {
            return false;
        }
        Card sourceCard = match.sourceCard() != null ? match.sourceCard() : match.permanent().getCard();
        StackEntry triggeringSpell = findStackEntryForCard(match.gameData(), spellCard.getId());
        // "Whenever you cast a kicked spell": the number of times it was kicked is the event value (CR 702.33d).
        int kickCount = trigger.filter().kicker() != SpellFilter.Kicker.ANY ? kickedCount(triggeringSpell) : 0;
        Integer spellXValue = triggeringSpell == null ? null : triggeringSpell.getXValue();

        boolean interveningSpellManaValueCondition =
                trigger.interveningIf() instanceof SpellManaValueEqualsSourceCounters;
        int interveningSpellManaValue = interveningSpellManaValueCondition
                ? spellManaValue(match.gameData(), spellCard) : 0;
        // The conditions on the spell ("if at least four mana was spent to cast it") read it as it is on the stack, its
        // mana spent recorded as it became cast; the entry keeps it as its triggering spell for the check as it resolves.
        ConditionContext interveningContext = (match.permanent() == null
                ? ConditionContext.forCard(sourceCard, match.controllerId())
                : ConditionContext.forPermanent(match.permanent(), match.controllerId()))
                .withXValue(spellXValue == null ? 0 : spellXValue)
                .withTriggeringSpell(triggeringSpell)
                .withGainLink(match.gainLink());
        if (interveningSpellManaValueCondition) {
            interveningContext = interveningContext.withEventValue(interveningSpellManaValue);
        }
        // "Whenever you cast a spell while …" (CR 603.2): the cast event itself requires the condition, so it is
        // checked only now, never again as the ability resolves.
        if (trigger.eventCondition() != null
                && !conditionEvaluationService.isMet(match.gameData(), trigger.eventCondition(),
                interveningContext)) {
            return false;
        }

        // A permanent target restricted by "that spell's mana value" (Skyfire Kirin) is chosen as the ability goes on
        // the stack (CR 603.3d), against the spell's mana value as the ability's X. Otherwise the ability's X is the
        // spell's: an effect's own filter "with that spell's mana value" (Celestial Kirin's destroy, Infernal Kirin's
        // discard), "the amount of mana spent to cast that spell" and "for each color of mana spent to cast that spell"
        // read the triggering spell as the ability resolves.
        TargetFilter abilityTargetFilter = trigger.targetFilter() != null ? trigger.targetFilter()
                : boundTargetFilter(sourceCard, trigger.effects());
        int abilityX = readsManaValueX(abilityTargetFilter)
                ? spellManaValue(match.gameData(), spellCard)
                : spellXValue != null ? spellXValue : 0;
        // The cast event's value, recorded on every entry and choice whatever the effects are: the number of kicks for a
        // kicked-spell ability, else the spell's mana value as the ability triggers (with the chosen X, CR 202.3e). An
        // effect reads "that spell's mana value" as it resolves (TargetSpellManaValue: the live spell, else the entry's
        // snapshot of it, CR 608.2h), so this value is only the fallback where neither is kept.
        int eventValue = interveningSpellManaValueCondition ? interveningSpellManaValue
                : (trigger.filter().kicker() != SpellFilter.Kicker.ANY) ? kickCount
                : spellManaValue(match.gameData(), spellCard);
        List<UUID> spellTargets = new ArrayList<>();
        if (triggeringSpell != null) {
            if (triggeringSpell.getTargetId() != null) {
                spellTargets.add(triggeringSpell.getTargetId());
            }
            spellTargets.addAll(triggeringSpell.getDeclaredTargetIds());
        }
        int castIndex = match.gameData().getSpellCastIndexThisTurn(castingPlayerId, spellCard.getId());
        int turnCastIndex = match.gameData().getSpellCastOrdinalThisTurn(spellCard.getId()) - 1;
        Permanent source = match.permanent();
        com.github.laxika.magicalvibes.model.planar.PlanarObject planarObject = match.sourcePlanarObject();
        // What the cast event was, whatever the effects are: "that player" is the caster, the entry's non-targeting
        // player; "that spell" is its triggering card and spell ("counter that spell", "copy it", Bloodlord of
        // Vaasgoth's "it" and "its targets" as the spell was cast), as it last existed once it has left (CR 608.2h);
        // the source as the ability triggered, its last known information once it has left the battlefield and what a
        // transform instruction compares (CR 701.27f).
        TriggerRecord record = entry -> {
            entry.setTargetId(castingPlayerId);
            entry.setNonTargeting(true);
            entry.setTriggeringPlayerId(castingPlayerId);
            entry.setCounteredSpellControllerId(castingPlayerId);
            entry.setTriggeringCardId(spellCard.getId());
            entry.setTriggeringSpell(triggeringSpell);
            entry.setTriggeringSpellCastIndex(castIndex);
            entry.setTriggeringSpellTurnCastIndex(turnCastIndex);
            if (triggeringSpell != null) {
                entry.setTriggeringSpellTargetIds(List.copyOf(spellTargets));
            }
            entry.setTriggeringCardSnapshot(spellCard);
            entry.setEventValue(eventValue);
            entry.setXValue(abilityX);
            if (source != null) {
                entry.setSourcePermanentSnapshot(new Permanent(source));
            }
            if (planarObject != null) {
                entry.setSourcePlanarObject(planarObject.copy());
            }
        };
        TriggeredAbilityRequest request = new TriggeredAbilityRequest(trigger.ability(), sourceCard, source,
                match.controllerId(), abilityDescription(sourceCard), interveningContext,
                match.delayed() == null ? record : EventAbilitySupport.delayedRecord(match.delayed(), record))
                .withCause(new TriggerCause.SpellCastOrCopied(spellCard, castingPlayerId));
        boolean triggered = triggeredAbilityStackService.put(match.gameData(), request);
        // "Whenever a player kicks a spell": once for each time it was kicked.
        for (int kick = 1; triggered && trigger.filter().kicker() == SpellFilter.Kicker.EACH_KICK && kick < kickCount;
             kick++) {
            triggeredAbilityStackService.put(match.gameData(), request);
        }
        return triggered;
    }

    /**
     * Whether {@code cast} meets {@code filter}, the spell filter of a cast ability of the object {@code match} names
     * (CR 603.2): every field but {@link SpellFilter#grantedToTheSpell}, which says whose ability it is rather than which
     * casts trigger it. Judged by every cast reader: the generic one ({@link #handleGenericSpellCastTrigger}) and the
     * graveyard, hand and command-zone ones. A copy trigger's filter is judged by {@link #collectCopyAbility}, since a
     * copy isn't cast.
     */
    private boolean castFilterMatches(SpellMatch match, SpellFilter filter, SpellEvent.Cast cast) {
        GameData gameData = match.gameData();
        Card spellCard = cast.spellCard();
        UUID castingPlayerId = cast.castingPlayerId();
        // "Whenever you cast your first spell of the game" (Chancellor of the Annex).
        if (filter.firstThisGame() && !cast.firstSpellOfGame()) {
            return false;
        }
        UUID sourcePermanentId = match.permanent() == null ? null : match.permanent().getId();
        UUID sourceOriginalCardId = match.permanent() == null
                ? match.sourceCard().getId() : match.permanent().getOriginalCard().getId();

        if (filter.expend() > 0) {
            int totalManaSpent = gameData.getManaSpentToCastSpellsThisTurn(castingPlayerId);
            int manaSpentOnThisSpell = gameData.getSpellCastManaSpent(spellCard.getId());
            if (totalManaSpent < filter.expend()
                    || totalManaSpent - manaSpentOnThisSpell >= filter.expend()) {
                return false;
            }
        }
        if (filter.paidWithManaFromThis()
                && (sourcePermanentId == null
                || !gameData.spellCastUsedManaFromSource(spellCard.getId(), sourcePermanentId))) {
            return false;
        }
        if (filter.paidWithTreasureMana()
                && !gameData.spellCastUsedTreasureMana(spellCard.getId())) {
            return false;
        }

        // "Whenever you cast a spell during an opponent's turn" — the source's controller must not be
        // the active player when the spell is cast (Glen Elendra Pranksters).
        if ((filter.turn() == SpellFilter.Turn.OPPONENTS)
                && match.controllerId().equals(gameData.activePlayerId)) return false;

        // "Whenever an opponent casts a spell during your turn" — the source's controller must be
        // the active player when the spell is cast (Eyes of the Wisent).
        if ((filter.turn() == SpellFilter.Turn.YOURS)
                && !match.controllerId().equals(gameData.activePlayerId)) return false;

        // "Whenever a player casts a spell, if it isn't that player's turn" — compare the
        // caster with the active player, rather than the trigger source's controller.
        if ((filter.turn() == SpellFilter.Turn.NOT_CASTERS)
                && gameData.activePlayerId != null
                && gameData.activePlayerId.equals(castingPlayerId)) return false;
        // Check the timing of the cast event itself, rather than the timing at which this
        // triggered ability resolves.
        if (filter.duringCombat()
                && (gameData.currentStep == null || !gameData.currentStep.isCombatPhase())) {
            return false;
        }
        if (filter.castFrom() != null && !cast.wasCastFrom(filter.castFrom())
                || filter.notCastFrom() != null && cast.wasCastFrom(filter.notCastFrom())) {
            return false;
        }

        StackEntry triggeringSpell = findStackEntryForCard(gameData, spellCard.getId());
        // "Whenever you cast a kicked spell" (CR 702.33d).
        if (filter.kicker() != SpellFilter.Kicker.ANY && (triggeringSpell == null || kickedCount(triggeringSpell) == 0)) {
            return false;
        }
        Integer spellXValue = triggeringSpell == null ? null : triggeringSpell.getXValue();
        // A spell cast as an Adventure has only the adventure half's characteristics while on the stack
        // (CR 716.3b), so its colors, types and mana cost are read from that half.
        Card spellFace = transformedSpellWithItsManaValue(gameData, triggeringSpell,
                adventureHalfOnStack(triggeringSpell, spellCard));
        // A spell keeps the {X} in its mana cost on the stack (CR 107.3), so a filter asking for it
        // reads the printed cost rather than the cost with the chosen X substituted.
        Card evaluatedSpell = mentionsXInManaCost(filter.spell())
                ? spellFace : spellOnStackWithChosenX(gameData, spellFace, spellXValue);
        if (!predicateEvaluationService.matchesCardPredicateForAbility(evaluatedSpell, filter.spell(),
                sourceOriginalCardId, gameData, castingPlayerId, spellXValue, match.gainLink())) return false;

        if (filter.twoOrMoreCardTypes()
                && !hasAtLeastTwoCardTypes(gameData, spellCard, castingPlayerId)) {
            return false;
        }

        if (filter.nthThisTurn() > 0 && !isNthMatchingSpell(gameData, filter, castingPlayerId)) {
            return false;
        }

        if (filter.nthOrLaterThisTurn() > 0
                && !hasAtLeastMatchingSpell(gameData, filter, castingPlayerId)) {
            return false;
        }
        // Repartee-style condition on the cast spell's chosen targets (e.g. "targets a creature"),
        // or source-relative mana-value gates (e.g. Imminent Doom — MV equals counters on source).
        // Evaluated from the trigger source's controller, so "you"/"you control" in the predicate
        // means the ability's controller — not the caster (Reparations, an opponent-cast trigger).
        return filter.stackEntry() == null || triggeringSpell != null
                && matchesCastSpellPredicate(match, triggeringSpell, filter.stackEntry(),
                cast.exiledSourcePermanentId(), cast.exiledCopyScopeId());
    }

    /**
     * The stack description of an ability of {@code sourceCard}: an emblem's ability (its source is the emblem's card,
     * {@link CardType#EMBLEM}) is the emblem's, any other the card's.
     */
    private static String abilityDescription(Card sourceCard) {
        return sourceCard.getName() + (sourceCard.hasType(CardType.EMBLEM) ? "'s emblem" : "'s ability");
    }

    /** Whether {@code filter} restricts a permanent target by the X the ability goes on the stack with. */
    private static boolean readsManaValueX(TargetFilter filter) {
        return filter instanceof PermanentPredicateTargetFilter permanentFilter
                && readsManaValueX(permanentFilter.predicate());
    }

    private static boolean readsManaValueX(PermanentPredicate predicate) {
        return switch (predicate) {
            case PermanentManaValueEqualsXPredicate ignored -> true;
            case PermanentMaxManaValueXPredicate ignored -> true;
            case PermanentAllOfPredicate allOf -> allOf.predicates().stream()
                    .anyMatch(SpellTriggers::readsManaValueX);
            case PermanentAnyOfPredicate anyOf -> anyOf.predicates().stream()
                    .anyMatch(SpellTriggers::readsManaValueX);
            case PermanentNotPredicate not -> readsManaValueX(not.predicate());
            case null, default -> false;
        };
    }


    /**
     * The filter of the target group the ability's effects are bound to, or {@code null} for none: a "whenever you
     * cast a spell" ability declares its target as a target group of the card ({@code target(filter).addTrigger(…)}),
     * bound to its effect or to the "you may" / "you may pay" effect around it.
     */
    private static TargetFilter boundTargetFilter(Card sourceCard, List<CardEffect> effects) {
        List<Integer> groups = boundTargetGroups(sourceCard, effects);
        return groups.isEmpty() ? null : sourceCard.getTargetGroups().get(groups.getFirst()).getFilter();
    }

    /**
     * The indexes of the target groups the ability's effects are bound to (directly, or through the "you may" / "you
     * may pay" effect around them), in their effects' order, each once; empty for none.
     */
    private static List<Integer> boundTargetGroups(Card sourceCard, List<CardEffect> effects) {
        List<Integer> indexes = new ArrayList<>();
        List<com.github.laxika.magicalvibes.model.TargetGroup> groups = sourceCard.getTargetGroups();
        for (CardEffect effect : effects) {
            int index = sourceCard.getEffectTargetIndex(effect);
            for (int group = 0; index < 0 && group < groups.size(); group++) {
                for (CardEffect candidate : sourceCard.getEffectsBoundToTargetGroup(group)) {
                    CardEffect wrapped = candidate instanceof MayEffect may ? may.wrapped()
                            : candidate instanceof UnlessPaysEffect unless ? unless.ifPaid() : null;
                    if (wrapped == effect || wrapped instanceof SequenceEffect sequence
                            && sequence.steps().stream().anyMatch(step -> step == effect)) {
                        index = group;
                        break;
                    }
                }
            }
            if (index >= 0 && index < groups.size() && !indexes.contains(index)) {
                indexes.add(index);
            }
        }
        return indexes;
    }

    private boolean matchesCastSpellPredicate(SpellMatch match, StackEntry spellEntry,
                                               StackEntryPredicate predicate, UUID exiledSourcePermanentId,
                                               UUID exiledCopyScopeId) {
        // "A card exiled with this": the card was cast from exile while exiled with the ability's source, the
        // permanent, the face-up plane (The Matrix of Time) or the permanent that registered the ability (Apple of
        // Eden, Isu Relic), which the cast event names since the card has left exile; by an ability of the copy effect
        // supplying the triggered ability, so a copy doesn't trigger on what it exiled before (CR 607.1, 707.7). A delayed
        // ability made with the cards one resolution exiled is about those alone.
        if (predicate instanceof StackEntryIsCardExiledWithSourcePredicate) {
            UUID sourceId = match.exiledWithSourceId();
            Card castCard = spellEntry.getPhysicalCard() != null ? spellEntry.getPhysicalCard() : spellEntry.getCard();
            return match.exiledByItsMaker(castCard.getId()) && sourceId != null && sourceId.equals(exiledSourcePermanentId)
                    && Objects.equals(match.exiledWithCopyScopeId(), exiledCopyScopeId);
        }
        if (predicate instanceof StackEntryCouldTargetAnotherPermanentPredicate couldTarget) {
            return couldTargetAnotherPermanent(match, spellEntry, couldTarget);
        }
        // "Whenever they cast a spell": the player the delayed ability's maker named (Nuka-Nuke Launcher).
        if (predicate instanceof StackEntryControlledByWatchedPlayerPredicate) {
            UUID watchedPlayerId = match.delayed() == null ? null : match.delayed().watchedPlayerId();
            return watchedPlayerId != null && watchedPlayerId.equals(spellEntry.getControllerId());
        }
        if (predicate instanceof StackEntryAllOfPredicate allOf) {
            return allOf.predicates().stream().allMatch(nested ->
                    matchesCastSpellPredicate(match, spellEntry, nested, exiledSourcePermanentId, exiledCopyScopeId));
        }
        if (match.permanent() == null && match.delayed() != null && match.delayed().sourcePermanentId() != null) {
            // A delayed ability's "this creature" is its source (CR 603.7e): the permanent, or its last known information
            // once it has left the battlefield ("less than or equal to Loki's power", CR 113.7a).
            UUID sourceId = match.delayed().sourcePermanentId();
            Permanent live = gameQueryService.findPermanentById(match.gameData(), sourceId);
            Permanent departed = live != null ? null : match.gameData().departedPermanentSnapshots.values().stream()
                    .filter(snapshot -> snapshot.getId().equals(sourceId)).findFirst().orElse(null);
            return targetLegalityService.matchesStackEntryPredicate(match.gameData(), spellEntry, predicate,
                    match.controllerId(), live != null ? live : departed, null,
                    departed == null ? null : departed.getLastKnownPower(), match.gainLink());
        }
        return targetLegalityService.matchesStackEntryPredicate(match.gameData(), spellEntry,
                predicate, match.controllerId(), match.permanent(), null, null, match.gainLink());
    }

    /**
     * Whether {@code spellEntry} could target a permanent matching the predicate's filter, judged from the ability's
     * controller, other than the permanents it targets (and, for "another opponent", controlled by a player other than
     * its target's controller): an intervening "if" (CR 603.4) the copy effect checks again as it resolves.
     */
    private boolean couldTargetAnotherPermanent(SpellMatch match, StackEntry spellEntry,
                                                StackEntryCouldTargetAnotherPermanentPredicate predicate) {
        GameData gameData = match.gameData();
        Set<UUID> spellTargets = new java.util.HashSet<>(spellEntry.getDeclaredTargetIds());
        if (spellEntry.getTargetId() != null) {
            spellTargets.add(spellEntry.getTargetId());
        }
        Set<UUID> targetControllers = new java.util.HashSet<>();
        for (UUID targetId : spellTargets) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, targetId);
            if (controllerId != null) {
                targetControllers.add(controllerId);
            }
        }
        Set<UUID> spellTargetableIds = Set.copyOf(validTargetService.computeValidTargetsForSpell(gameData,
                spellEntry.getCard(), spellEntry.getControllerId(), List.of(), spellEntry.getXValue(), null)
                .validPermanentIds());
        FilterContext filterContext = FilterContext.of(gameData).withSourceControllerId(match.controllerId());
        for (UUID permanentId : spellTargetableIds) {
            if (spellTargets.contains(permanentId)) {
                continue;
            }
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            UUID controllerId = gameQueryService.findPermanentController(gameData, permanentId);
            if (permanent == null || controllerId == null
                    || predicate.otherThanTargetController() && targetControllers.contains(controllerId)) {
                continue;
            }
            if (predicateEvaluationService.matchesPermanentPredicate(permanent, predicate.filter(), filterContext)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasAtLeastTwoCardTypes(GameData gameData, Card card, UUID playerId) {
        int cardTypeCount = 0;
        for (CardType cardType : CardType.values()) {
            if (gameQueryService.cardHasType(card, cardType, gameData, playerId)
                    && ++cardTypeCount >= 2) {
                return true;
            }
        }
        return false;
    }

    private boolean isNthMatchingSpell(GameData gameData, SpellFilter filter, UUID playerId) {
        return matchingSpellCount(gameData, filter, playerId) == filter.nthThisTurn();
    }

    private boolean hasAtLeastMatchingSpell(GameData gameData, SpellFilter filter, UUID playerId) {
        return matchingSpellCount(gameData, filter, playerId) >= filter.nthOrLaterThisTurn();
    }

    /**
     * The spells this turn that match {@code filter}'s spell predicate: the casting player's, or every player's for "the
     * first noncreature spell of a turn", only those cast from the filter's cast zone when it names one, those not cast
     * from the zone it excludes ("the first spell you cast from anywhere other than your hand each turn"), and those
     * mana from a Treasure was spent to cast when it asks for that ("the first spell you cast each turn that mana from a
     * Treasure was spent to cast").
     */
    private long matchingSpellCount(GameData gameData, SpellFilter filter, UUID playerId) {
        List<UUID> players = filter.everyPlayersSpells() ? List.copyOf(gameData.playerIds) : List.of(playerId);
        long matchingSpells = 0;
        for (UUID player : players) {
            List<Card> spells = filter.castFrom() == null ? gameData.getSpellsCastThisTurn(player)
                    : gameData.getSpellsCastThisTurn(player, filter.castFrom());
            matchingSpells += matchingCasts(gameData, filter, player, spells);
            // A card cast twice in a turn (from the hand, then with flashback) is two casts: the excluded zone's
            // casts are taken away one by one, not every cast of the card.
            if (filter.notCastFrom() != null) {
                matchingSpells -= matchingCasts(gameData, filter, player,
                        gameData.getSpellsCastThisTurn(player, filter.notCastFrom()));
            }
        }
        return matchingSpells;
    }

    /** How many of {@code spells}, {@code player}'s casts this turn, match the trigger's spell filter. */
    private long matchingCasts(GameData gameData, SpellFilter filter, UUID player, List<Card> spells) {
        return spells.stream()
                .filter(spell -> !filter.paidWithTreasureMana()
                        || gameData.wasSpellCastUsingTreasureManaThisTurn(spell.getId()))
                .filter(spell -> predicateEvaluationService.matchesCardPredicate(
                        spell, filter.spell(), null, gameData, player))
                .count();
    }

    private StackEntry findStackEntryForCard(com.github.laxika.magicalvibes.model.GameData gameData, UUID cardId) {
        for (StackEntry se : gameData.stack) {
            if (se.isIdentifiedBy(cardId)) {
                return se;
            }
        }
        return null;
    }

    private int spellManaValue(com.github.laxika.magicalvibes.model.GameData gameData, Card spellCard) {
        StackEntry spellEntry = findStackEntryForCard(gameData, spellCard.getId());
        return spellEntry != null ? gameData.spellManaValueOf(spellEntry) : gameData.spellManaValueOf(spellCard, 0);
    }

    /**
     * Collects {@code ability}, whose land-play trigger {@code trigger} narrows the land played by a filter or by the
     * zone it was played from, for the land play {@code landPlayed}: the trigger's filters and its event condition are
     * judged as the land is played, and the stack door judges its intervening "if" (CR 603.4; checked again as it
     * resolves) and limit and puts it on the stack as one object (CR 603.3), choosing its targets as it goes there
     * (CR 603.3d). The record names the player who played the land as the non-targeting "that player" and the land as
     * the triggering card ("that card", "that card's name"), whatever the effects are, with the source as it triggered
     * (what a transform instruction compares, CR 701.27f). The land played is the triggering card the event condition
     * and intervening "if" read ("if it shares a mana value"); one the card writes as an effect condition on the
     * triggering card ("if it shares a card type with the exiled card") is the card's own effect, judged as it resolves.
     *
     * @return whether the ability triggered
     */
    private boolean collectLandPlayAbility(SpellMatch match, TriggeredAbility ability, LandPlayTrigger trigger,
                                          SpellEvent.LandPlayed landPlayed) {
        if (trigger.playedFrom() != null && landPlayed.playZone() != trigger.playedFrom()
                || trigger.notPlayedFrom() != null && landPlayed.playZone() == trigger.notPlayedFrom()) {
            return false;
        }
        // "A card exiled with this": the land was exiled with the ability's source, the permanent, the face-up plane or
        // the permanent that registered the ability, which the land-play event names since the land has left exile.
        if (trigger.exiledWithSource()) {
            UUID sourceId = match.exiledWithSourceId();
            if (!match.exiledByItsMaker(landPlayed.landCard().getId())
                    || sourceId == null || !sourceId.equals(landPlayed.exiledSourcePermanentId())
                    || !Objects.equals(match.exiledWithCopyScopeId(), landPlayed.exiledCopyScopeId())) {
                return false;
            }
        }
        Card sourceCard = match.permanent() != null ? match.permanent().getCard() : match.sourceCard();
        UUID sourceCardId = match.permanent() != null ? match.permanent().getOriginalCard().getId()
                : match.sourceCard().getId();
        CardPredicate filter = trigger.filter();
        if (filter != null && !predicateEvaluationService.matchesCardPredicateForAbility(landPlayed.landCard(), filter,
                sourceCardId, match.gameData(), match.controllerId(), null, match.gainLink())) {
            return false;
        }
        ConditionContext context = (match.permanent() != null
                ? ConditionContext.forPermanent(match.permanent(), match.controllerId())
                : ConditionContext.forCard(sourceCard, match.controllerId()))
                .withTriggeringCard(landPlayed.landCard());
        if (!conditionEvaluationService.eventConditionMet(match.gameData(), ability, context)) {
            return false;
        }
        Permanent source = match.permanent();
        PlanarObject planarObject = match.sourcePlanarObject();
        Card land = landPlayed.landCard();
        TriggerRecord record = entry -> {
            entry.setTargetId(landPlayed.playingPlayerId());
            entry.setNonTargeting(true);
            entry.setTriggeringCardId(land.getId());
            entry.setTriggeringCards(List.of(land));
            if (source != null) {
                entry.setSourcePermanentSnapshot(new Permanent(source));
            }
            if (planarObject != null) {
                entry.setSourcePlanarObject(planarObject);
            }
        };
        boolean triggered = triggeredAbilityStackService.put(match.gameData(), new TriggeredAbilityRequest(ability,
                sourceCard, source, match.controllerId(), sourceCard.getName() + "'s ability", context,
                match.delayed() == null ? record : EventAbilitySupport.delayedRecord(match.delayed(), record)));
        if (triggered) {
            gameLogService.append(match.gameData(), GameLog.abilityTriggers(sourceCard));
        }
        return triggered;
    }


    /**
     * {@code ability}'s land-play trigger condition that narrows {@code watched} by a filter or a zone, functioning in
     * {@code zone} (or in any zone when {@code anyZone}, as a granted ability is read), or {@code null} when the ability
     * has none: then it is read by its unfiltered trigger, if it has {@code watched}.
     */
    static LandPlayTrigger watchedLandPlayTrigger(TriggeredAbility ability, Trigger watched, Zone zone,
                                                  boolean anyZone) {
        for (TriggerCondition condition : ability.conditions()) {
            if (condition.trigger() instanceof LandPlayTrigger landPlay && landPlay.filtered()
                    && landPlay.unfiltered().equals(watched)
                    && (anyZone || condition.zones().functionsIn(zone))) {
                return landPlay;
            }
        }
        return null;
    }

    /** Whether {@code ability} has a cast, copy or land-play trigger condition that narrows {@code watched}. */
    private static boolean readsItself(TriggeredAbility ability, Trigger watched, Zone zone, boolean anyZone) {
        return watchedSpellFilter(ability, watched, zone, anyZone) != null
                || watchedLandPlayTrigger(ability, watched, zone, anyZone) != null;
    }

    /**
     * The filter of {@code ability}'s cast or copy trigger condition that narrows {@code watched}, functioning in
     * {@code zone} (or in any zone when {@code anyZone}, as a granted ability is read), or {@code null} when it has none.
     */
    static SpellFilter watchedSpellFilter(TriggeredAbility ability, Trigger watched, Zone zone, boolean anyZone) {
        for (TriggerCondition condition : ability.conditions()) {
            if (condition.trigger() instanceof SpellTrigger spell && spell.filter() != null
                    && spell.unfiltered().equals(watched)
                    && (anyZone || condition.zones().functionsIn(zone))) {
                return spell.filter();
            }
        }
        return null;
    }

    /**
     * The filter {@code ability} is judged with on {@code watched}: its trigger's filter ({@link #watchedSpellFilter}),
     * or {@link SpellFilter#ANY} for a cast trigger without one ("whenever an opponent casts a spell": any spell), so
     * the record names the spell, its caster and the cast event's value whatever the effects are; {@code null} when
     * neither applies.
     */
    private static SpellFilter collectedSpellFilter(TriggeredAbility ability, Trigger watched, Zone zone,
                                                    boolean anyZone) {
        SpellFilter filter = watchedSpellFilter(ability, watched, zone, anyZone);
        if (filter == null && watched instanceof SpellTrigger spell
                && spell.event() == SpellTrigger.SpellEvent.CAST
                && (anyZone ? ability.hasWatchedTrigger(watched) : ability.hasWatchedTrigger(watched, zone))) {
            return SpellFilter.ANY;
        }
        return filter;
    }

    /**
     * Triggers the abilities of {@code perm}, a permanent or a face-up scheme, on {@code watched} for {@code event}: the
     * abilities it has as the layers leave it ({@link TriggerIndex#permanentAbilities}), a printed one's spell filter
     * and effects read through the permanent's text changes (Layer 3, CR 612.1). A cast ability (with a spell filter or
     * none, "any spell") and a copy ability with a spell filter are judged by the cast and copy readers, one whose
     * land-play trigger has a filter or a zone by the land-play reader, a card-advantage ability by its own, and any
     * other with {@code watched} by {@link #collectUnfilteredAbility}.
     *
     * @return whether one triggered
     */
    private boolean dispatchSpellWatch(GameData gameData, Permanent perm, UUID controllerId, Trigger watched,
                                       SpellEvent event) {
        boolean triggered = false;
        Card card = perm.getCard();
        List<TriggeredAbility> printedAbilities = card.getTriggeredAbilities();
        List<TextReplacement> globalWordChange = null;
        for (TriggeredAbility ability : triggerIndex.permanentAbilities(gameData, perm)) {
            boolean printed = printedAbilities.contains(ability);
            if (!readsItself(ability, watched, Zone.BATTLEFIELD, !printed)
                    && !(printed ? ability.hasWatchedTrigger(watched, Zone.BATTLEFIELD)
                    : ability.hasWatchedTrigger(watched))) {
                continue;
            }
            if (printed && globalWordChange == null) {
                globalWordChange = TextChangeTransformer.globalColorWordReplacements(gameData);
            }
            List<TextReplacement> wordChange = globalWordChange;
            SpellFilter filter = collectedSpellFilter(ability, watched, Zone.BATTLEFIELD, !printed);
            if (filter != null) {
                if (printed) {
                    filter = TextChangeTransformer.transformSpellFilter(filter, gameData.textReplacements(perm.getId()),
                            wordChange);
                }
                triggered |= collectSpellAbility(gameData, perm, card, controllerId, watched, event, ability,
                        filter, null);
                continue;
            }
            LandPlayTrigger landPlay = watchedLandPlayTrigger(ability, watched, Zone.BATTLEFIELD, !printed);
            if (landPlay != null) {
                triggered |= collectLandPlayAbility(gameData, perm, card, controllerId, event, ability, landPlay,
                        null);
                continue;
            }
            if (watched.equals(CARD_ADVANTAGE)) {
                triggered |= collectCardAdvantageAbility(new SpellMatch(gameData, perm, controllerId, card,
                        null, null, ability.gainLink()), ability, (SpellEvent.CardAdvantage) event);
                continue;
            }
            // Layer 3 (CR 612.1): the trigger condition is read from the permanent's text-changed words.
            triggered |= collectUnfilteredAbility(gameData, perm, card, controllerId, event, ability,
                    printed ? effect -> TextChangeTransformer.transform(effect, gameData.textReplacements(perm.getId()), wordChange)
                            : UnaryOperator.identity(), null);
        }
        return triggered;
    }

    /** Triggers the abilities of each face-up scheme in a command zone whose owner passes {@code ownerFilter} (CR 314.4). */
    private void dispatchFaceUpSchemes(GameData gameData, Trigger watched, SpellEvent event,
                                       Predicate<UUID> ownerFilter) {
        gameData.forEachFaceUpSchemeSource((ownerId, scheme) -> {
            if (ownerFilter.test(ownerId)) {
                dispatchSpellWatch(gameData, scheme, ownerId, watched, event);
            }
        });
    }

    /**
     * Triggers the abilities of {@code card}, which has no permanent (a card in exile, a face-up plane or phenomenon,
     * {@code planarObject}), on {@code watched} in {@code zone}: a filtered cast or land-play ability is judged by its
     * reader, any other with {@code watched} by {@link #collectUnfilteredAbility}.
     */
    private void dispatchCardSpellAbilities(GameData gameData, Card card, UUID controllerId, Trigger watched,
                                            Zone zone, SpellEvent event, PlanarObject planarObject) {
        dispatchCardSpellAbilities(gameData, card.getTriggeredAbilities(), card, controllerId, watched, zone, false,
                event, planarObject);
    }

    /**
     * The emblems' abilities watched as {@code watched} whose controller {@code related} relates to the event's player,
     * read as a card's are ({@link #dispatchCardSpellAbilities}): an emblem's abilities function in the command zone
     * (CR 114.4), whatever zones their conditions name.
     */
    private void dispatchEmblems(GameData gameData, Trigger watched, SpellEvent event, Predicate<UUID> related) {
        for (Emblem emblem : List.copyOf(gameData.emblems)) {
            if (related.test(emblem.controllerId())) {
                dispatchCardSpellAbilities(gameData, emblem.triggeredAbilities(), emblem.sourceCard(),
                        emblem.controllerId(), watched, Zone.COMMAND, true, event, null);
            }
        }
    }

    /**
     * The delayed triggered abilities ({@link TriggerIndex#delayedAbilities}) watched as {@code watched} that watch no
     * particular object, whose controller {@code related} relates to the event's player, read as an emblem's are
     * ({@link #dispatchEmblems}): a delayed ability is no object's own, so it functions whatever zones its conditions
     * name. Its match context carries it ({@link SpellMatch#ofDelayed}), so "a card exiled with this" names
     * the permanent that created it, "they" the player its maker named, and its entry records what it does
     * ({@link EventAbilitySupport#delayedRecord}). A delayed copy ability isn't read: none is written.
     */
    private void dispatchDelayed(GameData gameData, Trigger watched, SpellEvent event, Predicate<UUID> related) {
        for (TemporaryGlobalTriggeredAbility delayed : triggerIndex.delayedAbilities(gameData)) {
            if (delayed.watchedPermanentId() != null || !related.test(delayed.controllerId())) {
                continue;
            }
            TriggeredAbility ability = delayed.ability();
            SpellMatch match = SpellMatch.ofDelayed(gameData, delayed);
            SpellFilter filter = collectedSpellFilter(ability, watched, Zone.COMMAND, true);
            if (filter != null) {
                if (!(event instanceof SpellEvent.Cast cast)) {
                    throw new IllegalStateException("No delayed copy ability is read: " + ability);
                }
                requireNoLimit(ability, delayed.sourceCard());
                collectCastAbility(match, CastAbility.of(ability, filter), cast, false);
                continue;
            }
            LandPlayTrigger landPlay = watchedLandPlayTrigger(ability, watched, Zone.COMMAND, true);
            if (landPlay != null) {
                requireNoLimit(ability, delayed.sourceCard());
                collectLandPlayAbility(match, ability, landPlay, (SpellEvent.LandPlayed) event);
                continue;
            }
            if (ability.hasWatchedTrigger(watched)) {
                requireNoLimit(ability, delayed.sourceCard());
                collectUnfilteredAbility(gameData, null, delayed.sourceCard(), delayed.controllerId(), event, ability,
                        UnaryOperator.identity(), null, delayed);
            }
        }
    }

    /**
     * {@code abilities} of {@code card}, a card that isn't a permanent, watched as {@code watched} from {@code zone}
     * (from any zone when {@code anyZone}), each read as its trigger is: a spell filter, a land play, or neither.
     */
    private void dispatchCardSpellAbilities(GameData gameData, List<TriggeredAbility> abilities, Card card,
                                            UUID controllerId, Trigger watched, Zone zone, boolean anyZone,
                                            SpellEvent event, PlanarObject planarObject) {
        for (TriggeredAbility ability : abilities) {
            SpellFilter filter = collectedSpellFilter(ability, watched, zone, anyZone);
            if (filter != null) {
                collectSpellAbility(gameData, null, card, controllerId, watched, event, ability, filter,
                        planarObject);
                continue;
            }
            LandPlayTrigger landPlay = watchedLandPlayTrigger(ability, watched, zone, anyZone);
            if (landPlay != null) {
                collectLandPlayAbility(gameData, null, card, controllerId, event, ability, landPlay, planarObject);
                continue;
            }
            if (anyZone ? !ability.hasWatchedTrigger(watched) : !ability.hasWatchedTrigger(watched, zone)) {
                continue;
            }
            collectUnfilteredAbility(gameData, null, card, controllerId, event, ability, UnaryOperator.identity(),
                    planarObject);
        }
    }

    /**
     * Triggers {@code ability}, which has a spell, land-play or counter event's own trigger (no spell filter, land
     * filter or zone), for {@code event}: its event condition is judged as it triggers (CR 603.2), and the stack door
     * judges its intervening "if" and limit and puts it on the stack as one object of its effects (CR 603.3), read
     * through {@code transform} (the permanent's text changes), with the event recorded whatever they are
     * ({@link #spellWatchRecord}). {@code perm} is the source on the battlefield, or {@code null} for
     * {@code sourceCard} in exile or a face-up plane or phenomenon ({@code planarObject}).
     *
     * @return whether the ability triggered
     */
    private boolean collectUnfilteredAbility(GameData gameData, Permanent perm, Card sourceCard, UUID controllerId,
                                             SpellEvent event, TriggeredAbility ability,
                                             UnaryOperator<CardEffect> transform, PlanarObject planarObject) {
        return collectUnfilteredAbility(gameData, perm, sourceCard, controllerId, event, ability, transform,
                planarObject, null);
    }

    /**
     * As {@link #collectUnfilteredAbility(GameData, Permanent, Card, UUID, SpellEvent, TriggeredAbility,
     * UnaryOperator, PlanarObject)}, for {@code delayed}'s ability when it isn't {@code null}.
     */
    private boolean collectUnfilteredAbility(GameData gameData, Permanent perm, Card sourceCard, UUID controllerId,
                                             SpellEvent event, TriggeredAbility ability,
                                             UnaryOperator<CardEffect> transform, PlanarObject planarObject,
                                             TemporaryGlobalTriggeredAbility delayed) {
        if (ability.options().multiplicity() != TriggerMultiplicity.EACH) {
            throw new IllegalStateException("No spell, land-play or activation reader reads "
                    + ability.options().multiplicity() + ": " + ability);
        }
        ConditionContext context = perm != null ? ConditionContext.forPermanent(perm, controllerId)
                : ConditionContext.forCard(sourceCard, controllerId);
        // A land-play ability's options read the land played as the triggering card ("if it shares a mana value").
        if (event instanceof SpellEvent.LandPlayed landPlayed) {
            context = context.withTriggeringCard(landPlayed.landCard());
        }
        if (!conditionEvaluationService.eventConditionMet(gameData, ability, context)) {
            return false;
        }
        List<EffectRegistration> transformed = new ArrayList<>(ability.effects().size());
        boolean changed = false;
        for (EffectRegistration registration : ability.effects()) {
            CardEffect effect = transform.apply(registration.effect());
            changed |= effect != registration.effect();
            transformed.add(new EffectRegistration(effect, registration.simultaneousWithPrevious()));
        }
        boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(
                changed ? ability.withEffects(transformed) : ability, sourceCard, perm, controllerId,
                sourceCard.getName() + "'s ability", context, delayed == null
                ? spellWatchRecord(event, perm, planarObject)
                : EventAbilitySupport.delayedRecord(delayed, spellWatchRecord(event, perm, planarObject)))
                .withCause(doublerCause(event)));
        if (triggered) {
            gameLogService.append(gameData, GameLog.abilityTriggers(sourceCard));
        }
        return triggered;
    }

    /**
     * The event the stack door's "triggers an additional time" effects read ("an instant or sorcery spell you cast or
     * copy", Veyran), or {@code null} for an event none of them names.
     */
    private static TriggerCause doublerCause(SpellEvent event) {
        return switch (event) {
            case SpellEvent.Cast cast -> new TriggerCause.SpellCastOrCopied(cast.spellCard(), cast.castingPlayerId());
            case SpellEvent.Copied copied -> new TriggerCause.SpellCastOrCopied(copied.copy().getCard(),
                    copied.copyingPlayerId());
            default -> null;
        };
    }

    /**
     * The record of a spell, land-play, counter or mana-ability event, stamped on the ability's entry whatever its
     * effects are: the player who played the land as the non-targeting "that player" and the land as the triggering
     * card ("that card"), the player who activated the mana ability with the mana produced as the event's value, and
     * the spell countered or fizzled as the triggering spell, as it last existed on the stack (CR 608.2h); with the
     * source as it triggered and the face-up plane or phenomenon whose ability it is.
     */
    private static TriggerRecord spellWatchRecord(SpellEvent event, Permanent perm, PlanarObject planarObject) {
        return entry -> {
            entry.setNonTargeting(true);
            if (perm != null) {
                entry.setSourcePermanentSnapshot(new Permanent(perm));
            }
            if (planarObject != null) {
                entry.setSourcePlanarObject(planarObject.copy());
            }
            switch (event) {
                case SpellEvent.LandPlayed landPlayed -> {
                    entry.setTargetId(landPlayed.playingPlayerId());
                    entry.setTriggeringCardId(landPlayed.landCard().getId());
                    entry.setTriggeringCards(List.of(landPlayed.landCard()));
                }
                case SpellEvent.ManaAbilityResolved mana -> {
                    entry.setTriggeringPlayerId(mana.activatingPlayerId());
                    entry.setEventValue(mana.manaProduced());
                }
                case SpellEvent.CounteredOrFizzled countered -> {
                    entry.setTriggeringCardId(countered.spell().getCard().getId());
                    entry.setTriggeringSpell(countered.spell());
                }
                default -> {
                }
            }
        };
    }

    /**
     * Triggers {@code ability}, whose cast or copy trigger has {@code filter}, for the cast or copy {@code event}, through
     * the cast or copy reader, which judges the filter and hands the ability to the stack door. {@code perm} is its
     * source on the battlefield (as it last existed, for a mana ability's "when you spend this mana" rider), or
     * {@code null} for {@code sourceCard} elsewhere; {@code planarObject} is the face-up plane or phenomenon whose
     * ability it is, or {@code null}.
     *
     * @return whether the ability triggered
     */
    private boolean collectSpellAbility(GameData gameData, Permanent perm, Card sourceCard, UUID controllerId,
                                        Trigger watched, SpellEvent event, TriggeredAbility ability,
                                        SpellFilter filter, PlanarObject planarObject) {
        SpellMatch match = new SpellMatch(gameData, perm, controllerId, sourceCard,
                planarObject == null ? null : planarObject.copy(), null, ability.gainLink());
        if (event instanceof SpellEvent.Cast cast) {
            return collectCastAbility(match, CastAbility.of(ability, filter), cast, watched.equals(YOU_CAST));
        }
        return collectCopyAbility(match, ability, filter, (SpellEvent.Copied) event);
    }

    /**
     * Triggers {@code ability}, whose land-play trigger {@code trigger} has a filter or a zone, for the land play
     * {@code event}, through the land-play reader ({@link #collectLandPlayAbility(SpellMatch,
     * TriggeredAbility, LandPlayTrigger, SpellEvent.LandPlayed)}).
     *
     * @return whether the ability triggered
     */
    private boolean collectLandPlayAbility(GameData gameData, Permanent perm, Card sourceCard, UUID controllerId,
                                           SpellEvent event, TriggeredAbility ability, LandPlayTrigger trigger,
                                           PlanarObject planarObject) {
        return collectLandPlayAbility(new SpellMatch(gameData, perm, controllerId, sourceCard,
                        planarObject == null ? null : planarObject.copy(), null, ability.gainLink()),
                ability, trigger, (SpellEvent.LandPlayed) event);
    }

    private static void requireNoLimit(TriggeredAbility ability, Card card) {
        if (ability.options().limit() != TriggerLimit.NONE) {
            throw new IllegalStateException(card.getName() + "'s triggered ability has a limit its reader doesn't "
                    + "judge: " + ability.options());
        }
    }

    /**
     * The graveyard, hand and command-zone cast readers judge no limit, and the hand and command-zone readers and the
     * graveyard exhaust reader no intervening "if" either; a card with one there fails loudly instead of triggering
     * wrongly.
     */
    private static void requireNoOptions(TriggeredAbility ability, Card card) {
        if (!ability.options().equals(TriggerOptions.DEFAULT)) {
            throw new IllegalStateException(card.getName() + "'s triggered ability has options its zone's reader "
                    + "doesn't judge: " + ability.options());
        }
    }

    /** The filter context of a predicate {@code watcher}, a permanent with a triggered ability, judges. */
    private static FilterContext watcherFilterContext(GameData gameData, Permanent watcher, UUID watcherControllerId) {
        return FilterContext.of(gameData)
                .withSourceCardId(watcher.getOriginalCard().getId())
                .withSourceControllerId(watcherControllerId)
                .withSourcePermanentId(watcher.getId())
                .withSourcePermanentSnapshot(watcher);
    }

    /**
     * Records {@code spellEntry}, the spell just cast, as the triggering spell of {@code trigger}, one of the abilities
     * its casting triggered that refers to it ("copy it", "copy this spell"): as it is now, kept as it last existed on
     * the stack once it has left (CR 608.2h), with its places among its caster's spells and every player's spells
     * this turn, and the cast facts its copy counts and intervening "if"s read (its X, repeatable additional cost
     * payments and casualty payment).
     * The ability doesn't target the spell.
     */
    public static void recordTriggeringSpell(GameData gameData, StackEntry trigger, StackEntry spellEntry) {
        UUID spellId = spellEntry.getCard().getId();
        trigger.setTriggeringCardId(spellId);
        trigger.setTriggeringSpell(spellEntry);
        trigger.setTriggeringSpellCastIndex(gameData.getSpellCastIndexThisTurn(spellEntry.getControllerId(), spellId));
        trigger.setTriggeringSpellTurnCastIndex(gameData.getSpellCastOrdinalThisTurn(spellId) - 1);
        trigger.setXValue(spellEntry.getXValue());
        trigger.setRepeatedAdditionalCosts(List.copyOf(spellEntry.getRepeatedAdditionalCosts()));
        trigger.setCasualtyCostPaid(spellEntry.isCasualtyCostPaid());
        trigger.setNonTargeting(true);
    }

    /**
     * The object whose spell ability triggered, as the spell matchers judge it.
     *
     * @param gameData           the current game state
     * @param permanent          the permanent whose ability triggered, or {@code null} for an ability of a card in
     *                           exile, a graveyard or the command zone, or of a spell
     * @param controllerId       the ability's controller
     * @param sourceCard         the card whose ability triggered
     * @param sourcePlanarObject the face-up plane or scheme whose ability triggered, or {@code null}
     * @param delayed            for a delayed triggered ability a resolving spell or ability created (CR 603.7a), that
     *                           ability, which records the permanent that was its maker's source and so its own
     *                           (CR 603.7e), which may have left the battlefield, and the player its maker named;
     *                           {@code null} otherwise
     * @param gainLink           the gain the triggered ability came through ({@code TriggeredAbility.gainLink()});
     *                           {@code null} for one of its source's own. Its filters read "the chosen name / number /
     *                           color / player" as chosen for that ability's linked abilities, so a gained ability
     *                           whose choice wasn't gained with it reads none (CR 607.5a)
     */
    record SpellMatch(GameData gameData, Permanent permanent, UUID controllerId, Card sourceCard,
                      PlanarObject sourcePlanarObject, TemporaryGlobalTriggeredAbility delayed, String gainLink) {

        /**
         * The delayed ability for {@code delayed} of {@code gameData}: no permanent of its own, the card of the spell
         * or ability that created it as its source card, its controller as the controller (CR 603.7d, 603.7e).
         */
        static SpellMatch ofDelayed(GameData gameData, TemporaryGlobalTriggeredAbility delayed) {
            return new SpellMatch(gameData, null, delayed.controllerId(), delayed.sourceCard(), null, delayed,
                    delayed.ability().gainLink());
        }

        /**
         * The object "a card exiled with this" names: the source permanent, else the face-up plane, else the permanent
         * that created the delayed ability; {@code null} for none. A card cast or played from exile names the object it
         * was exiled with in its event, since it has left exile by then.
         */
        UUID exiledWithSourceId() {
            return permanent != null ? permanent.getId()
                    : sourcePlanarObject != null ? sourcePlanarObject.getId()
                    : delayed != null ? delayed.sourcePermanentId() : null;
        }

        /**
         * Whether {@code cardId}, a card just cast or played from exile, is one the resolution that created the delayed
         * ability exiled, still in that stay when it left (CR 603.7c, 400.7); {@code true} for an ability that isn't
         * about one resolution's exiled cards.
         */
        boolean exiledByItsMaker(UUID cardId) {
            ResolutionResults made = delayed == null ? ResolutionResults.EMPTY : delayed.referents().stepResults();
            return !made.outcomes().containsKey(StepKind.EXILE)
                    || made.outcome(StepKind.EXILE).movedCards().stream().anyMatch(moved -> moved.cardId().equals(cardId)
                    && moved.entryVersion() == gameData.exileEntryVersions.getOrDefault(cardId, 0L));
        }

        /**
         * The copy effect whose exiles "a card exiled with this" means: the one supplying the permanent's abilities now,
         * else the one that supplied the ability that created the delayed ability (its source card); {@code null} for a
         * plane or for an object that is no copy (CR 607.1, 707.7).
         */
        UUID exiledWithCopyScopeId() {
            Card readingCard = permanent != null ? permanent.getCard()
                    : sourcePlanarObject != null ? null
                    : delayed != null ? delayed.sourceCard() : null;
            return readingCard == null ? null : readingCard.getCopyScopeId();
        }
    }
}
