package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationUseKey;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilitiesOfChosenNameCantBeActivatedEffect;
import com.github.laxika.magicalvibes.model.effect.SenTripletsUpkeepEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Whether a player may activate an activated ability, asked the same way whatever zone the ability is activated from
 * (CR 602.2, 602.5): who may activate it, the prohibitions on activating it, and the restrictions on its use. Each
 * check exists once, as a refusal ({@link GameText}, or {@code null} when the check passes) for a caller that only
 * asks, and as a {@code validate} that throws the refusal as a {@link GameActionException}.
 *
 * <p>The checks that only a permanent answers (tapped, summoning sickness, Cursed Totem-style locks on permanents of
 * some types, CR 109.2) are not here: an ability of a card that isn't on the battlefield never meets them.
 */
@Service
@RequiredArgsConstructor
public class ActivationLegality {

    private final GameQueryService gameQueryService;
    private final ActivationUseLedger activationUseLedger;

    /**
     * Refuses activating {@code ability} of the resolved {@code source} at {@code abilityIndex} among its abilities
     * for {@code playerId}: who may activate it (CR 602.2), the prohibitions on activating it (CR 602.5), and the
     * restrictions on its use (CR 602.5b).
     */
    public void validate(GameData gameData, UUID playerId, ActivationSources.ResolvedSource source,
                         ActivatedAbility ability, int abilityIndex) {
        if (!mayActivate(playerId, source, ability)) {
            throw new IllegalStateException("You cannot activate that ability");
        }
        throwIfRefused(zoneLockRefusal(gameData, source, ability));
        validateNotProhibited(gameData, playerId, source.card(), ability);
        validateLimits(gameData, playerId, source.useKey(), source.card(), source.zone(), source.abilities(), ability,
                abilityIndex);
    }

    /**
     * The refusal of activating {@code ability} of the resolved {@code source} for {@code playerId} by who may
     * activate it and the prohibitions on activating it, or {@code null} when it may be activated; the restrictions on
     * its use and its costs aren't asked.
     */
    public GameText refusal(GameData gameData, UUID playerId, ActivationSources.ResolvedSource source,
                            ActivatedAbility ability) {
        if (!mayActivate(playerId, source, ability)) {
            return GameText.plain("You cannot activate that ability");
        }
        GameText refusal = zoneLockRefusal(gameData, source, ability);
        return refusal != null ? refusal : prohibitionRefusal(gameData, playerId, source.card(), ability);
    }

    /**
     * A lock on the abilities of every card in a zone, which a card's abilities there meet whoever activates them
     * (CR 602.5): Ashes of the Abhorrent on graveyard abilities, and "players can't cycle cards" on cycling abilities
     * of cards in hands. {@code null} when none applies to {@code ability} of {@code source}.
     */
    private GameText zoneLockRefusal(GameData gameData, ActivationSources.ResolvedSource source,
                                     ActivatedAbility ability) {
        if (source.zone() == Zone.GRAVEYARD && !gameQueryService.canPlayersActivateGraveyardAbilities(gameData)) {
            return GameText.plain("Abilities of cards in graveyards can't be activated");
        }
        if (source.zone() == Zone.HAND && ability.isCyclingAbility()
                && !gameQueryService.canPlayersCycleCards(gameData)) {
            return GameText.plain("Players can't cycle cards");
        }
        return null;
    }

    /**
     * Only an object's controller (or its owner, when it has no controller) may activate its ability, unless the
     * ability says another player may (CR 602.2).
     */
    private static boolean mayActivate(UUID playerId, ActivationSources.ResolvedSource source,
                                       ActivatedAbility ability) {
        return playerId.equals(source.controllerId()) || ability.isActivatableByAnyPlayer();
    }

    /**
     * The prohibitions that stop {@code playerId} from activating {@code ability} of {@code card}, a card that isn't a
     * permanent (a spell, or a card in a hand or a library), wherever it is (CR 602.5): Sen Triplets, a lock on every
     * activated ability (City of Solitude; a lock on abilities of permanents of some types doesn't reach a card that
     * isn't a permanent, CR 109.2), Pithing Needle naming the card, and a lock on abilities that aren't mana abilities
     * (Abeyance, split second). {@code null} when none applies.
     */
    public GameText prohibitionRefusal(GameData gameData, UUID playerId, Card card, ActivatedAbility ability) {
        GameText refusal = mayActivateAbilitiesRefusal(gameData, playerId);
        if (refusal == null) {
            refusal = nameLockRefusal(gameData, card, AbilityActivationService.isManaAbility(ability));
        }
        if (refusal == null) {
            refusal = nonManaAbilityLockRefusal(gameData, playerId, ability);
        }
        return refusal;
    }

