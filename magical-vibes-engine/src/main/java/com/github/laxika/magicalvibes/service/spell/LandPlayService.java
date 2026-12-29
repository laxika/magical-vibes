package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameStatus;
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
import com.github.laxika.magicalvibes.service.battlefield.CloneService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.cast.CastCandidate;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.LandPlayLegality;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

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
    @Lazy private final CloneService cloneService;
    private final TurnProgressionService turnProgressionService;
    private final GameLogService gameLogService;

    /**
     * Plays the land {@code physicalCard}, already out of the hand or the command zone {@code sourceZone} it was played
     * from and paid for, with its face {@code landFace} up: it doesn't use the stack and goes straight onto the
     * battlefield (CR 305.1), unless a clone replacement asks what it enters as first; then its entry abilities run, it
     * counts as played and priority moves on.
     */
    public void playLand(GameData gameData, Player player, Card physicalCard, Card landFace, Zone sourceZone,
                         int xValue) {
        UUID playerId = player.getId();
        // Lands bypass the stack — go directly onto battlefield
        Permanent permanent = new Permanent(physicalCard);
        permanent.setCard(landFace);
        gameLogService.append(gameData, GameLog.playerPlays(player.getUsername(), landFace));
        log.info("Game {} - {} plays {}", gameData.id, player.getUsername(), landFace.getName());
        permanent.setEnteredFromZone(sourceZone);
        if (cloneService.prepareCloneReplacementEffect(gameData, playerId, landFace, null, xValue, true)) {
            gameData.cloneOperation.preparedPermanent = permanent;
            return;
        }
        battlefieldEntryService.putLandOntoBattlefield(gameData, playerId, permanent, sourceZone);

        // A land whose entry is replaced by "sacrifice an untapped [land] instead" (Balduvian
        // Trading Post) parks the entry on a permanent choice; ETB effects and auto-pass must
        // wait until that choice resumes the entry, which is when that land is played. Playing a land puts it onto
        // the battlefield (CR 305.1): a land on it is played even while its entering still asks for a choice.
        boolean landEntered = !gameData.interaction.isAwaitingInput()
            || gameData.playerBattlefields.getOrDefault(playerId, List.of()).contains(permanent);
        if (!gameData.interaction.isAwaitingInput()) {
            // Process ETB effects for lands (e.g. Glimmerpost)
            battlefieldEntryService.processLandETBEffects(gameData, playerId, landFace);
        }
        if (landEntered) {
            ActionEvents.landPlayed(gameData, playerId, landFace);
        }
        if (!gameData.interaction.isAwaitingInput()) {
            turnProgressionService.resolveAutoPass(gameData);
        }
    }

    /**
     * Plays the land card {@code graveyardCardId} from a graveyard, a special action rather than a cast (CR 116.2a,
     * 305.1), as the face X = {@code xValue} selects (a modal double-faced card's land back face at 1, CR 712.9),
     * when a permission lets {@code player} play that face from there now.
     */
    public void playGraveyardLand(GameData gameData, Player player, UUID graveyardCardId, Integer xValue) {
        if (gameData.status != GameStatus.RUNNING) {
            throw new IllegalStateException("Game is not running");
        }
        UUID playerId = player.getId();
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, graveyardCardId);
        List<Card> graveyard = graveyardOwnerId == null
                ? null : gameData.playerGraveyards.get(graveyardOwnerId);
        int cardIndex = -1;
        if (graveyard != null) {
            for (int i = 0; i < graveyard.size(); i++) {
                if (graveyard.get(i).getId().equals(graveyardCardId)) {
                    cardIndex = i;
                    break;
                }
            }
        }
        if (cardIndex < 0) {
            throw new IllegalArgumentException("Invalid graveyard card id");
        }
        Card card = graveyard.get(cardIndex);
        int faceSelection = xValue != null ? xValue : 0;
        Card face = card.createRuntimeCopyWithFace(selectedModalDoubleFacedLandFace(card, faceSelection));
        face.setOwnerId(card.getOwnerId());
        if (!actionAvailabilityService.canPlayGraveyardLand(gameData, playerId, face, graveyardOwnerId)) {
            throw new IllegalStateException("Card is not playable from graveyard");
        }
        playGraveyardLandFromLocation(gameData, player, graveyard, cardIndex, faceSelection);
    }

    private void playGraveyardLandFromLocation(GameData gameData, Player player, List<Card> graveyard,
                                               int cardIndex, int xValue) {
        UUID playerId = player.getId();
        if (graveyard == null || cardIndex < 0 || cardIndex >= graveyard.size()) {
            throw new IllegalArgumentException("Invalid graveyard card index");
        }
        Card graveyardCard = graveyard.get(cardIndex);
        Card landFace = selectedModalDoubleFacedLandFace(graveyardCard, xValue);
        if (!landFace.hasType(CardType.LAND)) {
            throw new IllegalStateException("Only lands can be played from graveyard");
        }
        payLandPlayCost(gameData, playerId, landFace);
        Card permissionFace = graveyardCard.createRuntimeCopyWithFace(landFace);
        permissionFace.setOwnerId(graveyardCard.getOwnerId());
        boolean entersTapped = gameData.graveyardPlayEntersTapped(graveyardCard.getId());
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, graveyardCard.getId());
        Optional<CastingPermissionService.GraveyardLandPermission> graveyardLandPermission =
                castingPermissionService.findGraveyardLandPermission(gameData, playerId, permissionFace);
        graveyardLandPermission.ifPresent(permission ->
                castingPermissionService.markGraveyardLandPermissionUsed(
                        gameData, playerId, permission.sourcePermanentId()));
        permanentRemovalService.removeCardFromGraveyardById(gameData, graveyardCard.getId());
        Permanent permanent = new Permanent(graveyardCard);
        permanent.setCard(landFace);
        permanent.setEnteredFromGraveyardOwnerId(graveyardOwnerId);
        if (graveyardLandPermission.isPresent()
                && graveyardLandPermission.get().permission().exileIfLeavesBattlefield()) {
            gameData.grantAbilityToPermanent(landFace.getName(),
                    graveyardLandPermission.get().sourcePermanentId(), playerId, ExileIfLeavesBattlefieldEffect.ability(),
                    permanent.getId(), Duration.PERMANENT);
        }
        if (graveyardLandPermission.isPresent()
                && graveyardLandPermission.get().permission().entryTriggeredAbilityGrant() != null) {
            var grant = graveyardLandPermission.get().permission().entryTriggeredAbilityGrant();
            gameData.grantAbilityToPermanent(landFace.getName(),
                    graveyardLandPermission.get().sourcePermanentId(), playerId, grant.grantedAbility(),
                    permanent.getId(), Duration.PERMANENT);
        }
        if (entersTapped) {
            permanent.tap();
        }
        battlefieldEntryService.putLandOntoBattlefield(gameData, playerId, permanent, Zone.GRAVEYARD);

        gameLogService.append(gameData,
                GameLog.playerPlays(player.getUsername(), landFace, " from graveyard."));

        log.info("Game {} - {} plays {} from graveyard", gameData.id, player.getUsername(), landFace.getName());

        // Playing a land puts it onto the battlefield (CR 305.1): it is played even while its entering still asks
        // for a choice, and a land whose entry waits on one is played as that choice completes the entry.
        boolean landEntered = !gameData.interaction.isAwaitingInput()
                || gameData.playerBattlefields.getOrDefault(playerId, List.of()).contains(permanent);
        if (!gameData.interaction.isAwaitingInput()) {
            battlefieldEntryService.processLandETBEffects(gameData, playerId, landFace);
        }
        if (landEntered) {
            ActionEvents.landPlayed(gameData, playerId, landFace, Zone.GRAVEYARD);
        }
        if (!gameData.interaction.isAwaitingInput()) {
            turnProgressionService.resolveAutoPass(gameData);
        }
    }

    public boolean canPlayLandForMadness(GameData gameData, UUID playerId, Card card) {
        return canPlayLandDuringResolution(gameData, playerId, card, Zone.EXILE);
    }

    /** Whether a resolving effect that lets {@code playerId} play the land {@code card} from {@code zone} may do so. */
    public boolean canPlayLandDuringResolution(GameData gameData, UUID playerId, Card card, Zone zone) {
        return castingPermissionService.canPlayLandForMadness(gameData, playerId, card)
                && !landPlayLegality.cantEnterFrom(gameData, card, zone);
    }

    /** Plays a land discarded with madness, whose alternate timing ignores normal land timing. */
    public boolean playLandFromMadness(GameData gameData, Player player, UUID exileCardId) {
        return playLandFromExileDuringResolution(gameData, player, exileCardId, false);
    }

    /**
     * As {@link #playLandFromExileDuringResolution(GameData, Player, UUID, Card, boolean)}, with the card's front face
     * up.
     */
    public boolean playLandFromExileDuringResolution(GameData gameData, Player player, UUID exileCardId,
                                                     boolean payingItsCost) {
        ExiledCardEntry exiledEntry = gameData.findExiledCard(exileCardId);
        return exiledEntry != null && playLandFromExileDuringResolution(gameData, player, exileCardId,
                exiledEntry.card(), payingItsCost);
    }

    /**
     * Plays an exiled land with its face {@code landFace} up (CR 712.9) when a resolving effect permits it, retaining
     * land-play restrictions, and says whether it was played. {@code payingItsCost} says the effect lets it be played for its costs, so a land with a mana cost
     * (Glade of the Pump Spells) is played only by paying it; an effect that plays it without paying its mana cost, or
     * for another cost already paid, asks for none.
     */
    public boolean playLandFromExileDuringResolution(GameData gameData, Player player, UUID exileCardId,
                                                     Card landFace, boolean payingItsCost) {
        if (gameData.status != GameStatus.RUNNING) {
            throw new IllegalStateException("Game is not running");
        }
        ExiledCardEntry exiledEntry = gameData.findExiledCard(exileCardId);
        if (exiledEntry == null
                || !castingPermissionService.canPlayLandForMadness(
                gameData, player.getId(), landFace)
                || landPlayLegality.cantEnterFrom(gameData, exiledEntry.card(), Zone.EXILE)) {
            return false;
        }

        Card card = exiledEntry.card();
        if (payingItsCost) {
            if (!landPlayLegality.canPayPlayCost(gameData, player.getId(), landFace,
                    gameData.playerManaPools.get(player.getId()))) {
                gameLogService.append(gameData, GameLog.textCardText(
                        player.getUsername() + " can't pay the mana cost to play ", landFace, "."));
                return false;
            }
            payLandPlayCost(gameData, player.getId(), landFace);
        }
        boolean entersTapped = gameData.exilePlayPermission(exileCardId).filter(ExilePlayPermissionEffect::entersTapped).isPresent();
        playPermissionUse.leaveExile(gameData, player.getId(), exileCardId, false, false, false, false, card);

        Permanent permanent = new Permanent(card);
        permanent.setCard(landFace);
        if (entersTapped) {
            permanent.tap();
        }
        permanent.setEnteredFromExile(true);
        gameLogService.append(gameData,
                GameLog.playerPlays(player.getUsername(), landFace,
                        " from exile."));
        log.info("Game {} - {} plays {} from exile for its madness cost",
                gameData.id, player.getUsername(), landFace.getName());
        battlefieldEntryService.putLandOntoBattlefield(gameData, player.getId(), permanent, Zone.EXILE);

        // Playing a land puts it onto the battlefield (CR 305.1): it is played even while its entering still asks
        // for a choice, and a land whose entry waits on one is played as that choice completes the entry.
        boolean landEntered = !gameData.interaction.isAwaitingInput()
                || gameData.playerBattlefields.getOrDefault(player.getId(), List.of()).contains(permanent);
        if (!gameData.interaction.isAwaitingInput()) {
            battlefieldEntryService.processLandETBEffects(gameData, player.getId(), landFace);
        }
        if (landEntered) {
            ActionEvents.landPlayed(gameData, player.getId(), landFace, Zone.EXILE, exiledEntry);
        }
        return true;
    }

    /**
     * Plays {@code physicalCard}, a land card in exile ({@code entry}) or outside the game ({@code entry} null), as a
     * permission to play it from there allows: a special action, not a cast (CR 116.2a, 305.1), taken only when a
     * land may be played (CR 305.2), with the face {@code modeEncoding} selects (its land back face with X = 1,
     * CR 712.9). The card leaves exile (it becomes a new object, CR 400.7) or the sideboard, the permission it used is
     * used up, and it enters the battlefield, tapped when the permission says so.
     */
    public void playLandFromExile(GameData gameData, Player player, Card physicalCard, ExiledCardEntry entry,
                                   int modeEncoding) {
        UUID playerId = player.getId();
        UUID cardId = physicalCard.getId();
        boolean fromOutsideGame = entry == null;
        Card landCharacteristics = modeEncoding == 1 && !gameData.foretoldCardIds.contains(cardId)
                && CastingPermissionService.modalBackLandCharacteristics(physicalCard) != null
                ? CastingPermissionService.modalBackLandCharacteristics(physicalCard) : physicalCard;
        landPlayLegality.requirePlayable(gameData, new CastCandidate(playerId, landCharacteristics,
                fromOutsideGame ? Zone.OUTSIDE_GAME : Zone.EXILE));
        boolean directPermission = !fromOutsideGame && castingPermissionService.exilePlayPermissionAdmits(
                gameData, playerId, cardId, landCharacteristics, false);
        boolean collectionCounterPermission = !fromOutsideGame && castingPermissionService
                .hasCollectionCounterPermission(gameData, playerId, cardId, landCharacteristics);
        boolean directFree = directPermission && gameData.exilePlayWithoutPayingManaCost(cardId);
        boolean sourceFreeCast = !fromOutsideGame
                && (!directPermission || !directFree && gameData.manaCostOf(landCharacteristics) != null)
                && castingPermissionService.hasFreeCastFromExiledWithSource(gameData, playerId, cardId,
                landCharacteristics);
        // A land with a mana cost is played for free when the permission used says so (CR 118.9).
        if (!directFree && !sourceFreeCast) {
            payLandPlayCost(gameData, playerId, landCharacteristics);
        }
        Zone sourceZone = fromOutsideGame ? Zone.OUTSIDE_GAME : gameData.exileCastZone(cardId);
        boolean copy = !fromOutsideGame && gameData.discordCopySourcePermanents.containsKey(cardId);
        boolean entersTapped = !fromOutsideGame && gameData.exilePlayPermission(cardId)
                .filter(ExilePlayPermissionEffect::entersTapped).isPresent();
        if (fromOutsideGame) {
            playPermissionUse.leaveOutsideGame(gameData, playerId, cardId);
        } else {
            playPermissionUse.leaveExile(gameData, playerId, cardId, sourceFreeCast, collectionCounterPermission, copy,
                    directPermission && !sourceFreeCast, landCharacteristics);
        }
        Card landFace = selectedModalDoubleFacedLandFace(physicalCard, modeEncoding);
        Permanent permanent = new Permanent(physicalCard);
        permanent.setCard(landFace);
        if (entersTapped) {
            permanent.tap();
        }
        permanent.setEnteredFromExile(!fromOutsideGame);
        gameLogService.append(gameData, GameLog.playerPlays(player.getUsername(), landFace,
                fromOutsideGame ? " from outside the game." : " from exile."));
        log.info("Game {} - {} plays {} from {}", gameData.id, player.getUsername(), landFace.getName(),
                fromOutsideGame ? "outside the game" : "exile");
        permanent.setEnteredFromZone(sourceZone);
        if (cloneService.prepareCloneReplacementEffect(gameData, playerId, landFace, null, modeEncoding, true)) {
            gameData.cloneOperation.preparedPermanent = permanent;
            return;
        }
        // A sideboard card is outside the game (CR 400.11a): it enters from there, not from exile.
        battlefieldEntryService.putLandOntoBattlefield(gameData, playerId, permanent,
                fromOutsideGame ? Zone.OUTSIDE_GAME : Zone.EXILE);
        // Playing a land puts it onto the battlefield (CR 305.1): it is played even while its entering still asks
        // for a choice, and a land whose entry waits on one is played as that choice completes the entry.
        boolean landEntered = !gameData.interaction.isAwaitingInput()
                || gameData.playerBattlefields.getOrDefault(playerId, List.of()).contains(permanent);
        if (!gameData.interaction.isAwaitingInput()) {
            battlefieldEntryService.processLandETBEffects(gameData, playerId, landFace);
        }
        if (landEntered) {
            ActionEvents.landPlayed(gameData, playerId, landFace, sourceZone, copy ? null : entry);
        }
        if (!gameData.interaction.isAwaitingInput()) {
            turnProgressionService.resolveAutoPass(gameData);
        }
    }

    /**
     * Plays the land {@code landFace} of {@code physicalCard}, the top card of {@code library}, as a
     * permission to play lands from there allows: a special action, not a cast (CR 116.2a). A land played from another
     * player's library enters under its player's control and stays its owner's (CR 110.2).
     */
    public void playLandFromLibraryTop(GameData gameData, Player player, List<Card> library,
                                        Card physicalCard, Card landCharacteristics, int modeEncoding) {
        UUID playerId = player.getId();
        Card landFace = landCharacteristics;
        landPlayLegality.requirePlayable(gameData, new CastCandidate(playerId, landFace, Zone.LIBRARY));
        boolean freeTopPlay = castingPermissionService.hasLibraryTopCardFreePlayPermission(gameData, playerId,
                landFace);
        Optional<UUID> oncePerTurnTopLibraryPermission = !freeTopPlay
                ? castingPermissionService.findOncePerTurnTopLibraryPermissionSource(gameData, playerId, landFace)
                : Optional.empty();
        payLandPlayCost(gameData, playerId, landFace);

        library.removeFirst();
        if (oncePerTurnTopLibraryPermission.isPresent()) {
            castingPermissionService.markOncePerTurnTopLibraryLandPermissionUsed(gameData, playerId, landFace);
        }
        gameData.endLibraryTopPermission(playerId);
        // The permanent takes the face it is played with, not the characteristics judged above (CR 712.9).
        landFace = selectedModalDoubleFacedLandFace(physicalCard, modeEncoding);
        Permanent permanent = new Permanent(physicalCard);
        permanent.setCard(landFace);
        gameLogService.append(gameData,
                GameLog.playerPlays(player.getUsername(), landFace, " from the top of their library."));
        log.info("Game {} - {} plays {} from library top", gameData.id, player.getUsername(), landFace.getName());
        permanent.setEnteredFromZone(Zone.LIBRARY);
        if (cloneService.prepareCloneReplacementEffect(gameData, playerId, landFace, null, modeEncoding, true)) {
            gameData.cloneOperation.preparedPermanent = permanent;
            return;
        }
        battlefieldEntryService.putLandOntoBattlefield(gameData, playerId, permanent, Zone.LIBRARY);
        // Playing a land puts it onto the battlefield (CR 305.1): it is played even while its entering still asks
        // for a choice, and a land whose entry waits on one is played as that choice completes the entry.
        boolean landEntered = !gameData.interaction.isAwaitingInput()
                || gameData.playerBattlefields.getOrDefault(playerId, List.of()).contains(permanent);
        if (!gameData.interaction.isAwaitingInput()) {
            battlefieldEntryService.processLandETBEffects(gameData, playerId, landFace);
        }
        if (landEntered) {
            ActionEvents.landPlayed(gameData, playerId, landFace, Zone.LIBRARY);
        }
        if (!gameData.interaction.isAwaitingInput()) {
            turnProgressionService.resolveAutoPass(gameData);
        }
    }

    /** Pays the mana cost the land {@code card} has, if any: playing a land is a special action (CR 116.2a). */
    public void payLandPlayCost(GameData gameData, UUID playerId, Card card) {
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
