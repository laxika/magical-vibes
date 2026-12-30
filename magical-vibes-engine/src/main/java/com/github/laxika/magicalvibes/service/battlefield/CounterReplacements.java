package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterCause;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PlayerCounterType;
import com.github.laxika.magicalvibes.model.effect.AddOnePlusOneCountersEffect;
import com.github.laxika.magicalvibes.model.effect.CantHaveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CounterLimitEffect;
import com.github.laxika.magicalvibes.model.effect.CounterReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.CountersCantBePlacedEffect;
import com.github.laxika.magicalvibes.model.effect.EnergyCounterReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.MeliraPoisonReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerCantGetPoisonCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ProliferateReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.StunCountersCantBeRemovedFromOpponentsPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.MaroGoneNutsSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * How many counters are put on a permanent or a player once the effects that change the number have applied, and which
 * counters a permanent or player can't have, get or lose.
 */
@Component
@RequiredArgsConstructor
public class CounterReplacements {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;

    private StaticAbilitiesInForce staticAbilities() {
        return gameQueryService.staticAbilitiesInForce();
    }

    /**
     * Returns {@code true} if the permanent cannot have counters placed on it,
     * either from its own static effects or from effects granted by other permanents.
     */
    public boolean cantHaveCounters(GameData gameData, Permanent permanent) {
        return cantHaveCountersForController(gameData, permanent, null);
    }

