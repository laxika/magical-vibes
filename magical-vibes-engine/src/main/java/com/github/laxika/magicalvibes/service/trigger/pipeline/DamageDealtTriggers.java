package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.SaturatingMath;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.DamageMatch.DamageKind;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBattlePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent.Hit;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent.ToPermanent;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent.ToPlayer;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.DamagedPlayer;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Per;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Source;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityRequest.TriggerRecord;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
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
import java.util.function.Function;

/**
 * Matches the damage of one damage event against the abilities that trigger on damage dealt ({@link DamageDealtTrigger},
 * CR 603.2): a combat damage step's (CR 510.2), or that of one instruction of a spell or ability. The hits that match a
 * trigger are divided as it says ({@link Per}, CR 603.2c), and each group triggers the ability once, with the damage
 * actually dealt: what was left of it after prevention, replacement and redirection.
 */
@Service
public class DamageDealtTriggers {

    /** By what the abilities one event triggers are put on the stack first. */
    private enum Phase {
        /** One for each source and recipient, in the order the damage was dealt. */
        HIT,
        /** One for each damaged permanent or player. */
        RECIPIENT,
        /** One for each source, for all the damage it dealt. */
        SOURCE
    }

    /**
     * What an ability watches, in the order the abilities one event triggers are put on the stack where no player is
     * asked for an order: by {@link Phase}, then by the hit, recipient or source, then in this order.
     */
    enum Watch {
        TO_PLANESWALKER(Phase.HIT), ATTACHED_TO_CREATURE(Phase.HIT), TO_CREATURE(Phase.HIT),
        OWN_TO_CREATURE(Phase.HIT), TO_YOU(Phase.HIT), YOUR_SOURCES_TO_PLAYER(Phase.HIT), ONE_OR_MORE(Phase.HIT),
        CREATURE_TO_YOU_OR_YOURS(Phase.HIT), OWN_TO_PLAYER(Phase.HIT), ATTACHED_TO_PLAYER(Phase.HIT),

        // Those of a trigger that names a source of combat damage only.
        COMBAT_OWN_TO_EITHER(Phase.HIT), COMBAT_ATTACHED_TO_EITHER(Phase.HIT), COMBAT_TO_BATTLE(Phase.HIT),
        COMBAT_OWN_TO_CREATURE(Phase.HIT), COMBAT_OWN_TO_PLAYER(Phase.HIT), COMBAT_ATTACHED_TO_PLAYER(Phase.HIT),
        COMBAT_TO_ENCHANTED_PLAYER(Phase.HIT), COMBAT_YOURS_TO_PLAYER(Phase.HIT), COMBAT_ANY_TO_PLAYER(Phase.HIT),
        COMBAT_TO_OWNER(Phase.HIT), COMBAT_TO_YOU(Phase.HIT),

        ENCHANTED_PLAYER(Phase.RECIPIENT), YOU(Phase.RECIPIENT), OPPONENT(Phase.RECIPIENT), PLAYER(Phase.RECIPIENT),
        YOU_OR_YOUR_PERMANENT(Phase.RECIPIENT), PERMANENT_YOU_CONTROL(Phase.RECIPIENT),
        WATCHED_BY_SOURCE(Phase.RECIPIENT), ATTACHED(Phase.RECIPIENT), THIS(Phase.RECIPIENT),
        OPPONENTS_PERMANENT(Phase.RECIPIENT), ANY_PERMANENT(Phase.RECIPIENT), EXCESS(Phase.RECIPIENT),

        COMBAT_OWN_DEALS(Phase.SOURCE), COMBAT_YOURS_DEALS(Phase.SOURCE), COMBAT_ATTACHED_DEALS(Phase.SOURCE),

        ATTACHED_DEALS(Phase.SOURCE), SPELL_DEALS(Phase.SOURCE), SOURCE_DEALS(Phase.SOURCE), OWN_DEALS(Phase.SOURCE),
        OPPONENTS_TO_YOU_OR_YOURS(Phase.SOURCE);

        private final Phase phase;

        Watch(Phase phase) {
            this.phase = phase;
        }

