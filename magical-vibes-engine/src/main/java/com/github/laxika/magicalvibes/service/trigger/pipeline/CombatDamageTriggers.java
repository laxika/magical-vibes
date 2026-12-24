package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.model.trigger.Triggers;

import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.TextChangeTransformer;
import com.github.laxika.magicalvibes.service.trigger.pipeline.DamageTriggers.Read;
import com.github.laxika.magicalvibes.model.rules.CombatDamageStepEvent;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityRequest.TriggerRecord;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSameNameAsSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCommanderPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Trigger;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerMultiplicity;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.WatchedAbilities;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * Triggers the abilities a combat damage step triggers (CR 510.2, 603.2): the damage and combat-damage abilities of the
 * permanents, graveyard cards, planes and emblems that see the damage, and the delayed abilities watching it (CR 603.7),
 * each handed whole to the stack door with the record of the damage.
 */
@Slf4j
@Service
public class CombatDamageTriggers {

    /**
     * The prefix of the keys of abilities that trigger once for the combat damage step whichever players are dealt
     * the damage ({@code TriggerMultiplicity.ONE_OR_MORE_PLAYERS}); the other keys are of one player's damage.
     */
    private static final String ONCE_FOR_ALL_PLAYERS_KEY = "all-players:";

    private static final PermanentHasSameNameAsSourcePredicate SAME_NAME_AS_SOURCE =
            new PermanentHasSameNameAsSourcePredicate();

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
    private DamageTriggers damageTriggers;
    @Autowired @Lazy
    private TriggerIndex triggerIndex;
    @Autowired @Lazy
    private EventAbilitySupport eventAbilitySupport;

    /**
     * The damage {@code source}, as it dealt it, dealt one recipient in the step: the player {@code playerId}, or the
     * permanent {@code target}, whose kinds and controller are the ones it had as it was dealt the damage.
     * {@code excess} is this source's share of the excess damage dealt to the permanent, whose shares add up to it.
     */
    private record Hit(Permanent source, UUID sourceControllerId, int damage, UUID playerId, Permanent target,
                       UUID targetControllerId, int excess, boolean toCreature, boolean toPlaneswalker,
                       boolean toBattle) {

        /** The damaged player, or the player who controls the damaged permanent. */
        UUID damagedPlayerId() {
            return playerId != null ? playerId : targetControllerId;
        }
    }

    /** The damage of a combat damage step, one {@link Hit} for each source and recipient, in the order it was dealt. */
    private record StepDamage(List<Hit> hits) {

        /** What each source dealt; each source is one permanent here whatever it dealt damage to. */
        Map<Permanent, List<Hit>> bySource() {
            Map<Permanent, List<Hit>> bySource = new LinkedHashMap<>();
            hits.forEach(hit -> bySource.computeIfAbsent(hit.source(), ignored -> new ArrayList<>()).add(hit));
            return bySource;
        }

        /** What each damaged permanent that {@code kind} accepts was dealt. */
        Map<UUID, List<Hit>> byPermanent(Predicate<Hit> kind) {
            Map<UUID, List<Hit>> byPermanent = new LinkedHashMap<>();
            hits.stream().filter(hit -> hit.target() != null && kind.test(hit)).forEach(hit -> byPermanent
                    .computeIfAbsent(hit.target().getId(), ignored -> new ArrayList<>()).add(hit));
            return byPermanent;
        }

        /** What each damaged player was dealt. */
        Map<UUID, List<Hit>> byPlayer() {
            Map<UUID, List<Hit>> byPlayer = new LinkedHashMap<>();
            hits.stream().filter(hit -> hit.playerId() != null).forEach(hit -> byPlayer
                    .computeIfAbsent(hit.playerId(), ignored -> new ArrayList<>()).add(hit));
            return byPlayer;
        }
    }

    private static int total(Collection<Hit> hits) {
        return hits.stream().mapToInt(Hit::damage).sum();
    }

    private static int total(Collection<Hit> hits, Predicate<Hit> kind) {
        return hits.stream().filter(kind).mapToInt(Hit::damage).sum();
    }

    private static boolean toPlayer(Hit hit) {
        return hit.playerId() != null;
    }

    private StepDamage stepDamage(GameData gameData, List<DamageDealtEvent> dealt) {
        Map<UUID, Permanent> sources = new HashMap<>();
        List<Hit> hits = new ArrayList<>(dealt.size());
        for (DamageDealtEvent event : dealt) {
            if (event instanceof DamageDealtEvent.ToPlayer toPlayer) {
                Permanent source = toPlayer.opponentDealer();
                hits.add(new Hit(sources.computeIfAbsent(source.getId(), ignored -> source),
                        toPlayer.sourceControllerId(), toPlayer.damage(), toPlayer.playerId(), null, null, 0,
                        false, false, false));
            } else if (event instanceof DamageDealtEvent.ToPermanent toPermanent) {
                Permanent source = toPermanent.reflectionSource();
                Permanent target = toPermanent.target();
                hits.add(new Hit(sources.computeIfAbsent(source.getId(), ignored -> source),
                        toPermanent.sourceControllerId(), toPermanent.damage(), null, target,
                        toPermanent.targetControllerId(), toPermanent.excessDamage(),
                        gameQueryService.isCreature(gameData, target),
                        gameQueryService.isPlaneswalker(gameData, target),
                        target.getCard().hasType(CardType.BATTLE)));
            }
        }
        return new StepDamage(hits);
    }

    /**
     * {@code abilities}, for a collector of the combat condition watched as {@code watched} that reads no filter,
     * limit or multiplicity: none of its abilities is written with one, and this throws on one.
     */
    private static List<TriggeredAbility> plainCombatAbilities(List<TriggeredAbility> abilities, Trigger watched) {
        for (TriggeredAbility ability : abilities) {
            if (Read.filter(ability, watched) != null
                    || ability.options().limit() != TriggerLimit.NONE
                    || ability.options().multiplicity() != TriggerMultiplicity.EACH) {
                throw new IllegalStateException("The collector of " + watched + " reads no filter, limit or "
                        + "multiplicity: " + ability);
            }
        }
        return abilities;
    }

    /**
     * {@code abilities}, for a collector of the damage condition watched as {@code watched} that reads no filter,
     * limit or multiplicity: none of its abilities is written with one, and this throws on one.
     */
    private static List<TriggeredAbility> plainDamageAbilities(List<TriggeredAbility> abilities, Trigger watched) {
        for (TriggeredAbility ability : abilities) {
            if (Read.filter(ability, watched) != null
                    || ability.options().limit() != TriggerLimit.NONE
                    || ability.options().multiplicity() != TriggerMultiplicity.EACH) {
                throw new IllegalStateException("The collector of " + watched + " reads no filter, limit or "
                        + "multiplicity: " + ability);
            }
        }
        return abilities;
    }

    /**
     * {@code abilities} read for the combat condition watched as {@code watched}, one list for each ability
     * (CR 603.3), for a collector that reads no filter, limit or multiplicity: none of its abilities is written with
     * one, and this throws on one.
     */
    private static List<List<Read>> plainAbilities(List<TriggeredAbility> abilities,
                                                                                Trigger watched) {
        List<List<Read>> byAbility = Read.readByAbility(abilities, watched);
        for (List<Read> ability : byAbility) {
            Read read = ability.getFirst();
            Read.requireNoLimitOrMultiplicity(read, watched);
            if (read.filter() != null) {
                throw new IllegalStateException("The collector of " + watched + " judges no filter: "
                        + read.ability());
            }
        }
        return byAbility;
    }

    /**
     * The abilities that {@code watch} reads of {@code card} in a graveyard, its own and its perpetual ones, one list
     * for each ability (CR 603.3), as their collector reads them. No graveyard combat ability is written with a limit
     * or "each blocker", and this throws on one.
     */
    private List<TriggeredAbility> graveyardCombatAbilities(GameData gameData, Card card, Trigger watch) {
        List<TriggeredAbility> abilities = WatchedAbilities.withWatchedTrigger(
                triggerIndex.graveyardAbilities(gameData, card), watch,
                Zone.GRAVEYARD);
        for (TriggeredAbility ability : abilities) {
            if (ability.options().limit() != TriggerLimit.NONE
                    || ability.options().multiplicity() == TriggerMultiplicity.EACH_BLOCKER) {
                throw new IllegalStateException("The graveyard combat damage collector reads no " + ability.options()
                        + ": " + ability);
            }
        }
        return abilities;
    }

