package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Returns the chosen permanents to their owners' hands, skipping any that has left the battlefield since it was
 * offered: the targets a resolving ability chose (Resounding Wave's cycling trigger, none allowed), ending keeping the
 * priority passes; and the permanents returned to keep a source ("sacrifice it unless you return N …"), ending with
 * state-based actions checked first.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BounceChosenContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.ReturnTargetPermanentsToHand.class,
                MultiPermanentChoiceContext.ForcedReturnToHand.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        return switch (context) {
            case MultiPermanentChoiceContext.ReturnTargetPermanentsToHand ignored -> {
                if (permanentIds.isEmpty()) {
                    gameLogService.append(gameData, GameLog.text(
                            gameData.playerIdToName.get(player.getId()) + " chooses not to return any permanents."));
                } else {
                    bounce(gameData, permanentIds, player.getId());
                }
                // Resume resolving remaining effects on the same ability (e.g. the cycling draw)
                yield Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            case MultiPermanentChoiceContext.ForcedReturnToHand ctx -> {
                bounce(gameData, permanentIds, ctx.returningPlayerId());
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            default -> throw new IllegalStateException("Not a return-to-hand choice: " + context);
        };
    }

    private void bounce(GameData gameData, List<UUID> permanentIds, UUID returningPlayerId) {
        List<Card> bouncedCards = new ArrayList<>();
        List<Permanent> chosen = permanentIds.stream()
                .map(permanentId -> gameQueryService.findPermanentById(gameData, permanentId))
                .filter(Objects::nonNull)
                .toList();
        departureService.departNow(gameData, DepartureBatch.moving(chosen, Destination.hand()),
                DepartureService.Hooks.afterEach((intent, perm, snapshot, leftFor) -> {
                    if (leftFor == Zone.HAND) {
                        bouncedCards.add(perm.getCard());
                    }
                }));
        if (!bouncedCards.isEmpty()) {
            permanentRemovalService.removeOrphanedAuras(gameData);
            gameLogService.append(gameData, GameLog.builder().cards(bouncedCards)
                    .text((bouncedCards.size() == 1 ? " is" : " are") + " returned to their owners' hands.").build());
            log.info("Game {} - {} returns {} permanents to hand", gameData.id,
                    gameData.playerIdToName.get(returningPlayerId), bouncedCards.size());
        }
    }
}
