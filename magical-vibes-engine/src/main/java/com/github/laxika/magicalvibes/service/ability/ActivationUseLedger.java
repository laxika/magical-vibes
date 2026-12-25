package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationUseKey;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.TurnRecords;
import com.github.laxika.magicalvibes.model.effect.IgnoreSourceAuraEffectsUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Counts the activations that restrictions on an ability's use limit ("Activate only once each turn", "no more than
 * N times each turn", "Activate only once"), for abilities of permanents and of cards in every other zone alike. A
 * restriction counts the activations of the object whose ability it is, whoever controls it (CR 602.5b), named by its
 * {@link ActivationUseKey}, so a card that moved to another zone is a new object with new counts (CR 400.7). Within the
 * object, each ability is counted under its own use index ({@link #useIndex}), and an acquired ability with a
 * restriction is counted as acquired from that object (CR 602.5c).
 *
 * <p>A permanent's counts stay in {@link TurnRecords#activatedAbilityUses} and
 * {@link GameData#activatedAbilityUsesThisGame} by permanent id, which other services read ("activated an ability this
 * turn", activation counts); a card's in another zone are in {@link TurnRecords#zoneObjectAbilityUses} and
 * {@link GameData#zoneObjectAbilityUsesThisGame}.</p>
 */
@Service
@RequiredArgsConstructor
public class ActivationUseLedger {

    /** Offsets the use index of a transformed permanent's printed abilities so each face counts apart. */
    static final int TRANSFORMED_FACE_USE_KEY_OFFSET = 1000;

    /** Offsets the use index of abilities the object's card doesn't print (granted, temporary, ...). */
    static final int NON_PRINTED_USE_KEY_OFFSET = 2000;

    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;

    /** Whether {@code ability} has a restriction on its use that this ledger counts against. */
    public static boolean isLimited(ActivatedAbility ability) {
        return ability.getMaxActivationsPerTurn() != null || ability.getMaxActivationsPerTurnAmount() != null
                || ability.getMaxActivationsPerGame() != null;
    }

    /**
     * The index {@code ability} of the object {@code objectId} is counted under. Each activated ability is its own
     * ability (CR 113.2c), so the index follows the ability rather than its position in the object's ability list,
     * which shifts when an earlier ability is lost or an earlier granted ability goes away. A printed ability (one of
     * {@code printed}) is counted under its position there, offset when the object is a transformed permanent. Any
     * other ability is counted under its identity: its acquisition, or else the granting object and its wording, with
     * identically worded abilities from one grantor told apart by their order in {@code listed} (CR 602.5c). Static
     * grants are rebuilt as copies on every layer pass, so object identity can't key them; the identity is mapped to a
     * game-long index in {@link GameData#nonPrintedAbilityUseKeys}.
     *
     * @param listed      the object's abilities as offered, read only for an ability that isn't printed
     * @param listedIndex the ability's position in {@code listed}, used when the ability isn't found there
     */
    public int useIndex(GameData gameData, UUID objectId, List<ActivatedAbility> printed, boolean transformed,
                        Supplier<List<ActivatedAbility>> listed, ActivatedAbility ability, int listedIndex) {
        int printedIndex = indexOfIdentity(printed, ability);
        if (printedIndex >= 0) {
            return transformed ? printedIndex + TRANSFORMED_FACE_USE_KEY_OFFSET : printedIndex;
        }
        List<ActivatedAbility> effective = listed.get();
        int effectiveIndex = indexOfIdentity(effective, ability);
        int position = effectiveIndex >= 0 ? effectiveIndex : Math.min(listedIndex, effective.size());
        String identity = nonPrintedAbilityIdentity(ability);
        int earlierWithSameIdentity = 0;
        for (int i = 0; i < position; i++) {
            ActivatedAbility earlier = effective.get(i);
            if (indexOfIdentity(printed, earlier) < 0 && identity.equals(nonPrintedAbilityIdentity(earlier))) {
                earlierWithSameIdentity++;
            }
        }
        String useKeyName = identity + "#" + earlierWithSameIdentity;
        Map<String, Integer> useKeys = gameData.nonPrintedAbilityUseKeys
                .computeIfAbsent(objectId, ignored -> new ConcurrentHashMap<>());
        Integer useKey = useKeys.get(useKeyName);
        if (useKey == null) {
            useKey = NON_PRINTED_USE_KEY_OFFSET + useKeys.size();
            useKeys.put(useKeyName, useKey);
        }
        return useKey;
    }

    /**
     * Why {@code ability} of the object {@code key} can't be activated once its restrictions on use are reached (CR
     * 602.5b), empty while they aren't: "Activate only once" (more with power-up's extra activations, none for exhaust
     * when a player may activate exhaust abilities as though they hadn't been), then "Activate only once each turn" and
     * "no more than N times each turn" (one more for boast with an extra boast activation, a cap recomputed at every
     * activation for a dynamic one). {@code useIndex} is read only when a restriction needs it.
     *
     * @param copyScopeId the copy whose printed abilities the object has now ({@code Card.getCopyScopeId()}), else
     *                    {@code null}
     * @param capContext  what a dynamic per-turn cap is evaluated with
     */
    public Optional<GameText> check(GameData gameData, UUID playerId, ActivationUseKey key, UUID copyScopeId,
                                    ActivatedAbility ability, IntSupplier useIndex, AmountContext capContext) {
        Optional<GameText> refusal = checkPerGame(gameData, playerId, key, copyScopeId, ability, useIndex);
        if (refusal.isPresent()) {
            return refusal;
        }

        Integer maxActivationsPerTurn = ability.getMaxActivationsPerTurn();
        if (ability.isBoast() && maxActivationsPerTurn != null
                && gameQueryService.hasExtraBoastActivation(gameData, playerId)) {
            maxActivationsPerTurn++;
        }
        if (maxActivationsPerTurn == null && ability.getMaxActivationsPerTurnAmount() == null) {
            return Optional.empty();
        }

        Map<Integer, Integer> perAbilityCounts = turnUses(gameData, key);
        int currentCount = perAbilityCounts != null ? perAbilityCounts.getOrDefault(useIndex.getAsInt(), 0) : 0;
        if (ability.getEffects().stream().anyMatch(IgnoreSourceAuraEffectsUntilEndOfTurnEffect.class::isInstance)) {
            // "Ignore this effect" is granted per player (Volrath's Curse), so a new controller of the
            // enchanted creature isn't limited by what the previous controller already did this turn.
            currentCount = gameData.ignoresEffectOf(key.objectId(), IgnoreSourceAuraEffectsUntilEndOfTurnEffect.class,
                    playerId) ? currentCount : 0;
        }

        if (ability.getMaxActivationsPerTurnAmount() != null) {
            // Cap recomputed from the current board at every activation (Withering Wisps).
            int dynamicCap = amountEvaluationService.evaluate(gameData, ability.getMaxActivationsPerTurnAmount(),
                    capContext);
            if (currentCount >= dynamicCap) {
                return Optional.of(GameText.plain("This ability can be activated no more times each turn than "
                        + (ability.getMaxActivationsPerTurnDescription() != null
                                ? ability.getMaxActivationsPerTurnDescription()
                                : "the current limit") + " (" + dynamicCap + ")"));
            }
        }

        if (maxActivationsPerTurn != null && currentCount >= maxActivationsPerTurn) {
            if (maxActivationsPerTurn == 1) {
                return Optional.of(GameText.plain("This ability can be activated only once each turn"));
            }
            return Optional.of(GameText.plain("This ability can be activated no more than " + maxActivationsPerTurn
                    + " times each turn"));
        }
        return Optional.empty();
    }

    /**
     * Counts one activation of {@code ability} of the object {@code key} this turn and this game; {@code copyScopeId} as
     * for {@link #check}.
     */
    public void record(GameData gameData, ActivationUseKey key, UUID copyScopeId, ActivatedAbility ability,
                       int useIndex) {
        Map<Integer, Integer> turnCounts = key.isPermanent()
                ? gameData.turnRecords.activatedAbilityUses.computeIfAbsent(key.objectId(),
                        ignored -> new ConcurrentHashMap<>())
                : gameData.turnRecords.zoneObjectAbilityUses.computeIfAbsent(key, ignored -> new ConcurrentHashMap<>());
        turnCounts.merge(useIndex, 1, Integer::sum);

        ActivationUseKey gameKey = wholeGameKey(key, copyScopeId, ability, useIndex);
        Map<Integer, Integer> gameCounts = gameKey.isPermanent()
                ? gameData.activatedAbilityUsesThisGame.computeIfAbsent(gameKey.objectId(),
                        ignored -> new ConcurrentHashMap<>())
                : gameData.zoneObjectAbilityUsesThisGame.computeIfAbsent(gameKey,
                        ignored -> new ConcurrentHashMap<>());
        gameCounts.merge(wholeGameIndex(ability, useIndex), 1, Integer::sum);
    }

    private Optional<GameText> checkPerGame(GameData gameData, UUID playerId, ActivationUseKey key, UUID copyScopeId,
                                            ActivatedAbility ability, IntSupplier useIndex) {
        Integer maxActivationsPerGame = ability.getMaxActivationsPerGame();
        if (maxActivationsPerGame == null) {
            return Optional.empty();
        }

        if (ability.isPowerUpAbility()) {
            UUID sourceControllerId = key.isPermanent()
                    ? gameQueryService.findPermanentController(gameData, key.objectId()) : playerId;
            if (sourceControllerId != null) {
                maxActivationsPerGame += gameQueryService.countExtraPowerUpActivations(gameData, sourceControllerId);
            }
        }

        if (ability.isExhaustAbility()
                && gameQueryService.canActivateExhaustAbilityAsThoughNotActivated(gameData, playerId)) {
            return Optional.empty();
        }

        int index = ability.getAcquisitionId() != null ? 0 : useIndex.getAsInt();
        ActivationUseKey gameKey = wholeGameKey(key, copyScopeId, ability, index);
        Map<Integer, Integer> perAbilityCounts = gameKey.isPermanent()
                ? gameData.activatedAbilityUsesThisGame.get(gameKey.objectId())
                : gameData.zoneObjectAbilityUsesThisGame.get(gameKey);
        int currentCount = perAbilityCounts != null
                ? perAbilityCounts.getOrDefault(index, 0)
                : 0;
        if (currentCount >= maxActivationsPerGame) {
            return Optional.of(GameText.plain(maxActivationsPerGame == 1
                    ? "This ability can be activated only once"
                    : "This ability can be activated no more than " + maxActivationsPerGame + " times"));
        }
        return Optional.empty();
    }

    private static Map<Integer, Integer> turnUses(GameData gameData, ActivationUseKey key) {
        return key.isPermanent()
                ? gameData.turnRecords.activatedAbilityUses.get(key.objectId())
                : gameData.turnRecords.zoneObjectAbilityUses.get(key);
    }

    /**
     * The object an ability's whole-game uses are counted under: an acquired ability under its own acquisition
     * (CR 602.5c), a printed ability of an object that became a copy under that copy, since it isn't the ability the
     * object had in the same place before, and any other under the object.
     */
    private static ActivationUseKey wholeGameKey(ActivationUseKey key, UUID copyScopeId, ActivatedAbility ability,
                                                 int useIndex) {
        UUID acquired = ability.getAcquisitionId() != null ? ability.getAcquisitionId()
                : useIndex < NON_PRINTED_USE_KEY_OFFSET ? copyScopeId : null;
        return acquired != null ? new ActivationUseKey(acquired, key.zone(), key.zoneEntryVersion()) : key;
    }

    private static int wholeGameIndex(ActivatedAbility ability, int useIndex) {
        return ability.getAcquisitionId() != null ? 0 : useIndex;
    }

    private static String nonPrintedAbilityIdentity(ActivatedAbility ability) {
        if (ability.getAcquisitionId() != null) {
            return "acquisition:" + ability.getAcquisitionId();
        }
        return "grantor:" + ability.getGrantSourcePermanentId() + ":" + ability.getDescription();
    }

    private static int indexOfIdentity(List<ActivatedAbility> abilities, ActivatedAbility ability) {
        for (int i = 0; i < abilities.size(); i++) {
            if (abilities.get(i).asPrinted() == ability.asPrinted()) {
                return i;
            }
        }
        return -1;
    }
}