    /** Throws the {@link #prohibitionRefusal} of activating {@code ability} of {@code card}, if any. */
    public void validateNotProhibited(GameData gameData, UUID playerId, Card card, ActivatedAbility ability) {
        throwIfRefused(prohibitionRefusal(gameData, playerId, card, ability));
    }

    /**
     * Sen Triplets, City of Solitude, Grand Abolisher: a player locked out of activating any ability, mana abilities
     * included, whatever the ability's source (CR 602.5). {@code null} when {@code playerId} isn't.
     */
    public GameText mayActivateAbilitiesRefusal(GameData gameData, UUID playerId) {
        if (gameData.hasFloatingEffectOnPlayer(playerId, SenTripletsUpkeepEffect.class)) {
            return GameText.plain("You can't activate abilities this turn");
        }
        return abilityLockRefusal(gameData, playerId, null);
    }

    /** Throws the {@link #mayActivateAbilitiesRefusal} of {@code playerId}, if any. */
    public void validateMayActivateAbilities(GameData gameData, UUID playerId) {
        throwIfRefused(mayActivateAbilitiesRefusal(gameData, playerId));
    }

    /**
     * City of Solitude, Grand Abolisher: a lock on every activated ability, or on the abilities of permanents of
     * {@code permanent}'s card types, mana abilities included (CR 602.5). {@code permanent} is the source permanent, or
     * {@code null} for an ability of a card in another zone or of a spell.
     */
    public GameText abilityLockRefusal(GameData gameData, UUID playerId, Permanent permanent) {
        String refusal = gameQueryService.abilityLockRefusal(gameData, playerId, permanent);
        return refusal != null ? GameText.plain(refusal) : null;
    }

    /** Throws the {@link #abilityLockRefusal} of {@code permanent}'s abilities, if any. */
    public void validateNotBlockedByAbilityLock(GameData gameData, UUID playerId, Permanent permanent) {
        throwIfRefused(abilityLockRefusal(gameData, playerId, permanent));
    }

    /**
     * Abeyance, Hand to Hand, Overwhelming Splendor, split second: a player locked out can't activate abilities that
     * aren't mana abilities (CR 602.5), loyalty abilities included unless the lock excepts them. {@code ability} is the
     * activated ability being played, or {@code null} for activations that are never mana or loyalty abilities.
     */
    public GameText nonManaAbilityLockRefusal(GameData gameData, UUID playerId, ActivatedAbility ability) {
        if (ability != null && AbilityActivationService.isManaAbility(ability)) {
            return null;
        }
        if (gameData.stack.stream().anyMatch(entry -> gameQueryService.hasSplitSecond(gameData, entry))) {
            return GameText.plain("You can't activate abilities that aren't mana abilities while a spell with split "
                    + "second is on the stack");
        }
        String refusal = gameQueryService.nonManaAbilityLockRefusal(gameData, playerId,
                ability != null && ability.getLoyaltyCost() != null);
        return refusal != null ? GameText.plain(refusal) : null;
    }

    /** Throws the {@link #nonManaAbilityLockRefusal} of {@code ability}, if any. */
    public void validateNotBlockedByNonManaAbilityLock(GameData gameData, UUID playerId, ActivatedAbility ability) {
        throwIfRefused(nonManaAbilityLockRefusal(gameData, playerId, ability));
    }

    /** Throws when Pithing Needle names {@code permanent} (a mana ability only when the lock reaches mana abilities). */
    public void validateNotBlockedByNameLock(GameData gameData, Permanent permanent, boolean manaAbility) {
        throwIfRefused(nameLockRefusal(gameData, permanent.getCard().getName(),
                chosenName -> gameQueryService.permanentHasName(gameData, permanent, chosenName), manaAbility));
    }

    /** Throws when Pithing Needle names {@code card}, a card in any zone (a mana ability as for a permanent). */
    public void validateNotBlockedByNameLock(GameData gameData, Card card, boolean manaAbility) {
        throwIfRefused(nameLockRefusal(gameData, card, manaAbility));
    }

    private GameText nameLockRefusal(GameData gameData, Card card, boolean manaAbility) {
        return nameLockRefusal(gameData, card.getName(),
                chosenName -> gameQueryService.cardHasChosenName(gameData, card, chosenName), manaAbility);
    }

