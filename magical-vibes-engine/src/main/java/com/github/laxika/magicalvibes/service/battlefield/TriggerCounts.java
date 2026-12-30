package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.AdditionalCreatureDeathTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.AdditionalTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreatureEnteringDontCauseTriggersEffect;
import com.github.laxika.magicalvibes.model.effect.ETBDoubleTriggerEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggerCause;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * How many times an ability triggers (CR 603.2d): not at all while an effect keeps the event from causing abilities to
 * trigger, and additional times while an effect says so.
 */
@Component
@RequiredArgsConstructor
public class TriggerCounts {

    private final GameQueryService gameQueryService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final PredicateEvaluationService predicateEvaluationService;

    private StaticAbilitiesInForce staticAbilities() {
        return gameQueryService.staticAbilitiesInForce();
    }

    /**
     * Whether an entering creature is prevented from causing triggered abilities to trigger by a
     * {@link CreatureEnteringDontCauseTriggersEffect} naming every player's abilities whose types include creature
     * (Torpor Orb, Doorkeeper Thrull).
     */
    public boolean areCreatureETBTriggersSuppressed(GameData gameData, Card enteringCard) {
        if (!gameQueryService.wouldEnterAsCreature(gameData, enteringCharacteristics(gameData, enteringCard))) {
            return false;
        }
        return anyActiveTriggerSuppression(gameData, suppression ->
                suppression.event() == CreatureEnteringDontCauseTriggersEffect.Event.ENTERING
                        && suppression.appliesToEveryPlayersAbilities()
                        && (suppression.types().isEmpty() || suppression.types().contains(CardType.CREATURE)));
    }

