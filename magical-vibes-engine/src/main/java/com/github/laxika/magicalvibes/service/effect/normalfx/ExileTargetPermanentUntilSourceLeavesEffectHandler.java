package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LastKnownCardStats;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.action.PendingExileReturn;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExileTargetPermanentUntilSourceLeavesEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileTargetPermanentUntilSourceLeavesEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (ExileTargetPermanentUntilSourceLeavesEffect) effect;
        entry.recordStep(StepKind.EXILE, StepOutcome.NONE);
        List<Permanent> named = subjectResolutionService.permanents(gameData, entry, effect, e.permanents());
        if (named.isEmpty()) {
            return;
        }

        UUID sourcePermanentId = entry.getSourcePermanentId();
        Permanent sourcePermanent = sourcePermanentId == null
                ? null
                : gameQueryService.findPermanentById(gameData, sourcePermanentId);
        if (sourcePermanent == null && sourcePermanentId != null) {
            // Phasing out isn't leaving the battlefield, so the duration hasn't ended (CR 702.26d, 610.3b).
            sourcePermanent = gameData.findPhasedOutPermanent(sourcePermanentId);
        }
        if (sourcePermanentId == null) {
            UUID controllerId = entry.getControllerId();
            List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
            if (battlefield != null) {
                for (Permanent p : battlefield) {
                    if (p.getCard() == entry.getCard()) {
                        sourcePermanentId = p.getId();
                        sourcePermanent = p;
                        break;
                    }
                }
            }
        }

        if (sourcePermanent == null && !e.exileIfSourceAlreadyLeft()) {
            log.info("Game {} - Source permanent for {} no longer on battlefield, effect does nothing",
                    gameData.id, entry.getCard().getName());
            return;
        }

        Permanent source = sourcePermanent;
        UUID sourceId = sourcePermanentId;
        // Each as it was before any of them left (CR 608.2h).
        Map<UUID, LastKnownCardStats> lastKnown = new HashMap<>();
        for (Permanent target : named) {
            LastKnownCardStats stats = ExileTargetPermanentEffectHandler.asLastKnown(gameData, gameQueryService, target);
            lastKnown.put(target.getId(), stats);
            entry.getLastKnownPermanentPowers().put(target.getId(), stats.power());
        }
        departureService.departNow(gameData, DepartureBatch.moving(named, Destination.exile()),
                DepartureService.Hooks.afterEach((intent, target, snapshot, leftFor) -> {
                    if (leftFor == Zone.EXILE) {
                        exiledUntilSourceLeaves(gameData, entry, e, target, snapshot, lastKnown.get(target.getId()),
                                source, sourceId);
                    }
                }));

        permanentRemovalService.removeOrphanedAuras(gameData);
    }

    private void exiledUntilSourceLeaves(GameData gameData, StackEntry entry,
                                         ExileTargetPermanentUntilSourceLeavesEffect e, Permanent target,
                                         DepartureSnapshot snapshot, LastKnownCardStats lastKnown,
                                         Permanent sourcePermanent, UUID sourcePermanentId) {
        Card card = target.getOriginalCard();
        if (e.imprint() && sourcePermanent != null) {
            gameData.setImprintedCard(sourcePermanent.getCard(), card);
        }

        gameLogService.append(gameData, GameLog.cardTextCard(card, " is exiled by ", entry.getCard(), "."));
        log.info("Game {} - {} exiles {} until it leaves the battlefield",
                gameData.id, entry.getCard().getName(), card.getName());

        if (!card.isToken() && sourcePermanent != null) {
            // CR 713.8: a melded permanent leaving the battlefield puts both of its cards into the
            // zone, so each card that left returns separately.
            for (Card leavingCard : target.cardsLeavingBattlefield()) {
                var exiledEntry = gameData.findExiledCard(leavingCard.getId());
                if (exiledEntry != null && exiledEntry.sourcePermanentId() == null) {
                    gameData.associateExiledCardWithSource(leavingCard.getId(), sourcePermanentId);
                }
                gameData.addExileReturnOnPermanentLeave(sourcePermanentId,
                        new PendingExileReturn(leavingCard, snapshot.ownerId())
                                .throughLeavesAbility(e.returnsOnSourceLeavesTrigger()));
                if (e.imprint()) {
                    // "All abilities of the exiled card" of an imprint reads only what this exile exiled
                    // (CR 607.2a).
                    gameData.linkExiledCardToAbility(leavingCard.getId(), CardSubject.ExiledWithSource.IMPRINT);
                }
                if (e.controllerMayCastWithAnyMana() && gameData.findExiledCard(leavingCard.getId()) != null) {
                    gameData.grantExilePlayPermission(leavingCard.getId(), entry.getControllerId(), Duration.PERMANENT);
                    gameData.updateExilePlayPermission(leavingCard.getId(),
                            granted -> CastingPermissionService.castOnly(leavingCard, granted));
                    gameData.updateExilePlayPermission(leavingCard.getId(), granted -> granted.withAnyManaType(true));
                }
            }
        }
        List<MovedCard> moved = new ArrayList<>();
        ExileTargetPermanentEffectHandler.addMovedCards(gameData, target.getId(),
                ExileTargetPermanentEffectHandler.leavingCards(target), moved);
        entry.addToStep(StepKind.EXILE, StepOutcome.ofObjects(List.of(target.getId()),
                List.of(snapshot.controllerId()), moved)
                .withLastKnownPermanents(List.of(lastKnown)));
    }
}
