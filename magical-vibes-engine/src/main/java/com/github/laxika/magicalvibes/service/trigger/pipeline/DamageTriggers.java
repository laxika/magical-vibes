package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent;

import com.github.laxika.magicalvibes.model.trigger.CombatTrigger;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.trigger.Trigger;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerMultiplicity;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.WatchedAbilities;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityRequest.TriggerRecord;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * Triggers the combat-damage abilities (a {@code CombatTrigger} on combat damage, CR 510.2) and those that see damage to
 * you prevented ({@code DamagePreventedTrigger}, CR 615.1), each handed whole to the stack door with the record of the
 * damage. The abilities that see damage dealt are {@link DamageDealtTriggers}'.
 */
@Slf4j
@Service
public class DamageTriggers {

    /**
     * One effect of a combat-damage ability as its collector reads it for the trigger condition watched as
     * {@code watched}: the effect wrapped in the ability's intervening "if" (CR 603.4, judged again as it resolves), the
     * ability, and the filter of the condition on the creature that deals the damage.
     */
    record Read(CardEffect effect, TriggeredAbility ability, PermanentPredicate filter,
                boolean simultaneousWithPrevious) {

        TriggerOptions options() {
            return ability.options();
        }

        TriggerLimit limit() {
            return ability.options().limit();
        }

        TriggerMultiplicity multiplicity() {
            return ability.options().multiplicity();
        }

        boolean oneOrMore() {
            return multiplicity() == TriggerMultiplicity.ONE_OR_MORE;
        }

        boolean eachBlocker() {
            return multiplicity() == TriggerMultiplicity.EACH_BLOCKER;
        }

        /** Marks the ability's limit as used by {@code sourceId} (CR 603.2h). */
        void markLimit(GameData gameData, UUID sourceId) {
            TriggeredAbilityStackService.markLimit(gameData, limit(), sourceId, ability.limitKey());
        }

        /** Throws unless the ability has no limit and triggers once for each event: its collector reads neither. */
        void requireNoLimitOrMultiplicity(Trigger watched) {
            requireNoLimitOrMultiplicity(this, watched);
        }

        /** The first effect of {@code ability} as read for {@code watched}. */
        static Read of(TriggeredAbility ability, Trigger watched) {
            return read(ability, watched).getFirst();
        }

        static List<Read> read(TriggeredAbility ability, Trigger watched) {
            PermanentPredicate filter = filter(ability, watched);
            Condition interveningIf = ability.options().interveningIf();
            List<Read> reads = new ArrayList<>(ability.effects().size());
            for (EffectRegistration registration : ability.effects()) {
                CardEffect effect = interveningIf == null ? registration.effect()
                        : new ConditionalEffect(interveningIf, registration.effect());
                reads.add(new Read(effect, ability, filter, registration.simultaneousWithPrevious()));
            }
            return reads;
        }

        static List<Read> read(List<TriggeredAbility> abilities, Trigger watched) {
            List<Read> reads = new ArrayList<>();
            for (TriggeredAbility ability : abilities) {
                reads.addAll(read(ability, watched));
            }
            return reads;
        }

        /** The reads of {@code abilities}, one list for each ability: one object on the stack (CR 603.3). */
        static List<List<Read>> readByAbility(List<TriggeredAbility> abilities, Trigger watched) {
            List<List<Read>> byAbility = new ArrayList<>(abilities.size());
            for (TriggeredAbility ability : abilities) {
                List<Read> reads = read(ability, watched);
                if (!reads.isEmpty()) {
                    byAbility.add(reads);
                }
            }
            return byAbility;
        }

        /** The abilities of {@code card} with a condition watched as {@code watched} on the battlefield. */
        static List<TriggeredAbility> printed(Card card, Trigger watched) {
            return WatchedAbilities.printed(card, watched, Zone.BATTLEFIELD);
        }

        /**
         * The effects of {@code abilities} for {@code watched}, for a collector that reads no filter, limit or
         * multiplicity; this throws on one.
         */
        static List<CardEffect> effects(List<TriggeredAbility> abilities, Trigger watched) {
            return effects(abilities, watched, filter -> {
                throw new IllegalStateException("The collector of " + watched + " judges no filter: " + filter);
            });
        }

        /**
         * The effects of the abilities of {@code abilities} whose filter for {@code watched} {@code filterMatches}
         * accepts (an ability without one always triggers), for a collector that reads no limit or multiplicity.
         */
        static List<CardEffect> effects(List<TriggeredAbility> abilities, Trigger watched,
                                        java.util.function.Predicate<PermanentPredicate> filterMatches) {
            List<CardEffect> effects = new ArrayList<>();
            for (Read read : read(abilities, watched)) {
                requireNoLimitOrMultiplicity(read, watched);
                if (read.filter() == null || filterMatches.test(read.filter())) {
                    effects.add(read.effect());
                }
            }
            return effects;
        }

        static List<CardEffect> effectsOf(List<Read> reads) {
            return reads.stream().map(Read::effect).toList();
        }

        static void requireNoLimitOrMultiplicity(Read read, Trigger watched) {
            if (read.limit() != TriggerLimit.NONE || read.multiplicity() != TriggerMultiplicity.EACH) {
                throw new IllegalStateException("The collector of " + watched + " reads no " + read.options() + ": "
                        + read.ability());
            }
        }

        /** The filter on the permanent of {@code ability}'s condition watched as {@code watched}, or {@code null}. */
        static PermanentPredicate filter(TriggeredAbility ability, Trigger watched) {
            CombatTrigger combat = watched instanceof CombatTrigger combatWatched
                    ? TriggerMatcher.combatCondition(ability, combatWatched, null) : null;
            return combat == null || combat.equals(watched) ? null : combat.filter();
        }
    }

    @Autowired @Lazy
    private TriggeredAbilityStackService triggeredAbilityStackService;
    @Autowired @Lazy
    private GameQueryService gameQueryService;
    @Autowired @Lazy
    private PredicateEvaluationService predicateEvaluationService;
    @Autowired @Lazy
    private ConditionEvaluationService conditionEvaluationService;
    @Autowired @Lazy
    private GameLogService gameLogService;
    @Autowired @Lazy
    private EventAbilitySupport eventAbilitySupport;
    @Autowired @Lazy
    private DamageDealtTriggers damageDealtTriggers;