    /**
     * Pithing Needle: a source with the chosen name, which a split card has in either half's name (CR 709.4a); it
     * reaches cards in every zone, not only permanents.
     */
    private GameText nameLockRefusal(GameData gameData, String cardName, Predicate<String> hasName,
                                     boolean manaAbility) {
        for (UUID pid : gameData.playerIds) {
            for (Permanent p : gameData.playerBattlefields.getOrDefault(pid, List.of())) {
                if (!hasName.test(p.getChosenName())) continue;
                if (gameQueryService.hasLostAllAbilities(gameData, p)) continue;
                var lockEffect = p.getCard().getStaticEffects().stream()
                        .filter(e -> e instanceof ActivatedAbilitiesOfChosenNameCantBeActivatedEffect)
                        .map(e -> (ActivatedAbilitiesOfChosenNameCantBeActivatedEffect) e)
                        .findFirst().orElse(null);
                if (lockEffect == null) continue;
                if (manaAbility && !lockEffect.blocksManaAbilities()) continue;
                return GameText.builder()
                        .text("Activated abilities of " + cardName + " can't be activated (")
                        .ref(FaceDownVisibility.ref(gameData, p)).text(")").build();
            }
        }
        return null;
    }

    /**
     * Refuses activating {@code ability} of {@code card}, a card in {@code zone} that isn't a permanent, once a
     * restriction on its use is reached (CR 602.5b). The card in that zone is the object counted, in its current stay
     * there (CR 400.7).
     *
     * @param listed      the card's abilities in {@code zone} as offered
     * @param listedIndex the ability's position in {@code listed}
     */
    public void validateZoneLimits(GameData gameData, UUID playerId, Card card, Zone zone,
                                   List<ActivatedAbility> listed, ActivatedAbility ability, int listedIndex) {
        validateLimits(gameData, playerId, ActivationUseKey.ofCard(gameData, card.getId(), zone), card, zone, listed,
                ability, listedIndex);
    }

    private void validateLimits(GameData gameData, UUID playerId, ActivationUseKey key, Card card, Zone zone,
                                List<ActivatedAbility> listed, ActivatedAbility ability, int listedIndex) {
        if (!ActivationUseLedger.isLimited(ability)) {
            return;
        }
        activationUseLedger.validate(gameData, playerId, key, ability,
                () -> zoneUseIndex(gameData, card, zone, listed, ability, listedIndex),
                new AmountContext(playerId, null, null, 0, 0, false, null, List.of(), card));
    }

    /**
     * Counts an activation of {@code ability} of {@code card} in {@code zone}, as {@link #validateZoneLimits} reads
     * it. Called once the activation can no longer be refused; the card may have left the zone paying a cost, and is
     * still counted under the stay it was activated from.
     */
    public void recordZoneUse(GameData gameData, Card card, Zone zone, List<ActivatedAbility> listed,
                              ActivatedAbility ability, int listedIndex) {
        recordUse(gameData, ActivationUseKey.ofCard(gameData, card.getId(), zone), card, zone, listed, ability,
                listedIndex);
    }

    /**
     * Counts an activation of {@code ability} of the resolved {@code source}, under the object it was activated from
     * ({@link ActivationSources.ResolvedSource#useKey()}).
     */
    public void recordUse(GameData gameData, ActivationSources.ResolvedSource source, ActivatedAbility ability,
                          int abilityIndex) {
        recordUse(gameData, source.useKey(), source.card(), source.zone(), source.abilities(), ability, abilityIndex);
    }

    private void recordUse(GameData gameData, ActivationUseKey key, Card card, Zone zone,
                           List<ActivatedAbility> listed, ActivatedAbility ability, int listedIndex) {
        if (!ActivationUseLedger.isLimited(ability)) {
            return;
        }
        activationUseLedger.record(gameData, key, ability, zoneUseIndex(gameData, card, zone, listed, ability,
                listedIndex));
    }

    private int zoneUseIndex(GameData gameData, Card card, Zone zone, List<ActivatedAbility> listed,
                             ActivatedAbility ability, int listedIndex) {
        return activationUseLedger.useIndex(gameData, card.getId(), card.getActivatedAbilities(zone), false,
                () -> listed, ability, listedIndex);
    }

    private static void throwIfRefused(GameText refusal) {
        if (refusal != null) {
            throw new GameActionException(refusal);
        }
    }
}