        private static Watch of(TriggerCandidate candidate, DamageDealtTrigger trigger, Hit hit) {
            Source source = trigger.source();
            Recipient recipient = trigger.recipient();
            if (trigger.excess()) {
                return EXCESS;
            }
            if (trigger.kind() == DamageKind.COMBAT && source.named()) {
                Watch combat = ofCombat(trigger, hit);
                if (combat != null) {
                    return combat;
                }
            }
            boolean perSource = trigger.per() == Per.SOURCE;
            if (!source.named() && !perSource || recipient.player() == null
                    && recipient.relation() != ObjectRelation.ANY) {
                return ofRecipient(candidate, trigger);
            }
            boolean attached = source.relation() == ObjectRelation.ENCHANTED
                    || source.relation() == ObjectRelation.EQUIPPED;
            boolean own = source.relation() == ObjectRelation.THIS || candidate.sourcePermanent() != null
                    && candidate.sourcePermanent().getId().equals(hit.sourceId());
            boolean spell = source.spell() != null && source.permanent() == null;
            if (perSource) {
                return attached ? ATTACHED_DEALS : source.relation() == ObjectRelation.THIS ? OWN_DEALS
                        : spell ? SPELL_DEALS : SOURCE_DEALS;
            }
            if (recipient.relation() == ObjectRelation.YOU_CONTROL) {
                return source.relation() == ObjectRelation.OPPONENT_CONTROLS ? OPPONENTS_TO_YOU_OR_YOURS
                        : CREATURE_TO_YOU_OR_YOURS;
            }
            if (spell) {
                return SPELL_DEALS;
            }
            if (recipient.equals(Recipient.ANYTHING)) {
                return SOURCE_DEALS;
            }
            if (hit instanceof ToPlayer) {
                return recipient.player() == DamagedPlayer.YOU ? TO_YOU
                        : trigger.per() != Per.SOURCE_AND_RECIPIENT ? ONE_OR_MORE
                        : attached ? ATTACHED_TO_PLAYER
                        : source.relation() == ObjectRelation.THIS ? OWN_TO_PLAYER : YOUR_SOURCES_TO_PLAYER;
            }
            return recipient.permanent() instanceof PermanentIsPlaneswalkerPredicate ? TO_PLANESWALKER
                    : attached ? ATTACHED_TO_CREATURE : own ? OWN_TO_CREATURE : TO_CREATURE;
        }

        /** The watch of a trigger on combat damage alone by a source it names, or {@code null} when any damage's fits it. */
        private static Watch ofCombat(DamageDealtTrigger trigger, Hit hit) {
            ObjectRelation relation = trigger.source().relation();
            Recipient recipient = trigger.recipient();
            boolean own = relation == ObjectRelation.THIS;
            boolean attached = relation == ObjectRelation.ENCHANTED || relation == ObjectRelation.EQUIPPED;
            if (recipient.equals(Recipient.ANYTHING)) {
                return own ? COMBAT_OWN_DEALS : attached ? COMBAT_ATTACHED_DEALS : COMBAT_YOURS_DEALS;
            }
            if (recipient.player() != null && recipient.relation() != null && (own || attached)) {
                return own ? COMBAT_OWN_TO_EITHER : COMBAT_ATTACHED_TO_EITHER;
            }
            if (hit instanceof ToPlayer) {
                return switch (recipient.player()) {
                    case YOU -> COMBAT_TO_YOU;
                    case SOURCE_OWNER -> COMBAT_TO_OWNER;
                    case ENCHANTED -> COMBAT_TO_ENCHANTED_PLAYER;
                    case OPPONENT, ANY, THAT_PLAYER -> own ? COMBAT_OWN_TO_PLAYER
                            : attached ? COMBAT_ATTACHED_TO_PLAYER
                            : relation == ObjectRelation.YOU_CONTROL ? COMBAT_YOURS_TO_PLAYER : COMBAT_ANY_TO_PLAYER;
                };
            }
            return recipient.permanent() instanceof PermanentIsBattlePredicate ? COMBAT_TO_BATTLE
                    : own ? COMBAT_OWN_TO_CREATURE : null;
        }

        private static Watch ofRecipient(TriggerCandidate candidate, DamageDealtTrigger trigger) {
            Recipient recipient = trigger.recipient();
            if (recipient.player() != null) {
                return switch (recipient.player()) {
                    case ENCHANTED -> ENCHANTED_PLAYER;
                    case YOU -> recipient.relation() == null ? YOU : YOU_OR_YOUR_PERMANENT;
                    case OPPONENT -> OPPONENT;
                    case ANY, SOURCE_OWNER, THAT_PLAYER -> PLAYER;
                };
            }
            return switch (recipient.relation()) {
                case YOU_CONTROL -> PERMANENT_YOU_CONTROL;
                case ENCHANTED -> ATTACHED;
                case OPPONENT_CONTROLS -> OPPONENTS_PERMANENT;
                case THIS -> candidate.delayed() == null ? THIS
                        : trigger.source().filtered() ? WATCHED_BY_SOURCE : ANY_PERMANENT;
                default -> ANY_PERMANENT;
            };
        }
    }