    /** Triggers the abilities {@code event} triggers (CR 603.2), each handed whole to the stack door. */
    public void trigger(GameData gameData, DamageDealtEvent event) {
        switch (event) {
            case DamageDealtEvent.DealtTogether dealt -> damageDealtTriggers.trigger(gameData, dealt);
            case DamageDealtEvent.PreventedToPlayer prevented ->
                    checkControllerDamagePreventedTriggers(gameData, prevented.playerId(), prevented.amount());
        }
    }

    /**
     * The abilities with the combat trigger {@code watch} of {@code permanent}, one list of reads for each ability (one
     * object on the stack, CR 603.3): its printed ones when {@code printed}, then those other permanents' static
     * abilities grant it.
     */
    private List<List<Read>> combatReads(GameData gameData, Permanent permanent, Trigger watch) {
        return Read.readByAbility(abilities(gameData, permanent, watch), watch);
    }

    /**
     * The abilities that {@code watch} reads of {@code permanent} as their collector reads them, one list of reads for
     * each ability (one object on the stack, CR 603.3): its printed ones, those granted until end of turn, combat or
     * next upkeep, those until it leaves the battlefield, and those other permanents' static abilities grant it, in
     * that order.
     */
    private List<List<Read>> combatReadsWithGrants(GameData gameData, Permanent permanent, Trigger watch) {
        return Read.readByAbility(abilities(gameData, permanent, watch), watch);
    }

    public void checkAnyCreatureCombatDamageToOpponentTriggers(GameData gameData, Permanent creature,
                                                               UUID creatureControllerId,
                                                               UUID damagedPlayerId, int damageDealt,
                                                               Set<String> firedOncePerStepAbilities) {
        if (creature == null || creatureControllerId == null || damagedPlayerId == null || damageDealt <= 0) {
            return;
        }

        // The creature dealing combat damage to a player is the cause the "triggers an additional time" effects judge.
        TriggerCause cause = new SourceDealsCombatDamage(creature.getCard(), creatureControllerId,
                creature.getId(), damageDealt, damageDealt).cause();
        // Every watcher: the permanents, the emblems and the delayed abilities ("until end of turn, whenever a
        // Salamander deals combat damage to a player", The Sea Devils).
        for (Watcher watcher : eventAbilitySupport.watchers(gameData)) {
            UUID controllerId = watcher.controllerId();
            if (watcher.permanent() != null && gameData.losesAllAbilitiesByEffect(watcher.permanent())) {
                continue;
            }

            // Each ability, of either watch, is handed whole to the stack door (CR 603.3); its filter, conditions and
            // "one or more" are judged once, for the ability.
            List<List<Read>> toOpponent = controllerId.equals(damagedPlayerId)
                    ? List.of()
                    : Read.readByAbility(abilities(gameData, watcher, Triggers.creatureDealsCombatDamageToOpponent()),
                    Triggers.creatureDealsCombatDamageToOpponent());
            List<List<Read>> abilities = new ArrayList<>(toOpponent);
            abilities.addAll(Read.readByAbility(abilities(gameData, watcher,
                    Triggers.creatureDealsCombatDamageToPlayer()), Triggers.creatureDealsCombatDamageToPlayer()));
            for (int abilityIndex = 0; abilityIndex < abilities.size(); abilityIndex++) {
                Read read = abilities.get(abilityIndex).getFirst();
                // The ability's place among the source's abilities of its watch, the same whichever player was dealt
                // the damage.
                String abilityKey = watcher.id() + (abilityIndex < toOpponent.size()
                        ? ":opponent:" + abilityIndex : ":player:" + (abilityIndex - toOpponent.size()));
                if (read.limit() != TriggerLimit.NONE || read.eachBlocker()) {
                    throw new IllegalStateException("The \"a creature deals combat damage to a player\" collector "
                            + "reads no " + read.options() + ": " + read.ability());
                }
                // "Whenever a [filter] creature deals combat damage to one of your opponents": the trigger's filter.
                if (read.filter() != null && !damageFilterMatches(gameData, watcher, read.filter(), creature,
                        read.ability().gainLink())) {
                    continue;
                }
                // "Whenever your opponents are dealt combat damage, if any of that damage was dealt by a [filter]":
                // once for the combat damage step, however many creatures dealt it to however many opponents; each
                // such ability of the source on its own (CR 603.3b).
                if (read.oneOrMore() && firedOncePerStepAbilities.contains(abilityKey)) {
                    continue;
                }
                // "That player" is the player dealt the damage; "it" the creature that dealt it, "that much" the
                // damage it dealt.
                boolean triggered = putEventAbility(gameData, read.ability(), watcher,
                        watcher.conditionContext().withTargetId(damagedPlayerId), cause,
                        entry -> {
                            entry.setTargetId(damagedPlayerId);
                            entry.setTriggeringPlayerId(damagedPlayerId);
                            entry.setNonTargeting(true);
                            if (!read.oneOrMore()) {
                                entry.setTriggeringPermanentId(creature.getId());
                                entry.setTriggeringPermanentControllerId(creatureControllerId);
                                entry.setEventValue(damageDealt);
                            }
                        });
                if (triggered && read.oneOrMore()) {
                    firedOncePerStepAbilities.add(abilityKey);
                }
            }
        }

        if (gameData.planechase == null || gameData.planechase.controllerId == null
                || gameData.planechase.controllerId.equals(damagedPlayerId)) {
            return;
        }
        UUID planarControllerId = gameData.planechase.controllerId;
        for (PlanarObject object : List.copyOf(gameData.planechase.faceUp)) {
            putPlanarCombatDamageAbilities(gameData, object, planarControllerId,
                    Triggers.creatureDealsCombatDamageToOpponent(), creature, creatureControllerId);
        }
    }