    /**
     * The characteristics {@code enteringCard} has on the battlefield for an entry rule to judge: those its face-down
     * status lists when it entered face down (CR 708.2), else the card's.
     */
    private static Card enteringCharacteristics(GameData gameData, Card enteringCard) {
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            for (Permanent permanent : battlefield) {
                if (permanent.isFaceDown() && permanent.getCard().getId().equals(enteringCard.getId())) {
                    return PermanentCopierService.faceDownCopiableCard(permanent);
                }
            }
        }
        return enteringCard;
    }

    /**
     * Whether an entering permanent is prevented from causing triggered abilities to trigger by a
     * {@link CreatureEnteringDontCauseTriggersEffect} naming every player's abilities whose types it has, a creature
     * judged as it would enter (Torpor Orb, Doorkeeper Thrull, Hushbringer).
     */
    public boolean areArtifactOrCreatureETBTriggersSuppressed(GameData gameData, Card enteringCard) {
        if (!gameQueryService.anyStaticEffect(gameData, CreatureEnteringDontCauseTriggersEffect.class)) {
            return false;
        }
        Card entered = enteringCharacteristics(gameData, enteringCard);
        boolean creature = gameQueryService.wouldEnterAsCreature(gameData, entered);
        return anyActiveTriggerSuppression(gameData, suppression ->
                suppression.event() == CreatureEnteringDontCauseTriggersEffect.Event.ENTERING
                        && suppression.appliesToEveryPlayersAbilities()
                        && (suppression.types().isEmpty()
                        || suppression.types().stream().anyMatch(type -> type == CardType.CREATURE
                        ? creature : gameQueryService.hasCardType(entered, type))));
    }

    /**
     * Returns {@code true} if the given creature's death is prevented from causing triggered
     * abilities by a static effect such as Hushbringer. Last-known permanents in a simultaneous
     * death batch are included because one of them may be the source of the suppression, as they last existed: one
     * face down had no abilities (CR 708.2a), nor one that had lost them.
     */
    public boolean areCreatureDeathTriggersSuppressed(GameData gameData, Permanent dyingPermanent) {
        if (gameData == null || dyingPermanent == null) {
            return false;
        }
        boolean creatureInDeathBatch =
                gameData.leftAsCreature(dyingPermanent.getId());
        if (!creatureInDeathBatch && !gameQueryService.isCreature(gameData, dyingPermanent)) {
            return false;
        }
        Predicate<CardEffect> dying = effect -> effect instanceof CreatureEnteringDontCauseTriggersEffect suppression
                && suppression.event() == CreatureEnteringDontCauseTriggersEffect.Event.DYING;
        if (anyActiveTriggerSuppression(gameData, dying::test)) {
            return true;
        }
        return gameData.leavingTogether.values().stream()
                .filter(DepartureSnapshot::creature)
                .map(DepartureSnapshot::permanent)
                .filter(permanent -> !permanent.isFaceDown() && !gameData.losesAllAbilitiesByEffect(permanent))
                .anyMatch(permanent -> permanent.getCard().getStaticEffects().stream().anyMatch(dying));
    }

    /**
     * Returns whether entering permanents are prevented from causing triggered abilities of
     * permanents controlled by {@code abilityControllerId} to trigger by a
     * {@link CreatureEnteringDontCauseTriggersEffect} that names that player's abilities but not every player's
     * (Elesh Norn, Mother of Machines: its controller's opponents).
     */
    public boolean areOpponentPermanentETBTriggersSuppressed(GameData gameData, UUID abilityControllerId) {
        if (gameData == null || abilityControllerId == null) {
            return false;
        }
        return staticAbilities().all(gameData, CreatureEnteringDontCauseTriggersEffect.class).stream()
                .anyMatch(active -> active.effect().event() == CreatureEnteringDontCauseTriggersEffect.Event.ENTERING
                        && !active.effect().appliesToEveryPlayersAbilities()
                        && SubjectResolutionService.namesPlayer(gameData, active.permanent(), active.controllerId(),
                        abilityControllerId, active.effect().abilityControllers()));
    }

    /** Whether a {@link CreatureEnteringDontCauseTriggersEffect} in force matches {@code matches}. */
    private boolean anyActiveTriggerSuppression(GameData gameData,
                                                Predicate<CreatureEnteringDontCauseTriggersEffect> matches) {
        return staticAbilities().all(gameData, CreatureEnteringDontCauseTriggersEffect.class).stream()
                .anyMatch(active -> matches.test(active.effect()));
    }

    /**
     * Returns the number of extra times a triggered ability of a permanent controlled by
     * {@code sourceControllerId} should fire when {@code enteringPermanent} enters.
     */
    public int countETBExtraTriggers(GameData gameData, UUID sourceControllerId,
                                     UUID enteringControllerId, Card enteringPermanent) {
        if (gameData.playerBattlefields.get(sourceControllerId) == null) return 0;
        Permanent entering = gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> permanent.getCard().getId().equals(enteringPermanent.getId()))
                .findFirst().orElse(null);
        Card enteringCharacteristics = enteringPermanent;
        if (entering != null) {
            enteringCharacteristics = enteringPermanent.createRuntimeCopy();
            Set<CardType> effectiveTypes = gameQueryService.getEffectiveCardTypes(gameData, entering);
            enteringCharacteristics.setType(effectiveTypes.iterator().next());
            enteringCharacteristics.setAdditionalTypes(effectiveTypes);
            List<CardSubtype> effectiveSubtypes = new ArrayList<>(gameQueryService.effectiveCreatureSubtypes(gameData, entering));
            enteringPermanent.getSubtypes().stream()
                    .filter(subtype -> !subtype.isCreatureType())
                    .filter(subtype -> gameQueryService.hasEffectiveSubtype(gameData, entering, subtype))
                    .forEach(effectiveSubtypes::add);
            enteringCharacteristics.setSubtypes(effectiveSubtypes);
        }
        int count = 0;
        for (var active : staticAbilities().controlledBy(gameData, sourceControllerId, ETBDoubleTriggerEffect.class)) {
            ETBDoubleTriggerEffect etb = active.effect();
            if ((!etb.requiresEnteringControllerMatch() || sourceControllerId.equals(enteringControllerId))
                    && predicateEvaluationService.matchesCardPredicate(enteringCharacteristics, etb.predicate(), null, gameData)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Returns the number of additional times a triggered ability sourced by {@code triggeringPermanent} triggers
     * (CR 603.2d), {@code cause} being what caused it to trigger as the effects that judge one read it ({@code null}
     * when none does).
     */
    public int countAdditionalTriggeredAbilityTriggers(GameData gameData, UUID controllerId,
                                                        Permanent triggeringPermanent,
                                                        boolean attackTrigger,
                                                        TriggerCause cause) {
        if (controllerId == null || triggeringPermanent == null) return 0;
        int count = 0;
        // A creature its controller controls becoming the target, for an ability of a permanent that player controls.
        if (cause instanceof TriggerCause.BecameTarget target && target.target() != null
                && controllerId.equals(target.controllerId())) {
            count += countAdditionalTriggeredAbilityTriggersForAllyCreatureBecomesTarget(gameData,
                    target.controllerId(), target.target(), target.target());
        }
        boolean creatureDying = cause != null && cause.creatureDying();
        Map<UUID, List<Permanent>> staticSources = new HashMap<>();
        gameData.playerBattlefields.forEach((playerId, battlefield) ->
                staticSources.put(playerId, new ArrayList<>(battlefield)));
        // What left the battlefield together with the ability's source, noncreature permanents included, still counts for
        // a leaves-the-battlefield ability, which looks back to right before the event (CR 603.10a).
        if (!gameData.leavingTogether.isEmpty()) {
            Set<UUID> liveIds = staticSources.values().stream().flatMap(List::stream)
                    .map(Permanent::getId).collect(java.util.stream.Collectors.toSet());
            gameData.leavingTogether.forEach((id, leaving) -> {
                if (!liveIds.contains(id)) {
                    staticSources.computeIfAbsent(leaving.controllerId(), ignored -> new ArrayList<>())
                            .add(leaving.permanent());
                }
            });
        }
        for (Map.Entry<UUID, List<Permanent>> sources : staticSources.entrySet()) {
            UUID staticControllerId = sources.getKey();
            for (Permanent staticSource : sources.getValue()) {
                for (AdditionalTriggeredAbilityEffect additional : staticAbilities().of(gameData, staticSource,
                        staticControllerId, AdditionalTriggeredAbilityEffect.class)) {
                    if (additional.allyCreatureBecomesTarget()
                            || (additional.combatDamageToPlayerOnly()
                            && !matchesCombatDamageToPlayerTrigger(gameData, controllerId, cause))
                            || (additional.attackOnly()
                            && (!attackTrigger
                            || (additional.controllerAttackersOnly()
                            && !staticControllerId.equals(gameData.activePlayerId))))
                            || (additional.instantSorceryCastOrCopyOnly()
                            && !matchesInstantSorceryCastOrCopy(cause, staticControllerId))
                            || (additional.permanentTurnsFaceUpOnly()
                            && !(cause instanceof TriggerCause.TurnedFaceUp))
                            || (additional.drawCauseOnly() && !(cause instanceof TriggerCause.Drew))
                            || (additional.controlledCreatureDealtDamageOnly()
                            && !controlledCreatureWasDealtDamage(gameData, controllerId, cause))
                            || (!additional.allControllers() && !staticControllerId.equals(controllerId))
                            || (!additional.includeSourcePermanent()
                            && staticSource.getId().equals(triggeringPermanent.getId()))) {
                        continue;
                    }
                    FilterContext filterContext = FilterContext.of(gameData)
                            .withSourceControllerId(staticControllerId)
                            .withSourcePermanentId(staticSource.getId())
                            .withSourcePermanentSnapshot(staticSource);
                    if (creatureDying) {
                        filterContext = filterContext
                                .withTriggeringPermanentId(triggeringPermanent.getId())
                                .withTriggeringPermanentControllerId(controllerId);
                    }
                    if (predicateEvaluationService.matchesPermanentPredicate(
                            triggeringPermanent, additional.sourcePredicate(), filterContext)
                            && (additional.condition() == null
                            || conditionEvaluationService.isMet(gameData, additional.condition(),
                            ConditionContext.forStaticEffect(staticSource, staticControllerId)))) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    /**
     * Whether {@code cause} is combat damage a creature {@code controllerId} controls dealt to a player: the source as
     * it is now, or its card once it has left, and its controller as it dealt the damage, or as it is now when the
     * cause didn't record one.
     */
    private boolean matchesCombatDamageToPlayerTrigger(GameData gameData, UUID controllerId, TriggerCause cause) {
        return cause instanceof TriggerCause.Damage damage && damage.combatDamageToPlayer().stream()
                .anyMatch(toPlayer -> isDealtByCreatureOf(gameData, controllerId, toPlayer));
    }

    private boolean isDealtByCreatureOf(GameData gameData, UUID controllerId,
                                        TriggerCause.CombatDamageToPlayer toPlayer) {
        if (!toPlayer.creatureSource()) {
            return controllerId.equals(toPlayer.sourceControllerId());
        }
        if (toPlayer.sourceControllerId() == null) {
            Permanent source = gameQueryService.findPermanentById(gameData, toPlayer.sourcePermanentId());
            return source != null
                    && gameQueryService.isCreature(gameData, source)
                    && controllerId.equals(gameQueryService.findPermanentController(gameData, source.getId()));
        }
        return controllerId.equals(toPlayer.sourceControllerId())
                && sourceIsCreature(gameData, toPlayer.sourceCard(), toPlayer.sourcePermanentId());
    }

    /** Whether {@code cause} is damage dealt to a creature {@code controllerId} controls. */
    private boolean controlledCreatureWasDealtDamage(GameData gameData, UUID controllerId, TriggerCause cause) {
        if (controllerId == null || !(cause instanceof TriggerCause.Damage damage)) return false;
        return damage.damaged().stream().anyMatch(damaged -> isControlledCreature(gameData, controllerId,
                damaged.permanent() != null ? damaged.permanent()
                        : damaged.permanentId() == null ? null : gameQueryService.findPermanentById(gameData, damaged.permanentId()),
                damaged.controllerId()));
    }

    private boolean sourceIsCreature(GameData gameData, Card sourceCard, UUID sourcePermanentId) {
        Permanent source = sourcePermanentId == null ? null : gameQueryService.findPermanentById(gameData, sourcePermanentId);
        return source != null ? gameQueryService.isCreature(gameData, source)
                : sourceCard != null && sourceCard.hasType(CardType.CREATURE);
    }

    private boolean isControlledCreature(GameData gameData, UUID controllerId,
                                         Permanent permanent, UUID capturedControllerId) {
        if (permanent == null || !gameQueryService.isCreature(gameData, permanent)) return false;
        UUID actualControllerId = capturedControllerId != null
                ? capturedControllerId : gameQueryService.findPermanentController(gameData, permanent.getId());
        return controllerId.equals(actualControllerId);
    }

    private boolean matchesInstantSorceryCastOrCopy(TriggerCause cause, UUID controllerId) {
        return cause instanceof TriggerCause.SpellCastOrCopied spell
                && controllerId.equals(spell.playerId())
                && isInstantOrSorcery(spell.spell());
    }

    private boolean isInstantOrSorcery(Card card) {
        return card != null && (card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY));
    }

    /**
     * Returns the number of additional copies for a triggered ability caused by a creature you
     * control becoming the target of a spell or ability.
     */
    public int countAdditionalTriggeredAbilityTriggersForAllyCreatureBecomesTarget(
            GameData gameData, UUID creatureControllerId, Permanent targetCreature,
            Permanent triggeringPermanent) {
        if (creatureControllerId == null || targetCreature == null || triggeringPermanent == null
                || !targetCreature.getCard().hasType(CardType.CREATURE)) {
            return 0;
        }

        int count = 0;
        for (var active : staticAbilities().controlledBy(gameData, creatureControllerId,
                AdditionalTriggeredAbilityEffect.class)) {
            Permanent staticSource = active.permanent();
            AdditionalTriggeredAbilityEffect additional = active.effect();
            if (staticSource == null || !additional.allyCreatureBecomesTarget()
                    || (!additional.includeSourcePermanent()
                    && staticSource.getId().equals(triggeringPermanent.getId()))) {
                continue;
            }
            FilterContext filterContext = FilterContext.of(gameData)
                    .withSourceControllerId(creatureControllerId)
                    .withSourcePermanentId(staticSource.getId())
                    .withSourcePermanentSnapshot(staticSource);
            if (predicateEvaluationService.matchesPermanentPredicate(
                    triggeringPermanent, additional.sourcePredicate(), filterContext)
                    && (additional.condition() == null
                    || conditionEvaluationService.isMet(gameData, additional.condition(),
                    ConditionContext.forStaticEffect(staticSource, creatureControllerId)))) {
                count++;
            }
        }
        return count;
    }

    /**
     * Returns the number of additional copies for a triggered ability caused by a creature dying.
     * Sources that are dying simultaneously are included because their static abilities apply to
     * the event using last-known information.
     */
    public int countAdditionalCreatureDeathTriggeredAbilityTriggers(GameData gameData, UUID controllerId,
                                                                      Permanent triggeringPermanent) {
        if (controllerId == null || triggeringPermanent == null) return 0;

        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceControllerId(controllerId);
        Set<UUID> checkedSources = new HashSet<>();
        int count = 0;

        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield != null) {
            for (Permanent staticSource : battlefield) {
                if (!checkedSources.add(staticSource.getId())) continue;
                count += countAdditionalCreatureDeathEffects(staticSource, triggeringPermanent,
                        filterContext.withSourcePermanentSnapshot(staticSource)
                                .withSourcePermanentId(staticSource.getId()));
            }
        }

        for (DepartureSnapshot leaving : gameData.leavingTogether.values()) {
            Permanent staticSource = leaving.permanent();
            if (!controllerId.equals(leaving.controllerId())
                    && !(staticSource.isAttached()
                    && triggeringPermanent.getId().equals(staticSource.getAttachedTo()))) continue;
            if (!checkedSources.add(staticSource.getId())) continue;
            count += countAdditionalCreatureDeathEffects(staticSource, triggeringPermanent,
                    filterContext.withSourcePermanentSnapshot(staticSource)
                            .withSourcePermanentId(staticSource.getId()));
        }

        // An Equipment or Aura grants its creature-death effect to the creature it is attached to, whoever
        // controls the attachment (Masamune controlled by an opponent still doubles its equipped creature's death triggers).
        for (List<Permanent> otherBattlefield : gameData.playerBattlefields.values()) {
            for (Permanent staticSource : otherBattlefield) {
                if (!staticSource.isAttached() || !triggeringPermanent.getId().equals(staticSource.getAttachedTo())) continue;
                if (!checkedSources.add(staticSource.getId())) continue;
                count += countAdditionalCreatureDeathEffects(staticSource, triggeringPermanent,
                        filterContext.withSourcePermanentSnapshot(staticSource)
                                .withSourcePermanentId(staticSource.getId()));
            }
        }
        return count;
    }

    /**
     * Returns the number of additional copies for a creature-death trigger from an emblem. An
     * attached source applies when its equipped creature is controlled by the emblem's controller,
     * including when the source or host is dying simultaneously.
     */
    public int countAdditionalCreatureDeathTriggeredAbilityTriggersForEmblem(GameData gameData,
                                                                               UUID controllerId) {
        if (controllerId == null) return 0;

        Set<UUID> checkedSources = new HashSet<>();
        int count = 0;
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            for (Permanent staticSource : battlefield) {
                if (!checkedSources.add(staticSource.getId())) continue;
                count += countAdditionalEmblemCreatureDeathEffects(gameData, controllerId, staticSource);
            }
        }
        for (DepartureSnapshot leaving : gameData.leavingTogether.values()) {
            if (!checkedSources.add(leaving.permanentId())) continue;
            count += countAdditionalEmblemCreatureDeathEffects(gameData, controllerId, leaving.permanent());
        }
        return count;
    }

    /**
     * The additional-trigger statics ({@link AdditionalCreatureDeathTriggerEffect}) {@code staticSource} has: none when it
     * is face down (CR 708.2a) or lost its printed abilities (CR 613.1f), whether to a resolved effect or a static one.
     */
    private int countAdditionalCreatureDeathEffects(Permanent staticSource, Permanent triggeringPermanent,
                                                     FilterContext filterContext) {
        int count = 0;
        for (AdditionalCreatureDeathTriggerEffect additional : staticAbilities().of(filterContext.gameData(),
                staticSource, filterContext.sourceControllerId(), AdditionalCreatureDeathTriggerEffect.class)) {
            if (predicateEvaluationService.matchesPermanentPredicate(
                            triggeringPermanent, additional.sourcePredicate(), filterContext)) {
                count++;
            }
        }
        return count;
    }

    private int countAdditionalEmblemCreatureDeathEffects(GameData gameData, UUID controllerId,
                                                            Permanent staticSource) {
        if (!staticSource.isAttached()) {
            return 0;
        }

        Permanent equippedCreature = gameQueryService.findPermanentById(gameData, staticSource.getAttachedTo());
        if (equippedCreature == null) {
            DepartureSnapshot leaving = gameData.leavingTogether.get(staticSource.getAttachedTo());
            equippedCreature = leaving != null && leaving.creature() ? leaving.permanent() : null;
        }
        if (equippedCreature == null || !gameQueryService.isCreature(gameData, equippedCreature)
                || gameData.losesAllAbilitiesByEffect(equippedCreature)) return 0;

        UUID equippedCreatureController = gameData.findControllerOf(equippedCreature);
        if (equippedCreatureController == null) {
            equippedCreatureController = gameData.controllerAsItLeft(equippedCreature.getId());
        }
        if (!controllerId.equals(equippedCreatureController)) return 0;

        return (int) staticAbilities().of(gameData, staticSource, AdditionalCreatureDeathTriggerEffect.class).stream()
                .filter(AdditionalCreatureDeathTriggerEffect::includeOwnedEmblemTriggers)
                .count();
    }
}
