package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaDue;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.spell.NotEnoughManaException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Whether a player may play a land card now, a special action (CR 116.2a, 305.1), asked the same way by what
 * availability offers and by the play itself, from every zone a land is played from: a hand, a graveyard, exile,
 * outside the game and the top of a library. Each check exists once, as a refusal ({@link GameText}, or {@code null}
 * when the land may be played) for a caller that only asks, and as {@link #check} that throws it.
 *
 * <p>A land is played only on its player's own turn (CR 305.3) with a land play left (CR 305.2a), during a main phase
 * with an empty stack (CR 305.1), unless it may be played with flash timing: a creature land that has flash or is
 * played as though it had flash ignores the main phase and the empty stack, but nothing else (Dryad Arbor's ruling,
 * CR 702.8a). The zone it is played from has to let it be played from there, no restriction may stop it, and a land
 * that has a mana cost (Glade of the Pump Spells: "You have to pay {2}{G} to play this land") has to be paid for from
 * every zone.
 *
 * <p>A land played while a spell or ability resolves ("you may play that card") is judged by
 * {@link CastingPermissionService#canPlayLandDuringResolution}, the restrictions part of this check; the card Word of
 * Command makes its player play from their hand is judged here, with the timing of a play during a resolution.
 */
@Service
@RequiredArgsConstructor
public class LandPlayLegality {

    private static final GameText NOT_PLAYABLE = GameText.plain("Card is not playable");
    private static final GameText NOT_PLAYABLE_FROM_GRAVEYARD = GameText.plain("Card is not playable from graveyard");
    private static final GameText NO_EXILE_PERMISSION = GameText.plain("No permission to play this exiled card");
    private static final GameText NO_OUTSIDE_GAME_PERMISSION =
            GameText.plain("No permission to play this card from outside the game");
    private static final GameText NOT_NOW_FROM_EXILE = GameText.plain("Cannot play a land from exile now");
    private static final GameText CANT_ENTER_FROM_LIBRARY =
            GameText.plain("Card is not playable: it cannot enter the battlefield from a library");
    private static final GameText CANT_ENTER_FROM_EXILE =
            GameText.plain("Card is not playable: it cannot enter the battlefield from exile");
    private static final GameText NO_LIBRARY_PERMISSION =
            GameText.plain("Card is not playable: no effect allowing play of lands from library top");
    private static final String NOT_ENOUGH_MANA = "Not enough mana to play land";
    private static final GameText CANT_PAY = GameText.plain(NOT_ENOUGH_MANA);

    private final CastingPermissionService castingPermissionService;
    private final GameQueryService gameQueryService;
    private final ManaSpendRules manaSpendRules;

    /**
     * Why {@code candidate}, a land face, can't be played now from {@code candidate.zone()} with its player's own mana
     * pool paying any mana cost it has, or empty when it may.
     */
    public Optional<GameText> check(GameData gameData, CastCandidate candidate) {
        return check(gameData, candidate, gameData.playerManaPools.get(candidate.playerId()));
    }

    /**
     * Why {@code candidate}, a land face, can't be played now from {@code candidate.zone()} with {@code pool} paying
     * any mana cost it has, or empty when it may: the zone doesn't let it be played from there
     * ({@link #checkZone}), its name is forbidden, a land play isn't available on this turn or at this time, or its
     * mana cost can't be paid. A hand is the hand the player plays from: their own, or another player's under Sen
     * Triplets.
     */
    public Optional<GameText> check(GameData gameData, CastCandidate candidate, ManaPool pool) {
        return checkBesidesManaCost(gameData, candidate).or(() -> playCostPayable(gameData, candidate, pool)
                ? Optional.empty() : Optional.of(CANT_PAY));
    }

    /**
     * Whether {@code pool} pays what {@code candidate} costs to play from its zone: nothing for an exiled land or a
     * library's top card a permission lets be played without paying its mana cost, else that mana cost
     * ({@link #canPayPlayCost}).
     */
    private boolean playCostPayable(GameData gameData, CastCandidate candidate, ManaPool pool) {
        return gameData.manaCostOf(candidate.face()) == null
                || candidate.zone() == Zone.EXILE && castingPermissionService.exileCastIsFree(gameData,
                candidate.playerId(), candidate.face().getId(), candidate.face())
                || candidate.zone() == Zone.LIBRARY && castingPermissionService.hasLibraryTopCardFreePlayPermission(
                gameData, candidate.playerId(), candidate.face())
                || canPayPlayCost(gameData, candidate.playerId(), candidate.face(), pool);
    }

    /**
     * Refuses {@code candidate} for the reason {@link #check} gives when it can't be played now: a
     * {@link NotEnoughManaException} when only its mana cost can't be paid, which the play pays afterwards, and a
     * {@link GameActionException} otherwise.
     */
    public void requirePlayable(GameData gameData, CastCandidate candidate) {
        GameActionException.throwIfPresent(checkBesidesManaCost(gameData, candidate));
        if (!playCostPayable(gameData, candidate,
                gameData.playerManaPools.get(candidate.playerId()))) {
            throw notEnoughMana(gameData, candidate.playerId(), candidate.face());
        }
    }

    /**
     * {@link #check} without its mana cost, which hardly any land has: what a play asks before its player may activate
     * mana abilities to pay for it.
     */
    public Optional<GameText> checkBesidesManaCost(GameData gameData, CastCandidate candidate) {
        UUID playerId = candidate.playerId();
        Card land = candidate.face();
        Zone zone = candidate.zone();
        if (!land.hasType(CardType.LAND)) {
            return Optional.of(notPlayable(zone));
        }
        Optional<GameText> zoneRefusal =
                checkZone(gameData, playerId, land, zone, !candidate.fromAnotherPlayersHand());
        if (zoneRefusal.isPresent()) {
            return zoneRefusal;
        }
        if (castingPermissionService.isLandPlayForbiddenByChosenName(gameData, land)) {
            return Optional.of(notPlayable(zone));
        }
        if (!castingPermissionService.canPlayLandDuringResolution(gameData, playerId, land)
                || !landPlayTimingAllows(gameData, playerId, land)) {
            return Optional.of(zone == Zone.EXILE || zone == Zone.OUTSIDE_GAME ? NOT_NOW_FROM_EXILE
                    : notPlayable(zone));
        }
        return Optional.empty();
    }

    /**
     * Why the zone {@code land} is in doesn't let {@code playerId} play it from there, or empty when it does: a
     * restriction on playing lands from the hand or the graveyard, a card barred in the hand, no permission to play it
     * from a graveyard, exile, outside the game or the top of a library, or a card that can't enter the battlefield
     * from that zone. {@code ownHand} says whether a hand is the player's own or another player's they play from.
     */
    private Optional<GameText> checkZone(GameData gameData, UUID playerId, Card land, Zone zone, boolean ownHand) {
        return Optional.ofNullable(switch (zone) {
            case HAND -> castingPermissionService.isLandPlayFromHandRestricted(gameData, playerId, ownHand)
                    || castingPermissionService.isCardPlayRestrictedInHand(gameData, playerId, land)
                    || cantEnterFrom(gameData, land, zone)
                    ? NOT_PLAYABLE : null;
            case GRAVEYARD -> castingPermissionService.isLandPlayFromGraveyardRestricted(gameData, playerId)
                    || cantEnterFrom(gameData, land, zone)
                    || !hasGraveyardPermission(gameData, playerId, land) ? NOT_PLAYABLE_FROM_GRAVEYARD : null;
            case EXILE -> cantEnterFrom(gameData, land, zone) ? CANT_ENTER_FROM_EXILE
                    : castingPermissionService.exileLandPlayPermitted(gameData, playerId, land)
                    ? null : NO_EXILE_PERMISSION;
            case OUTSIDE_GAME -> gameData.mayPlayFromOutsideGame(land.getId()) ? null : NO_OUTSIDE_GAME_PERMISSION;
            case LIBRARY -> cantEnterFrom(gameData, land, zone)
                    ? CANT_ENTER_FROM_LIBRARY
                    : castingPermissionService.hasLibraryTopLandPlayPermission(gameData, playerId, land)
                    ? null : NO_LIBRARY_PERMISSION;
            default -> NOT_PLAYABLE;
        });
    }

    /**
     * Whether {@code land} can't enter the battlefield from {@code zone}. The card is judged as it exists in that zone,
     * so a double-faced card played as its back face by its front face.
     */
    public boolean cantEnterFrom(GameData gameData, Card land, Zone zone) {
        Card card = switch (zone) {
            case GRAVEYARD -> gameQueryService.findCardInGraveyardById(gameData, land.getId());
            case EXILE -> {
                ExiledCardEntry exiled = gameData.findExiledCard(land.getId());
                yield exiled == null ? null : exiled.card();
            }
            case HAND -> cardIn(gameData.playerHands, land);
            case LIBRARY -> cardIn(gameData.playerDecks, land);
            default -> null;
        };
        return gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card == null ? land : card, zone);
    }

    private static Card cardIn(Map<UUID, List<Card>> zone, Card land) {
        return zone.values().stream().flatMap(List::stream)
                .filter(card -> card.getId().equals(land.getId()))
                .findFirst().orElse(null);
    }

    /**
     * Whether a permission lets {@code playerId} play {@code land} from the graveyard it is in: a permission to play
     * lands from graveyards (Crucible of Worlds), one to play that card, or the land's own mayhem while its abilities
     * work. Shaman's Trance only lets a card in another graveyard be played as though it were in the player's own, so
     * it is no permission by itself.
     */
    private boolean hasGraveyardPermission(GameData gameData, UUID playerId, Card land) {
        return castingPermissionService.canPlayLandFromGraveyard(gameData, playerId, land)
                || castingPermissionService.hasGraveyardPlayPermissionOtherThanOtherGraveyardGrant(
                gameData, land, playerId)
                || land.getCastingOption(GraveyardCast.class)
                .filter(option -> !gameQueryService.graveyardCardsHaveLostAllAbilities(gameData))
                .map(option -> castingPermissionService.isGraveyardCastAvailable(gameData, playerId, land, option))
                .orElse(false);
    }

    /**
     * Whether now is a time {@code land} may be played: a main phase with an empty stack (CR 305.1), or any time its
     * player could cast an instant when it has flash or may be played as though it had flash
     * ({@link CastingPermissionService#mayPlayLandWithFlashTiming}, CR 702.8a; Dryad Arbor's ruling: "you can ignore the normal timing rules for when during your turn you can play
     * a land, but not any other restrictions"). The turn and the land plays left are asked apart.
     */
    private boolean landPlayTimingAllows(GameData gameData, UUID playerId, Card land) {
        if (isPlayedDuringWordOfCommand(gameData, playerId, land)) {
            return true;
        }
        boolean stackEmpty = gameData.stack.isEmpty();
        boolean mainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        if (mainPhase && stackEmpty) {
            return true;
        }
        return castingPermissionService.mayPlayLandWithFlashTiming(gameData, playerId, land);
    }

    /**
     * Whether {@code land} is the card Word of Command makes {@code playerId} play as it resolves: played during a
     * resolution, it needs no main phase or empty stack, only its player's own turn and a land play left (Word of
     * Command's ruling: "You may Command your opponent to play a land (if they have not already done so this turn)";
     * CR 305.2a, 305.3).
     */
    private static boolean isPlayedDuringWordOfCommand(GameData gameData, UUID playerId, Card land) {
        return gameData.wordOfCommandCastingCard
                && playerId.equals(gameData.wordOfCommandControlledPlayerId)
                && land.getId().equals(gameData.wordOfCommandCardId);
    }

    /**
     * Whether {@code pool} pays the mana cost {@code land} has, paid by {@code playerId} as a special action
     * (CR 116.2a); a land with no mana cost costs nothing to play. A play an effect allows while it resolves asks this
     * alone.
     */
    public boolean canPayPlayCost(GameData gameData, UUID playerId, Card land, ManaPool pool) {
        ManaCost cost = gameData.manaCostOf(land);
        if (cost == null) {
            return true;
        }
        return pool != null && cost.canPay(pool, ManaSpendRules.contextFor(manaSpendRules, gameData,
                playerId, pool, new ManaPaidFor.SpecialAction()), 0);
    }

    /**
     * Refuses to play {@code land} because {@code playerId} hasn't the mana for its mana cost, naming that mana
     * ({@link ManaDue}), so its player can activate mana abilities for it.
     */
    public NotEnoughManaException notEnoughMana(GameData gameData, UUID playerId, Card land) {
        ManaPaidFor paidFor = new ManaPaidFor.SpecialAction();
        return new NotEnoughManaException(NOT_ENOUGH_MANA, ManaDue.of(gameData.manaCostOf(land), 0, 0, List.of(), paidFor,
                ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, paidFor).permissions()));
    }

    private static GameText notPlayable(Zone zone) {
        return zone == Zone.GRAVEYARD ? NOT_PLAYABLE_FROM_GRAVEYARD : NOT_PLAYABLE;
    }
}
