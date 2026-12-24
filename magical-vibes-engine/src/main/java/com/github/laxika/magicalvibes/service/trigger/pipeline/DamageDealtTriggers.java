package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent.Hit;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent.ToPermanent;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent.ToPlayer;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Per;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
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

    /**
     * What an ability watches, in the order the abilities one event triggers for one recipient are put on the stack
     * where no player is asked for an order.
     */
    enum Watch {
        ENCHANTED_PLAYER(true), YOU(false), OPPONENT(true), PLAYER(false), YOU_OR_YOUR_PERMANENT(true),
        PERMANENT_YOU_CONTROL(true), WATCHED_BY_SOURCE(true), ATTACHED(true), THIS(false),
        OPPONENTS_PERMANENT(false), ANY_PERMANENT(false), EXCESS(true);

        /**
         * Whether the combat damage step puts the ability on the stack below those that its state-based actions
         * trigger, instead of above them.
         */
        final boolean belowDeaths;

        Watch(boolean belowDeaths) {
            this.belowDeaths = belowDeaths;
        }

        private static Watch of(TriggerCandidate candidate, DamageDealtTrigger trigger) {
            Recipient recipient = trigger.recipient();
            if (trigger.excess()) {
                return EXCESS;
            }
            if (recipient.player() != null) {
                return switch (recipient.player()) {
                    case ENCHANTED -> ENCHANTED_PLAYER;
                    case YOU -> recipient.relation() == null ? YOU : YOU_OR_YOUR_PERMANENT;
                    case OPPONENT -> OPPONENT;
                    case ANY -> PLAYER;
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

    /** An ability the damage {@code hits} triggers once; {@code recipientOrder} is the place of the first recipient. */
    record Match(TriggerCandidate candidate, DamageDealtTrigger trigger, Watch watch, List<Hit> hits, boolean combat,
                 int recipientOrder) {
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
            List<UUID> recipients = hits.stream().map(Hit::recipientId).distinct().toList();
            List<Match> matches = new ArrayList<>();
            for (TriggerCandidate candidate : candidates) {
                for (TriggerCondition condition : candidate.ability().conditions()) {
                    if (condition.trigger() instanceof DamageDealtTrigger trigger
                            && trigger.kind().covers(combat)
                            && (candidate.functionsAnywhere() || condition.zones().functionsIn(candidate.zone()))) {
                        for (List<Hit> group : groups(gameData, candidate, trigger, hits)) {
                            matches.add(new Match(candidate, trigger, Watch.of(candidate, trigger), group,
                                    combat, recipients.indexOf(group.getFirst().recipientId())));
                        }
                    }
                }
            }
            matches.sort(Comparator.comparingInt(Match::recipientOrder).thenComparing(Match::watch));
            return matches;
        });
    }

    /** The hits that match {@code trigger} of {@code candidate}, one list for each time the ability triggers. */
    private Collection<List<Hit>> groups(GameData gameData, TriggerCandidate candidate, DamageDealtTrigger trigger,
                                         List<Hit> hits) {
        Map<Object, List<Hit>> groups = new LinkedHashMap<>();
        for (Hit hit : hits) {
            if (amount(trigger, hit) > 0 && recipientMatches(gameData, candidate, trigger.recipient(), hit)
                    && sourceMatches(gameData, candidate, trigger.source(), hit)) {
                Object key = switch (trigger.per()) {
                    case SOURCE_AND_RECIPIENT -> List.of(sourceKey(hit), hit.recipientId());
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
                    case ANY -> true;
                };
                yield related && (recipient.playerFilter() == null || targetLegalityService.matchesPlayerPredicate(
                        gameData, controllerId, playerId, recipient.playerFilter(),
                        source == null ? null : source.getId(), null, candidate.ability().gainLink()));
            }
            case ToPermanent toPermanent -> {
                Permanent damaged = toPermanent.target();
                boolean related = recipient.relation() != null && switch (recipient.relation()) {
                    // "This" of a delayed ability is the permanent it is about (CR 603.7c).
                    case THIS -> damaged.getId().equals(candidate.delayed() != null
                            ? candidate.delayed().watchedPermanentId() : source == null ? null : source.getId());
                    case ENCHANTED -> source != null && damaged.getId().equals(source.getAttachedTo());
                    case YOU_CONTROL -> controllerId.equals(toPermanent.targetControllerId());
                    case OPPONENT_CONTROLS -> toPermanent.targetControllerId() != null
                            && !controllerId.equals(toPermanent.targetControllerId());
                    default -> true;
                };
                yield related && (recipient.permanent() == null
                        || filterMatches(gameData, candidate, recipient.permanent(), damaged));
            }
        };
    }

    private boolean sourceMatches(GameData gameData, TriggerCandidate candidate, DamageDealtTrigger.Source source,
                                  Hit hit) {
        if (!source.filtered()) {
            return true;
        }
        if (hit.sourceId() != null) {
            return source.permanent() != null && filterMatches(gameData, candidate, source.permanent(),
                    hit.sourcePermanent() != null ? hit.sourcePermanent() : new Permanent(hit.sourceCard()));
        }
        return source.spell() != null && hit.dealtBySpell()
                && predicateEvaluationService.matchesCardPredicateForAbility(hit.sourceCard(), source.spell(),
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
        int damage = hits.stream().mapToInt(hit -> amount(match.trigger(), hit)).sum();
        // Of damage by several sources, "that source" and "that source's controller" are what they all share, if anything.
        UUID sourceId = shared(hits, Hit::sourceId);
        UUID sourceControllerId = shared(hits, Hit::sourceControllerId);
        Card card = candidate.sourceCard();
        Permanent source = candidate.sourcePermanent();
        ConditionContext context = (source != null ? ConditionContext.forPermanent(source, candidate.controllerId())
                : ConditionContext.forCard(card, candidate.controllerId())).withEventValue(damage);
        TriggerRecord record;
        if (match.watch() == Watch.THIS) {
            context = context.withTargetId(sourceControllerId).withTriggeringPermanentId(sourceId);
            Permanent asDamaged = lastKnown(gameData, source);
            record = entry -> {
                entry.setEventValue(damage);
                entry.setTriggeringPermanentId(sourceId);
                entry.setTriggeringPermanentControllerId(sourceControllerId);
                entry.setSourcePermanentSnapshot(asDamaged);
            };
        } else if (hits.getFirst() instanceof ToPermanent damaged) {
            context = context.withTargetId(damaged.target().getId())
                    .withTriggeringPermanentId(damaged.target().getId());
            record = damagedPermanentRecord(gameData, damaged, damage);
        } else {
            UUID playerId = ((ToPlayer) hits.getFirst()).playerId();
            context = context.withTargetId(playerId).withTriggeringPermanentId(sourceId);
            record = entry -> {
                entry.setNonTargeting(true);
                entry.setTargetId(playerId);
                entry.setEventValue(damage);
                entry.setTriggeringPlayerId(playerId);
                entry.setAttackedTargetId(playerId);
                entry.setTriggeringPermanentId(sourceId);
                entry.setTriggeringPermanentControllerId(sourceControllerId);
            };
        }
        if (!conditionEvaluationService.eventConditionMet(gameData, candidate.ability(), context)) {
            return;
        }
        if (stackService.put(gameData, request(gameData, candidate, context, record).withCause(cause(match)))) {
            gameLogService.append(gameData, GameLog.abilityTriggers(card));
        }
    }

    /**
     * The damaged permanent as the triggering permanent and "that creature" (CR 115.10a): its card, its controller as it
     * was dealt the damage, its power, and its last known information with the damage keywords it had ("it deals that
     * much damage", CR 608.2h).
     */
    private TriggerRecord damagedPermanentRecord(GameData gameData, ToPermanent damaged, int damage) {
        Permanent permanent = damaged.target();
        Permanent asDamaged = lastKnown(gameData, permanent);
        int power = gameQueryService.getEffectivePower(gameData, permanent);
        return entry -> {
            entry.setNonTargeting(true);
            entry.setTargetId(permanent.getId());
            entry.setEventValue(damage);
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