    /**
     * Returns {@code true} if the permanent has a stun counter that an opponent's
     * {@link StunCountersCantBeRemovedFromOpponentsPermanentsEffect} keeps on it: the stun
     * replacement (CR 122.1d) can't remove it, so the permanent stays tapped, and no effect or cost
     * removes or moves it (Fear of Sleep Paralysis rulings).
     */
    public boolean stunCountersLocked(GameData gameData, Permanent permanent) {
        if (permanent.getCounterCount(CounterType.STUN) <= 0) {
            return false;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
        return staticAbilities().all(gameData, StunCountersCantBeRemovedFromOpponentsPermanentsEffect.class).stream()
                .anyMatch(active -> !active.controllerId().equals(controllerId));
    }

    /**
     * How many of {@code permanent}'s counters of {@code kind} can be removed: none of the stun counters
     * {@link #stunCountersLocked} keeps on it. A cost that would need those counters can't be paid with them
     * (CR 118.3), and an effect can't choose to remove them.
     */
    public int removableCounterCount(GameData gameData, Permanent permanent, CounterType kind) {
        return kind == CounterType.STUN && stunCountersLocked(gameData, permanent) ? 0 : permanent.getCounterCount(kind);
    }

    /** How many counters of any kind can be removed from {@code permanent} ({@link #removableCounterCount}). */
    public int removableCounterTotal(GameData gameData, Permanent permanent) {
        return removableCounterKinds(gameData, permanent, 1).stream()
                .mapToInt(kind -> removableCounterCount(gameData, permanent, kind))
                .sum();
    }

    /**
     * The kinds of counter {@code permanent} has at least {@code count} removable ones of
     * ({@link #removableCounterCount}), in {@link CounterType} order: what "remove {@code count} counters of any one
     * kind from it" may remove.
     */
    public List<CounterType> removableCounterKinds(GameData gameData, Permanent permanent, int count) {
        return Arrays.stream(CounterType.values())
                .filter(kind -> kind != CounterType.ANY && kind != CounterType.SILVER)
                .filter(kind -> removableCounterCount(gameData, permanent, kind) >= Math.max(1, count))
                .toList();
    }

    /**
     * Whether {@code count} counters of {@code kind} can be removed from {@code permanent} ("remove two oil counters
     * from it" can't remove one), of any one kind for {@link CounterType#ANY}.
     */
    public boolean hasCountersToRemove(GameData gameData, Permanent permanent, CounterType kind, int count) {
        return kind == CounterType.ANY
                ? !removableCounterKinds(gameData, permanent, count).isEmpty()
                : removableCounterCount(gameData, permanent, kind) >= count;
    }

    public boolean cantHaveCountersForController(GameData gameData, Permanent permanent, UUID controllerId) {
        if (staticAbilities().ownOf(gameData, permanent, controllerId != null ? controllerId
                : gameQueryService.findPermanentController(gameData, permanent.getId()), CantHaveCountersEffect.class).stream()
                .anyMatch(effect -> cantHaveCountersOfKind(effect, null)
                        && effect.subject() instanceof PermanentSubject.Source)) {
            return true;
        }
        if (gameQueryService.hasAttachmentRestriction(gameData, permanent, CantHaveCountersEffect.class)) return true;
        GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonusForController(gameData, permanent, controllerId);
        if (bonus.grantedEffects().stream().anyMatch(effect -> cantHaveCountersOfKind(effect, null))) {
            return true;
        }
        if (gameData.hasFloatingEffectOnPermanent(permanent.getId(),
                com.github.laxika.magicalvibes.model.effect.CantGetCountersEffect.class)) {
            return true;
        }
        // Solemnity: "Counters can't be put on artifacts, creatures, enchantments, or lands."
        // Planeswalkers (that aren't also one of those types) are unaffected and still get loyalty.
        return gameQueryService.anyStaticEffect(gameData, CountersCantBePlacedEffect.class)
                && isArtifactCreatureEnchantmentOrLand(gameData, permanent, bonus);
    }

    /** Whether a resolution's {@code CantGetCountersEffect} keeps {@code playerId} from getting counters (Suncleanser). */
    private static boolean playerCountersLocked(GameData gameData, UUID playerId) {
        return gameData.floatingEffectsOfTypes(
                        com.github.laxika.magicalvibes.model.effect.CantGetCountersEffect.class).stream()
                .anyMatch(lock -> playerId.equals(lock.affectedPlayerId()));
    }

    /**
     * Whether {@code playerId} can't get counters of any kind: players can't get counters (Solemnity), or a
     * resolution's {@code CantGetCountersEffect} says that player can't (Suncleanser). Every player counter path asks
     * it before a counter is put on the player.
     */
    public boolean playerCantGetCounters(GameData gameData, UUID playerId) {
        return playersCantGetCounters(gameData) || playerId != null && playerCountersLocked(gameData, playerId);
    }

    private boolean isArtifactCreatureEnchantmentOrLand(
            GameData gameData, Permanent permanent, GameQueryService.StaticBonus bonus) {
        return gameQueryService.hasEffectiveCardType(permanent, bonus, CardType.ARTIFACT)
                || gameQueryService.isCreatureWithBonus(gameData, permanent, bonus)
                || gameQueryService.hasEffectiveCardType(permanent, bonus, CardType.ENCHANTMENT)
                || gameQueryService.hasEffectiveCardType(permanent, bonus, CardType.LAND);
    }

    /**
     * Returns {@code true} if the permanent cannot have -1/-1 counters placed on it,
     * from effects granted by other permanents (e.g. Melira, Sylvok Outcast).
     */
    public boolean cantHaveMinusOneMinusOneCounters(GameData gameData, Permanent permanent) {
        // A rule of another permanent's static ability (Melira) is a non-ability effect among the granted ones, kept
        // through the recipient's losing its abilities.
        return gameQueryService.computeStaticBonus(gameData, permanent).grantedEffects().stream()
                .anyMatch(effect -> cantHaveCountersOfKind(effect, CounterType.MINUS_ONE_MINUS_ONE));
    }

    /**
     * Whether {@code effect} is a {@link CantHaveCountersEffect} for counters of {@code counterType} ({@code null}: the
     * restriction on every kind).
     */
    private static boolean cantHaveCountersOfKind(CardEffect effect, CounterType counterType) {
        return effect instanceof CantHaveCountersEffect restriction && restriction.counterType() == counterType;
    }

    /**
     * Returns {@code true} if the permanent cannot have +1/+1 counters placed on it, including
     * blanket counter locks and effects granted by other permanents.
     */
    public boolean cantHavePlusOnePlusOneCounters(GameData gameData, Permanent permanent) {
        return cantHavePlusOnePlusOneCountersForController(gameData, permanent, null);
    }

    /**
     * Controller-aware form used while a permanent is entering the battlefield, before its
     * battlefield controller can be resolved from the game state.
     */
    public boolean cantHavePlusOnePlusOneCounters(
            GameData gameData, Permanent permanent, UUID controllerId) {
        return cantHavePlusOnePlusOneCountersForController(gameData, permanent, controllerId);
    }

    private boolean cantHavePlusOnePlusOneCountersForController(
            GameData gameData, Permanent permanent, UUID controllerId) {
        if (cantHaveCountersForController(gameData, permanent, controllerId)) {
            return true;
        }
        if (staticAbilities().ownOf(gameData, permanent, gameQueryService.findPermanentController(gameData, permanent.getId()),
                        CantHaveCountersEffect.class).stream()
                .anyMatch(effect -> cantHaveCountersOfKind(effect, CounterType.PLUS_ONE_PLUS_ONE)
                        && effect.subject() instanceof PermanentSubject.Source)) {
            return true;
        }
        UUID recipientController = controllerId != null ? controllerId
                : gameQueryService.findPermanentController(gameData, permanent.getId());
        if (recipientController != null && gameQueryService.isCreature(gameData, permanent)) {
            if (staticAbilities().all(gameData, CantHaveCountersEffect.class).stream()
                    .anyMatch(active -> active.effect().counterType() == CounterType.PLUS_ONE_PLUS_ONE
                            && active.effect().subject() instanceof PermanentSubject.ControlledBy
                            && gameQueryService.staticSubjectNames(gameData, active.permanent(), active.controllerId(),
                            recipientController, permanent, active.effect().subject()))) {
                return true;
            }
        }
        GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonusForController(gameData, permanent, controllerId);
        return bonus.grantedEffects().stream()
                .anyMatch(effect -> cantHaveCountersOfKind(effect, CounterType.PLUS_ONE_PLUS_ONE));
    }

    private int replaceCounters(GameData gameData, UUID controllerId, CounterType counterType,
                                int count, boolean affectedPermanentIsCreature,
                                boolean affectedPermanentIsArtifact, Permanent affectedPermanent,
                                boolean affectedPermanentIsEntering) {
        return replaceCounters(gameData, controllerId, counterType, count,
                affectedPermanentIsCreature, affectedPermanentIsArtifact, affectedPermanent,
                affectedPermanentIsEntering, CounterCause.EFFECT);
    }

    private int replaceCounters(GameData gameData, UUID controllerId, CounterType counterType,
                                int count, boolean affectedPermanentIsCreature,
                                boolean affectedPermanentIsArtifact, Permanent affectedPermanent,
                                boolean affectedPermanentIsEntering, CounterCause cause) {
        if (count <= 0 || controllerId == null) {
            return count;
        }
        int result = count;
        for (var active : staticAbilities().controlledBy(gameData, controllerId, CounterReplacementEffect.class)) {
            CounterReplacementEffect replacement = active.effect();
            Permanent source = active.permanent();
            if (source == null) {
                continue;
            }
            boolean applies;
            if (replacement instanceof AddOnePlusOneCountersEffect placement) {
                applies = placementReplacementApplies(gameData, placement, source, controllerId,
                        affectedPermanent, controllerId, null, counterType,
                        affectedPermanentIsCreature, affectedPermanentIsArtifact, cause);
            } else {
                applies = replacement.replacesCountersPutBy(cause)
                        && !replacement.appliesToAllPermanents()
                        && replacement.appliesTo(counterType, affectedPermanentIsCreature,
                        affectedPermanentIsArtifact, source, affectedPermanent);
            }
            if (applies) {
                result = MaroGoneNutsSupport.apply(gameQueryService, gameData, replacement, replacement.replace(counterType, result));
            }
        }
        result = applyOtherPlayersPlacementReplacements(gameData, controllerId, affectedPermanent, counterType,
                result, affectedPermanentIsCreature, affectedPermanentIsArtifact);
        for (CardEffect effect : playerGrantedPlusOneReplacements(gameData, controllerId, null, counterType,
                affectedPermanent, affectedPermanentIsCreature, affectedPermanentIsArtifact)) {
            result = MaroGoneNutsSupport.apply(
                    gameQueryService, gameData, effect, ((CounterReplacementEffect) effect).replace(counterType, result));
        }
        result = applyGlobalCounterReplacements(gameData, counterType, result,
                affectedPermanentIsCreature, affectedPermanentIsArtifact);
        result = applyPlanarCounterReplacements(gameData, controllerId, counterType, result,
                affectedPermanent, affectedPermanentIsCreature, affectedPermanentIsArtifact);
        if (affectedPermanentIsEntering) {
            result = applyEnteringPermanentReplacements(gameData, controllerId, null, counterType, result,
                    affectedPermanent);
        }
        return limitCounters(gameData, affectedPermanent, controllerId, counterType, result);
    }

    /**
     * Whether a counter-placement replacement applies to counters {@code placingPlayerId} puts on {@code affected}, a
     * permanent {@code affectedControllerId} controls or will control as it enters: the kind, the permanents it names
     * (judged against its source and the source's controller) and who puts them. A placement that names no player is
     * put by the affected permanent's controller (Vorinclex's and Halving Season's rulings). {@code creature} and
     * {@code artifact} are the placement's own reads of the affected permanent: layered on the battlefield, printed as
     * it enters.
     */
    private boolean placementReplacementApplies(GameData gameData, AddOnePlusOneCountersEffect replacement,
                                                Permanent source, UUID sourceControllerId, Permanent affected,
                                                UUID affectedControllerId, UUID placingPlayerId,
                                                CounterType counterType, boolean creature, boolean artifact) {
        return placementReplacementApplies(gameData, replacement, source, sourceControllerId, affected,
                affectedControllerId, placingPlayerId, counterType, creature, artifact, CounterCause.EFFECT);
    }

    /**
     * Whether a counter-placement replacement applies to this placement, whose counters are put for {@code cause}.
     */
    private boolean placementReplacementApplies(GameData gameData, AddOnePlusOneCountersEffect replacement,
                                                Permanent source, UUID sourceControllerId, Permanent affected,
                                                UUID affectedControllerId, UUID placingPlayerId,
                                                CounterType counterType, boolean creature, boolean artifact,
                                                CounterCause cause) {
        if (replacement.permanents() == null || !replacement.replacesKind(counterType)
                || !replacement.replacesCountersPutBy(cause)) {
            return false;
        }
        UUID placer = placingPlayerId != null ? placingPlayerId : affectedControllerId;
        return replacement.acceptsPlacer(sourceControllerId, placer)
                && placementAffects(gameData, replacement.permanents(), source, sourceControllerId, affected,
                affectedControllerId, creature, artifact);
    }

    /**
     * Judges a counter-placement replacement's permanents: type and control from the placement's own reads, subtypes
     * from the layered board (printed for a permanent that is entering), any other leaf through
     * {@link PredicateEvaluationService}.
     */
    private boolean placementAffects(GameData gameData, PermanentPredicate predicate, Permanent source,
                                     UUID sourceControllerId, Permanent affected, UUID affectedControllerId,
                                     boolean creature, boolean artifact) {
        return switch (predicate) {
            case PermanentTruePredicate ignored -> true;
            case PermanentIsCreaturePredicate ignored -> creature;
            case PermanentIsArtifactPredicate ignored -> artifact;
            case PermanentControlledBySourceControllerPredicate ignored ->
                    sourceControllerId != null && sourceControllerId.equals(affectedControllerId);
            case PermanentIsSourceCardPredicate ignored ->
                    source != null && affected != null && source.getId().equals(affected.getId());
            case PermanentHasSubtypePredicate has ->
                    affected != null && gameQueryService.hasEffectiveSubtype(gameData, affected, has.subtype());
            case PermanentHasAnySubtypePredicate any -> affected != null
                    && any.subtypes().stream().anyMatch(subtype -> gameQueryService.hasEffectiveSubtype(gameData, affected, subtype));
            case PermanentAllOfPredicate all -> all.predicates().stream().allMatch(part -> placementAffects(
                    gameData, part, source, sourceControllerId, affected, affectedControllerId, creature, artifact));
            case PermanentAnyOfPredicate any -> any.predicates().stream().anyMatch(part -> placementAffects(
                    gameData, part, source, sourceControllerId, affected, affectedControllerId, creature, artifact));
            case PermanentNotPredicate not -> !placementAffects(gameData, not.predicate(), source, sourceControllerId,
                    affected, affectedControllerId, creature, artifact);
            default -> affected != null && predicateEvaluationService.matchesPermanentPredicate(gameData, affected,
                    predicate);
        };
    }

    /**
     * The counter-placement replacements of other players' permanents that apply to a placement on a permanent
     * {@code controllerId} controls, put by that player (an opponent's "if an opponent would put"), in turn order.
     */
    private int applyOtherPlayersPlacementReplacements(GameData gameData, UUID controllerId, Permanent affected,
                                                       CounterType counterType, int count, boolean creature,
                                                       boolean artifact) {
        if (count <= 0) {
            return count;
        }
        int result = count;
        for (var active : staticAbilities().all(gameData, AddOnePlusOneCountersEffect.class)) {
            if (active.permanent() != null && !Objects.equals(active.controllerId(), controllerId)
                    && placementReplacementApplies(gameData, active.effect(), active.permanent(), active.controllerId(),
                    affected, controllerId, null, counterType, creature, artifact)) {
                result = MaroGoneNutsSupport.apply(gameQueryService, gameData, active.effect(),
                        active.effect().replace(counterType, result));
            }
        }
        return result;
    }

    /**
     * The counter-placement replacements the affected permanent's controller was granted until end of turn (Prairie
     * Dog): that player is their "you", and they outlive the permanent that granted them.
     */
    private List<CardEffect> playerGrantedPlusOneReplacements(
            GameData gameData, UUID affectedControllerId, UUID placingPlayerId, CounterType counterType,
            Permanent affected, boolean creature, boolean artifact) {
        if (affectedControllerId == null) {
            return List.of();
        }
        List<CardEffect> applicable = new ArrayList<>();
        for (CardEffect effect : gameData.floatingPlayerEffects(affectedControllerId,
                AddOnePlusOneCountersEffect.class)) {
            if (effect instanceof AddOnePlusOneCountersEffect placement
                    && placementReplacementApplies(gameData, placement, null, affectedControllerId, affected,
                    affectedControllerId, placingPlayerId, counterType, creature, artifact)) {
                applicable.add(effect);
            }
        }
        return applicable;
    }

    private int applyGlobalCounterReplacements(GameData gameData, CounterType counterType, int count,
                                               boolean affectedPermanentIsCreature,
                                               boolean affectedPermanentIsArtifact) {
        if (count <= 0) {
            return count;
        }
        int result = count;
        for (var active : staticAbilities().all(gameData, CounterReplacementEffect.class)) {
            if (active.permanent() != null && active.effect().appliesToAllPermanents()
                    && active.effect().appliesTo(counterType, affectedPermanentIsCreature,
                    affectedPermanentIsArtifact)) {
                result = MaroGoneNutsSupport.apply(gameQueryService, gameData, active.effect(),
                        active.effect().replace(counterType, result));
            }
        }
        return result;
    }

    private int applyEnteringPermanentReplacements(GameData gameData, UUID controllerId, UUID placingPlayerId,
                                                   CounterType counterType, int count,
                                                   Permanent enteringPermanent) {
        if (count <= 0 || enteringPermanent == null) {
            return count;
        }
        int result = count;
        for (CardEffect effect : ownEnteringPlacementReplacements(gameData, enteringPermanent, controllerId,
                placingPlayerId, counterType)) {
            result = MaroGoneNutsSupport.apply(gameQueryService, gameData, effect,
                    ((CounterReplacementEffect) effect).replace(counterType, result));
        }
        return result;
    }

    /**
     * The entering permanent's own counter-placement replacements that apply to the counters it enters with: only one
     * that affects nothing but its source (Mowu's ruling; Winding Constrictor's and Conclave Mentor's rulings: a
     * "permanent you control" replacement doesn't apply to itself entering).
     */
    private List<CardEffect> ownEnteringPlacementReplacements(GameData gameData, Permanent enteringPermanent,
                                                              UUID controllerId, UUID placingPlayerId,
                                                              CounterType counterType) {
        boolean creature = gameQueryService.entersWithCardType(gameData, controllerId, enteringPermanent, CardType.CREATURE);
        boolean artifact = gameQueryService.entersWithCardType(gameData, controllerId, enteringPermanent, CardType.ARTIFACT);
        List<CardEffect> own = new ArrayList<>();
        for (CardEffect effect : enteringPermanent.getCard().getStaticEffects()) {
            if (effect instanceof AddOnePlusOneCountersEffect placement && placement.affectsOnlyItsSource()
                    && placementReplacementApplies(gameData, placement, enteringPermanent, controllerId,
                    enteringPermanent, controllerId, placingPlayerId, counterType, creature, artifact)) {
                own.add(effect);
            }
        }
        return own;
    }

    private int replacePlusOnePlusOneCounters(
            GameData gameData, UUID controllerId, int count, boolean affectedPermanentIsNonCreatureVehicle,
            Permanent affectedPermanent, boolean affectedPermanentIsEntering) {
        // A noncreature Vehicle is an artifact: the replacements that name artifacts or Vehicles apply to it.
        return replaceCounters(gameData, controllerId, CounterType.PLUS_ONE_PLUS_ONE, count,
                !affectedPermanentIsNonCreatureVehicle, affectedPermanentIsNonCreatureVehicle, affectedPermanent,
                affectedPermanentIsEntering);
    }

    public int replaceCounters(GameData gameData, Permanent permanent, CounterType counterType,
                               int count, UUID placingPlayerId) {
        return replaceCounters(gameData, permanent, counterType, count, placingPlayerId, CounterCause.EFFECT);
    }

    public int replaceCounters(GameData gameData, Permanent permanent, CounterType counterType,
                               int count, UUID placingPlayerId, CounterCause cause) {
        int result = count;
        for (var modifier : counterReplacementsFor(gameData, permanent, counterType, placingPlayerId, cause)) {
            result = MaroGoneNutsSupport.apply(gameQueryService, gameData, modifier.effect(),
                    ((CounterReplacementEffect) modifier.effect()).replace(counterType, result));
        }
        return limitCounters(gameData, permanent, gameQueryService.findPermanentController(gameData, permanent.getId()),
                counterType, result);
    }

    /** The individually applicable replacements for an impending placement on a live permanent. */
    public List<com.github.laxika.magicalvibes.model.ChoiceContext.CounterReplacement> counterReplacementsFor(
            GameData gameData, Permanent permanent, CounterType counterType,
            UUID placingPlayerId, CounterCause cause) {
        return gameQueryService.withQueryScope(gameData, () -> counterReplacementsForInScope(
                gameData, permanent, counterType, placingPlayerId, cause));
    }

    private List<com.github.laxika.magicalvibes.model.ChoiceContext.CounterReplacement> counterReplacementsForInScope(
            GameData gameData, Permanent permanent, CounterType counterType,
            UUID placingPlayerId, CounterCause cause) {
        UUID affectedControllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
        boolean creature = gameQueryService.isCreature(gameData, permanent);
        boolean artifact = gameQueryService.isArtifact(gameData, permanent);
        return List.copyOf(collectCounterReplacements(gameData, permanent, affectedControllerId, creature,
                artifact, counterType, placingPlayerId, cause));
    }

    /**
     * The individually applicable replacements for counters {@code permanent} enters with under
     * {@code controllerId}, including its own replacements for counters it enters with.
     */
    public List<com.github.laxika.magicalvibes.model.ChoiceContext.CounterReplacement> enteringCounterReplacementsFor(
            GameData gameData, Permanent permanent, UUID controllerId, CounterType counterType,
            UUID placingPlayerId, CounterCause cause) {
        boolean creature = gameQueryService.entersWithCardType(gameData, controllerId, permanent, CardType.CREATURE);
        boolean artifact = gameQueryService.entersWithCardType(gameData, controllerId, permanent, CardType.ARTIFACT);
        List<com.github.laxika.magicalvibes.model.ChoiceContext.CounterReplacement> modifiers =
                gameQueryService.withQueryScope(gameData, () -> collectCounterReplacements(gameData, permanent, controllerId,
                        creature, artifact, counterType, placingPlayerId, cause));
        for (CardEffect effect : ownEnteringPlacementReplacements(gameData, permanent, controllerId,
                placingPlayerId, counterType)) {
            modifiers.add(counterReplacement(modifiers.size() + 1,
                    GameText.of(FaceDownVisibility.ref(gameData, permanent)), effect));
        }
        return List.copyOf(modifiers);
    }

    /** Whether applying {@code replacements} to {@code count} counters in different orders gives different totals. */
    public boolean counterReplacementOrderMatters(
            GameData gameData, CounterType counterType, int count,
            List<com.github.laxika.magicalvibes.model.ChoiceContext.CounterReplacement> replacements) {
        for (int i = 0; i < replacements.size(); i++) {
            for (int j = i + 1; j < replacements.size(); j++) {
                var first = replacements.get(i);
                var second = replacements.get(j);
                if (applyCounterReplacement(gameData, counterType,
                        applyCounterReplacement(gameData, counterType, count, first), second)
                        != applyCounterReplacement(gameData, counterType,
                        applyCounterReplacement(gameData, counterType, count, second), first)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Applies one counter replacement to a placement of {@code count} counters, of {@code counterType} on a permanent
     * ({@code null} for a player's).
     */
    public int applyCounterReplacement(GameData gameData, CounterType counterType, int count,
                                       com.github.laxika.magicalvibes.model.ChoiceContext.CounterReplacement replacement) {
        int replaced = replacement.effect() instanceof EnergyCounterReplacementEffect energy
                ? energy.replaceEnergy(count)
                : ((CounterReplacementEffect) replacement.effect()).replace(counterType, count);
        return MaroGoneNutsSupport.apply(gameQueryService, gameData, replacement.effect(), replaced);
    }

    private List<com.github.laxika.magicalvibes.model.ChoiceContext.CounterReplacement> collectCounterReplacements(
            GameData gameData, Permanent permanent, UUID affectedControllerId, boolean creature,
            boolean artifact, CounterType counterType,
            UUID placingPlayerId, CounterCause cause) {
        List<com.github.laxika.magicalvibes.model.ChoiceContext.CounterReplacement> modifiers = new ArrayList<>();
        for (var active : staticAbilities().all(gameData, CounterReplacementEffect.class)) {
            if (active.permanent() != null && permanentPlacementReplacementApplies(gameData, active, permanent,
                    affectedControllerId, placingPlayerId, counterType, creature, artifact, cause)) {
                modifiers.add(counterReplacement(modifiers.size() + 1, active.source(), active.effect()));
            }
        }
        for (CardEffect effect : playerGrantedPlusOneReplacements(
                gameData, affectedControllerId, placingPlayerId, counterType, permanent, creature, artifact)) {
            modifiers.add(counterReplacement(modifiers.size() + 1, GameText.plain("Until end of turn"), effect));
        }
        if (affectedControllerId != null) {
            for (var active : staticAbilities().all(gameData, CounterReplacementEffect.class)) {
                if (active.permanent() == null && commandZonePlacementReplacementApplies(gameData, active, permanent,
                        affectedControllerId, placingPlayerId, counterType, creature, artifact, cause)) {
                    modifiers.add(counterReplacement(modifiers.size() + 1, active.source(), active.effect()));
                }
            }
        }
        return modifiers;
    }

    /** Whether the counter replacement {@code active} of a battlefield permanent applies to counters put on {@code affected}. */
    private boolean permanentPlacementReplacementApplies(
            GameData gameData, StaticAbilitiesInForce.InForce<CounterReplacementEffect> active, Permanent affected,
            UUID affectedControllerId, UUID placingPlayerId, CounterType counterType, boolean creature, boolean artifact,
            CounterCause cause) {
        CounterReplacementEffect replacement = active.effect();
        if (!replacement.replacesCountersPutBy(cause)) {
            return false;
        }
        if (replacement instanceof AddOnePlusOneCountersEffect placement) {
            // Spacecraft, Planet and Vehicle are read from the layered subtypes, so a Planet turned into a Forest no
            // longer counts.
            return placementReplacementApplies(gameData, placement, active.permanent(), active.controllerId(), affected,
                    affectedControllerId, placingPlayerId, counterType, creature, artifact, cause);
        }
        return replacement.appliesToAllPermanents()
                ? replacement.appliesTo(counterType, creature, artifact)
                : Objects.equals(active.controllerId(), affectedControllerId)
                && replacement.appliesTo(counterType, creature, artifact, active.permanent(), affected);
    }

    /**
     * The {@code number}th applicable counter replacement, from {@code source}: keyed by its number and read as the
     * source followed by it ("Hardened Scales (1)"), so a face-down source stays apart from the others for every reader.
     */
    private static com.github.laxika.magicalvibes.model.ChoiceContext.CounterReplacement counterReplacement(
            int number, GameText source, CardEffect effect) {
        return new com.github.laxika.magicalvibes.model.ChoiceContext.CounterReplacement(String.valueOf(number),
                GameText.builder().append(source).text(" (" + number + ")").build(), effect);
    }

    /** Applies proliferate replacement effects controlled by {@code controllerId}. */
    public int replaceProliferateCount(GameData gameData, UUID controllerId, int count) {
        if (count <= 0) {
            return count;
        }
        int result = count;
        for (var active : staticAbilities().controlledBy(gameData, controllerId, ProliferateReplacementEffect.class)) {
            result = MaroGoneNutsSupport.apply(gameQueryService, gameData, active.effect(), active.effect().replace(result));
        }
        return result;
    }

    private int applyPlanarCounterReplacements(GameData gameData, UUID affectedControllerId,
                                               CounterType counterType, int count,
                                               Permanent affectedPermanent,
                                               boolean affectedPermanentIsCreature,
                                               boolean affectedPermanentIsArtifact) {
        if (count <= 0 || affectedControllerId == null) {
            return count;
        }
        int result = count;
        for (var active : staticAbilities().all(gameData, CounterReplacementEffect.class)) {
            if (active.permanent() == null && commandZonePlacementReplacementApplies(gameData, active, affectedPermanent,
                    affectedControllerId, null, counterType, affectedPermanentIsCreature,
                    affectedPermanentIsArtifact, CounterCause.EFFECT)) {
                result = MaroGoneNutsSupport.apply(gameQueryService, gameData, active.effect(), active.effect().replace(counterType, result));
            }
        }
        return result;
    }

    /**
     * Whether a face-up plane's counter replacement applies (Selesnya Loft Gardens): a plane has no permanent, and its
     * controller is the planar controller.
     */
    private boolean commandZonePlacementReplacementApplies(
            GameData gameData, StaticAbilitiesInForce.InForce<CounterReplacementEffect> active, Permanent affected,
            UUID affectedControllerId, UUID placingPlayerId, CounterType counterType, boolean creature, boolean artifact,
            CounterCause cause) {
        if (active.effect() instanceof AddOnePlusOneCountersEffect placement) {
            return placementReplacementApplies(gameData, placement, null, active.controllerId(), affected,
                    affectedControllerId, placingPlayerId, counterType, creature, artifact, cause);
        }
        return active.effect().appliesTo(counterType, creature,
                Objects.equals(active.controllerId(), affectedControllerId), false, false);
    }

    /** Applies all counter replacements for a permanent entering under {@code controllerId}. */
    public int replaceCounters(GameData gameData, Permanent permanent, UUID controllerId,
                               CounterType counterType, int count) {
        boolean creature = gameQueryService.entersWithCardType(gameData, controllerId, permanent, CardType.CREATURE);
        if (counterType == CounterType.PLUS_ONE_PLUS_ONE && permanent != null && !creature
                && permanent.getCard().getSubtypes().contains(CardSubtype.VEHICLE)) {
            return recordEntryCounterPlacement(gameData, permanent, controllerId, counterType, count,
                    replacePlusOnePlusOneCounters(gameData, controllerId, count, true, permanent, true),
                    controllerId, CounterCause.EFFECT);
        }
        boolean artifact = gameQueryService.entersWithCardType(gameData, controllerId, permanent, CardType.ARTIFACT);
        return recordEntryCounterPlacement(gameData, permanent, controllerId, counterType, count,
                replaceCounters(gameData, controllerId, counterType, count, creature, artifact,
                        permanent, true), controllerId, CounterCause.EFFECT);
    }

    public int replaceCounters(GameData gameData, Permanent permanent, UUID controllerId,
                               CounterType counterType, int count, UUID placingPlayerId) {
        return replaceCounters(gameData, permanent, controllerId, counterType, count,
                placingPlayerId, CounterCause.EFFECT);
    }

    public int replaceCounters(GameData gameData, Permanent permanent, UUID controllerId,
                               CounterType counterType, int count, UUID placingPlayerId,
                               CounterCause cause) {
        boolean creature = gameQueryService.entersWithCardType(gameData, controllerId, permanent, CardType.CREATURE);
        boolean artifact = gameQueryService.entersWithCardType(gameData, controllerId, permanent, CardType.ARTIFACT);
        final int[] result = {count};
        for (var active : staticAbilities().all(gameData, CounterReplacementEffect.class)) {
            if (active.permanent() != null && permanentPlacementReplacementApplies(gameData, active, permanent,
                    controllerId, placingPlayerId, counterType, creature, artifact, cause)) {
                result[0] = MaroGoneNutsSupport.apply(gameQueryService, gameData, active.effect(),
                        active.effect().replace(counterType, result[0]));
            }
        }
        for (CardEffect effect : playerGrantedPlusOneReplacements(
                gameData, controllerId, placingPlayerId, counterType, permanent, creature, artifact)) {
            result[0] = MaroGoneNutsSupport.apply(
                    gameQueryService, gameData, effect, ((CounterReplacementEffect) effect).replace(counterType, result[0]));
        }
        result[0] = applyPlanarCounterReplacements(gameData, controllerId, counterType,
                result[0], permanent, creature, artifact);
        result[0] = applyEnteringPermanentReplacements(gameData, controllerId, placingPlayerId, counterType,
                result[0], permanent);
        return recordEntryCounterPlacement(gameData, permanent, controllerId, counterType, count,
                limitCounters(gameData, permanent, controllerId, counterType, result[0]),
                placingPlayerId, cause);
    }

    /**
     * Notes on the entering {@code permanent} a placement whose counter replacements were applied in
     * battlefield order although their order changes the result, so its controller can choose the
     * order before it enters (CR 616.1). Returns {@code placed} unchanged.
     */
    private int recordEntryCounterPlacement(GameData gameData, Permanent permanent, UUID controllerId,
                                            CounterType counterType, int count, int placed,
                                            UUID placingPlayerId, CounterCause cause) {
        if (permanent == null || controllerId == null || count <= 0
                || gameQueryService.findPermanentById(gameData, permanent.getId()) != null) {
            return placed;
        }
        var replacements = enteringCounterReplacementsFor(gameData, permanent, controllerId, counterType,
                placingPlayerId, cause);
        if (counterReplacementOrderMatters(gameData, counterType, count, replacements)) {
            permanent.getPendingEntryCounterPlacements().add(
                    new com.github.laxika.magicalvibes.model.ChoiceContext.EntryCounterPlacement(
                            counterType, count, placed, replacements, placingPlayerId));
        }
        return placed;
    }

    /** Clamps a counter placement to any active static maximum on the affected permanent. */
    public int limitCounters(GameData gameData, Permanent permanent, UUID controllerId,
                             CounterType counterType, int count) {
        if (permanent == null || count <= 0) {
            return count;
        }
        int maximum = Integer.MAX_VALUE;
        for (CounterLimitEffect limit : staticAbilities().of(gameData, permanent, controllerId,
                CounterLimitEffect.class)) {
            if (limit.counterType() == counterType) {
                maximum = Math.min(maximum, limit.maximum());
            }
        }
        if (maximum == Integer.MAX_VALUE) {
            return count;
        }
        return Math.min(count, Math.max(0, maximum - permanent.getCounterCount(counterType)));
    }

    public int replacePoisonCounters(GameData gameData, UUID playerId, int count,
                                     UUID placingPlayerId) {
        return replacePlayerCounters(gameData, playerId, PlayerCounterType.POISON, count, placingPlayerId);
    }

    /**
     * The number of {@code kind} counters {@code playerId} gets when {@code placingPlayerId} would put {@code count} on
     * them: none if that player can't get counters (Solemnity, Suncleanser), else after the replacements
     * {@link #playerCounterReplacementsFor} lists, in that order. Poison's own suppressions (Melira) are applied by
     * {@code LifeSupport.applyPoisonCounters}, which every poison placement goes through.
     */
    public int replacePlayerCounters(GameData gameData, UUID playerId, PlayerCounterType kind, int count,
                                     UUID placingPlayerId) {
        if (count <= 0 || playerId == null) {
            return count;
        }
        if (playerCantGetCounters(gameData, playerId)) {
            return 0;
        }
        int result = count;
        for (var replacement : playerCounterReplacementsFor(gameData, playerId, kind, placingPlayerId)) {
            result = applyCounterReplacement(gameData, null, result, replacement);
        }
        return result;
    }

    /** Applies rad-counter replacements for a player receiving counters placed by {@code placingPlayerId}. */
    public int replaceRadCounters(GameData gameData, UUID playerId, int count, UUID placingPlayerId) {
        return replacePlayerCounters(gameData, playerId, PlayerCounterType.RAD, count, placingPlayerId);
    }

    /**
     * Returns {@code true} if players cannot get counters at all,
     * because a permanent on the battlefield has {@link CountersCantBePlacedEffect}.
     */
    public boolean playersCantGetCounters(GameData gameData) {
        return gameQueryService.anyStaticEffect(gameData, CountersCantBePlacedEffect.class);
    }

    /**
     * The individually applicable replacements for {@code kind} counters {@code placingPlayerId} ({@code null}: not
     * known) would put on {@code playerId}, their own permanents' first: "twice that many {E}" (Aether Refinery) for
     * energy, and those of every kind of counter a player would get (Winding Constrictor, Vorinclex). The player
     * chooses their order (CR 616.1).
     */
    public List<com.github.laxika.magicalvibes.model.ChoiceContext.CounterReplacement> playerCounterReplacementsFor(
            GameData gameData, UUID playerId, PlayerCounterType kind, UUID placingPlayerId) {
        return gameQueryService.withQueryScope(gameData, () -> {
            List<com.github.laxika.magicalvibes.model.ChoiceContext.CounterReplacement> found = new ArrayList<>();
            List<StaticAbilitiesInForce.InForce<?>> applicable = new ArrayList<>();
            if (kind == PlayerCounterType.ENERGY) {
                applicable.addAll(staticAbilities().controlledBy(gameData, playerId,
                        EnergyCounterReplacementEffect.class));
            }
            for (var active : staticAbilities().all(gameData, AddOnePlusOneCountersEffect.class)) {
                if (active.permanent() != null && playerPlacementReplacementApplies(active.effect(),
                        active.controllerId(), playerId, placingPlayerId)) {
                    applicable.add(active);
                }
            }
            applicable.sort(Comparator.comparing(active -> !playerId.equals(active.controllerId())));
            for (var active : applicable) {
                found.add(counterReplacement(found.size() + 1, active.source(), active.effect()));
            }
            return List.copyOf(found);
        });
    }

    /**
     * Whether a counter-placement replacement controlled by {@code sourceControllerId} applies to the counters
     * {@code affectedPlayerId} would get from {@code placingPlayerId} ({@code null}: not known). A player's counters
     * have no kind here, so only a replacement of every kind applies.
     */
    private static boolean playerPlacementReplacementApplies(AddOnePlusOneCountersEffect placement,
                                                             UUID sourceControllerId, UUID affectedPlayerId,
                                                             UUID placingPlayerId) {
        return placement.counterType() == CounterType.ANY
                && placement.replacesPlayer(sourceControllerId, affectedPlayerId)
                && placement.acceptsPlacer(sourceControllerId, placingPlayerId);
    }

    /**
     * Returns {@code true} if the player cannot get poison counters,
     * because they control a permanent with {@link PlayerCantGetPoisonCountersEffect}.
     */
    public boolean canPlayerGetPoisonCounters(GameData gameData, UUID playerId) {
        if (playersCantGetCounters(gameData)) {
            return false;
        }
        if (playerCountersLocked(gameData, playerId)) {
            return false;
        }
        return !gameQueryService.playerHasStaticEffect(gameData, playerId, PlayerCantGetPoisonCountersEffect.class);
    }

    /**
     * Applies poison-counter replacement effects for one poison event and returns the number of
     * counters that should actually be added.
     */
    public int applyPoisonCounterReplacement(GameData gameData, UUID playerId, int amount) {
        if (amount <= 0 || !canPlayerGetPoisonCounters(gameData, playerId)) {
            return 0;
        }

        boolean hasMeliraReplacement =
                gameQueryService.playerHasStaticEffect(gameData, playerId, MeliraPoisonReplacementEffect.class);
        if (!hasMeliraReplacement) {
            // The "can't get additional poison counters this turn" restriction outlives its source.
            return gameData.turnRecords.playersAffectedByMeliraPoisonReplacement.contains(playerId) ? 0 : amount;
        }
        return gameData.turnRecords.playersAffectedByMeliraPoisonReplacement.add(playerId) ? 1 : 0;
    }
}
