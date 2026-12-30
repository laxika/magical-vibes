package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.EnteringInTurn;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Puts the named cards onto the battlefield as one batch, which asks its entry choices at the end of the step. How many
 * counters they enter with is worked out once, before any of them moves (CR 608.2h). Cards manifested or cloaked from a
 * library enter one at a time instead (CR 701.40e, 701.58e), the next one after what the one before asks is answered.
 */
@Component
@RequiredArgsConstructor
public class PutCardsOntoBattlefieldEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    private final AmountEvaluationService amountEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutCardsOntoBattlefieldEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var put = (PutCardsOntoBattlefieldEffect) effect;
        List<BattlefieldEntryCard> entering = new ArrayList<>();
        boolean manifests = put.faceDownAs() != null && put.faceDownAs().manifestedOrCloaked();
        EnteringInTurn waited = entry.takeEnteringInTurn(entry.getResolvingEffectIndex());
        if (waited == null) {
            entry.recordStep(StepKind.RETURN, StepOutcome.NONE);
            if (manifests) {
                entry.recordStep(StepKind.MANIFEST, StepOutcome.NONE);
            }
        }
        boolean byTheirChoosers = put.controller() instanceof PlayerSubject.ItsChooser;
        boolean byTheirOwners = put.controller() instanceof PlayerSubject.OwnersOfCards;
        UUID one = put.controller() == null || byTheirChoosers || byTheirOwners ? null
                : subjectResolutionService.player(gameData, entry, put, put.controller());
        if (put.controller() != null && !byTheirChoosers && !byTheirOwners && one == null) {
            return;
        }
        var enteringAs = put.entering() == null ? null : put.entering().withCounterCount(
                put.entering().counter() == null ? 0 : Math.max(0, amountEvaluationService.evaluate(
                        gameData, put.entering().counters(), AmountContext.forStackEntry(entry, null))));
        if (enteringAs != null && enteringAs.attackRestriction() != null) {
            // "Attacking that player": the player is worked out once, as the effect is applied (CR 508.4).
            var restriction = enteringAs.attackRestriction();
            enteringAs = enteringAs.withAttackSide(new AttackTargetRestriction.Side(
                    subjectResolutionService.player(gameData, entry, put, restriction.player()),
                    restriction.planeswalkersTheyControl()));
        }
        if (enteringAs != null && enteringAs.blocking() != null) {
            var attackers = subjectResolutionService.permanents(gameData, entry, put, enteringAs.blocking().attacker());
            enteringAs = enteringAs.withBlocking(attackers.isEmpty() ? null
                    : new PutCardsOntoBattlefieldEffect.Blocking(enteringAs.blocking().attacker(),
                            attackers.getFirst().getId()));
        }
        var host = enteringAs == null ? null : enteringAs.host();
        List<UUID> hosts = host == null ? null : host.permanents() != null
                ? subjectResolutionService.permanents(gameData, entry, put, host.permanents()).stream()
                .map(Permanent::getId).toList()
                : List.copyOf(subjectResolutionService.players(gameData, entry, put, host.players()));
        for (SubjectResolutionService.LocatedCard located
                : subjectResolutionService.locatedCards(gameData, entry, put, put.cards())) {
            if (waited != null && !waited.cardIds().contains(located.card().getId())) {
                continue;
            }
            if (located.zone() == Zone.BATTLEFIELD) {
                // "This card" named while it is still a permanent (sourceObjectCard()) is already there.
                continue;
            }
            if (located.card().isPlainToken()) {
                // A token that has left the battlefield can't come back onto it (CR 111.8).
                continue;
            }
            UUID named = byTheirOwners ? located.ownerId() : !byTheirChoosers ? one : subjectResolutionService.playersFor(
                    gameData, entry, put, put.controller(), located.card().getId()).stream().findFirst().orElse(null);
            boolean transformed = enteringAs != null && enteringAs.transformed();
            if (transformed && located.card().getTransformedFace() == null) {
                // A card without a back face to have up stays in its zone (CR 712.11a).
                continue;
            }
            Permanent permanent = new Permanent(located.card(), located.zone());
            if (transformed) {
                permanent.setCard(located.card().getTransformedFace());
                permanent.setTransformed(true);
            }
            var faceDown = enteringAs == null ? null : enteringAs.faceDown();
            if (faceDown != null && faceDown.cloaked()) {
                permanent.setFaceDownAsCloaked();
            } else if (faceDown != null) {
                permanent.setFaceDown(faceDown.power(), faceDown.toughness(), faceDown.types(), faceDown.subtypes());
                permanent.setManifested(faceDown.manifested());
            }
            UUID controllerId = battlefieldEntryService.withGatheredSpecimens(
                    gameData, named == null ? located.ownerId() : named, located.card());
            BattlefieldEntryCard entryCard = new BattlefieldEntryCard(
                    controllerId, located.ownerId(), located.card(), located.zone(), null).withTapped(put.tapped());
            if (enteringAs != null || put.controller() != null) {
                // Also marks that the instruction names who controls it, who then keeps another player's card.
                entryCard = entryCard.withEntering(enteringAs != null ? enteringAs
                        : new PutCardsOntoBattlefieldEffect.EnteringAs(null, null, new Fixed(0), List.of(), null));
            }
            if (named == null || put.youPutThem()) {
                entryCard = entryCard.putBy(entry.getControllerId());
            }
            if (hosts != null) {
                entryCard = entryCard.withHosts(hosts);
            }
            if (transformed) {
                entryCard = entryCard.withPreparedPermanent(permanent, List.of());
            }
            if (faceDown != null) {
                // Face down it has no copy or other entry ability to ask about (CR 708.3).
                entryCard = entryCard.withPreparedPermanent(permanent, List.of());
            }
            entering.add(entryCard.recordingReturn());
        }
        while (manifests && entering.stream().anyMatch(card -> card.origin() == Zone.LIBRARY)) {
            BattlefieldEntryCard next = entering.stream().filter(card -> card.origin() == Zone.LIBRARY).findFirst()
                    .orElseThrow();
            entering.remove(next);
            battlefieldEntryBatchSupport.begin(gameData, List.of(next));
            if (gameData.interaction.isAwaitingInput() && !entering.isEmpty()) {
                entry.setProgress(new EnteringInTurn(entry.getResolvingEffectIndex(),
                        entering.stream().map(card -> card.card().getId()).toList()));
                return;
            }
        }
        if (!entering.isEmpty()) {
            battlefieldEntryBatchSupport.begin(gameData, entering);
        }
    }
}