    /**
     * An ability the damage {@code hits} triggers once; {@code order} is the place, in the event, of the hit, recipient
     * or source its watch's phase orders by.
     */
    record Match(TriggerCandidate candidate, DamageDealtTrigger trigger, Watch watch, List<Hit> hits, boolean combat,
                 int order) {
    }

    private final TriggerIndex triggerIndex;
    private final TriggeredAbilityStackService stackService;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final TargetLegalityService targetLegalityService;
    private final GameLogService gameLogService;

    public DamageDealtTriggers(TriggerIndex triggerIndex, @Lazy TriggeredAbilityStackService stackService,
                               @Lazy GameQueryService gameQueryService,
                               @Lazy PredicateEvaluationService predicateEvaluationService,
                               @Lazy ConditionEvaluationService conditionEvaluationService,
                               @Lazy TargetLegalityService targetLegalityService,
                               @Lazy GameLogService gameLogService) {
        this.triggerIndex = triggerIndex;
        this.stackService = stackService;
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.conditionEvaluationService = conditionEvaluationService;
        this.targetLegalityService = targetLegalityService;
        this.gameLogService = gameLogService;
    }

    /** Triggers what a noncombat damage event triggers. */
    public void trigger(GameData gameData, DamageDealtEvent.DealtTogether event) {
        gameQueryService.withQueryScope(gameData, () -> {
            put(gameData, matches(gameData, event.hits(), false), Set.of(Watch.values()));
            return null;
        });
    }

    /** The abilities the damage {@code hits} of one event triggers, in the order they go on the stack. */
    List<Match> matches(GameData gameData, List<Hit> hits, boolean combat) {
        return gameQueryService.withQueryScope(gameData, () -> {
            List<TriggerCandidate> candidates = triggerIndex.damageCandidates(gameData);
            if (candidates.isEmpty()) {
                return List.<Match>of();
            }
            List<Match> matches = new ArrayList<>();
            for (TriggerCandidate candidate : candidates) {
                for (TriggerCondition condition : candidate.ability().conditions()) {
                    if (condition.trigger() instanceof DamageDealtTrigger trigger
                            && trigger.kind().covers(combat)
                            && (candidate.functionsAnywhere() || condition.zones().functionsIn(candidate.zone()))) {
                        for (List<Hit> group : groups(gameData, candidate, trigger, hits)) {
                            Watch watch = Watch.of(candidate, trigger, group.getFirst());
                            matches.add(new Match(candidate, trigger, watch, group, combat,
                                    order(hits, group.getFirst(), watch.phase)));
                        }
                    }
                }
            }
            matches.sort(Comparator.<Match, Phase>comparing(match -> match.watch().phase)
                    .thenComparingInt(Match::order).thenComparing(Match::watch));
            return matches;
        });
    }

    private static int order(List<Hit> hits, Hit first, Phase phase) {
        Function<Hit, UUID> key = phase == Phase.SOURCE ? DamageDealtTriggers::sourceKey : Hit::recipientId;
        int order = 0;
        while (hits.get(order) != first
                && (phase == Phase.HIT || !key.apply(hits.get(order)).equals(key.apply(first)))) {
            order++;
        }
        return order;
    }

    /** The hits that match {@code trigger} of {@code candidate}, one list for each time the ability triggers. */
    private Collection<List<Hit>> groups(GameData gameData, TriggerCandidate candidate, DamageDealtTrigger trigger,
                                         List<Hit> hits) {
        Map<Object, List<Hit>> groups = new LinkedHashMap<>();
        for (Hit hit : hits) {
            if (amount(trigger, hit) > 0 && sourceRelated(candidate, trigger.source().relation(), hit)
                    && recipientMatches(gameData, candidate, trigger.recipient(), hit)
                    && sourceMatches(gameData, candidate, trigger.source(), hit)) {
                Object key = switch (trigger.per()) {
                    case SOURCE_AND_RECIPIENT -> List.of(sourceKey(hit), hit.recipientId());
                    case SOURCE -> sourceKey(hit);
                    case RECIPIENT -> hit.recipientId();
                    case EVENT -> trigger;
                };
                groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(hit);
            }
        }
        return groups.values();
    }