    /** "Whenever a source deals damage" (Justice), once for each source with all the damage it dealt in the step. */
    private void processSourceDealsDamageReflectionTriggers(GameData gameData, StepDamage damage) {
        damage.bySource().forEach((source, hits) -> {
            Map<UUID, Integer> damageToPlayers = new LinkedHashMap<>();
            Map<UUID, Integer> damageToPermanents = new LinkedHashMap<>();
            Map<UUID, Permanent> damagedPermanents = new HashMap<>();
            for (Hit hit : hits) {
                if (toPlayer(hit)) {
                    damageToPlayers.merge(hit.playerId(), hit.damage(), Integer::sum);
                } else {
                    damageToPermanents.merge(hit.target().getId(), hit.damage(), Integer::sum);
                    damagedPermanents.put(hit.target().getId(), hit.target());
                }
            }
            damageTriggers.queueSourceDealsDamageReflections(gameData, source.getCard(),
                    hits.getFirst().sourceControllerId(), source.getId(), total(hits), damageToPlayers, null, null,
                    damageToPermanents, true, damagedPermanents, false);
        });
    }

    /**
     * The dealers' own "whenever this deals combat damage [to a player or planeswalker / to a player or battle]", once
     * for each source with the damage it dealt to recipients of those kinds.
     */
    private void processSelfDealsCombatDamageTriggers(GameData gameData, StepDamage damage) {
        Map<Permanent, List<Hit>> bySource = damage.bySource();
        bySource.forEach((source, hits) -> damageTriggers.queueSourceDealsCombatDamageTriggers(gameData,
                source.getCard(), hits.getFirst().sourceControllerId(), source.getId(), total(hits),
                total(hits, CombatDamageTriggers::toPlayer),
                hits.stream().map(Hit::playerId).filter(Objects::nonNull).findFirst().orElse(null)));
        bySource.forEach((source, hits) -> damageTriggers.queueSourceDealsCombatDamageToPlayerOrPlaneswalkerTriggers(
                gameData, source.getCard(), hits.getFirst().sourceControllerId(), source.getId(),
                total(hits, hit -> toPlayer(hit) || hit.toPlaneswalker()),
                total(hits, CombatDamageTriggers::toPlayer)));
        bySource.forEach((source, hits) -> damageTriggers.queueSourceDealsCombatDamageToPlayerOrBattleTriggers(
                gameData, source.getCard(), hits.getFirst().sourceControllerId(), source.getId(),
                total(hits, hit -> toPlayer(hit) || hit.toBattle()),
                total(hits, CombatDamageTriggers::toPlayer)));
    }

    private void processCombatDamageToPlayerTriggers(GameData gameData, Map<Permanent, Integer> combatDamageDealtToPlayer,
                                                     UUID attackerId, UUID defenderId,
                                                     Set<String> firedOncePerStepAbilities) {
        // Sources of batched ally triggers ("whenever one or more ... deal combat damage to a
        // player") that already fired in this damage step against this player, so they fire once
        // for the whole batch instead of once per dealer.
        Set<String> firedBatchedAllyAbilities = new HashSet<>();
        firedOncePerStepAbilities.stream().filter(key -> key.startsWith(ONCE_FOR_ALL_PLAYERS_KEY))
                .forEach(firedBatchedAllyAbilities::add);
        // The planes' "one or more creatures you control deal combat damage to a player" abilities that already
        // triggered in this damage step against this player, each by its place among the plane's abilities.
        Set<String> firedBatchedPlanarAbilities = new HashSet<>();
        damageTriggers.checkControllerDealtCombatDamageTriggers(gameData, defenderId,
                combatDamageDealtToPlayer.values().stream().mapToInt(Integer::intValue).sum());
        damageTriggers.checkGoadedCreatureCombatDamageToOpponentTriggers(
                gameData,
                defenderId,
                combatDamageDealtToPlayer.entrySet().stream()
                        .filter(entry -> entry.getValue() > 0)
                        .map(Map.Entry::getKey)
                        .toList());
        damageTriggers.checkAllyCreaturesDealDamageToOpponentTriggers(
                gameData, attackerId, defenderId,
                combatDamageDealtToPlayer.entrySet().stream()
                        .filter(entry -> entry.getValue() > 0)
                        .map(Map.Entry::getKey)
                        .toList());
        damageTriggers.checkAllyCreaturesDealDamageToPlayerTriggers(
                gameData, attackerId, defenderId,
                combatDamageDealtToPlayer.entrySet().stream()
                        .filter(entry -> entry.getValue() > 0)
                        .map(Map.Entry::getKey)
                        .toList());
        // Graveyard cards whose "whenever one or more creatures you control deal combat damage"
        // trigger has already fired for this damage event — such a trigger fires only once no
        // matter how many creatures connected.
        for (var entry : combatDamageDealtToPlayer.entrySet()) {
            Permanent creature = entry.getKey();
            int damageDealt = entry.getValue();
            if (damageDealt <= 0) continue;

            gameData.recordCombatDamageByCreatureNameToPlayer(creature.getCard().getName(), defenderId);
            gameData.combatDamageToPlayersThisCombat
                    .computeIfAbsent(creature.getId(), k -> ConcurrentHashMap.newKeySet())
                    .add(defenderId);
            gameData.playersDealtCombatDamageSinceTheirLastTurn.add(defenderId);
            gameData.recordDamageRecipientBySource(creature.getId(), defenderId);

            // CR 603.4 — only an ability's intervening "if" (and its event condition, CR 603.2) gates whether it
            // triggers; an "if" of an effect is judged as it resolves. The creature that dealt the damage is the
            // event's permanent ("if it's not a token", Semblance Scanner).
            ConditionContext damageContext = ConditionContext.forPermanent(creature, attackerId).withTargetId(defenderId)
                    .withTriggeringPermanentId(creature.getId()).withEventValue(damageDealt);
            // Each ability of the creature, whoever gave it to it, is one object on the stack (CR 603.3); two
            // abilities are two objects (CR 603.3b). They are the ones it had as the damage was dealt, as the layers
            // left them: none of its card's while face down or after it lost them, and none a lost "all abilities"
            // took from it (an encoded cipher spell's trigger among them).
            Trigger combatDamageToPlayer = Triggers.dealsCombatDamageToPlayer();
            Trigger damageToPlayer = Triggers.dealsDamageToPlayer();
            Trigger damageToOpponent = Triggers.dealsDamageToOpponent();
            List<TriggeredAbility> triggered = new ArrayList<>(plainCombatAbilities(
                    eventAbilitySupport.abilities(gameData, creature, combatDamageToPlayer), combatDamageToPlayer));
            triggered.addAll(plainDamageAbilities(eventAbilitySupport.abilities(gameData, creature, damageToPlayer),
                    damageToPlayer));
            if (!attackerId.equals(defenderId)) {
                triggered.addAll(plainDamageAbilities(eventAbilitySupport.abilities(gameData, creature,
                        damageToOpponent), damageToOpponent));
            }
            // An animated noncreature Equipment that is not attached is not an equipped creature, so its card's
            // "equipped creature deals combat damage" abilities do not apply. Equipment creatures (reconfigure) keep
            // theirs: they read "this creature or equipped creature".
            if (creature.getAttachedTo() == null
                    && GameQueryService.permanentHasSubtype(creature, CardSubtype.EQUIPMENT)
                    && !creature.getCard().hasType(CardType.CREATURE)) {
                // Its own abilities as its text changes leave them (CR 612.1): the same instance when unchanged.
                List<TriggeredAbility> own = creature.getCard().getTriggeredAbilities();
                triggered.removeIf(ability -> own.stream().anyMatch(printed -> {
                    TriggeredAbility read = TextChangeTransformer.readTriggeredAbility(gameData, creature, printed);
                    return read == ability || read != printed && read.equals(ability);
                }));
            }
            TriggerCause combatDamageCause = new DamageTriggers.SourceDealsCombatDamage(
                    creature.getCard(), attackerId, creature.getId(), damageDealt, damageDealt).cause();
            for (TriggeredAbility ability : triggered) {
                // CR 603.2: the event condition is judged as the ability triggers; the creature that dealt the
                // damage is the event's permanent ("if it's not a token", Semblance Scanner).
                if (!conditionEvaluationService.eventConditionMet(gameData, ability, damageContext)) {
                    continue;
                }
                // "That player" and "that many" are the player dealt damage and the damage dealt, which the entry
                // records whatever the effects are: the player as its triggering player, attacked target and
                // non-targeting target, the damage as its event value, the creature as the damage's source.
                boolean put = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability,
                        creature.getCard(), creature, attackerId,
                        FaceDownVisibility.ref(gameData, creature).renderPublic() + "'s triggered ability",
                        damageContext, record -> {
                            record.setTargetId(defenderId);
                            record.setNonTargeting(true);
                            record.setSourcePermanentSnapshot(new Permanent(creature));
                            record.setAlternateCost(creature.isAlternateCost());
                            record.setEventValue(damageDealt);
                            record.setTriggeringPlayerId(defenderId);
                            record.setAttackedTargetId(defenderId);
                            record.setEventDamageSource(creature, attackerId);
                        }).withCause(combatDamageCause));
                if (put) {
                    gameLogService.append(gameData, GameLog.cardThen(creature.getCard(),
                            "'s combat damage trigger goes on the stack."));
                }
            }