    /**
     * Hands each ability of the face-up planar card {@code object} that {@code watch} reads to the stack door under
     * {@code controllerId}, its event "a creature deals combat damage" by {@code creature}: the record names "that
     * creature's controller" as the non-targeting target (CR 115.10a), the creature as the triggering permanent, and
     * the planar object the ability is of.
     */
    private void putPlanarCombatDamageAbilities(GameData gameData, PlanarObject object, UUID controllerId,
                                                Trigger watch, Permanent creature, UUID creatureControllerId) {
        Card card = object.getCard();
        ConditionContext context = ConditionContext.forCard(card, controllerId)
                .withTriggeringPermanentId(creature.getId());
        for (TriggeredAbility ability : WatchedAbilities.printed(card, watch, Zone.BATTLEFIELD)) {
            if (Read.effects(List.of(ability), watch).isEmpty()
                    || !conditionEvaluationService.eventConditionMet(gameData, ability, context)) {
                continue;
            }
            PlanarObject source = object.copy();
            boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability, card,
                    null, controllerId, card.getName() + "'s triggered ability", context, entry -> {
                        entry.setTargetId(creatureControllerId);
                        entry.setNonTargeting(true);
                        entry.setTriggeringPermanentId(creature.getId());
                        entry.setTriggeringPermanentControllerId(creatureControllerId);
                        entry.setSourcePlanarObject(source);
                    }));
            if (triggered) {
                gameLogService.append(gameData, GameLog.abilityTriggers(card));
            }
        }
    }

    public void checkAnyCreatureCombatDamageToOwnerTriggers(GameData gameData, Permanent creature,
                                                            UUID creatureControllerId,
                                                            UUID damagedPlayerId, int damageDealt) {
        if (creature == null || creatureControllerId == null || damagedPlayerId == null || damageDealt <= 0
                || !gameQueryService.isCreature(gameData, creature)) {
            return;
        }
        UUID creatureOwnerId = gameData.playerCommanders.keySet().stream()
                .filter(playerId -> gameData.isCommanderOf(playerId, creature)).findFirst().orElse(creature.getCard().getOwnerId());
        if (!damagedPlayerId.equals(creatureOwnerId)) return;

        TriggerCause cause = new SourceDealsCombatDamage(creature.getCard(), creatureControllerId,
                creature.getId(), damageDealt, damageDealt).cause();
        gameData.forEachPermanent((controllerId, source) -> {
            if (gameData.losesAllAbilitiesByEffect(source)) {
                return;
            }

            // Each ability is handed whole to the stack door (CR 603.3), its filter judged once.
            for (List<Read> reads : combatReads(gameData, source,
                    Triggers.creatureDealsCombatDamageToItsOwner())) {
                Read read = reads.getFirst();
                Read.requireNoLimitOrMultiplicity(read,
                        Triggers.creatureDealsCombatDamageToItsOwner());
                // "Whenever a [filter] creature deals combat damage to its owner": the trigger's filter.
                if (read.filter() != null && !damageFilterMatches(gameData, source, controllerId, read.filter(),
                        creature, read.ability().gainLink())) {
                    continue;
                }
                putEventAbility(gameData, read.ability(), source.getCard(), source, controllerId,
                        ConditionContext.forPermanent(source, controllerId), cause, entry -> {
                            entry.setTriggeringPermanentId(creature.getId());
                            entry.setTriggeringPermanentControllerId(creatureControllerId);
                            entry.setNonTargeting(true);
                        });
            }
        });
    }

    /**
     * Fires the batched trigger for one or more goaded creatures dealing combat damage to an
     * opponent. The damage dealers are supplied as one combat-damage batch so multiple goaded
     * creatures cause only one trigger.
     */
    public void checkGoadedCreatureCombatDamageToOpponentTriggers(GameData gameData,
                                                                   UUID damagedPlayerId,
                                                                   List<Permanent> damageDealers) {
        if (damagedPlayerId == null || damageDealers == null || damageDealers.isEmpty()) {
            return;
        }
        Permanent matchingDealer = damageDealers.stream()
                .filter(creature -> gameQueryService.isGoaded(gameData, creature))
                .findFirst()
                .orElse(null);
        if (matchingDealer == null) {
            return;
        }
        UUID dealerControllerId = gameQueryService.findPermanentController(gameData, matchingDealer.getId());
        TriggerCause cause = new SourceDealsCombatDamage(matchingDealer.getCard(), dealerControllerId,
                matchingDealer.getId(), 1, 1).cause();

        gameData.forEachPermanent((controllerId, source) -> {
            if (controllerId.equals(damagedPlayerId)
                    || gameData.losesAllAbilitiesByEffect(source)
                    || gameQueryService.hasLostPrintedAbilities(gameData, source)) {
                return;
            }

            // "One or more goaded creatures" is the trigger's own: once for the combat damage dealt together.
            for (List<Read> reads : combatReadsWithGrants(gameData, source,
                    Triggers.goadedCreaturesDealCombatDamageToOpponent())) {
                Read read = reads.getFirst();
                if (read.limit() != TriggerLimit.NONE || read.eachBlocker()) {
                    throw new IllegalStateException("The goaded-creatures collector reads no " + read.options() + ": "
                            + read.ability());
                }
                putEventAbility(gameData, read.ability(), source.getCard(), source, controllerId,
                        ConditionContext.forPermanent(source, controllerId), cause,
                        entry -> entry.setNonTargeting(true));
            }
        });
    }

    /**
     * Whether {@code subject}, the permanent a damage ability's filter is on (the damage source, the dealer, the
     * damaged permanent), matches {@code filter}, judged with {@code watcher} as the ability's source; {@code false}
     * when there is no such permanent. {@code gainLink} is the judging ability's ({@code null}: one of the watcher's
     * own), so "the chosen type / color" is what was chosen for that ability's linked abilities (CR 607.5a).
     */
    private boolean damageFilterMatches(GameData gameData, Permanent watcher, UUID controllerId,
                                        PermanentPredicate filter, Permanent subject, String gainLink) {
        return subject != null && predicateEvaluationService.matchesPermanentPredicate(subject, filter,
                FilterContext.of(gameData)
                        .withSourceCardId(watcher.getCard().getId())
                        .withSourceControllerId(controllerId)
                        .withSourcePermanentId(watcher.getId())
                        .withSourcePermanentSnapshot(watcher)
                        .withGainLink(gainLink));
    }

    /**
     * "Whenever a creature deals combat damage to you" for the combat damage {@code amount} the permanent
     * {@code sourcePermanentId} dealt {@code damagedPlayerId}: of that player's permanents and face-up schemes, their
     * delayed abilities and the face-up planes they control. {@code firedBatchedTriggerKeys} are the "one or more
     * creatures" abilities that already triggered for the player's damage in the step.
     */
    public void checkCombatDamageToYouTriggers(GameData gameData, UUID damagedPlayerId, UUID sourcePermanentId,
                                               Set<String> firedBatchedTriggerKeys, int amount) {
        Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        if (source == null) return;
        queueCreatureCombatDamageToYouTriggers(gameData, damagedPlayerId, source, firedBatchedTriggerKeys);
        queueDelayedCreatureCombatDamageToYouTriggers(gameData, damagedPlayerId, source, amount);
        queuePlanarCreatureCombatDamageToYouTriggers(gameData, damagedPlayerId, source);
    }

    /**
     * Hands every {@code ON_CREATURE_DEALS_COMBAT_DAMAGE_TO_YOU} ability on the damaged
     * player's battlefield and face-up schemes (CR 314.4) to the stack door when a creature dealt them combat damage.
     * The record names the damaging creature as the non-targeting {@code targetId}, so "destroy that creature" is
     * expressed with {@code DestroyTargetPermanentEffect} while the ability itself does not target (CR 115.10a), and
     * as its triggering permanent ("that creature's controller gains control of this land"). An intervening "if" is
     * judged by the door as the ability triggers (CR 603.4; Hixus's "if Hixus entered this turn") and again as it
     * resolves.
     */
    private void queueCreatureCombatDamageToYouTriggers(GameData gameData, UUID damagedPlayerId,
                                                        Permanent sourceCreature,
                                                        Set<String> firedBatchedTriggerKeys) {
        if (!gameQueryService.isCreature(gameData, sourceCreature)) return;

        Trigger watch = Triggers.creatureDealsCombatDamageToYou();
        TriggerCause cause = TriggerCause.Damage.toPlayer(new TriggerCause.CombatDamageToPlayer(null, sourceCreature.getId(), null, true));
        UUID creatureControllerId = gameQueryService.findPermanentController(gameData, sourceCreature.getId());
        for (Permanent perm : new ArrayList<>(gameData.permanentsAndFaceUpSchemes(damagedPlayerId))) {
            List<TriggeredAbility> abilities = printedWatchedAbilities(gameData, perm, watch);
            for (int abilityIndex = 0; abilityIndex < abilities.size(); abilityIndex++) {
                TriggeredAbility ability = abilities.get(abilityIndex);
                Read read = Read.read(ability, watch).getFirst();
                if (read.limit() != TriggerLimit.NONE || read.eachBlocker()) {
                    throw new IllegalStateException("The \"a creature deals combat damage to you\" collector reads no "
                            + read.options() + ": " + ability);
                }
                // "Whenever a [filter] creature deals combat damage to you": the trigger's filter on the creature.
                if (read.filter() != null && !predicateEvaluationService.matchesPermanentPredicate(sourceCreature,
                        read.filter(), watcherFilterContext(gameData, perm, damagedPlayerId, ability.gainLink()))) {
                    continue;
                }
                // "One or more creatures deal combat damage to you" triggers once for the damage step, each such
                // ability of the permanent on its own (CR 603.3b).
                if (read.oneOrMore() && firedBatchedTriggerKeys != null
                        && firedBatchedTriggerKeys.contains(perm.getId() + ":" + abilityIndex)) {
                    continue;
                }
                Permanent snapshot = new Permanent(perm);
                boolean triggered = putEventAbility(gameData, ability, perm.getCard(), perm, damagedPlayerId,
                        ConditionContext.forPermanent(perm, damagedPlayerId), cause, entry -> {
                            entry.setTargetId(sourceCreature.getId());
                            entry.setNonTargeting(true);
                            entry.setSourcePermanentSnapshot(snapshot);
                            entry.setTriggeringPermanentId(sourceCreature.getId());
                            entry.setTriggeringPermanentControllerId(creatureControllerId);
                        });
                if (triggered && read.oneOrMore() && firedBatchedTriggerKeys != null) {
                    firedBatchedTriggerKeys.add(perm.getId() + ":" + abilityIndex);
                }
            }
        }
    }

    /** The delayed abilities {@code damagedPlayerId} controls that wait for "a creature deals combat damage to you". */
    private List<Watcher> delayedCombatDamageToYou(GameData gameData, UUID damagedPlayerId) {
        Trigger watch = Triggers.creatureDealsCombatDamageToYou();
        return eventAbilitySupport.delayedWatchers(gameData).stream()
                .filter(watcher -> watcher.controllerId().equals(damagedPlayerId)
                        && !eventAbilitySupport.abilities(gameData, watcher, watch).isEmpty()).toList();
    }

    /**
     * The delayed "this turn, whenever a creature deals combat damage to you" abilities (Harsh Justice) of
     * {@code damagedPlayerId} that {@code sourceCreature}'s combat damage {@code amount} triggers: the creature is the
     * non-targeting "it" and "that creature", the triggering permanent and the damage's source, the damage "that much".
     */
    private void queueDelayedCreatureCombatDamageToYouTriggers(GameData gameData, UUID damagedPlayerId,
                                                               Permanent sourceCreature, int amount) {
        if (!gameQueryService.isCreature(gameData, sourceCreature)) return;
        Trigger watch = Triggers.creatureDealsCombatDamageToYou();
        TriggerCause cause = TriggerCause.Damage.toPlayer(
                new TriggerCause.CombatDamageToPlayer(null, sourceCreature.getId(), null, true));
        UUID creatureControllerId = gameQueryService.findPermanentController(gameData, sourceCreature.getId());
        for (Watcher watcher : delayedCombatDamageToYou(gameData, damagedPlayerId)) {
            for (TriggeredAbility ability : eventAbilitySupport.abilities(gameData, watcher, watch)) {
                requireEachEvent(ability, watch);
                PermanentPredicate filter = Read.filter(ability, watch);
                if (filter != null && !damageFilterMatches(gameData, watcher, filter, sourceCreature,
                        ability.gainLink())) {
                    continue;
                }
                putEventAbility(gameData, ability, watcher, watcher.conditionContext()
                                .withTriggeringPermanentId(sourceCreature.getId()).withEventValue(amount), cause,
                        entry -> {
                            entry.setTargetId(sourceCreature.getId());
                            entry.setNonTargeting(true);
                            entry.setEventValue(amount);
                            entry.setTriggeringPermanentId(sourceCreature.getId());
                            entry.setTriggeringPermanentControllerId(creatureControllerId);
                            entry.setEventDamageSource(sourceCreature, creatureControllerId);
                        });
            }
        }
    }

    /**
     * The permanent {@code sourceCard} was as it last existed on the battlefield, when it was the permanent
     * {@code sourcePermanentId} that left it (CR 608.2h), or {@code null}.
     */
    private static Permanent lastKnownSource(GameData gameData, Card sourceCard, UUID sourcePermanentId) {
        if (sourcePermanentId == null) {
            return null;
        }
        Permanent departed = gameData.departedPermanentSnapshots.get(sourceCard.getId());
        return departed != null && sourcePermanentId.equals(departed.getId()) ? departed : null;
    }

    /**
     * Dispatches combat-damage-only self triggers from the source card, as the damage is dealt. The source
     * permanent ID is recorded, so effects that require the source to have survived can check it at resolution.
     */
    public void queueSourceDealsCombatDamageTriggers(GameData gameData, Card sourceCard,
                                                      UUID sourceControllerId, UUID sourcePermanentId,
                                                      int totalDamage, int damageToPlayers,
                                                      UUID damagedPlayerId) {
        if (sourceCard == null || sourceControllerId == null || sourcePermanentId == null || totalDamage <= 0) {
            return;
        }
        var ctx = new SourceDealsCombatDamage(
                sourceCard, sourceControllerId, sourcePermanentId, totalDamage, damageToPlayers, damagedPlayerId);
        dispatchSourceDealsCombatDamageTriggers(gameData, sourceCard, sourceControllerId, sourcePermanentId,
                totalDamage, damageToPlayers, Triggers.dealsCombatDamage());

        // "Whenever a creature you control deals combat damage" watchers (Five-Alarm Fire). Scanned on
        // the damage source's controller's battlefield only; the watcher itself needn't be a creature.
        // The damage source counts as a creature as it currently is, so an animated noncreature
        // permanent (Gruul Keyrune) qualifies, while a printed creature that stopped being one does not.
        Permanent damageSource = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        boolean damageSourceIsCreature = damageSource != null
                ? gameQueryService.isCreature(gameData, damageSource)
                : sourceCard.hasType(CardType.CREATURE);
        if (!damageSourceIsCreature) return;
        List<Permanent> battlefield = gameData.playerBattlefields.get(sourceControllerId);
        if (battlefield == null) return;
        Trigger allyWatch = Triggers.creatureYouControlDealsCombatDamage();
        for (Permanent watcher : List.copyOf(battlefield)) {
            // The watcher, not the damage dealer, is the ability's source, so a self-referencing effect (Five-Alarm
            // Fire's blaze counter) lands on the watcher; the damage dealer is the triggering permanent, so a
            // TRIGGERING-referenced effect (Quilled Greatwurm's counters) lands on it.
            for (TriggeredAbility ability : abilities(gameData, watcher, allyWatch)) {
                requirePlainCombatAbility(ability, allyWatch);
                putEventAbility(gameData, ability, watcher.getCard(), watcher, sourceControllerId,
                        ConditionContext.forPermanent(watcher, sourceControllerId), ctx.cause(), entry -> {
                            entry.setTriggeringPermanentId(sourcePermanentId);
                            entry.setNonTargeting(true);
                            entry.setEventValue(totalDamage);
                        });
            }
        }

        gameData.forEachPermanent((watcherControllerId, watcher) -> {
            if (!isEquippedBy(gameData, watcher, sourcePermanentId)
                    || !gameQueryService.hasEffectiveSubtype(gameData, watcher, CardSubtype.EQUIPMENT)) {
                return;
            }
            // Each ability's event condition ("during your turn", The Aetherspark; CR 603.2) and intervening "if"
            // (CR 603.4), read from the Equipment and its controller as the ability triggers.
            if (damageToPlayers > 0) {
                putEquipmentCombatDamageAbilities(gameData, watcher, watcherControllerId,
                        Triggers.equippedCreatureDealsCombatDamageToPlayer(), ctx, damageToPlayers);
            }
            putEquipmentCombatDamageAbilities(gameData, watcher, watcherControllerId,
                    Triggers.equippedCreatureDealsCombatDamage(), ctx, totalDamage);
        });
    }

    /**
     * Hands each "whenever equipped creature deals combat damage [to a player]" ability {@code watch} reads of the
     * Equipment {@code equipment} to the stack door, the ability the Equipment's (CR 113.7): "that player" is the
     * player dealt damage, if any (the non-targeting target and triggering player), the equipped creature its
     * triggering permanent and {@code damage} its event value ("that much" counts only the damage dealt to players for
     * "deals combat damage to a player").
     */
    private void putEquipmentCombatDamageAbilities(GameData gameData, Permanent equipment, UUID controllerId,
                                                   Trigger watch, SourceDealsCombatDamage ctx,
                                                   int damage) {
        Permanent snapshot = new Permanent(equipment);
        for (TriggeredAbility ability : abilities(gameData, equipment, watch)) {
            requirePlainCombatAbility(ability, watch);
            putEventAbility(gameData, ability, equipment.getCard(), equipment, controllerId,
                    ConditionContext.forPermanent(equipment, controllerId)
                            .withTriggeringPermanentId(ctx.sourcePermanentId()), ctx.cause(), entry -> {
                        if (ctx.damagedPlayerId() != null) {
                            entry.setTargetId(ctx.damagedPlayerId());
                        }
                        entry.setTriggeringPlayerId(ctx.damagedPlayerId());
                        entry.setTriggeringPermanentId(ctx.sourcePermanentId());
                        entry.setNonTargeting(true);
                        entry.setEventValue(damage);
                        entry.setSourcePermanentSnapshot(snapshot);
                    });
        }
    }

    /** Throws when {@code ability} has a filter, limit or multiplicity, none of which {@code watch}'s collector reads. */
    private static void requirePlainCombatAbility(TriggeredAbility ability, Trigger watch) {
        Read read = Read.read(ability, watch).getFirst();
        Read.requireNoLimitOrMultiplicity(read, watch);
        if (read.filter() != null) {
            throw new IllegalStateException("The collector of " + watch + " judges no filter: " + ability);
        }
    }

    /** Hands the player-or-battle combat-damage abilities of Equipment attached to the source to the stack door. */
    private void queueEquippedCreatureDealsCombatDamageToPlayerOrBattleTriggers(GameData gameData,
                                                                                  Card sourceCard,
                                                                                  UUID sourceControllerId,
                                                                                  UUID sourcePermanentId,
                                                                                  int totalDamage,
                                                                                  int damageToPlayers) {
        var ctx = new SourceDealsCombatDamage(
                sourceCard, sourceControllerId, sourcePermanentId, totalDamage, damageToPlayers);
        gameData.forEachPermanent((watcherControllerId, watcher) -> {
            if (!isEquippedBy(gameData, watcher, sourcePermanentId)
                    || !gameQueryService.hasEffectiveSubtype(gameData, watcher, CardSubtype.EQUIPMENT)) {
                return;
            }
            putEquipmentCombatDamageAbilities(gameData, watcher, watcherControllerId,
                    Triggers.equippedCreatureDealsCombatDamageToPlayerOrBattle(), ctx, totalDamage);
        });
    }

    private void queuePlanarCreatureCombatDamageToYouTriggers(GameData gameData, UUID damagedPlayerId,
                                                               Permanent sourceCreature) {
        if (!gameQueryService.isCreature(gameData, sourceCreature)
                || gameData.planechase == null
                || !Objects.equals(gameData.planechase.controllerId, damagedPlayerId)) {
            return;
        }

        UUID creatureControllerId = gameQueryService.findPermanentController(gameData, sourceCreature.getId());
        for (PlanarObject object : List.copyOf(gameData.planechase.faceUp)) {
            putPlanarCombatDamageAbilities(gameData, object, damagedPlayerId,
                    Triggers.creatureDealsCombatDamageToYou(), sourceCreature, creatureControllerId);
        }
    }

    public void queueSourceDealsCombatDamageToPlayerOrPlaneswalkerTriggers(GameData gameData, Card sourceCard,
                                                                            UUID sourceControllerId,
                                                                            UUID sourcePermanentId,
                                                                            int totalDamage,
                                                                            int damageToPlayers) {
        if (sourceCard == null || sourceControllerId == null || sourcePermanentId == null || totalDamage <= 0) return;
        dispatchSourceDealsCombatDamageTriggers(gameData, sourceCard, sourceControllerId, sourcePermanentId,
                totalDamage, damageToPlayers, Triggers.dealsCombatDamageToPlayerOrPlaneswalker());
    }

    public void queueSourceDealsCombatDamageToPlayerOrBattleTriggers(GameData gameData, Card sourceCard,
                                                                       UUID sourceControllerId,
                                                                       UUID sourcePermanentId,
                                                                       int totalDamage,
                                                                       int damageToPlayers) {
        if (sourceCard == null || sourceControllerId == null || sourcePermanentId == null || totalDamage <= 0) return;
        dispatchSourceDealsCombatDamageTriggers(gameData, sourceCard, sourceControllerId, sourcePermanentId,
                totalDamage, damageToPlayers, Triggers.dealsCombatDamageToPlayerOrBattle());
        queueEquippedCreatureDealsCombatDamageToPlayerOrBattleTriggers(
                gameData, sourceCard, sourceControllerId, sourcePermanentId, totalDamage, damageToPlayers);
    }

    /**
     * Hands the damage source's own "whenever this deals combat damage [to a player or planeswalker / battle]"
     * abilities to the stack door: the ones it has as the layers leave it (as it had them as the damage was dealt, inside
     * the combat damage step's snapshot), its card's when no permanent of it is known. The source may have died dealing
     * the damage: the ability keeps its last-known permanent as its source (CR 608.2h), and the damage dealt is its
     * event value. A "choose one" announces its mode (CR 603.3c) and a target is chosen (CR 603.3d) as it goes on the
     * stack.
     */
    private void dispatchSourceDealsCombatDamageTriggers(GameData gameData, Card sourceCard,
                                                         UUID sourceControllerId, UUID sourcePermanentId,
                                                         int totalDamage, int damageToPlayers, Trigger watch) {
        var ctx = new SourceDealsCombatDamage(
                sourceCard, sourceControllerId, sourcePermanentId, totalDamage, damageToPlayers);
        Permanent sourcePermanent = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        Permanent abilitySource = sourcePermanent != null ? sourcePermanent
                : lastKnownSource(gameData, sourceCard, sourcePermanentId);
        // The source's abilities as the combat damage step read them as the damage was dealt.
        List<TriggeredAbility> abilities = abilitySource != null ? abilities(gameData, abilitySource, watch)
                : WatchedAbilities.printed(sourceCard, watch, Zone.BATTLEFIELD);
        ConditionContext context = sourcePermanent != null
                ? ConditionContext.forPermanent(sourcePermanent, sourceControllerId)
                : ConditionContext.forCard(sourceCard, sourceControllerId);
        for (TriggeredAbility ability : abilities) {
            requirePlainCombatAbility(ability, watch);
            putEventAbility(gameData, ability, sourceCard, abilitySource, sourceControllerId,
                    context.withEventValue(totalDamage), ctx.cause(), entry -> entry.setEventValue(totalDamage));
        }
        // The delayed "whenever that creature deals combat damage this turn" abilities about the source (Vigorous
        // Charge, Hunter's Insight, CR 603.7c): the creature is "that creature", the damage "that much".
        for (Watcher watcher : eventAbilitySupport.delayedWatching(gameData, sourcePermanentId)) {
            for (TriggeredAbility ability : abilities(gameData, watcher, watch)) {
                requirePlainCombatAbility(ability, watch);
                putEventAbility(gameData, ability, watcher, watcher.conditionContext()
                                .withTriggeringPermanentId(sourcePermanentId).withEventValue(totalDamage), ctx.cause(),
                        entry -> {
                            entry.setNonTargeting(true);
                            entry.setEventValue(totalDamage);
                            entry.setTriggeringPermanentId(sourcePermanentId);
                            entry.setTriggeringPermanentControllerId(sourceControllerId);
                        });
            }
        }
    }

    private boolean isEquippedBy(GameData gameData, Permanent equipment, UUID hostId) {
        if (hostId.equals(equipment.getAttachedTo())) return true;
        // Only a host that already left the battlefield may be matched on last-known attachment.
        return hostId.equals(equipment.getLastAttachedTo())
                && gameQueryService.findPermanentById(gameData, hostId) == null;
    }

    /**
     * The filter context of a predicate {@code watcher}, a permanent with a triggered ability, judges for that ability,
     * which it gained through {@code gainLink} ({@code null}: one of its own, CR 607.5a).
     */
    private static FilterContext watcherFilterContext(GameData gameData, Permanent watcher, UUID watcherControllerId,
                                                      String gainLink) {
        return FilterContext.of(gameData)
                .withSourceCardId(watcher.getOriginalCard().getId())
                .withSourceControllerId(watcherControllerId)
                .withSourcePermanentId(watcher.getId())
                .withSourcePermanentSnapshot(watcher)
                .withGainLink(gainLink);
    }

    /** Handles "Whenever damage that would be dealt to you is prevented, ..." triggers: the damage prevented is "that much". */
    public void checkControllerDamagePreventedTriggers(GameData gameData, UUID damagedPlayerId, int amount) {
        if (amount <= 0) return;

        List<Permanent> damagedPlayerBattlefield = gameData.playerBattlefields.get(damagedPlayerId);
        if (damagedPlayerBattlefield == null) return;

        Trigger watch = Triggers.damageToYouPrevented();
        for (Permanent perm : List.copyOf(damagedPlayerBattlefield)) {
            for (TriggeredAbility ability : printedWatchedAbilities(gameData, perm, watch)) {
                requireNothingToJudge(ability, watch);
                putEventAbility(gameData, ability, perm.getCard(), perm, damagedPlayerId,
                        ConditionContext.forPermanent(perm, damagedPlayerId).withEventValue(amount), null,
                        entry -> entry.setEventValue(amount));
            }
        }
    }

    /**
     * "Whenever a creature you control deals combat damage to a player" of the face-up planes, for {@code creature}'s
     * combat damage: each ability, its filter judged on the creature and its event condition judged, goes to the stack
     * door whole, one object (CR 603.3), its source the plane, which judges its intervening "if"; "one or more" triggers
     * once in {@code firedBatchedAbilities}' step. The entry records the damaged player as its non-targeting "that
     * player", the damage as its event value, and, for each creature's ability, the creature as it dealt the damage.
     */
    public void checkPlanarAllyCreatureCombatDamageToPlayerTriggers(
            GameData gameData, Permanent creature, UUID attackerId, UUID defenderId, int damageDealt,
            Set<String> firedBatchedAbilities) {
        if (damageDealt <= 0 || gameData.planechase == null || gameData.planechase.controllerId == null
                || creature == null || !gameData.planechase.controllerId.equals(attackerId)) {
            return;
        }

        UUID planarControllerId = gameData.planechase.controllerId;
        Trigger watched = Triggers.creatureYouControlDealsCombatDamageToPlayer();
        for (PlanarObject object : List.copyOf(gameData.planechase.faceUp)) {
            List<TriggeredAbility> abilities = WatchedAbilities.printed(object.getCard(), Triggers.creatureYouControlDealsCombatDamageToPlayer(), Zone.BATTLEFIELD);
            ConditionContext context = ConditionContext.forCard(object.getCard(), planarControllerId);
            for (int abilityIndex = 0; abilityIndex < abilities.size(); abilityIndex++) {
                TriggeredAbility ability = abilities.get(abilityIndex);
                TriggerMultiplicity multiplicity = ability.options().multiplicity();
                if (ability.options().limit() != TriggerLimit.NONE
                        || multiplicity == TriggerMultiplicity.EACH_BLOCKER) {
                    throw new IllegalStateException("The planar combat damage collector reads no "
                            + ability.options() + ": " + ability);
                }
                PermanentPredicate filter = Read.filter(ability, watched);
                if (filter != null && !predicateEvaluationService.matchesPermanentPredicate(creature, filter,
                        FilterContext.of(gameData).withSourceCardId(object.getCard().getId())
                                .withSourceControllerId(planarControllerId).withGainLink(ability.gainLink()))) {
                    continue;
                }
                if (!conditionEvaluationService.eventConditionMet(gameData, ability, context)) {
                    continue;
                }
                boolean oneOrMore = multiplicity == TriggerMultiplicity.ONE_OR_MORE;
                if (oneOrMore && firedBatchedAbilities.contains(object.getId() + ":" + abilityIndex)) {
                    continue;
                }
                PlanarObject plane = object.copy();
                boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability,
                        object.getCard(), null, planarControllerId,
                        object.getCard().getName() + "'s triggered ability", context, entry -> {
                            entry.setTargetId(defenderId);
                            if (!oneOrMore) {
                                entry.setTriggeringPermanentId(creature.getId());
                                entry.setTriggeringPermanentControllerId(attackerId);
                                entry.setTriggeringPermanent(creature);
                            }
                            entry.setEventValue(damageDealt);
                            entry.setSourcePlanarObject(plane);
                            entry.setNonTargeting(true);
                        }));
                if (triggered) {
                    if (oneOrMore) {
                        firedBatchedAbilities.add(object.getId() + ":" + abilityIndex);
                    }
                    gameLogService.append(gameData, GameLog.abilityTriggers(object.getCard()));
                }
            }
        }
    }

    /**
     * Hands {@code ability}, a triggered ability of {@code sourceCard} ({@code source} on the battlefield, or
     * {@code null} for a card in another zone) controlled by {@code controllerId}, to the stack door: its event
     * condition is judged now in {@code context} (CR 603.2), which carries what the event names (its value, "that
     * player", the triggering permanent); the door judges its intervening "if" in the same context (CR 603.4) and its
     * limit, counts the additional times {@code cause} makes it trigger (CR 603.2d), stamps {@code record} on its entry
     * whatever its effects are and chooses its targets as it goes on the stack (CR 603.3d).
     *
     * @return whether it triggered
     */
    private boolean putEventAbility(GameData gameData, TriggeredAbility ability, Card sourceCard, Permanent source,
                                    UUID controllerId, ConditionContext context, TriggerCause cause,
                                    TriggerRecord record) {
        return putEventAbility(gameData, ability, sourceCard, source, controllerId, context, cause, record, null);
    }

    /**
     * {@link #putEventAbility(GameData, TriggeredAbility, Card, Permanent, UUID, ConditionContext, TriggerCause,
     * TriggerRecord)} for an event about the creature {@code limitCreatureId}, by which "once each turn for each
     * creature" (Stensia) is judged and marked.
     */
    private boolean putEventAbility(GameData gameData, TriggeredAbility ability, Card sourceCard, Permanent source,
                                    UUID controllerId, ConditionContext context, TriggerCause cause,
                                    TriggerRecord record, UUID limitCreatureId) {
        if (!conditionEvaluationService.eventConditionMet(gameData, ability, context)) {
            return false;
        }
        boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability,
                sourceCard, source, controllerId, sourceCard.getName() + "'s ability", context, record)
                .withCause(cause).withLimitCreature(limitCreatureId));
        if (triggered) {
            gameLogService.append(gameData, GameLog.abilityTriggers(sourceCard));
        }
        return triggered;
    }

    /**
     * The abilities of {@code permanent} with a condition watched as {@code watched}, each to be handed whole to the
     * stack door, as the layers leave them ({@link TriggerIndex#permanentAbilities}: none of its card's while it is face
     * down or has lost them, CR 708.2, 613.1f; those granted it; those other permanents' static abilities give it), its
     * card's read through their text changes (Layer 3, CR 612.1: Glamerdye on Riverfall Mimic)
     * ({@link EventAbilitySupport#abilities(GameData, Permanent, Trigger)}).
     */
    List<TriggeredAbility> abilities(GameData gameData, Permanent permanent, Trigger watched) {
        return eventAbilitySupport.abilities(gameData, permanent, watched);
    }

    private List<TriggeredAbility> printedWatchedAbilities(GameData gameData, Permanent perm, Trigger watch) {
        return abilities(gameData, perm, watch);
    }

    /**
     * The abilities of {@code watcher} watched as {@code watched}: a permanent's as
     * {@link #abilities(GameData, Permanent, Trigger)} reads them, an emblem's or a delayed ability's as
     * {@link EventAbilitySupport#abilities(GameData, Watcher, Trigger)} does.
     */
    private List<TriggeredAbility> abilities(GameData gameData, Watcher watcher, Trigger watched) {
        return watcher.permanent() != null ? abilities(gameData, watcher.permanent(), watched)
                : eventAbilitySupport.abilities(gameData, watcher, watched);
    }

    /**
     * As {@link #damageFilterMatches(GameData, Permanent, UUID, PermanentPredicate, Permanent, String)}, for any
     * watcher.
     */
    private boolean damageFilterMatches(GameData gameData, Watcher watcher, PermanentPredicate filter,
                                        Permanent subject, String gainLink) {
        if (watcher.permanent() != null) {
            return damageFilterMatches(gameData, watcher.permanent(), watcher.controllerId(), filter, subject,
                    gainLink);
        }
        return subject != null && predicateEvaluationService.matchesPermanentPredicate(subject, filter,
                FilterContext.of(gameData).withSourceCardId(watcher.card().getId())
                        .withSourceControllerId(watcher.controllerId()).withGainLink(gainLink));
    }

    /**
     * As {@link #putEventAbility(GameData, TriggeredAbility, Card, Permanent, UUID, ConditionContext, TriggerCause,
     * TriggerRecord)}, for {@code ability} of {@code watcher}: a permanent, an emblem or a delayed ability
     * ({@link EventAbilitySupport#request}).
     */
    private boolean putEventAbility(GameData gameData, TriggeredAbility ability, Watcher watcher,
                                    ConditionContext context, TriggerCause cause, TriggerRecord record) {
        if (watcher.permanent() != null) {
            return putEventAbility(gameData, ability, watcher.card(), watcher.permanent(), watcher.controllerId(),
                    context, cause, record);
        }
        if (!conditionEvaluationService.eventConditionMet(gameData, ability, context)) {
            return false;
        }
        boolean triggered = triggeredAbilityStackService.put(gameData,
                EventAbilitySupport.request(watcher, ability, "'s ability", context, record).withCause(cause));
        if (triggered) {
            gameLogService.append(gameData, GameLog.abilityTriggers(watcher.card()));
        }
        return triggered;
    }


    /** Throws when {@code ability} has a filter the collector of {@code watch} doesn't judge, or a multiplicity. */
    private static void requireNothingToJudge(TriggeredAbility ability, Trigger watch) {
        requireEachEvent(ability, watch);
        if (Read.filter(ability, watch) != null) {
            throw new IllegalStateException("The collector of " + watch + " judges no filter: " + ability);
        }
    }

    private static void requireEachEvent(TriggeredAbility ability, Trigger watch) {
        if (ability.options().multiplicity() != TriggerMultiplicity.EACH) {
            throw new IllegalStateException("The collector of " + watch + " reads no "
                    + ability.options().multiplicity() + ": " + ability);
        }
    }

    /**
     * The "whenever an opponent is dealt combat damage by one or more creatures you control" abilities
     * ({@code Triggers.creaturesYouControlDealCombatDamageToOpponent()}; Lolth, Spider Queen's emblem) of
     * {@code controllerId}'s watchers, its emblems among them (CR 114.4), for the combat damage {@code controllerId}'s
     * creatures dealt {@code damagedPlayerId} in one combat damage step. Each ability whose intervening "if" holds as it
     * triggers (CR 603.4: "if that player lost less than 8 life this turn", judged with that player as the context's
     * target) goes on the stack once as one object of its effects (CR 603.3), "that player" its non-targeting
     * {@code targetId} and triggering player, the combat damage dealt to them its event value; the intervening "if"
     * wraps each effect, so it is checked again as the ability resolves. An ability takes no limit or multiplicity here.
     */
    public void checkCreaturesYouControlDealCombatDamageToOpponentTriggers(GameData gameData, UUID controllerId,
                                                                          UUID damagedPlayerId,
                                                                          Map<Permanent, Integer> combatDamageDealtToPlayer) {
        if (controllerId == null || damagedPlayerId == null || controllerId.equals(damagedPlayerId)
                || combatDamageDealtToPlayer == null
                || combatDamageDealtToPlayer.values().stream().noneMatch(damage -> damage > 0)) {
            return;
        }
        int damage = combatDamageDealtToPlayer.values().stream().filter(amount -> amount > 0)
                .mapToInt(Integer::intValue).sum();
        Trigger watched = Triggers.creaturesYouControlDealCombatDamageToOpponent();
        for (Watcher watcher : eventAbilitySupport.watchers(gameData)) {
            if (!controllerId.equals(watcher.controllerId())) continue;
            for (TriggeredAbility ability : eventAbilitySupport.abilities(gameData, watcher, watched)) {
                TriggerOptions options = ability.options();
                if (options.limit() != TriggerLimit.NONE || options.multiplicity() != TriggerMultiplicity.EACH) {
                    throw new IllegalStateException("The \"an opponent is dealt combat damage by one or more "
                            + "creatures you control\" reader judges no limit or multiplicity: " + ability);
                }
                eventAbilitySupport.put(gameData, ability, watcher,
                        watcher.conditionContext().withTargetId(damagedPlayerId).withEventValue(damage), entry -> {
                            entry.setTargetId(damagedPlayerId);
                            entry.setNonTargeting(true);
                            entry.setTriggeringPlayerId(damagedPlayerId);
                            entry.setEventValue(damage);
                        });
            }
        }
    }

    /**
     * A source dealing combat damage: its card, controller and permanent, the damage it dealt, the part of it dealt to
     * players, and the player dealt it when it is one.
     */
    record SourceDealsCombatDamage(Card sourceCard, UUID sourceControllerId,
                                   UUID sourcePermanentId, int totalDamage,
                                   int damageToPlayers, UUID damagedPlayerId) {

        SourceDealsCombatDamage(Card sourceCard, UUID sourceControllerId,
                                UUID sourcePermanentId, int totalDamage, int damageToPlayers) {
            this(sourceCard, sourceControllerId, sourcePermanentId, totalDamage, damageToPlayers, null);
        }

        /** Combat damage to a player by a creature source, when some of it was dealt to players. */
        TriggerCause cause() {
            return damageToPlayers > 0
                    ? TriggerCause.Damage.toPlayer(new TriggerCause.CombatDamageToPlayer(sourceCard, sourcePermanentId,
                    sourceControllerId, true))
                    : null;
        }
    }

}