    /** The damage of {@code hit} that counts for {@code trigger}. */
    private static int amount(DamageDealtTrigger trigger, Hit hit) {
        if (!trigger.excess()) {
            return hit.damage();
        }
        return hit instanceof ToPermanent toPermanent ? toPermanent.excessDamage() : 0;
    }

    private static UUID sourceKey(Hit hit) {
        return hit.sourceId() != null ? hit.sourceId() : hit.sourceCard().getId();
    }

    private boolean recipientMatches(GameData gameData, TriggerCandidate candidate, Recipient recipient, Hit hit) {
        Permanent source = candidate.sourcePermanent();
        UUID controllerId = candidate.controllerId();
        return switch (hit) {
            case ToPlayer toPlayer -> {
                UUID playerId = toPlayer.playerId();
                boolean related = recipient.player() != null && switch (recipient.player()) {
                    case YOU -> playerId.equals(controllerId);
                    case OPPONENT -> !playerId.equals(controllerId);
                    case ENCHANTED -> source != null && playerId.equals(source.getAttachedTo());
                    case SOURCE_OWNER -> playerId.equals(ownerOfSource(gameData, hit));
                    case THAT_PLAYER -> candidate.delayed() != null
                            && playerId.equals(candidate.delayed().watchedPlayerId());
                    case ANY -> true;
                };
                yield related && (recipient.playerFilter() == null || targetLegalityService.matchesPlayerPredicate(
                        gameData, controllerId, playerId, recipient.playerFilter(),
                        source == null ? null : source.getId(), null, candidate.ability().gainLink()));
            }
            case ToPermanent toPermanent -> {
                Permanent damaged = toPermanent.target();
                boolean related = recipient.relation() != null && switch (recipient.relation()) {
                    case THIS -> damaged.getId().equals(thisPermanentId(candidate));
                    case ENCHANTED -> source != null && damaged.getId().equals(source.getAttachedTo());
                    case YOU_CONTROL -> controllerId.equals(toPermanent.targetControllerId());
                    case OPPONENT_CONTROLS -> toPermanent.targetControllerId() != null
                            && !controllerId.equals(toPermanent.targetControllerId());
                    default -> true;
                };
                yield related && (!recipient.onlyTarget() || isOnlyTarget(hit.dealer().entry(), damaged))
                        && (recipient.permanent() == null
                        || filterMatches(gameData, candidate, recipient.permanent(), damaged));
            }
        };
    }

    /**
     * "This" permanent of {@code candidate}'s ability: of a delayed one the permanent it is about (CR 603.7c), or its
     * source when it is about none.
     */
    private static UUID thisPermanentId(TriggerCandidate candidate) {
        if (candidate.delayed() != null) {
            return candidate.delayed().watchedPermanentId() != null ? candidate.delayed().watchedPermanentId()
                    : candidate.delayed().sourcePermanentId();
        }
        return candidate.sourcePermanent() == null ? null : candidate.sourcePermanent().getId();
    }

    /** The owner of the source of {@code hit}: of a commander, the player whose commander it is. */
    private static UUID ownerOfSource(GameData gameData, Hit hit) {
        Permanent source = hit.sourcePermanent();
        return source == null ? gameData.ownerOf(hit.sourceCard()) : gameData.playerCommanders.keySet().stream()
                .filter(playerId -> gameData.isCommanderOf(playerId, source)).findFirst()
                .orElseGet(() -> gameData.ownerOf(source.getCard()));
    }

    /** Whether {@code spell} is an instant or sorcery spell that targets {@code permanent} and nothing else. */
    private static boolean isOnlyTarget(StackEntry spell, Permanent permanent) {
        if (spell == null || spell.getEntryType() != StackEntryType.INSTANT_SPELL
                && spell.getEntryType() != StackEntryType.SORCERY_SPELL) {
            return false;
        }
        // One creature chosen for several instances of "target" is still a single targeted object.
        Set<UUID> targetIds = new HashSet<>(spell.getDeclaredTargetIds());
        if (spell.getTargetId() != null) {
            targetIds.add(spell.getTargetId());
        }
        return targetIds.equals(Set.of(permanent.getId()));
    }

