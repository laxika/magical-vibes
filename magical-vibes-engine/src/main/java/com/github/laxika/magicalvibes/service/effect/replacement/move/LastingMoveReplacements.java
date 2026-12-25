package com.github.laxika.magicalvibes.service.effect.replacement.move;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ExileControlledPermanentsInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCreaturesDamagedBySourceInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCreaturesInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.ExileOwnCardsInsteadOfGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOnBottomOfLibraryInsteadOfGraveyardOrExileEffect;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.replacement.MoveRider;
import com.github.laxika.magicalvibes.model.replacement.ZoneMoveEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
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
                PutCardsOnBottomOfLibraryInsteadOfGraveyardOrExileEffect.class)
                && !isToken(gameQueryService, gameData, event)) {
            into.add(new MoveReplacement("Lasting:bottom", "Put it on the bottom of its owner's library",
                    Destination.libraryBottom()));
        }
        if (!toGraveyard) {
            return;
        }
        if (gameData.hasFloatingEffectOnPlayer(event.ownerId(),
                ExileOwnCardsInsteadOfGraveyardEffect.class)
                && !isToken(gameQueryService, gameData, event)
                || gameData.exilesInsteadOfGraveyard(card.getId())) {
            into.add(MoveReplacement.exile("Lasting:cards"));
        }
        Permanent permanent = event.permanent();
        if (permanent == null) {
            return;
        }
        if (gameData.hasFloatingEffectOnPlayer(event.controllerId(),
                ExileControlledPermanentsInsteadOfDyingEffect.class)) {
            into.add(new MoveReplacement("Lasting:permanents",
                    "Exile it and return it at the beginning of the next end step", Destination.exile(),
                    new MoveRider.ReturnAtNextEndStep()));
        }
        ExilingPlane plane = exilingPlane(gameData);
        boolean exiledByRule = resolvedRuleExiles(gameData, event.controllerId())
                || damagerExilesThisTurn(gameData, permanent);
        if (plane == null && !exiledByRule || !(gameData.leftAsCreature(permanent.getId())
                || gameQueryService.isCreature(gameData, permanent))) {
            return;
        }
        if (plane != null) {
            into.add(new MoveReplacement("Lasting:plane", GameText.plain(plane.card().getName()), Destination.exile(),
                    List.of(new MoveRider.LifeLoss(plane.effect().lifeLoss(), plane.card().getName()))));
        }
        if (exiledByRule) {
            into.add(MoveReplacement.exile("Lasting:creatures"));
        }
    }

    /**
     * Whether a resolved "if a creature [an opponent controls] would die, exile it instead" covers this controller's.
     */
    private static boolean resolvedRuleExiles(GameData gameData, UUID controllerId) {
        return gameData.floatingEffectsOfTypes(ExileCreaturesInsteadOfDyingEffect.class).stream()
                .anyMatch(fe -> SubjectResolutionService.namesPlayer(null, fe.you(), controllerId,
                        ((ExileCreaturesInsteadOfDyingEffect) fe.effect()).controllers()));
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

    private record ExilingPlane(ExileCreaturesInsteadOfDyingEffect effect, Card card) {
    }

    private static ExilingPlane exilingPlane(GameData gameData) {
        if (gameData.planechase == null) {
            return null;
        }
        for (var planar : gameData.planechase.faceUp) {
            for (var effect : planar.getCard().getStaticEffects()) {
                if (effect instanceof ExileCreaturesInsteadOfDyingEffect exile) {
                    return new ExilingPlane(exile, planar.getCard());
                }
            }
        }
        return null;
    }
}
