package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCopyRider;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPayment;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.EmpowerNextCreatureSpellThisTurnEffect;
import com.github.laxika.magicalvibes.model.event.GameEventAudience;
import com.github.laxika.magicalvibes.model.event.VisualCueType;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.event.VisualCueService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The emitters of a spell becoming cast and an ability being activated ({@link SpellEvent.Cast},
 * {@link SpellEvent.Activated}): the code that casts a spell or activates an ability calls one once the spell or ability
 * is on the stack and its costs are paid (CR 601.2i, 602.2b). The emitter keeps the game's bookkeeping of the cast or
 * activation, takes what its payment leaves behind for its abilities (the copy costs paid, the mana spent that copies
 * it) into the event, and emits the event as an occurrence of its own, which {@link SpellTriggers} matches at once.
 * Every ability the event triggers, keyword and engine-made ones among them, is that matcher's.
 */
@Component
public class SpellEvents {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final PlayerInputService playerInputService;
    private final TriggeredAbilityQueueService triggeredAbilityQueueService;
    private final ObjectProvider<VisualCueService> visualCueService;
    private final DurationClock durationClock;
    private final AdditionalSpellCostService additionalSpellCostService;
    private final ManaSpendRules manaSpendRules;

    public SpellEvents(@Lazy GameQueryService gameQueryService,
                       @Lazy PredicateEvaluationService predicateEvaluationService,
                       @Lazy PlayerInputService playerInputService,
                       @Lazy TriggeredAbilityQueueService triggeredAbilityQueueService,
                       ObjectProvider<VisualCueService> visualCueService,
                       @Lazy DurationClock durationClock,
                       @Lazy AdditionalSpellCostService additionalSpellCostService,
                       @Lazy ManaSpendRules manaSpendRules) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.playerInputService = playerInputService;
        this.triggeredAbilityQueueService = triggeredAbilityQueueService;
        this.visualCueService = visualCueService;
        this.durationClock = durationClock;
        this.additionalSpellCostService = additionalSpellCostService;
        this.manaSpendRules = manaSpendRules;
    }

    /** {@code spellCard} became cast by {@code castingPlayerId} from their hand. */
    public void cast(GameData gameData, Card spellCard, UUID castingPlayerId) {
        cast(gameData, spellCard, castingPlayerId, Zone.HAND);
    }

    /** {@code spellCard} became cast from its caster's hand, or else from a graveyard. */
    public void cast(GameData gameData, Card spellCard, UUID castingPlayerId, boolean castFromHand) {
        cast(gameData, spellCard, castingPlayerId, castFromHand ? Zone.HAND : Zone.GRAVEYARD);
    }

    /** {@code spellCard} became cast from {@code castZone}. */
    public void cast(GameData gameData, Card spellCard, UUID castingPlayerId, Zone castZone) {
        cast(gameData, spellCard, castingPlayerId, castZone, null);
    }

    /**
     * {@code spellCard} became cast from {@code castZone}, from among the cards exiled with a permanent: {@code
     * exiledFrom} is its exile entry as it left exile, or {@code null}.
     */
    public void cast(GameData gameData, Card spellCard, UUID castingPlayerId, Zone castZone,
                     ExiledCardEntry exiledFrom) {
        cast(gameData, spellCard, castingPlayerId, castZone, exiledFrom, false);
    }

    /**
     * A spell cast while a spell or ability resolves, or while its resolution waits on a choice, is cast during that
     * resolution (CR 608.2g): it adds to the resolving entry's {@link StepKind#CAST} outcome, which a
     * {@code CastCardEffect} step began as nothing, so "if you don't cast it" reads it.
     */
    private static void recordCastDuringResolution(GameData gameData, Card spellCard, UUID castingPlayerId) {
        StackEntry resolving = gameData.resolvingEntry != null
                ? gameData.resolvingEntry : gameData.pendingEffectResolutionEntry;
        if (resolving != null) {
            resolving.addToStep(StepKind.CAST,
                    StepOutcome.ofObjects(List.of(spellCard.getId()), List.of(castingPlayerId)));
        }
    }

    /**
     * {@code spellCard} became cast (CR 601.2i) by {@code castingPlayerId} from {@code castZone} ({@code
     * exiledFrom} its exile entry as it left exile, naming the permanent and copy effect it was exiled with, if any),
     * face down when {@code castFaceDown}. The turn's casts are read from the turn history, which holds the event
     * as soon as it is emitted, so the abilities it triggers see it among the turn's spells; the effects that last
     * until such a spell is cast end as the event is matched, and the records of its payment are cleared once they
     * have triggered.
     */
    public void cast(GameData gameData, Card spellCard, UUID castingPlayerId, Zone castZone,
                     ExiledCardEntry exiledFrom, boolean castFaceDown) {
        recordCastDuringResolution(gameData, spellCard, castingPlayerId);
        applyManaRiders(gameData, spellCard, castingPlayerId, castFaceDown);
        applyNextSpellRiders(gameData, spellCard, castingPlayerId, castFaceDown);
        emitSpellCastCue(gameData, spellCard);
        gameData.initializeCardIntensity(spellCard);
        Zone copyCreatedIn = gameData.castCopyCreationZones.remove(spellCard.getId());
        if (copyCreatedIn != null) {
            // A copy of a card waits in exile to be cast, but it was created in its card's zone and is cast from
            // there (CR 707.12).
            castZone = copyCreatedIn;
        }
        // A card in a hand is in its owner's (CR 400.3): one cast from another player's hand (Sen Triplets) wasn't cast
        // from its caster's hand.
        boolean fromAnotherPlayersHand = castZone == Zone.HAND && gameData.foreignHandOwnerId != null
                && castingPlayerId.equals(gameData.foreignHandPlayPlayerId);
        StackEntry spellEntry = null;
        // The spell that became cast: its card's entry, or a copy cast from where it was created (CR 707.12).
        StackEntry castSpellEntry = null;
        for (StackEntry spell : gameData.stack) {
            if (spell.getCard() != null && spell.getCard().getId().equals(spellCard.getId())
                    && (!spell.isCopy() || spell.isCastCopy())) {
                castSpellEntry = spell;
            }
            if (copyCreatedIn != null && spell.isCopy() && spell.getCard() != null
                    && spell.getCard().getId().equals(spellCard.getId())) {
                spell.setSourceZone(copyCreatedIn);
            }
            if (spell.getCard() != null && spell.getCard().getId().equals(spellCard.getId()) && !spell.isCopy()) {
                // What was paid to cast it grants its permanent counters: they are the spell's from now on, so a
                // countered spell's don't stay with its card.
                Integer additionalEnterCounters = gameData.spellAdditionalEnterCounters.remove(spellCard.getId());
                spell.setAdditionalEnterCounters(additionalEnterCounters == null ? 0 : additionalEnterCounters);
                // The mana spent to cast it, and the part of it creatures produced, as the spell becomes cast (CR
                // 601.2i): the game's records are cleared once its cast triggers are collected, so the cast triggers
                // read them from the spell's entry (or their snapshot of it) as they resolve.
                spell.setManaSpentToCast(gameData.getSpellCastManaSpent(spellCard.getId()));
                spell.setCreatureManaSpentToCast(gameData.getSpellCastCreatureManaSpent(spellCard.getId()));
                spell.setManaSpentByColorToCast(gameData.spellCastManaSpentByColor.get(spellCard.getId()));
                // The offspring a static ability gave the creature spell as it was cast stays with the permanent it
                // becomes (CR 400.7b), whichever zone it was cast from.
                additionalSpellCostService.grantedOffspringEntryAbilities(gameData, castingPlayerId, spellCard)
                        .forEach(spell::addPersistentAbilityOnEntry);
                if (fromAnotherPlayersHand) {
                    // Known as the cast triggers are matched, so a "from your hand" filter doesn't see it as cast
                    // from its caster's hand.
                    spell.setOwnerIdOverride(gameData.foreignHandOwnerId);
                }
                spellEntry = spell;
            }
        }
        SpellEvent.AsCast asCast = asCast(gameData, spellCard, castingPlayerId, castSpellEntry, castFaceDown);

        boolean firstSpellOfGame = gameData.playersWhoCastFirstSpellInGame.add(castingPlayerId);
        Integer conspireCopies = gameData.conspiredSpellCopyCounts.remove(spellCard.getId());
        Integer casualtyCopies = gameData.casualtySpellCopyCounts.remove(spellCard.getId());
        int instantOrSorceryManaCopies = 0;
        int spellOrAbilityManaCopies = 0;
        ManaPool pool = gameData.playerManaPools.get(castingPlayerId);
        if (pool != null) {
            boolean instantOrSorcery = spellCard.hasType(CardType.INSTANT) || spellCard.hasType(CardType.SORCERY);
            boolean red = gameQueryService.getEffectiveCardColors(gameData, spellCard).contains(CardColor.RED);
            int instantOrSorceryCopies = pool.takeSpentCopyGrantingMana(ManaCopyRider.INSTANT_OR_SORCERY_SPELL);
            int redInstantOrSorceryCopies = pool.takeSpentCopyGrantingMana(ManaCopyRider.RED_INSTANT_OR_SORCERY_SPELL);
            if (instantOrSorcery) {
                instantOrSorceryManaCopies += instantOrSorceryCopies + (red ? redInstantOrSorceryCopies : 0);
            }
            spellOrAbilityManaCopies = pool.takeSpentCopyGrantingMana(ManaCopyRider.SPELL_OR_ABILITY);
        }
        boolean onStack = spellEntry != null;

        SpellEvent.Cast castEvent = new SpellEvent.Cast(spellCard, castingPlayerId, castZone,
                exiledFrom == null ? null : exiledFrom.sourcePermanentId(),
                castFaceDown, firstSpellOfGame, onStack && conspireCopies != null ? conspireCopies : 0,
                onStack && casualtyCopies != null ? casualtyCopies : 0, onStack ? instantOrSorceryManaCopies : 0,
                onStack ? spellOrAbilityManaCopies : 0, exiledFrom == null ? null : exiledFrom.copyScopeId(),
                fromAnotherPlayersHand, asCast);
        // Casting a spell that targets an opponent or what they control commits a crime as it is cast (CR 700.13).
        ActionEvents.crimeCommitted(gameData, castSpellEntry);
        gameData.rulesEvents.separately(() -> gameData.rulesEvents.emit(castEvent));

        gameData.clearSpellCastManaSpent(spellCard.getId());
        gameData.clearSpellCastManaSources(spellCard.getId());
        gameData.clearSpellCastTreasureMana(spellCard.getId());
        gameData.clearSpellCastCreatureManaSpent(spellCard.getId());

        playerInputService.processNextMayAbility(gameData);
    }

    /**
     * {@code spellCard} as it becomes cast (CR 601.2i), its costs paid (CR 601.2h): read before the records of its
     * payment are cleared and before the effects that last until a spell is cast end, so a later change to the spell or
     * the game doesn't change what the turn history says the cast was. {@code spellEntry} is the spell on the stack, or
     * {@code null}.
     */
    private SpellEvent.AsCast asCast(GameData gameData, Card spellCard, UUID castingPlayerId, StackEntry spellEntry,
                                     boolean castFaceDown) {
        Set<CardColor> colors = castFaceDown ? Set.of() : gameQueryService.getEffectiveCardColors(gameData, spellCard);
        int cardManaValue = gameData.manaValueOf(spellCard);
        Integer manaValue = cardManaValue;
        Integer stackManaValue = cardManaValue;
        if (spellEntry != null) {
            manaValue = gameData.spellManaValueOf(spellEntry);
            ManaCost castCost = gameData.manaCostOf(spellCard);
            int xSymbols = castCost == null ? 0 : castCost.getXSymbolCount();
            stackManaValue = cardManaValue + xSymbols * Math.max(0, spellEntry.getXValue());
        }
        return new SpellEvent.AsCast(colors, manaValue, stackManaValue,
                gameQueryService.cardHasType(spellCard, CardType.ARTIFACT, gameData, castingPlayerId),
                spellEntry != null && spellEntry.wasKicked(),
                spellEntry != null && spellEntry.isCastWithWarp(),
                gameData.getSpellCastManaSpent(spellCard.getId()),
                gameData.spellCastUsedTreasureMana(spellCard.getId()),
                gameData.hasNextSpellConvokeGrant(castingPlayerId),
                spellEntry != null && targetsCreature(gameData, spellEntry));
    }

    /** Whether {@code spellEntry} targets a permanent that is a creature now, an animated land among them. */
    private boolean targetsCreature(GameData gameData, StackEntry spellEntry) {
        List<UUID> targetIds = new ArrayList<>(spellEntry.getDeclaredTargetIds());
        if (spellEntry.getTargetId() != null && !targetIds.contains(spellEntry.getTargetId())) {
            targetIds.add(spellEntry.getTargetId());
        }
        for (UUID targetId : targetIds) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target != null && gameQueryService.isCreature(gameData, target)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Applies to {@code spellCard} as it becomes cast (CR 601.2i), its total cost paid, the riders of the mana units its
     * payments spent, one effect per unit (CR 106.6), judged by the spell's characteristics: a face-down spell's are only
     * those of a face-down spell (CR 708.4). A payment for either face of the card counts. Copy riders are delayed
     * triggers the cast claims below.
     */
    private void applyManaRiders(GameData gameData, Card spellCard, UUID castingPlayerId, boolean castFaceDown) {
        ManaPool pool = gameData.playerManaPools.get(castingPlayerId);
        if (pool == null) {
            return;
        }
        ManaPayment spent = pool.takeSpentSpellRiderMana(spellCard.getId(),
                spellCard.getBackFaceCard() == null ? null : spellCard.getBackFaceCard().getId());
        if (spent.total() > 0) {
            manaSpendRules.applySpellRiders(gameData, castingPlayerId, castFaceDown
                    ? CastingPermissionService.faceDownSpellCharacteristics(spellCard) : spellCard, spent);
        }
    }

    /**
     * Applies the "next [matching] spell you cast this turn" riders ({@link EmpowerNextCreatureSpellThisTurnEffect}: it
     * can't be countered, its permanent enters with additional +1/+1 counters) to {@code spellCard} as it becomes cast
     * (CR 601.2i), before its entry takes its entering counters. A rider applies when the duration clock's judge says
     * this cast is the one that ends it, so the spell that uses a rider up is the spell it applies to.
     */
    private void applyNextSpellRiders(GameData gameData, Card spellCard, UUID castingPlayerId, boolean castFaceDown) {
        for (FloatingContinuousEffect rider
                : gameData.floatingEffectsOnPlayer(castingPlayerId, EmpowerNextCreatureSpellThisTurnEffect.class)) {
            if (!durationClock.waitsForSpell(gameData, rider, spellCard, castingPlayerId, castFaceDown)) {
                continue;
            }
            var grant = (EmpowerNextCreatureSpellThisTurnEffect) rider.effect();
            if (grant.uncounterable()) {
                gameData.spellsMadeUncounterable.add(spellCard.getId());
            }
            if (grant.additionalPlusOneCounters() > 0) {
                gameData.spellAdditionalEnterCounters.merge(spellCard.getId(), grant.additionalPlusOneCounters(),
                        Integer::sum);
            }
        }
    }

    /**
     * One activation of an activated ability, as it is once the ability is on the stack and its costs are paid, which
     * is when "whenever [a player] activates an ability" abilities trigger (CR 602.2b, CR 601.2i).
     *
     * @param activatingPlayerId             the player who activated the ability
     * @param abilityEntry                   the activated ability on the stack, with its targets and X; for a mana
     *                                       ability, which doesn't use the stack, the entry it would have been
     * @param ability                        the activated ability
     * @param activatedPermanent             the permanent whose ability it is, as it last existed when a cost removed
     *                                       it, or {@code null} for an ability of a card that isn't a permanent (in a
     *                                       hand, a graveyard, exile or the command zone; CR 109.2)
     * @param activatedPermanentControllerId that permanent's controller as the activation began; the activating
     *                                       player for an ability of a card in a hand or a graveyard
     * @param manaAbility                    whether it is a mana ability (CR 605.1a)
     * @param artifactSource                 whether the activated permanent was an artifact as the activation began
     */
    public record Activation(UUID activatingPlayerId, StackEntry abilityEntry, ActivatedAbility ability,
                             Permanent activatedPermanent, UUID activatedPermanentControllerId,
                             boolean manaAbility, boolean artifactSource) {

        /** An activation of an ability of a card that isn't a permanent, so not an artifact's (CR 109.2). */
        public Activation(UUID activatingPlayerId, StackEntry abilityEntry, ActivatedAbility ability,
                          Permanent activatedPermanent, UUID activatedPermanentControllerId, boolean manaAbility) {
            this(activatingPlayerId, abilityEntry, ability, activatedPermanent, activatedPermanentControllerId,
                    manaAbility, false);
        }
    }

    /**
     * An activated ability was activated: it is on the stack and its costs are paid (CR 602.2b, 601.2i). The mana spent
     * that copies the ability it was spent on is taken from the pool ({@link SpellEvent.Activated#manaLinkedCopies}; a
     * mana ability can't be copied, so for one it does nothing), and the activation is the rules event the "whenever [a
     * player] activates an ability" abilities, delayed ones among them, trigger on, with the life paid to activate it;
     * then the abilities that choose their targets as they go on the stack (CR 603.3d) choose them, above the activated
     * ability.
     */
    public void activated(GameData gameData, Activation activation) {
        ManaPool pool = gameData.playerManaPools.get(activation.activatingPlayerId());
        int manaLinkedCopies = pool == null || activation.manaAbility() ? 0
                : pool.takeSpentCopyGrantingMana(ManaCopyRider.SPELL_OR_ABILITY);
        if (pool != null) {
            pool.discardSpentCopyGrantingMana();
        }
        if (activation.abilityEntry() == null) {
            return;
        }
        int lifePaid = gameData.activationLifePaid;
        if (!activation.manaAbility()) {
            gameData.trackingActivationLifePaid = false;
            gameData.activationLifePaid = 0;
        }
        boolean treasureMana = gameData.abilityActivationUsedTreasureMana
                .getOrDefault(activation.abilityEntry().getCard().getId(), false);
        SpellEvent.Activated event = new SpellEvent.Activated(activation.activatingPlayerId(),
                activation.abilityEntry(), activation.ability(), activation.activatedPermanent(),
                activation.activatedPermanentControllerId(), activation.manaAbility(), lifePaid, treasureMana,
                manaLinkedCopies, activation.artifactSource());
        gameData.rulesEvents.separately(() -> gameData.rulesEvents.emit(event));
        // An ability that chooses its targets as it goes on the stack (CR 603.3d) chooses them now, above the
        // activated ability; a mana ability's wait with it.
        if (!activation.manaAbility()) {
            triggeredAbilityQueueService.beginStackDoorChoices(gameData);
        }
    }

    /**
     * Emits the cosmetic {@link VisualCueType#SPELL_CAST} cue for a spell that was just put on the stack. Targets are
     * public once chosen, so the cue names the first player, the first permanent and the first spell the spell
     * targets; a face-down spell keeps its name and colors hidden.
     */
    private void emitSpellCastCue(GameData gameData, Card spellCard) {
        VisualCueService cues = visualCueService == null ? null : visualCueService.getIfAvailable();
        if (cues == null) {
            return;
        }
        StackEntry spell = null;
        for (StackEntry entry : gameData.stack) {
            if (entry.getCard() != null && entry.getCard().getId().equals(spellCard.getId()) && !entry.isCopy()) {
                spell = entry;
            }
        }
        if (spell == null) {
            return;
        }
        List<UUID> targetIds = new ArrayList<>();
        if (spell.getTargetId() != null) {
            targetIds.add(spell.getTargetId());
        }
        if (spell.getTargetIds() != null) {
            targetIds.addAll(spell.getTargetIds());
        }
        UUID targetPlayerId = null;
        UUID targetPermanentId = null;
        UUID targetCardId = null;
        for (UUID targetId : targetIds) {
            if (gameData.playerIds.contains(targetId)) {
                targetPlayerId = targetPlayerId != null ? targetPlayerId : targetId;
            } else if (gameQueryService.findPermanentById(gameData, targetId) != null) {
                targetPermanentId = targetPermanentId != null ? targetPermanentId : targetId;
            } else if (targetCardId == null) {
                targetCardId = targetedSpellStackId(gameData, spell, targetId);
            }
        }
        cues.emit(gameData, VisualCueType.SPELL_CAST, VisualCueService.Source.of(spell),
                targetPermanentId, targetPlayerId, targetCardId, null, GameEventAudience.allPlayers());
    }

    private static UUID targetedSpellStackId(GameData gameData, StackEntry spell, UUID targetId) {
        for (StackEntry entry : gameData.stack) {
            if (entry != spell && entry.getCard() != null && entry.isIdentifiedBy(targetId)
                    && entry.getEntryType() != StackEntryType.ACTIVATED_ABILITY
                    && entry.getEntryType() != StackEntryType.TRIGGERED_ABILITY) {
                return entry.getTargetableId();
            }
        }
        return null;
    }
}