    private static boolean sourceRelated(TriggerCandidate candidate, ObjectRelation relation, Hit hit) {
        return switch (relation) {
            case THIS -> hit.sourceId() != null && hit.sourceId().equals(thisPermanentId(candidate));
            case ENCHANTED, EQUIPPED -> hit.sourceId() != null && candidate.sourcePermanent() != null
                    && hit.sourceId().equals(candidate.sourcePermanent().getAttachedTo());
            case YOU_CONTROL -> candidate.controllerId().equals(hit.sourceControllerId());
            case ANOTHER_YOU_CONTROL -> candidate.controllerId().equals(hit.sourceControllerId())
                    && (hit.sourceId() == null || !hit.sourceId().equals(thisPermanentId(candidate)));
            case OPPONENT_CONTROLS -> hit.sourceControllerId() != null
                    && !candidate.controllerId().equals(hit.sourceControllerId());
            default -> true;
        };
    }

    private boolean sourceMatches(GameData gameData, TriggerCandidate candidate, Source source, Hit hit) {
        if (!source.filtered()) {
            return true;
        }
        if (hit.sourceId() != null) {
            return source.permanent() != null && filterMatches(gameData, candidate, source.permanent(),
                    hit.sourcePermanent() != null ? hit.sourcePermanent() : new Permanent(hit.sourceCard()));
        }
        CardPredicate filter = source.nonPermanent() != null ? source.nonPermanent()
                : hit.dealer().spell() ? source.spell() : null;
        return filter != null
                && predicateEvaluationService.matchesCardPredicateForAbility(hit.sourceCard(), filter,
                candidate.sourceCard().getId(), gameData, hit.sourceControllerId(), null,
                candidate.ability().gainLink());
    }

    private boolean filterMatches(GameData gameData, TriggerCandidate candidate, PermanentPredicate filter,
                                  Permanent subject) {
        Permanent source = candidate.sourcePermanent();
        FilterContext context = FilterContext.of(gameData)
                .withSourceCardId(source != null ? source.getOriginalCard().getId() : candidate.sourceCard().getId())
                .withSourceControllerId(candidate.controllerId())
                .withGainLink(candidate.ability().gainLink());
        if (source != null) {
            context = context.withSourcePermanentId(source.getId()).withSourcePermanentSnapshot(source);
        } else if (candidate.delayed() != null) {
            context = context.withSourcePermanentId(candidate.delayed().sourcePermanentId());
        }
        return predicateEvaluationService.matchesPermanentPredicate(subject, filter, context);
    }

    /** Hands those of {@code matches} that watch one of {@code watches} to the stack door. */
    void put(GameData gameData, List<Match> matches, Set<Watch> watches) {
        for (Match match : matches) {
            if (watches.contains(match.watch())) {
                put(gameData, match);
            }
        }
    }

