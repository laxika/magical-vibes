package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.LandPlay;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileIfLeavesBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.cast.CastCandidate;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.LandPlayLegality;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Playing a land, from whatever zone and whether its player takes the special action (CR 116.2a, 305.1) or a resolving
 * effect lets them play it: pays the mana cost a land may have, uses up the permission it is played through, puts it
 * onto the battlefield with the face it is played with and reports it as played. Whether a land may be played is
 * {@link LandPlayLegality}'s to say.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LandPlayService {

    private final GameQueryService gameQueryService;
    private final CastingPermissionService castingPermissionService;
    private final LandPlayLegality landPlayLegality;
    private final GameActionAvailabilityService actionAvailabilityService;
    private final ManaSpendRules manaSpendRules;
    private final PlayPermissionUse playPermissionUse;
    private final PermanentRemovalService permanentRemovalService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final TurnProgressionService turnProgressionService;
    private final GameLogService gameLogService;

    /**
     * Plays the land {@code physicalCard}, already out of the hand or the command zone {@code sourceZone} it was played
     * from and paid for, with its face {@code landFace} up.
     */
    public void playFromHand(GameData gameData, Player player, Card physicalCard, Card landFace, Zone sourceZone) {
        UUID playerId = player.getId();
        play(gameData, player, land(physicalCard, landFace), sourceZone == Zone.HAND
                ? LandPlay.fromHand(playerId, gameData.castSourceOf(playerId).isAnotherPlayersHand(playerId))
                : LandPlay.from(playerId, sourceZone), ".", false);
    }

    /**
     * Plays the land card {@code graveyardCardId} from a graveyard, a special action rather than a cast (CR 116.2a,
     * 305.1), as the face X = {@code xValue} selects (a modal double-faced card's land back face at 1, CR 712.9),
     * when a permission lets {@code player} play that face from there now.
     */
    public void playFromGraveyard(GameData gameData, Player player, UUID graveyardCardId, Integer xValue) {
        if (gameData.status != GameStatus.RUNNING) {
            throw new IllegalStateException("Game is not running");
        }
        UUID playerId = player.getId();
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, graveyardCardId);
        Card card = graveyardOwnerId == null ? null : gameData.playerGraveyards.get(graveyardOwnerId).stream()
                .filter(inGraveyard -> inGraveyard.getId().equals(graveyardCardId)).findFirst().orElse(null);
        if (card == null) {
            throw new IllegalArgumentException("Invalid graveyard card id");
        }
        Card landFace = selectedModalDoubleFacedLandFace(card, xValue != null ? xValue : 0);
        Card playedFace = card.createRuntimeCopyWithFace(landFace);
        playedFace.setOwnerId(card.getOwnerId());
        if (!actionAvailabilityService.canPlayGraveyardLand(gameData, playerId, playedFace, graveyardOwnerId)) {
            throw new IllegalStateException("Card is not playable from graveyard");
        }
        if (!landFace.hasType(CardType.LAND)) {
            throw new IllegalStateException("Only lands can be played from graveyard");
        }
        payPlayCost(gameData, playerId, landFace);
        Permanent permanent = land(card, landFace);
        permanent.setEnteredFromGraveyardOwnerId(graveyardOwnerId);
        castingPermissionService.findGraveyardLandPermission(gameData, playerId, playedFace)
                .ifPresent(permission -> usePermission(gameData, playerId, permission, permanent));
        if (gameData.graveyardPlayEntersTapped(graveyardCardId)) {
            permanent.tap();
        }
        permanentRemovalService.removeCardFromGraveyardById(gameData, graveyardCardId);
        play(gameData, player, permanent, LandPlay.from(playerId, Zone.GRAVEYARD), " from graveyard.", false);
    }

    /** Uses up {@code used}, giving {@code land} the abilities it says a land played with it has. */
    private void usePermission(GameData gameData, UUID playerId, CastingPermissionService.GraveyardLandPermission used,
                               Permanent land) {
        castingPermissionService.markGraveyardLandPermissionUsed(gameData, playerId, used.sourcePermanentId());
        Stream.of(used.permission().exileIfLeavesBattlefield() ? ExileIfLeavesBattlefieldEffect.ability() : null,
                        used.permission().entryTriggeredAbilityGrant() == null ? null
                                : used.permission().entryTriggeredAbilityGrant().grantedAbility())
                .filter(Objects::nonNull)
                .forEach(ability -> gameData.grantAbilityToPermanent(land.getCard().getName(), used.sourcePermanentId(),
                        playerId, ability, land.getId(), Duration.PERMANENT));
    }

    /**
     * Plays {@code physicalCard}, a land card in exile ({@code entry}) or outside the game ({@code entry} null), as a
     * permission to play it from there allows: a special action, not a cast (CR 116.2a, 305.1), taken only when a
     * land may be played (CR 305.2), with the face {@code modeEncoding} selects (its land back face with X = 1,
     * CR 712.9). The card leaves exile (it becomes a new object, CR 400.7) or the sideboard, the permission it used is
     * used up, and it enters the battlefield, tapped when the permission says so.
     */
    public void playFromExile(GameData gameData, Player player, Card physicalCard, ExiledCardEntry entry,
                              int modeEncoding) {
        UUID playerId = player.getId();
        UUID cardId = physicalCard.getId();
        Card backLand = modeEncoding == 1 && !gameData.foretoldCardIds.contains(cardId)
                ? CastingPermissionService.modalBackLandCharacteristics(physicalCard) : null;
        Card playedFace = backLand != null ? backLand : physicalCard;
        landPlayLegality.requirePlayable(gameData, new CastCandidate(playerId, playedFace,
                entry == null ? Zone.OUTSIDE_GAME : Zone.EXILE));
        Permanent permanent = land(physicalCard, selectedModalDoubleFacedLandFace(physicalCard, modeEncoding));
        if (entry == null) {
            payPlayCost(gameData, playerId, playedFace);
            // A sideboard card is outside the game (CR 400.11a): it enters from there, not from exile.
            playPermissionUse.leaveOutsideGame(gameData, playerId, cardId);
            play(gameData, player, permanent, LandPlay.from(playerId, Zone.OUTSIDE_GAME), " from outside the game.",
                    false);
            return;
        }
        boolean directPermission = castingPermissionService.exilePlayPermissionAdmits(
                gameData, playerId, cardId, playedFace, false);
        boolean directFree = directPermission && gameData.exilePlayWithoutPayingManaCost(cardId);
        boolean sourceFreePlay = (!directPermission || !directFree && gameData.manaCostOf(playedFace) != null)
                && castingPermissionService.hasFreeCastFromExiledWithSource(gameData, playerId, cardId, playedFace);
        // A land with a mana cost is played for free when the permission used says so (CR 118.9).
        if (!directFree && !sourceFreePlay) {
            payPlayCost(gameData, playerId, playedFace);
        }
        boolean copy = gameData.discordCopySourcePermanents.containsKey(cardId);
        if (exiledLandEntersTapped(gameData, cardId)) {
            permanent.tap();
        }
        permanent.setEnteredFromExile(true);
        playPermissionUse.leaveExile(gameData, playerId, cardId, sourceFreePlay,
                castingPermissionService.hasCollectionCounterPermission(gameData, playerId, cardId, playedFace), copy,
                directPermission && !sourceFreePlay, playedFace);
        play(gameData, player, permanent, copy ? LandPlay.from(playerId, Zone.EXILE)
                : LandPlay.fromExile(playerId, entry), " from exile.", false);
    }

    private static boolean exiledLandEntersTapped(GameData gameData, UUID cardId) {
        return gameData.exilePlayPermission(cardId).filter(ExilePlayPermissionEffect::entersTapped).isPresent();
    }

    /**
     * Plays the land {@code playedFace} of the top card of {@code libraryOwnerId}'s library, as a permission to play
     * lands from there allows: a special action, not a cast (CR 116.2a). A land played from another player's library
     * enters under its player's control and stays its owner's (CR 110.2).
     */
    public void playFromLibraryTop(GameData gameData, Player player, UUID libraryOwnerId, Card playedFace,
                                   int modeEncoding) {
        UUID playerId = player.getId();
        landPlayLegality.requirePlayable(gameData, new CastCandidate(playerId, playedFace, Zone.LIBRARY));
        if (!castingPermissionService.hasLibraryTopCardFreePlayPermission(gameData, playerId, playedFace)) {
            payPlayCost(gameData, playerId, playedFace);
            castingPermissionService.markOncePerTurnTopLibraryLandPermissionUsed(gameData, playerId, playedFace);
        }
        Card physicalCard = gameData.playerDecks.get(libraryOwnerId).removeFirst();
        gameData.endLibraryTopPermission(libraryOwnerId);
        // The permanent takes the face it is played with, not the characteristics judged above (CR 712.9).
        play(gameData, player, land(physicalCard, selectedModalDoubleFacedLandFace(physicalCard, modeEncoding)),
                LandPlay.from(playerId, Zone.LIBRARY), libraryOwnerId.equals(playerId) ? " from the top of their library."
                        : " from the top of " + gameData.playerIdToName.get(libraryOwnerId) + "'s library.", false);
    }

    /**
     * Whether a resolving effect that lets {@code playerId} play the land {@code face} from {@code zone} may do so: on
     * their turn (CR 305.3), with a land play left (CR 305.2a), when nothing keeps it from being played or entering.
     */
    public boolean canPlayDuringResolution(GameData gameData, UUID playerId, Card face, Zone zone) {
        return castingPermissionService.canPlayLandForMadness(gameData, playerId, face)
                && !landPlayLegality.cantEnterFrom(gameData, face, zone);
    }

    /**
     * Plays the card {@code cardId} in {@code zone} with its land face {@code landFace} up (CR 712.9), as a resolving
     * effect lets {@code player}, retaining land-play restrictions but not the usual timing, and says whether it was
     * played. {@code payingItsCost} says the effect lets it be played for its costs, so a land with a mana cost (Glade of
     * the Pump Spells) is played only by paying it; an effect that plays it without paying its mana cost, or for another
     * cost already paid, asks for none. The effect is what lets it be played, so no permission of another effect is used
     * up. The resolution goes on afterwards.
     */
    public boolean playDuringResolution(GameData gameData, Player player, UUID cardId, Card landFace, Zone zone,
                                        boolean payingItsCost) {
        if (gameData.status != GameStatus.RUNNING) {
            throw new IllegalStateException("Game is not running");
        }
        UUID playerId = player.getId();
        ExiledCardEntry exiled = zone == Zone.EXILE ? gameData.findExiledCard(cardId) : null;
        Card card = switch (zone) {
            case EXILE -> exiled == null ? null : exiled.card();
            case GRAVEYARD -> gameQueryService.findCardInGraveyardById(gameData, cardId);
            case LIBRARY -> gameData.playerDecks.values().stream().flatMap(List::stream)
                    .filter(inLibrary -> inLibrary.getId().equals(cardId)).findFirst().orElse(null);
            default -> throw new IllegalArgumentException("No effect plays a land from " + zone + " as it resolves");
        };
        if (card == null || !canPlayDuringResolution(gameData, playerId, landFace, zone)) {
            return false;
        }
        if (payingItsCost) {
            if (!landPlayLegality.canPayPlayCost(gameData, playerId, landFace, gameData.playerManaPools.get(playerId))) {
                gameLogService.append(gameData, GameLog.textCardText(
                        player.getUsername() + " can't pay the mana cost to play ", landFace, "."));
                return false;
            }
            payPlayCost(gameData, playerId, landFace);
        }
        Permanent permanent = land(card, landFace);
        LandPlay play = LandPlay.from(playerId, zone);
        String from = " from exile.";
        switch (zone) {
            case EXILE -> {
                if (exiledLandEntersTapped(gameData, cardId)) {
                    permanent.tap();
                }
                permanent.setEnteredFromExile(true);
                gameData.removeFromExile(cardId);
                play = LandPlay.fromExile(playerId, exiled);
            }
            case GRAVEYARD -> {
                permanentRemovalService.removeCardFromGraveyardById(gameData, cardId);
                from = " from graveyard.";
            }
            default -> {
                gameData.playerDecks.values().forEach(library -> library.removeIf(inLibrary ->
                        inLibrary.getId().equals(cardId)));
                from = " from the library.";
            }
        }
        play(gameData, player, permanent, play, from, true);
        return true;
    }

    private static Permanent land(Card physicalCard, Card landFace) {
        Permanent permanent = new Permanent(physicalCard);
        permanent.setCard(landFace);
        return permanent;
    }

    /**
     * Puts {@code land}, out of its zone and paid for, onto the battlefield: a land doesn't use the stack (CR 305.1).
     * It is reported as played as it enters. Its entry abilities follow, and priority moves on unless it is played
     * {@code duringResolution}; when its entering asks for a choice first, the answer goes on with its entry instead.
     */
    private void play(GameData gameData, Player player, Permanent land, LandPlay play, String from,
                      boolean duringResolution) {
        Card landFace = land.getCard();
        if (!duringResolution) {
            gameData.priorityPassedBy.clear();
        }
        gameLogService.append(gameData, GameLog.playerPlays(player.getUsername(), landFace, from));
        log.info("Game {} - {} plays {} from {}", gameData.id, player.getUsername(), landFace.getName(), play.zone());
        battlefieldEntryService.putLandOntoBattlefield(gameData, land, play);
        if (!gameData.interaction.isAwaitingInput()) {
            battlefieldEntryService.processLandETBEffects(gameData, player.getId(), landFace);
        }
        if (!duringResolution && !gameData.interaction.isAwaitingInput()) {
            turnProgressionService.resolveAutoPass(gameData);
        }
    }

    /** Pays the mana cost the land {@code card} has, if any: playing a land is a special action (CR 116.2a). */
    public void payPlayCost(GameData gameData, UUID playerId, Card card) {
        ManaCost cost = gameData.manaCostOf(card);
        if (cost == null) {
            return;
        }
        ManaPool pool = gameData.playerManaPools.get(playerId);
        if (!landPlayLegality.canPayPlayCost(gameData, playerId, card, pool)) {
            throw landPlayLegality.notEnoughMana(gameData, playerId, card);
        }
        cost.pay(pool, ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, new ManaPaidFor.SpecialAction()), 0);
    }

    /** The face of {@code card} that {@code modeIndex} plays: a modal double-faced card's back face at 1 (CR 712.9). */
    public static Card selectedModalDoubleFacedLandFace(Card card, int modeIndex) {
        if (!card.isModalDoubleFaced()) {
            return card;
        }
        if (modeIndex < 0 || modeIndex > 1 || card.getBackFaceCard() == null) {
            throw new IllegalStateException("Invalid modal double-faced land face");
        }
        return modeIndex == 0 ? card : card.getBackFaceCard();
    }
}
