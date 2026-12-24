package com.github.laxika.magicalvibes.service.effect.replacement.move;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ExileControlledPermanentsInsteadOfDyingThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCreaturesDamagedBySourceInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCreaturesInsteadOfDyingThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCreaturesInsteadOfDyingWithLifeLossEffect;
import com.github.laxika.magicalvibes.model.effect.ExileOwnCardsInsteadOfGraveyardUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOnBottomOfLibraryInsteadOfGraveyardOrExileThisTurnEffect;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.replacement.MoveRider;
import com.github.laxika.magicalvibes.model.replacement.ZoneMoveEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * What resolved effects make of moves for a while ("if a card would be put into your graveyard this turn, exile it
 * instead") and what a face-up plane does.
 */
@Component
@Order(3)
class LastingMoveReplacements extends ZoneMoveCandidateSource {

    private final GameQueryService gameQueryService;

    LastingMoveReplacements(GameQueryService gameQueryService) {
        this.gameQueryService = gameQueryService;
    }

    @Override
    protected void collect(GameData gameData, ZoneMoveEvent event, List<MoveReplacement> into) {
        Card card = event.card();
        boolean toGraveyard = toGraveyard(event);
        if ((toGraveyard || event.destination() instanceof Destination.Exile)
                && gameData.hasFloatingEffectOnPlayer(event.ownerId(),
                PutCardsOnBottomOfLibraryInsteadOfGraveyardOrExileThisTurnEffect.class)
                && !isToken(gameQueryService, gameData, event)) {
            into.add(new MoveReplacement("Lasting:bottom", "Put it on the bottom of its owner's library",
                    Destination.libraryBottom()));
        }
        if (!toGraveyard) {
            return;
        }
        if (gameData.hasFloatingEffectOnPlayer(event.ownerId(),
                ExileOwnCardsInsteadOfGraveyardUntilEndOfTurnEffect.class)
                && !isToken(gameQueryService, gameData, event)
                || gameData.exilesInsteadOfGraveyard(card.getId())) {
            into.add(MoveReplacement.exile("Lasting:cards"));
        }
        Permanent permanent = event.permanent();
        if (permanent == null) {
            return;
        }
        if (gameData.hasFloatingEffectOnPlayer(event.controllerId(),
                ExileControlledPermanentsInsteadOfDyingThisTurnEffect.class)) {
            into.add(new MoveReplacement("Lasting:permanents",
                    "Exile it and return it at the beginning of the next end step", Destination.exile(),
                    new MoveRider.ReturnAtNextEndStep()));
        }
        ExilingPlane plane = exilingPlane(gameData);
        boolean creatureEffects = plane != null || creaturesExiledThisTurn(gameData, event.controllerId())
                || damagerExilesThisTurn(gameData, permanent);
        if (!creatureEffects || !(gameData.leftAsCreature(permanent.getId())
                || gameQueryService.isCreature(gameData, permanent))) {
            return;
        }
        if (plane != null) {
            into.add(new MoveReplacement("Lasting:plane", GameText.plain(plane.card().getName()), Destination.exile(),
                    List.of(new MoveRider.LifeLoss(plane.effect().lifeLoss(), plane.card().getName()))));
        }
        if (creaturesExiledThisTurn(gameData, event.controllerId()) || damagerExilesThisTurn(gameData, permanent)) {
            into.add(MoveReplacement.exile("Lasting:creatures"));
        }
    }

    /** The one that exiles every creature, or one that exiles only an opponent's, resolved by another player. */
    private static boolean creaturesExiledThisTurn(GameData gameData, UUID controllerId) {
        return gameData.floatingEffectsOfTypes(ExileCreaturesInsteadOfDyingThisTurnEffect.class).stream()
                .anyMatch(fe -> !((ExileCreaturesInsteadOfDyingThisTurnEffect) fe.effect()).opponentsOnly()
                        || !controllerId.equals(fe.affectedPlayerId()));
    }

    /**
     * A resolved "if a creature dealt damage by it this turn would die, exile it instead" (Runesword), which goes on
     * applying after the creature that dealt the damage left the battlefield.
     */
    private static boolean damagerExilesThisTurn(GameData gameData, Permanent dying) {
        return gameData.floatingEffectsOfTypes(ExileCreaturesDamagedBySourceInsteadOfDyingEffect.class).stream()
                .anyMatch(effect -> effect.affectedPermanentId() != null && DamageHistory.any(gameData.turnHistory(),
                        DamageHistory.by(effect.affectedPermanentId())
                                .and(DamageHistory.toPermanent(dying.getId())).and(DamageHistory.toCreature())));
    }

    private record ExilingPlane(ExileCreaturesInsteadOfDyingWithLifeLossEffect effect, Card card) {
    }

    private static ExilingPlane exilingPlane(GameData gameData) {
        if (gameData.planechase == null) {
            return null;
        }
        for (var planar : gameData.planechase.faceUp) {
            for (var effect : planar.getCard().getStaticEffects()) {
                if (effect instanceof ExileCreaturesInsteadOfDyingWithLifeLossEffect exile) {
                    return new ExilingPlane(exile, planar.getCard());
                }
            }
        }
        return null;
    }
}