    private void put(GameData gameData, Match match) {
        TriggerCandidate candidate = match.candidate();
        List<Hit> hits = match.hits();
        if (candidate.ability().options().limit() == TriggerLimit.FIRST_TIME_EACH_TURN
                && !firstTimeThisTurn(gameData, match)) {
            return;
        }
        Hit first = hits.getFirst();
        int damage = hits.stream().mapToInt(hit -> amount(match.trigger(), hit)).reduce(0, SaturatingMath::add);
        // Of damage by several sources, "that source" and "that source's controller" are what they all share, if anything.
        UUID sourceId = shared(hits, Hit::sourceId);
        UUID sourceControllerId = shared(hits, Hit::sourceControllerId);
        ToPermanent damaged = damagedPermanentTriggers(match) ? (ToPermanent) first : null;
        UUID eventObjectId = eventObjectId(match, sourceControllerId);
        Card card = candidate.sourceCard();
        Permanent source = candidate.sourcePermanent();
        ConditionContext context = (source != null ? ConditionContext.forPermanent(source, candidate.controllerId())
                : ConditionContext.forCard(card, candidate.controllerId())).withEventValue(damage)
                .withTargetId(match.watch() == Watch.THIS ? sourceControllerId : eventObjectId)
                .withTriggeringPermanentId(damaged != null ? damaged.target().getId() : sourceId);
        if (!conditionEvaluationService.eventConditionMet(gameData, candidate.ability(), context)) {
            return;
        }
        Permanent dealer = sourceId == null || first.sourcePermanent() == null ? null
                : lastKnown(gameData, first.sourcePermanent());
        TriggerRecord damagedRecord = damaged == null ? null : damagedPermanentRecord(gameData, damaged);
        Permanent asDamaged = match.watch() == Watch.THIS ? lastKnown(gameData, source) : null;
        ObjectRelation relation = match.trigger().source().relation();
        boolean attached = relation == ObjectRelation.ENCHANTED || relation == ObjectRelation.EQUIPPED;
        // "One or more creatures": "them" and "each of them" are all of them.
        List<UUID> sourceIds = match.trigger().source().named()
                && (match.trigger().per() == Per.RECIPIENT || match.trigger().per() == Per.EVENT)
                ? hits.stream().map(Hit::sourceId).filter(Objects::nonNull).distinct().toList() : List.of();
        UUID damagedPlayerId = match.trigger().per() != Per.SOURCE && first instanceof ToPlayer toPlayer
                ? toPlayer.playerId() : null;
        TriggerRecord record = entry -> {
            entry.setEventValue(damage);
            if (eventObjectId != null) {
                entry.setNonTargeting(true);
                entry.setTargetId(eventObjectId);
            }
            if (damagedPlayerId != null) {
                entry.setTriggeringPlayerId(damagedPlayerId);
                entry.setAttackedTargetId(damagedPlayerId);
            }
            if (dealer != null) {
                entry.setEventDamageSource(dealer, sourceControllerId);
            }
            if (attached) {
                entry.setAttachedPermanentSnapshot(dealer);
            }
            if (asDamaged != null) {
                entry.setSourcePermanentSnapshot(asDamaged);
            }
            if (damagedRecord != null) {
                damagedRecord.stamp(entry);
                return;
            }
            entry.setTriggeringPermanentIds(sourceIds);
            entry.setTriggeringPermanentId(sourceId);
            entry.setTriggeringPermanentControllerId(sourceControllerId);
            if (dealer != null) {
                entry.setTriggeringPermanent(dealer);
                entry.setTriggeringCardId(dealer.getCard().getId());
            }
        };
        if (stackService.put(gameData, request(gameData, candidate, context, record).withCause(cause(match))
                .withLimitCreature(sourceId))) {
            gameLogService.append(gameData, GameLog.abilityTriggers(card));
        }
    }

    /**
     * Whether damage as {@code match}'s ability watches ("this deals combat damage to a player", "this is dealt
     * damage") wasn't dealt before this event this turn, whether or not the source had the ability then.
     */
    private static boolean firstTimeThisTurn(GameData gameData, Match match) {
        List<Hit> hits = match.hits();
        return DamageHistory.sum(gameData.turnHistory(), match.watch() == Watch.THIS
                ? DamageHistory.toPermanent(hits.getFirst().recipientId())
                : DamageHistory.by(hits.getFirst().sourceId()).and(DamageHistory.toAnyPlayer()).and(DamageHistory.combat()))
                <= hits.stream().mapToInt(Hit::damage).reduce(0, SaturatingMath::add);
    }

    /**
     * Whether "that creature" of the ability is the damaged permanent, not the one that dealt the damage: when the
     * trigger names no source, or names a permanent as what the source deals damage to that isn't told by the ability's
     * own source ("whenever a Sliver deals combat damage to a creature, destroy that creature").
     */
    private static boolean damagedPermanentTriggers(Match match) {
        DamageDealtTrigger trigger = match.trigger();
        if (!(match.hits().getFirst() instanceof ToPermanent) || trigger.per() == Per.SOURCE
                || match.watch() == Watch.THIS) {
            return false;
        }
        ObjectRelation relation = trigger.recipient().relation();
        return !trigger.source().named() || trigger.recipient().player() == null
                && (relation == ObjectRelation.ANY || relation == ObjectRelation.OPPONENT_CONTROLS);
    }

    /**
     * "That permanent or player" of the ability (CR 115.10a): what was dealt the damage, or for damage a source the
     * trigger names deals "to you" or "to you or a permanent you control" that source's controller. None for an ability
     * about all a source deals, or about the damage its own source is dealt.
     */
    private static UUID eventObjectId(Match match, UUID sourceControllerId) {
        DamageDealtTrigger trigger = match.trigger();
        if (trigger.per() == Per.SOURCE || match.watch() == Watch.THIS) {
            return null;
        }
        return trigger.source().named() && trigger.recipient().player() == DamagedPlayer.YOU ? sourceControllerId
                : match.hits().getFirst().recipientId();
    }