            // The delayed "whenever that creature deals combat damage to a player this turn" abilities about it
            // (CR 603.7c): the creature is "that creature" and "it", the player "that player".
            for (Watcher delayed : eventAbilitySupport.delayedWatching(gameData, creature.getId())) {
                for (TriggeredAbility ability : plainCombatAbilities(
                        eventAbilitySupport.abilities(gameData, delayed, combatDamageToPlayer),
                        combatDamageToPlayer)) {
                    eventAbilitySupport.put(gameData, ability, delayed, delayed.conditionContext()
                            .withTargetId(defenderId).withTriggeringPermanentId(creature.getId())
                            .withEventValue(damageDealt), record -> {
                                record.setTargetId(defenderId);
                                record.setNonTargeting(true);
                                record.setEventValue(damageDealt);
                                record.setTriggeringPlayerId(defenderId);
                                record.setAttackedTargetId(defenderId);
                                record.setTriggeringPermanentId(creature.getId());
                                record.setTriggeringPermanentControllerId(attackerId);
                                record.setEventDamageSource(creature, attackerId);
                            });
                }
            }

            checkAttachedCombatDamageToPlayerTriggers(gameData, creature, attackerId, defenderId, damageDealt);
            checkPlayerAttachedCurseCombatDamageTriggers(gameData, creature, attackerId, defenderId, damageDealt);
            checkAllyCreatureCombatDamageToPlayerTriggers(gameData, creature, attackerId, defenderId, damageDealt,
                    combatDamageDealtToPlayer, firedBatchedAllyAbilities, false, false);
            for (UUID otherPlayerId : gameData.orderedPlayerIds) {
                if (otherPlayerId.equals(attackerId)) continue;
                checkAllyCreatureCombatDamageToPlayerTriggers(gameData, creature, otherPlayerId, defenderId,
                        damageDealt, combatDamageDealtToPlayer, firedBatchedAllyAbilities, false, true);
            }
            checkSameNameCreatureCombatDamageToPlayerTriggers(
                    gameData, creature, attackerId, defenderId, damageDealt);
            damageTriggers.checkPlanarAllyCreatureCombatDamageToPlayerTriggers(
                    gameData, creature, attackerId, defenderId, damageDealt, firedBatchedPlanarAbilities);
            damageTriggers.checkAnyCreatureCombatDamageToOpponentTriggers(
                    gameData, creature, attackerId, defenderId, damageDealt, firedOncePerStepAbilities);
            damageTriggers.checkAnyCreatureCombatDamageToOwnerTriggers(
                    gameData, creature, attackerId, defenderId, damageDealt);
        }
        firedBatchedAllyAbilities.stream().filter(key -> key.startsWith(ONCE_FOR_ALL_PLAYERS_KEY))
                .forEach(firedOncePerStepAbilities::add);
    }

    /**
     * Checks global triggers that watch for a creature with the same name as the watcher dealing
     * combat damage to a player. The watcher need not be controlled by the creature's controller;
     * this models text such as Pirated Copy's "this creature or another creature with the same name".
     */
    private void checkSameNameCreatureCombatDamageToPlayerTriggers(GameData gameData, Permanent creature,
                                                                    UUID attackerId,
                                                                    UUID defenderId,
                                                                    int damageDealt) {
        Trigger sameName = Triggers.creatureWithSameNameDealsCombatDamageToPlayer();
        TriggerCause combatDamageCause = new DamageTriggers.SourceDealsCombatDamage(
                creature.getCard(), attackerId, creature.getId(), damageDealt, damageDealt).cause();
        gameData.forEachPermanent((watcherControllerId, watcher) -> {
            FilterContext triggerContext = FilterContext.of(gameData)
                    .withSourceCardId(watcher.getCard().getId())
                    .withSourceControllerId(watcherControllerId)
                    .withSourcePermanentId(watcher.getId());
            // The watched trigger's own filter, "a creature with the same name as this", which its watch key keeps.
            if (!predicateEvaluationService.matchesPermanentPredicate(creature, SAME_NAME_AS_SOURCE, triggerContext)) {
                return;
            }
            ConditionContext context = ConditionContext.forPermanent(watcher, watcherControllerId)
                    .withTargetId(defenderId).withTriggeringPermanentId(creature.getId()).withEventValue(damageDealt);
            // Each ability is one object of all its effects (CR 603.3); "that player" is the player dealt damage, the
            // entry's non-targeting target, and "that much" the damage, its event value.
            for (TriggeredAbility ability : eventAbilitySupport.abilities(gameData, watcher,
                    Triggers.creatureWithSameNameDealsCombatDamageToPlayer())) {
                if (ability.options().limit() != TriggerLimit.NONE
                        || ability.options().multiplicity() != TriggerMultiplicity.EACH) {
                    throw new IllegalStateException("The collector of " + sameName + " reads no "
                            + ability.options() + ": " + ability);
                }
                if (!conditionEvaluationService.eventConditionMet(gameData, ability, context)) {
                    continue;
                }
                boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability,
                        watcher.getCard(), watcher, watcherControllerId,
                        FaceDownVisibility.ref(gameData, watcher).renderPublic() + "'s triggered ability", context,
                        entry -> {
                            entry.setTargetId(defenderId);
                            entry.setEventValue(damageDealt);
                            entry.setNonTargeting(true);
                        }).withCause(combatDamageCause));
                if (triggered) {
                    gameLogService.append(gameData, GameLog.cardThen(watcher.getCard(),
                            "'s same-name combat damage trigger goes on the stack."));
                }
            }
        });
    }

    /**
     * "Whenever enchanted / equipped creature deals combat damage to a player" of the Auras and Equipment attached to
     * {@code creature} as the damage was dealt: each ability, printed or granted to the attached permanent, is judged
     * once and is one object on the stack (CR 603.3); two abilities of one Equipment are two objects (CR 603.3b).
     */
    private void checkAttachedCombatDamageToPlayerTriggers(GameData gameData, Permanent creature, UUID attackerId,
                                                           UUID defenderId, int damageDealt) {
        gameData.forEachPermanent((ownerId, perm) -> {
            if (!perm.isAttached() || !perm.getAttachedTo().equals(creature.getId())
                    || !perm.getCard().triggersForAttachedObject()) {
                return;
            }
            // Each ability's event condition ("deals combat damage to an opponent", Sleeper's Robe; CR 603.2) and
            // intervening "if" (CR 603.4; "if it's not a token", Semblance Scanner), read from the attached permanent
            // and its controller against the player dealt damage and the creature that dealt it as the ability
            // triggers; the intervening "if" stays wrapped for the check as it resolves.
            ConditionContext attachedContext = ConditionContext.forPermanent(perm, ownerId).withTargetId(defenderId)
                    .withTriggeringPermanentId(creature.getId()).withEventValue(damageDealt);
            Trigger combatDamageToPlayer = Triggers.dealsCombatDamageToPlayer();
            Trigger damageToPlayer = Triggers.dealsDamageToPlayer();
            Trigger damageToOpponent = Triggers.dealsDamageToOpponent();
            // An ability that says "this creature or equipped creature deals combat damage to a player" (Komainu
            // Battle Armor) triggers for the equipped creature through that condition, which its own collector reads;
            // read here too it would trigger twice for one event (CR 603.2c). The attached permanent's abilities are
            // the ones it had as the damage was dealt, as the layers left them.
            Trigger equippedDealsCombatDamage =
                    Triggers.equippedCreatureDealsCombatDamageToPlayer();
            List<TriggeredAbility> abilities = new ArrayList<>(plainCombatAbilities(
                    eventAbilitySupport.abilities(gameData, perm, combatDamageToPlayer).stream()
                            .filter(ability -> !ability.hasWatchedTrigger(equippedDealsCombatDamage)).toList(),
                    combatDamageToPlayer));
            abilities.addAll(plainDamageAbilities(eventAbilitySupport.abilities(gameData, perm, damageToPlayer),
                    damageToPlayer));
            if (!ownerId.equals(defenderId)) {
                abilities.addAll(plainDamageAbilities(eventAbilitySupport.abilities(gameData, perm, damageToOpponent),
                        damageToOpponent));
            }
            TriggerCause combatDamageCause = new DamageTriggers.SourceDealsCombatDamage(
                    creature.getCard(), attackerId, creature.getId(), damageDealt, damageDealt).cause();
            for (TriggeredAbility ability : abilities) {
                if (!conditionEvaluationService.eventConditionMet(gameData, ability, attachedContext)) {
                    continue;
                }
                // The ability is the Aura's or Equipment's own (it deals damage itself, Sword of War and Peace);
                // "that player" is the player dealt damage, and "it", "that creature" and "its controller" the
                // creature that dealt it, its triggering permanent, whatever the effects are.
                boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability,
                        perm.getCard(), perm, ownerId,
                        FaceDownVisibility.ref(gameData, perm).renderPublic() + "'s triggered ability",
                        attachedContext, entry -> {
                            entry.setTargetId(defenderId);
                            entry.setSourcePermanentSnapshot(new Permanent(perm));
                            entry.setTriggeringPlayerId(defenderId);
                            entry.setTriggeringPermanentId(creature.getId());
                            entry.setTriggeringPermanentControllerId(attackerId);
                            entry.setTriggeringPermanent(creature);
                            entry.setAttachedPermanentSnapshot(new Permanent(creature));
                            entry.setEventDamageSource(creature, attackerId);
                            entry.setEventValue(damageDealt);
                            entry.setNonTargeting(true);
                        }).withCause(combatDamageCause));
                if (triggered) {
                    gameLogService.append(gameData, GameLog.cardThen(perm.getCard(),
                            "'s combat damage trigger goes on the stack."));
                }
            }
        });
    }

    /**
     * Checks for curse enchantments attached to the defending player that trigger on combat damage.
     * E.g. Curse of Stalked Prey: "Whenever a creature deals combat damage to enchanted player,
     * put a +1/+1 counter on that creature."
     */
    private void checkPlayerAttachedCurseCombatDamageTriggers(GameData gameData, Permanent creature, UUID attackerId,
                                                              UUID defenderId, int damageDealt) {
        Trigger combatDamageToPlayer = Triggers.dealsCombatDamageToPlayer();
        TriggerCause combatDamageCause = new DamageTriggers.SourceDealsCombatDamage(
                creature.getCard(), attackerId, creature.getId(), damageDealt, damageDealt).cause();
        gameData.forEachPermanent((ownerId, perm) -> {
            if (!perm.isAttached() || !defenderId.equals(perm.getAttachedTo())) {
                return;
            }
            ConditionContext context = ConditionContext.forPermanent(perm, ownerId).withTargetId(defenderId)
                    .withTriggeringPermanentId(creature.getId()).withEventValue(damageDealt);
            // Each ability is one object of all its effects (CR 603.3). "That creature" is the creature that dealt
            // the damage (the entry's triggering permanent) and "that player" the enchanted player it was dealt to.
            for (TriggeredAbility ability : plainCombatAbilities(
                    eventAbilitySupport.abilities(gameData, perm, combatDamageToPlayer), combatDamageToPlayer)) {
                if (!conditionEvaluationService.eventConditionMet(gameData, ability, context)) {
                    continue;
                }
                boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability,
                        perm.getCard(), perm, ownerId,
                        FaceDownVisibility.ref(gameData, perm).renderPublic() + "'s triggered ability", context,
                        entry -> {
                            entry.setTargetId(defenderId);
                            entry.setTriggeringPlayerId(defenderId);
                            entry.setTriggeringPermanent(creature);
                            entry.setTriggeringPermanentId(creature.getId());
                            entry.setTriggeringPermanentControllerId(attackerId);
                            entry.setEventValue(damageDealt);
                            entry.setNonTargeting(true);
                        }).withCause(combatDamageCause));
                if (triggered) {
                    gameLogService.append(gameData, GameLog.cardThen(perm.getCard(),
                            "'s combat damage trigger goes on the stack."));
                }
            }
        });
    }

    /**
     * "Whenever this creature deals combat damage to a player for the first time each turn" counts the
     * damage event itself, so damage dealt while the creature has lost its abilities still uses up the
     * first time even though no trigger fires (Raphael, Tag Team Tough).
     */
    private void markFirstTimeEachTurnSelfCombatDamageSpent(GameData gameData, Permanent perm) {
        for (List<Read> ability : Read.readByAbility(
                WatchedAbilities.printed(perm.getCard(), Triggers.creatureYouControlDealsCombatDamageToPlayer(), Zone.BATTLEFIELD),
                Triggers.creatureYouControlDealsCombatDamageToPlayer())) {
            Read read = ability.getFirst();
            if (read.limit() == TriggerLimit.ONCE_EACH_TURN
                    && read.filter() instanceof PermanentIsSourceCardPredicate) {
                read.markLimit(gameData, perm.getId());
            }
        }
    }

    /**
     * Checks for permanents the attacker controls that trigger when an ally creature deals
     * combat damage to a player. E.g. Rakish Heir: "Whenever a Vampire you control deals
     * combat damage to a player, put a +1/+1 counter on it."
     *
     * <p>When {@code ownerRelativePass} is set, {@code attackerId} is a player other than the
     * dealer's controller and only abilities keyed to a commander that player owns ("your
     * commander", e.g. Jocasta, Automaton Avenger) are considered, since those still trigger while
     * another player controls the commander. The dealer predicate decides whether the dealer
     * qualifies for that player.
     */
    private void checkAllyCreatureCombatDamageToPlayerTriggers(GameData gameData, Permanent creature, UUID attackerId,
                                                               UUID defenderId, int damageDealt,
                                                               Map<Permanent, Integer> combatDamageDealtToPlayer,
                                                               Set<String> firedBatchedAllyAbilities,
                                                               boolean battleDamage, boolean ownerRelativePass) {
        List<Permanent> attackerBattlefield = gameData.playerBattlefields.get(attackerId);
        List<Watcher> watchers = new ArrayList<>();
        if (attackerBattlefield != null) {
            attackerBattlefield.forEach(permanent -> watchers.add(Watcher.of(permanent, attackerId)));
        }
        // The player's emblems watch too, from the command zone (CR 114.4), and the delayed abilities they control
        // (Mistway Spy's "until end of turn, whenever a creature you control deals combat damage to a player").
        for (Emblem emblem : List.copyOf(gameData.emblems)) {
            if (emblem.controllerId().equals(attackerId)) {
                watchers.add(Watcher.of(emblem));
            }
        }
        for (Watcher delayed : eventAbilitySupport.delayedWatchers(gameData)) {
            if (delayed.controllerId().equals(attackerId)) {
                watchers.add(delayed);
            }
        }
        for (Watcher watcher : watchers) {
            Permanent perm = watcher.permanent();
            if (perm == null) {
                if (!battleDamage) {
                    collectAllyCombatDamageAbilities(gameData, watcher, creature, attackerId, defenderId, damageDealt,
                            combatDamageDealtToPlayer, firedBatchedAllyAbilities, ownerRelativePass,
                            Triggers.creatureYouControlDealsCombatDamageToPlayer());
                }
                if (!battleDamage) {
                    collectAllyCombatDamageAbilities(gameData, watcher, creature, attackerId, defenderId, damageDealt,
                            combatDamageDealtToPlayer, firedBatchedAllyAbilities, ownerRelativePass,
                            Triggers.creatureYouControlDealsCombatDamageToPlayerOrPlaneswalker());
                }
                collectAllyCombatDamageAbilities(gameData, watcher, creature, attackerId, defenderId, damageDealt,
                        combatDamageDealtToPlayer, firedBatchedAllyAbilities, ownerRelativePass,
                        Triggers.creatureYouControlDealsCombatDamageToPlayerOrBattle());
                continue;
            }
            if (perm.isFaceDown() || gameQueryService.computeStaticBonus(gameData, perm).losesAllAbilities()
                    || gameData.losesAllAbilitiesByEffect(perm)) {
                if (!perm.isFaceDown() && !battleDamage && !ownerRelativePass && perm.getId().equals(creature.getId())) {
                    markFirstTimeEachTurnSelfCombatDamageSpent(gameData, perm);
                }
                continue;
            }
            // Each ability, of either watch, is one object of all its effects (CR 603.3); its limit, filter,
            // "one or more" and conditions are judged and marked once, for the ability.
            if (!battleDamage) {
                collectAllyCombatDamageAbilities(gameData, watcher, creature, attackerId, defenderId, damageDealt,
                        combatDamageDealtToPlayer, firedBatchedAllyAbilities, ownerRelativePass,
                        Triggers.creatureYouControlDealsCombatDamageToPlayer());
            }
            if (!battleDamage) {
                collectAllyCombatDamageAbilities(gameData, watcher, creature, attackerId, defenderId, damageDealt,
                        combatDamageDealtToPlayer, firedBatchedAllyAbilities, ownerRelativePass,
                        Triggers.creatureYouControlDealsCombatDamageToPlayerOrPlaneswalker());
            }
            collectAllyCombatDamageAbilities(gameData, watcher, creature, attackerId, defenderId, damageDealt,
                    combatDamageDealtToPlayer, firedBatchedAllyAbilities, ownerRelativePass,
                    Triggers.creatureYouControlDealsCombatDamageToPlayerOrBattle());
        }

        // Graveyard-based variant (GRAVEYARD_ON_ALLY_CREATURE_COMBAT_DAMAGE_TO_PLAYER): the trigger
        // fires from the attacker's graveyard. E.g. Auntie's Snitch — "Whenever a Goblin or Rogue you
        // control deals combat damage to a player, if this card is in your graveyard, you may return
        // this card to your hand." The stack entry's source is the graveyard card itself.
        if (battleDamage) return;
        if (!ownerRelativePass) {
            checkGraveyardAllyCreatureCombatDamageTriggers(gameData, creature, attackerId,
                    Triggers.creatureYouControlDealsCombatDamageToPlayerOrPlaneswalker(),
                    firedBatchedAllyAbilities, false);
        }
        checkGraveyardAllyCreatureCombatDamageTriggers(gameData, creature, attackerId,
                Triggers.creatureYouControlDealsCombatDamageToPlayer(), firedBatchedAllyAbilities,
                ownerRelativePass);
    }

    /**
     * Puts {@code perm}'s abilities of {@code watch}, "whenever a creature you control deals combat damage to a player
     * [or battle]", that {@code creature}'s damage triggers on the stack: its printed abilities and the ones it was
     * granted, each judged once from the ability (its limit, the trigger's filter on the creature, "one or more", its
     * event condition and intervening "if"; CR 603.2, 603.2h, 603.4) and each one object of all its effects
     * (CR 603.3). "One or more creatures deal combat damage" is one event for the combat damage step, marked for the
     * ability by its place among the permanent's abilities of the watch, so two such abilities of one permanent
     * trigger once each (CR 603.3b). A limit is marked whichever way the ability reaches the stack. A mode chosen as
     * the ability triggers is the ability's one effect (CR 603.3c); a permanent, declared player or graveyard target
     * is one choice with every effect (CR 603.3d).
     */
    private void collectAllyCombatDamageAbilities(GameData gameData, Watcher watcher, Permanent creature,
                                                  UUID attackerId, UUID defenderId, int damageDealt,
                                                  Map<Permanent, Integer> combatDamageDealtToPlayer,
                                                  Set<String> firedBatchedAllyAbilities, boolean ownerRelativePass,
                                                  Trigger watch) {
        Permanent perm = watcher.permanent();
        // A delayed ability that names a player ("whenever a creature you control deals combat damage to that player
        // this turn", Great Train Heist) is about damage to that player alone.
        if (watcher.delayed() != null && watcher.delayed().watchedPlayerId() != null
                && !watcher.delayed().watchedPlayerId().equals(defenderId)) {
            return;
        }
        List<TriggeredAbility> abilities = eventAbilitySupport.abilities(gameData, watcher, watch);
        FilterContext triggerContext = FilterContext.of(gameData)
                .withSourceControllerId(attackerId)
                .withSourcePermanentId(perm == null ? null : perm.getId());
        for (int abilityIndex = 0; abilityIndex < abilities.size(); abilityIndex++) {
            TriggeredAbility ability = abilities.get(abilityIndex);
            TriggerOptions options = ability.options();
            // "Triggers only once each turn" (Ms. Marvel, Elastic Ally) is marked as the ability goes on the
            // stack, "do this only once each turn" (Calix, Guided by Fate) as the action is taken (CR 603.2h); the
            // stack door judges and marks both.
            if (options.limit() != TriggerLimit.NONE && options.limit() != TriggerLimit.ONCE_EACH_TURN
                    && options.limit() != TriggerLimit.DO_ONLY_ONCE_EACH_TURN) {
                throw new IllegalStateException("The \"a creature you control deals combat damage to a player\" "
                        + "collector reads no " + options.limit() + ": " + ability);
            }
            if (options.multiplicity() == TriggerMultiplicity.EACH_BLOCKER) {
                throw new IllegalStateException("A combat damage ability has no \"each blocker\": " + ability);
            }
            boolean oneOrMore = options.multiplicity() == TriggerMultiplicity.ONE_OR_MORE
                    || options.multiplicity() == TriggerMultiplicity.ONE_OR_MORE_PLAYERS;
            PermanentPredicate filter = Read.filter(ability, watch);
            if (ownerRelativePass && !(filter instanceof PermanentIsCommanderPredicate commander
                    && commander.ownedBySourceController())) {
                continue;
            }
            if (filter != null && !predicateEvaluationService.matchesPermanentPredicate(
                    creature, filter, triggerContext.withGainLink(ability.gainLink()))) {
                continue;
            }
            // "One or more ... deal combat damage" is a single event for the whole batch,
            // so a batched ability only goes on the stack for the first matching dealer.
            String batchKey = (options.multiplicity() == TriggerMultiplicity.ONE_OR_MORE_PLAYERS
                    ? ONCE_FOR_ALL_PLAYERS_KEY : "") + watcher.id() + ":" + watch + ":" + abilityIndex;
            if (oneOrMore && !firedBatchedAllyAbilities.add(batchKey)) {
                continue;
            }
            // The ability's event condition (a Class level, a chosen mode, "to an opponent"; CR 603.2) as it
            // triggers, against the player dealt the damage, who a redirection may have made its controller.
            ConditionContext context = watcher.conditionContext();
            if (!conditionEvaluationService.eventConditionMet(gameData, ability, context.withTargetId(defenderId))) {
                continue;
            }
            // "One or more creatures deal combat damage": the creatures of the batch that match the trigger,
            // which "them" and "each of them" read from the stack entry as the ability resolves.
            List<Map.Entry<Permanent, Integer>> dealers = oneOrMore
                    ? combatDamageDealtToPlayer.entrySet().stream()
                    .filter(dealer -> dealer.getValue() > 0
                            && (filter == null || predicateEvaluationService.matchesPermanentPredicate(
                            dealer.getKey(), filter, triggerContext)))
                    .toList()
                    : List.of();
            List<UUID> dealerIds = dealers.stream().map(dealer -> dealer.getKey().getId()).toList();
            int triggerDamage = oneOrMore ? dealers.stream().mapToInt(Map.Entry::getValue).sum() : damageDealt;
            // "That player" is the player dealt damage, its triggering player and non-targeting target (Oona's
            // Blackguard: "...that player discards a card"); "that many" the damage, its event value ("put that many
            // +1/+1 counters on it", Necropolis Regent); "it" / "that creature" the creature that dealt the damage,
            // which "it deals that much damage" has deal the damage, whatever the effects are.
            TriggerRecord record = entry -> {
                entry.setTargetId(defenderId);
                entry.setTriggeringPlayerId(defenderId);
                entry.setEventValue(triggerDamage);
                entry.setTriggeringPermanentIds(dealerIds);
                if (!oneOrMore) {
                    entry.setTriggeringPermanentId(creature.getId());
                    entry.setTriggeringPermanentControllerId(attackerId);
                    entry.setTriggeringPermanent(creature);
                    entry.setEventDamageSource(creature, attackerId);
                }
                entry.setNonTargeting(true);
                if (perm != null) {
                    entry.setSourcePermanentSnapshot(new Permanent(perm));
                }
            };
            if (perm == null) {
                eventAbilitySupport.put(gameData, ability, watcher, context, record);
                continue;
            }
            boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability,
                    perm.getCard(), perm, attackerId,
                    FaceDownVisibility.ref(gameData, perm).renderPublic() + "'s triggered ability", context,
                    record).withCause(new DamageTriggers.SourceDealsCombatDamage(
                    creature.getCard(), attackerId, creature.getId(), damageDealt, damageDealt).cause()));
            if (triggered) {
                gameLogService.append(gameData, GameLog.cardThen(perm.getCard(),
                        "'s triggered ability goes on the stack."));
            }
        }
    }

    /**
     * Fires {@code GRAVEYARD_ON_COMBAT_DAMAGE_TO_YOU_OR_YOUR_PLANESWALKER} triggers from the
     * graveyards of every player who was dealt combat damage this step, either directly or on a
     * planeswalker they control. E.g. Vengeful Pharaoh — "Whenever combat damage is dealt to you or
     * a planeswalker you control, if this card is in your graveyard, destroy target attacking
     * creature, then put this card on top of your library."
     *
     * <p>The trigger targets, so it is routed through the {@code AttackTriggerTarget} pending-choice
     * pipeline rather than pushed straight onto the stack: the target is chosen as the ability is
     * put on the stack (CR 603.3d), and the ability is skipped entirely when no legal target exists.
     * The stack entry's source is the graveyard card itself (no source permanent).
     */
    private void checkGraveyardCombatDamageToYouOrPlaneswalkerTriggers(GameData gameData,
                                                                       StepDamage damage) {
        // One trigger per damaged recipient: each damaged player and each damaged planeswalker is a
        // separate "combat damage is dealt to" event, so simultaneous damage to a player and a
        // planeswalker they control triggers twice (Vengeful Pharaoh ruling, 2011-09-22).
        List<UUID> triggerRecipientIds = new ArrayList<>(damage.byPlayer().keySet());
        damage.byPermanent(Hit::toPlaneswalker).values()
                .forEach(hits -> triggerRecipientIds.add(hits.getFirst().targetControllerId()));

        for (UUID playerId : triggerRecipientIds) {
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null) continue;
            for (Card card : new ArrayList<>(graveyard)) {
                Trigger dealtCombatDamage = Triggers.youOrYourPlaneswalkerDealtCombatDamage();
                ConditionContext context = ConditionContext.forCard(card, playerId);
                // Each ability is one object of all its effects (CR 603.3), its target chosen as it goes on the stack
                // (CR 603.3d); the entry records the card's graveyard incarnation (CR 400.7).
                for (TriggeredAbility ability : plainCombatAbilities(WatchedAbilities.withWatchedTrigger(
                                triggerIndex.graveyardAbilities(gameData, card),
                                dealtCombatDamage, Zone.GRAVEYARD), dealtCombatDamage)) {
                    if (!conditionEvaluationService.eventConditionMet(gameData, ability, context)) {
                        continue;
                    }
                    long graveyardVersion = gameData.graveyardEntryVersion(card.getId());
                    boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(
                            ability, card, null, playerId, card.getName() + "'s triggered ability", context,
                            entry -> entry.setSourceGraveyardEntryVersion(graveyardVersion)));
                    if (triggered) {
                        gameLogService.append(gameData, GameLog.cardThen(card, "'s graveyard trigger triggers."));
                    }
                }
            }
        }
    }

    /**
     * Puts "whenever this creature deals combat damage to a creature" abilities on the stack, once for each creature
     * dealt damage. The damaged creature is the entry's fixed "that creature" (its target, non-targeting) and its
     * triggering permanent, and the excess damage dealt to it in this combat damage step (CR 120.10) is the entry's
     * event value, "that excess damage". Each ability's intervening "if" and event condition are judged against that
     * creature and that excess as the ability triggers (CR 603.4, CR 603.2).
     */
    private void processCombatDamageToCreatureTriggers(GameData gameData,
                                                        StepDamage damage) {
        Map<UUID, List<Hit>> byCreature = damage.byPermanent(Hit::toCreature);
        for (var dealt : damage.bySource().entrySet()) {
            Permanent source = dealt.getKey();
            UUID controllerId = dealt.getValue().getFirst().sourceControllerId();
            Trigger watched = Triggers.dealsCombatDamageToCreature();
            // The source's abilities as it had them as the damage was dealt.
            List<TriggeredAbility> abilities = eventAbilitySupport.abilities(gameData, source, watched);
            if (abilities.isEmpty()) continue;

            for (Hit hit : dealt.getValue()) {
                if (!hit.toCreature()) continue;
                UUID damagedCreatureId = hit.target().getId();
                int excessDamage = byCreature.get(damagedCreatureId).stream().mapToInt(Hit::excess).sum();
                ConditionContext context = ConditionContext.forPermanent(source, controllerId)
                        .withTargetId(damagedCreatureId).withEventValue(excessDamage);
                for (TriggeredAbility ability : plainCombatAbilities(abilities, watched)) {
                    if (!conditionEvaluationService.eventConditionMet(gameData, ability, context)) {
                        continue;
                    }
                    boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(
                            ability, source.getCard(), source, controllerId,
                            FaceDownVisibility.ref(gameData, source).renderPublic() + "'s triggered ability", context,
                            record -> {
                                record.setTargetId(damagedCreatureId);
                                record.setSourcePermanentSnapshot(new Permanent(source));
                                record.setTriggeringPermanentId(damagedCreatureId);
                                record.setTriggeringPermanentControllerId(hit.targetControllerId());
                                record.setNonTargeting(true);
                                record.setEventValue(excessDamage);
                            }));
                    if (triggered) {
                        gameLogService.append(gameData, GameLog.abilityTriggers(source.getCard()));
                    }
                }
            }
        }
    }

    private void processCombatDamageToBlockingCreatureTriggers(GameData gameData, StepDamage damage) {
        for (var dealt : damage.bySource().entrySet()) {
            Permanent source = dealt.getKey();
            if (!source.isAttacking()
                    || dealt.getValue().stream().noneMatch(hit -> hit.toCreature() && hit.target().isBlocking())) {
                continue;
            }
            UUID controllerId = dealt.getValue().getFirst().sourceControllerId();
            // Each ability, as the source had it as the damage was dealt, is one object of all its effects (CR 603.3),
            // its event condition and intervening "if" judged once as it triggers (CR 603.2, CR 603.4).
            ConditionContext context = ConditionContext.forPermanent(source, controllerId);
            for (TriggeredAbility ability : plainCombatAbilities(
                    eventAbilitySupport.abilities(gameData, source, Triggers.dealsCombatDamageToBlockingCreature()),
                    Triggers.dealsCombatDamageToBlockingCreature())) {
                if (!conditionEvaluationService.eventConditionMet(gameData, ability, context)) {
                    continue;
                }
                boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability,
                        source.getCard(), source, controllerId,
                        FaceDownVisibility.ref(gameData, source).renderPublic() + "'s triggered ability",
                        context, TriggeredAbilityRequest.TriggerRecord.NONE));
                if (triggered) {
                    gameLogService.append(gameData, GameLog.abilityTriggers(source.getCard()));
                }
            }
        }
    }

    /**
     * "Whenever a creature you control deals damage to a creature" of the permanents that watch it (Greatbow Doyen),
     * "whenever a creature deals damage to you or a permanent you control", then the dealers' own "whenever this deals
     * damage to a creature", for each source and permanent.
     */
    private void processDamageToPermanentTriggers(GameData gameData, StepDamage damage) {
        List<Hit> toPermanents = damage.hits().stream().filter(hit -> !toPlayer(hit)).toList();
        List<Hit> toCreatures = toPermanents.stream().filter(Hit::toCreature).toList();
        toCreatures.forEach(hit -> damageTriggers.checkWatchersDealtDamageToCreatureTriggers(gameData, hit.source(),
                hit.sourceControllerId(), hit.targetControllerId(), hit.target().getId(), hit.target(), hit.damage(),
                true));
        toPermanents.forEach(hit -> damageTriggers.checkCreatureDamageToYouOrYourPermanentTriggers(gameData,
                hit.targetControllerId(), hit.target(), hit.source(), hit.damage()));
        toCreatures.forEach(hit -> damageTriggers.checkSelfDealtDamageToCreatureTriggers(gameData, hit.source(),
                hit.sourceControllerId(), hit.targetControllerId(), hit.target().getId(), hit.target(), hit.damage(),
                true));
    }

    /**
     * "Whenever a creature you control deals combat damage to a player [or planeswalker]" from {@code attackerId}'s
     * graveyard ({@code watch}): each ability of each card there is judged once (the trigger's filter on the creature,
     * "one or more", marked for the ability by its place among the card's abilities of the watch, its event condition
     * and intervening "if") and is one object of all its effects (CR 603.3). The entry's source is the graveyard card
     * itself and keeps this graveyard incarnation (CR 400.7), so "if this card is in your graveyard" is false once the
     * card has left and returned to the graveyard. On the {@code ownerRelativePass}, {@code attackerId} is a player
     * other than the dealer's controller and only abilities keyed to a commander that player owns are read.
     */
    private void checkGraveyardAllyCreatureCombatDamageTriggers(GameData gameData, Permanent creature,
                                                                 UUID attackerId, Trigger watch,
                                                                 Set<String> firedBatchedAllyAbilities,
                                                                 boolean ownerRelativePass) {
        List<Card> graveyard = gameData.playerGraveyards.get(attackerId);
        if (graveyard == null) return;
        for (Card card : new ArrayList<>(graveyard)) {
            List<TriggeredAbility> abilities = graveyardCombatAbilities(gameData, card, watch);
            ConditionContext context = ConditionContext.forCard(card, attackerId)
                    .withTriggeringPermanentId(creature.getId());
            for (int abilityIndex = 0; abilityIndex < abilities.size(); abilityIndex++) {
                TriggeredAbility ability = abilities.get(abilityIndex);
                PermanentPredicate filter = Read.filter(ability, watch);
                if (ownerRelativePass && !(filter instanceof PermanentIsCommanderPredicate commander
                        && commander.ownedBySourceController())) {
                    continue;
                }
                if (filter != null && !predicateEvaluationService.matchesPermanentPredicate(gameData, creature,
                        filter)) {
                    continue;
                }
                if (ability.options().multiplicity() == TriggerMultiplicity.ONE_OR_MORE
                        && !firedBatchedAllyAbilities.add(card.getId() + ":" + watch + ":" + abilityIndex)) {
                    continue;
                }
                if (!conditionEvaluationService.eventConditionMet(gameData, ability, context)) {
                    continue;
                }
                // "This card" is the graveyard card as it is now: one that leaves and comes back is a new object
                // (CR 400.7), which the entry's graveyard incarnation tells apart.
                long graveyardVersion = gameData.graveyardEntryVersion(card.getId());
                boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability,
                        card, null, attackerId, card.getName() + "'s graveyard trigger", context, entry -> {
                            entry.setTriggeringCardId(card.getId());
                            entry.setTriggeringCardGraveyardEntryVersion(graveyardVersion);
                            entry.setSourceGraveyardEntryVersion(graveyardVersion);
                            entry.setNonTargeting(true);
                        }));
                if (triggered) {
                    gameLogService.append(gameData, GameLog.cardThen(card,
                            "'s graveyard trigger goes on the stack."));
                }
            }
        }
    }

    private void processAllyDealtDamageToPlaneswalkerTriggers(GameData gameData, StepDamage damage) {
        Set<String> firedBatchedAllyAbilities = new HashSet<>();
        for (Hit hit : damage.hits()) {
            if (!hit.toPlaneswalker()) continue;
            checkGraveyardAllyCreatureCombatDamageTriggers(gameData, hit.source(), hit.sourceControllerId(),
                    Triggers.creatureYouControlDealsCombatDamageToPlayerOrPlaneswalker(),
                    firedBatchedAllyAbilities, false);
            damageTriggers.checkAllyDealtDamageToPlaneswalkerTriggers(gameData, hit.source(),
                    hit.sourceControllerId(), hit.target().getId(), hit.damage(), true);
        }
    }

    /** "Whenever a creature [an opponent controls] is dealt damage", once for each creature with all its damage. */
    private void processAnyCreatureDealtDamageTriggers(GameData gameData, StepDamage damage) {
        for (List<Hit> hits : damage.byPermanent(Hit::toCreature).values()) {
            Permanent damaged = hits.getFirst().target();
            UUID controllerId = hits.getFirst().targetControllerId();
            damageTriggers.checkAnyCreatureDealtDamageTriggers(gameData, damaged, controllerId, total(hits));
            damageTriggers.checkOpponentCreatureDealtDamageTriggers(gameData, damaged, controllerId, total(hits));
        }
    }

    /**
     * Last-known information of a creature that was just dealt damage, kept for its "dealt damage"
     * triggers even if it dies before they are put on the stack. It records the keywords the creature
     * had (CR 608.2h) so damage its trigger deals still has lifelink, deathtouch, infect or wither.
     */
    private Permanent lastKnownDamagedSnapshot(GameData gameData, Permanent creature) {
        Permanent snapshot = new Permanent(creature);
        Set<Keyword> keywords = EnumSet.noneOf(Keyword.class);
        for (Keyword keyword : GameQueryService.LAST_KNOWN_DAMAGE_KEYWORDS) {
            if (gameQueryService.hasKeyword(gameData, creature, keyword)) {
                keywords.add(keyword);
            }
        }
        snapshot.setLastKnownKeywords(keywords);
        return snapshot;
    }

    private record DealtDamageTriggerData(Card card, UUID controllerId, int damageDealt,
                                          Permanent sourceSnapshot,
                                          Card sourceCard, UUID sourcePermanentId, UUID sourceControllerId,
                                          List<List<Read>> dealtDamageAbilities,
                                          List<List<Read>> combatDamageReceivedAbilities) {}

    /**
     * The "whenever this is dealt [combat] damage" abilities of each damaged permanent, read as it is dealt the damage.
     * All it is dealt at once is one event, except for "whenever a source deals damage to this", which triggers once for
     * each source (CR 603.2c). Damage dealt by several sources names no single "that source".
     */
    private List<DealtDamageTriggerData> collectDealtDamageTriggerData(GameData gameData, StepDamage damage) {
        List<DealtDamageTriggerData> once = new ArrayList<>();
        List<DealtDamageTriggerData> forEachSource = new ArrayList<>();
        Trigger dealtDamage = Triggers.dealtDamage();
        Trigger dealtCombatDamage = Triggers.dealtCombatDamage();
        for (List<Hit> hits : damage.byPermanent(hit -> true).values()) {
            Permanent target = hits.getFirst().target();
            UUID controllerId = gameData.findControllerOf(target);
            if (controllerId == null) continue;
            List<List<Read>> dealtDamageAbilities = Read.readByAbility(
                    damageTriggers.abilities(gameData, target, dealtDamage), dealtDamage);
            List<List<Read>> combatDamageAbilities = plainAbilities(
                    damageTriggers.abilities(gameData, target, dealtCombatDamage), dealtCombatDamage);
            if (dealtDamageAbilities.isEmpty() && combatDamageAbilities.isEmpty()) continue;

            Permanent lastKnown = lastKnownDamagedSnapshot(gameData, target);
            List<List<Read>> onceAbilities = new ArrayList<>();
            for (Hit hit : hits) {
                // The damage-source filter is judged on the source as it deals the damage.
                List<List<Read>> matching = damageTriggers.abilitiesMatchingDamageSource(gameData,
                        dealtDamageAbilities, dealtDamage, target, controllerId, hit.source(), null,
                        hit.sourceControllerId());
                List<List<Read>> eachSource = matching.stream()
                        .filter(ability -> ability.getFirst().eachSource()).toList();
                if (!eachSource.isEmpty()) {
                    forEachSource.add(new DealtDamageTriggerData(target.getCard(), controllerId, hit.damage(), lastKnown,
                            hit.source().getCard(), hit.source().getId(), hit.sourceControllerId(), eachSource,
                            List.of()));
                }
                if (hit == hits.getFirst()) {
                    matching.stream().filter(ability -> !ability.getFirst().eachSource()).forEach(onceAbilities::add);
                }
            }
            if (onceAbilities.isEmpty() && combatDamageAbilities.isEmpty()) continue;
            Hit first = hits.getFirst();
            boolean oneSource = hits.size() == 1;
            boolean oneController = hits.stream()
                    .allMatch(hit -> first.sourceControllerId().equals(hit.sourceControllerId()));
            once.add(new DealtDamageTriggerData(target.getCard(), controllerId, total(hits), lastKnown,
                    oneSource ? first.source().getCard() : null, oneSource ? first.source().getId() : null,
                    oneController ? first.sourceControllerId() : null, onceAbilities, combatDamageAbilities));
        }
        forEachSource.addAll(once);
        return forEachSource;
    }

    /**
     * The combat damage step's "whenever this is dealt damage" abilities, read as the damage was dealt, go on the stack
     * through the watch's default as noncombat damage's do ({@link DamageTriggers#collectDealtDamageAbilities}),
     * with the damaged permanent as it was dealt the damage: it may have died since.
     */
    private void processDealtDamageTriggers(GameData gameData, List<DealtDamageTriggerData> triggerData) {
        for (DealtDamageTriggerData data : triggerData) {
            if (data.dealtDamageAbilities().isEmpty()) continue;
            damageTriggers.collectDealtDamageAbilities(gameData,
                    data.dealtDamageAbilities(),
                    Triggers.dealtDamage(), data.sourceSnapshot(), data.controllerId(),
                    new DamageTriggers.DamageToCreature(data.sourceSnapshot(), data.damageDealt(),
                            data.sourceControllerId(), data.sourceCard(), data.sourcePermanentId(),
                            data.sourceSnapshot()));
        }
    }

    private void processCombatDamageReceivedTriggers(GameData gameData,
                                                      List<DealtDamageTriggerData> triggerData) {
        for (DealtDamageTriggerData data : triggerData) {
            // Each ability is one object of all its effects (CR 603.3), its event condition and intervening "if"
            // judged once as it triggers, from the permanent as it was dealt the damage (CR 603.2, CR 603.4); a
            // declared target is one choice with every effect (CR 603.3d).
            ConditionContext context = ConditionContext.forPermanent(data.sourceSnapshot(), data.controllerId())
                    .withEventValue(data.damageDealt());
            for (List<Read> read : data.combatDamageReceivedAbilities()) {
                TriggeredAbility ability = read.getFirst().ability();
                if (!conditionEvaluationService.eventConditionMet(gameData, ability, context)) {
                    continue;
                }
                // "That much" is the damage dealt, the entry's event value, and the permanent as it was dealt the
                // damage its snapshot, whatever the effects are.
                boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability,
                        data.card(), data.sourceSnapshot(), data.controllerId(), data.card().getName() + "'s ability",
                        context, entry -> {
                            entry.setEventValue(data.damageDealt());
                            entry.setSourcePermanentSnapshot(new Permanent(data.sourceSnapshot()));
                        }));
                if (triggered) {
                    gameLogService.append(gameData, GameLog.abilityTriggers(data.card()));
                }
            }
        }
    }

    /** The abilities that see a player or a permanent dealt damage by the step, once for all of it, or by a source. */
    private void processRecipientDealtDamageTriggers(GameData gameData, StepDamage damage) {
        damage.byPlayer().forEach((playerId, hits) -> {
            damageTriggers.checkEnchantedPlayerDealtDamageTriggers(gameData, playerId, total(hits));
            hits.forEach(hit -> damageTriggers.checkOpponentDealtDamageTriggers(gameData, playerId,
                    hit.source().getId(), hit.damage()));
        });
        for (List<Hit> hits : damage.byPermanent(hit -> true).values()) {
            Permanent target = hits.getFirst().target();
            damageTriggers.checkAnyPermanentDealtDamageTriggers(gameData, target, total(hits));
            hits.forEach(hit -> damageTriggers.checkDelayedCreatureDealtDamageBySourceTriggers(gameData, hit.source(),
                    target, hit.damage()));
            damageTriggers.checkEnchantedCreatureDealtDamageTriggers(gameData, target, total(hits));
            damageTriggers.checkOpponentPermanentDealtExcessDamageTriggers(gameData, target,
                    hits.getFirst().targetControllerId(), hits.stream().mapToInt(Hit::excess).sum(), false);
        }
    }

    private void processOpponentSourceDamageToYouOrYourPermanentTriggers(GameData gameData, StepDamage damage) {
        damage.bySource().forEach((source, hits) -> {
            Set<UUID> damagedPlayerIds = new LinkedHashSet<>();
            hits.forEach(hit -> damagedPlayerIds.add(hit.damagedPlayerId()));
            damageTriggers.checkOpponentSourceDamageToYouOrYourPermanentTriggers(gameData, source.getCard(),
                    hits.getFirst().sourceControllerId(), source.getId(), damagedPlayerIds);
        });
    }

    private void processCombatDamageToBattleTriggers(GameData gameData, StepDamage damage) {
        damage.byPermanent(Hit::toBattle).forEach((battleId, hits) -> {
            Map<Permanent, Integer> damageBySource = new LinkedHashMap<>();
            hits.forEach(hit -> damageBySource.merge(hit.source(), hit.damage(), Integer::sum));
            Set<String> firedBatchedAllyAbilities = new HashSet<>();
            hits.forEach(hit -> checkAllyCreatureCombatDamageToPlayerTriggers(gameData, hit.source(),
                    hit.sourceControllerId(), battleId, hit.damage(), damageBySource, firedBatchedAllyAbilities, true,
                    false));
        });
    }

    /**
     * Triggers what {@code event}, a stage of a combat damage step, triggers: as the step's damage is dealt (CR 510.2),
     * before the state-based actions, the abilities that see it, most of them held
     * ({@link GameData#triggersHeldForCombatDamage}); after those actions, the held ones go on the stack, above the abilities
     * the actions triggered.
     */
    public void trigger(GameData gameData, CombatDamageStepEvent event) {
        switch (event.stage()) {
            case DEALT -> dealt(gameData, event);
            case AFTER_STATE_BASED_ACTIONS -> afterStateBasedActions(gameData);
        }
    }

    private void dealt(GameData gameData, CombatDamageStepEvent event) {
        StepDamage damage = stepDamage(gameData, event.damage());
        if (damage.hits().isEmpty()) return;
        processRecipientDealtDamageTriggers(gameData, damage);
        processAllyDealtDamageToPlaneswalkerTriggers(gameData, damage);
        processOpponentSourceDamageToYouOrYourPermanentTriggers(gameData, damage);
        checkGraveyardCombatDamageToYouOrPlaneswalkerTriggers(gameData, damage);
        damage.bySource().forEach((source, hits) ->
                damageTriggers.queueEnchantedCreatureDealsDamageTriggers(gameData, source, total(hits)));
        damage.hits().stream().filter(Hit::toCreature).forEach(hit ->
                damageTriggers.queueEnchantedCreatureDealsDamageToCreatureTriggers(gameData, hit.source(),
                        hit.target().getId(), hit.damage()));

        triggeredAbilityStackService.holding(gameData, gameData.triggersHeldForCombatDamage,
                () -> triggerHeldAbilities(gameData, damage));
    }

    /**
     * The abilities the step's damage triggers that go on the stack after the state-based actions it causes, above the
     * abilities those actions trigger. They trigger as the damage is dealt (CR 603.2, 603.10): each ability, its
     * filter, its event condition and its intervening "if" is judged now, while everything that dealt, was dealt or saw
     * the damage is still where and as it was, and no card those actions put into a graveyard is there yet.
     */
    private void triggerHeldAbilities(GameData gameData, StepDamage damage) {
        List<DealtDamageTriggerData> dealtDamageTriggerData = collectDealtDamageTriggerData(gameData, damage);
        processAnyCreatureDealtDamageTriggers(gameData, damage);

        processSelfDealsCombatDamageTriggers(gameData, damage);
        processCombatDamageToBattleTriggers(gameData, damage);
        processCombatDamageToCreatureTriggers(gameData, damage);
        processCombatDamageToBlockingCreatureTriggers(gameData, damage);
        processDamageToPermanentTriggers(gameData, damage);

        // "Whenever this is dealt damage" (e.g. Nested Ghoul), then "dealt combat damage" (e.g. Wall of Essence).
        processDealtDamageTriggers(gameData, dealtDamageTriggerData);
        processCombatDamageReceivedTriggers(gameData, dealtDamageTriggerData);

        // A blocker can also deal combat damage to a player (Butcher Orgg).
        // Attribute triggers and damage history to each source's controller.
        Map<UUID, Map<UUID, Map<Permanent, Integer>>> playerDamageByRecipientAndController = new LinkedHashMap<>();
        damage.byPlayer().forEach((playerId, hits) -> hits.forEach(hit -> playerDamageByRecipientAndController
                .computeIfAbsent(playerId, ignored -> new LinkedHashMap<>())
                .computeIfAbsent(hit.sourceControllerId(), ignored -> new LinkedHashMap<>())
                .merge(hit.source(), hit.damage(), Integer::sum)));
        // Sources of "whenever your opponents are dealt combat damage" (one or more creatures, any opponents) that
        // already triggered in this combat damage step: once for the step however many players were dealt damage.
        Set<String> firedOncePerStepAbilities = new HashSet<>();
        playerDamageByRecipientAndController.forEach((recipientId, damageByController) ->
                damageByController.forEach((controllerId, damageBySource) -> {
                    processCombatDamageToPlayerTriggers(gameData, damageBySource, controllerId, recipientId,
                            firedOncePerStepAbilities);
                    damageTriggers.checkCreaturesYouControlDealCombatDamageToOpponentTriggers(
                            gameData, controllerId, recipientId, damageBySource);
                }));
        damage.byPlayer().forEach((recipientId, hits) -> {
            Set<String> firedBatchedTriggerKeys = new HashSet<>();
            for (Hit hit : hits) {
                UUID sourceId = hit.source().getId();
                damageTriggers.checkDamageDealtToControllerTriggers(
                        gameData, recipientId, sourceId, true, firedBatchedTriggerKeys, hit.damage());
                damageTriggers.checkEnchantedCreatureDealtDamageToControllerReflectTriggers(
                        gameData, recipientId, sourceId, hit.damage());
                damageTriggers.checkAllySourceDealtDamageToOpponentTriggers(
                        gameData, recipientId, hit.sourceControllerId(), sourceId, hit.damage());
                damageTriggers.checkCreatureDamageToYouOrYourPermanentTriggers(
                        gameData, recipientId, null, hit.source(), hit.damage());
            }
            damageTriggers.checkControllerDealtDamageTriggers(gameData, recipientId, null, total(hits));
            playerDamageByRecipientAndController.get(recipientId).forEach((controllerId, sources) -> {
                if (controllerId.equals(recipientId)) {
                    damageTriggers.checkControllerDealtDamageTriggers(
                            gameData, recipientId, controllerId,
                            sources.values().stream().mapToInt(Integer::intValue).sum(), false);
                    return;
                }
                sources.values().forEach(amount ->
                        damageTriggers.checkControllerDealtDamageTriggers(
                                gameData, recipientId, controllerId, amount, false));
            });
        });
        // "Whenever a source deals damage" (e.g. Justice) adds up all the damage a source dealt in the step. "Whenever
        // damage is dealt to a player" (Sower of Discord) triggers once for each player, the damage of every source
        // summed.
        processSourceDealsDamageReflectionTriggers(gameData, damage);
        damage.byPlayer().forEach((playerId, hits) ->
                damageTriggers.checkPlayerDealtDamageTriggers(gameData, playerId, total(hits)));
    }

    /**
     * Puts the abilities that triggered as the damage was dealt ({@link #triggerHeldAbilities}) on the stack, their
     * modes and targets chosen now (CR 603.3c, 603.3d).
     */
    private void afterStateBasedActions(GameData gameData) {
        List<StackEntry> held = List.copyOf(gameData.triggersHeldForCombatDamage);
        gameData.triggersHeldForCombatDamage.clear();
        held.forEach(entry -> triggeredAbilityStackService.putHeld(gameData, entry));
    }
}