    /**
     * The damaged permanent as the triggering permanent: its card, its controller as it was dealt the damage, its power,
     * and its last known information with the damage keywords it had ("it deals that much damage", CR 608.2h).
     */
    private TriggerRecord damagedPermanentRecord(GameData gameData, ToPermanent damaged) {
        Permanent permanent = damaged.target();
        Permanent asDamaged = lastKnown(gameData, permanent);
        int power = gameQueryService.getEffectivePower(gameData, permanent);
        return entry -> {
            entry.setTriggeringPermanentId(permanent.getId());
            entry.setTriggeringCardId(permanent.getCard().getId());
            entry.setTriggeringPermanentControllerId(damaged.targetControllerId());
            entry.setTriggeringPermanent(asDamaged);
            entry.setTriggeringPermanentPowerAtTrigger(power);
        };
    }

    /** The request of {@code candidate}'s ability, with what its record names of its source besides the event. */
    private static TriggeredAbilityRequest request(GameData gameData, TriggerCandidate candidate,
                                                   ConditionContext context, TriggerRecord event) {
        Card card = candidate.sourceCard();
        if (candidate.emblem() != null || candidate.delayed() != null) {
            return EventAbilitySupport.request(new Watcher(card, null, candidate.controllerId(), candidate.emblem(),
                    candidate.delayed()), candidate.ability(), "'s ability", context, event);
        }
        TriggerRecord record = event;
        if (candidate.plane() != null) {
            PlanarObject plane = candidate.plane().copy();
            record = entry -> {
                event.stamp(entry);
                entry.setSourcePlanarObject(plane);
            };
        } else if (candidate.zone() == Zone.GRAVEYARD) {
            // The ability is of the card as it is in the graveyard now (CR 400.7).
            long version = gameData.graveyardEntryVersion(card.getId());
            record = entry -> {
                event.stamp(entry);
                entry.setSourceGraveyardEntryVersion(version);
            };
        } else if (candidate.sourcePermanent() != null) {
            Permanent asTriggered = new Permanent(candidate.sourcePermanent());
            record = entry -> {
                entry.setSourcePermanentSnapshot(asTriggered);
                event.stamp(entry);
            };
        }
        return new TriggeredAbilityRequest(candidate.ability(), card, candidate.sourcePermanent(),
                candidate.controllerId(), card.getName() + "'s ability", context, record);
    }

    /** What the effects that make an ability trigger an additional time judge of the damage of {@code match}. */
    private static TriggerCause cause(Match match) {
        List<TriggerCause.CombatDamageToPlayer> toPlayers = new ArrayList<>();
        List<TriggerCause.DamagedPermanent> damaged = new ArrayList<>();
        Set<UUID> damagedIds = new LinkedHashSet<>();
        for (Hit hit : match.hits()) {
            if (hit instanceof ToPermanent toPermanent) {
                if (damagedIds.add(toPermanent.target().getId())) {
                    damaged.add(new TriggerCause.DamagedPermanent(toPermanent.target(), null,
                            toPermanent.targetControllerId()));
                }
            } else if (match.combat()) {
                toPlayers.add(new TriggerCause.CombatDamageToPlayer(hit.sourceCard(), hit.sourceId(),
                        hit.sourceControllerId(), true));
            }
        }
        return new TriggerCause.Damage(toPlayers, damaged);
    }

    private static UUID shared(List<Hit> hits, Function<Hit, UUID> read) {
        UUID value = read.apply(hits.getFirst());
        return hits.stream().allMatch(hit -> Objects.equals(value, read.apply(hit))) ? value : null;
    }

    /** {@code permanent} as it is dealt the damage, with the keywords that matter for damage it deals (CR 608.2h). */
    private Permanent lastKnown(GameData gameData, Permanent permanent) {
        Permanent snapshot = new Permanent(permanent);
        Set<Keyword> keywords = EnumSet.noneOf(Keyword.class);
        for (Keyword keyword : GameQueryService.LAST_KNOWN_DAMAGE_KEYWORDS) {
            if (gameQueryService.hasKeyword(gameData, permanent, keyword)) {
                keywords.add(keyword);
            }
        }
        snapshot.setLastKnownKeywords(keywords);
        return snapshot;
    }
}
