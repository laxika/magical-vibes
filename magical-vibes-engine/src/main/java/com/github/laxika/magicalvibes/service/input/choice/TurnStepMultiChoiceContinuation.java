package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * The permanents an untap lock (Static Orb, Stoic Angel) lets untap, no more of those a lock counts than it allows; the
 * untap step then goes on by itself ({@link Epilogue#NONE}).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TurnStepMultiChoiceContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TurnProgressionService turnProgressionService;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.StaticOrbUntap.class);
    }

    /** Every untap lock binding at once caps how many of the permanents it counts may untap. */
    @Override
    public void validate(GameData gameData, Player player, MultiPermanentChoiceContext context,
                         List<UUID> permanentIds) {
        if (!(context instanceof MultiPermanentChoiceContext.StaticOrbUntap orbUntap)) {
            return;
        }
        for (var restriction : orbUntap.remainingRestrictions()) {
            long matching = permanentIds.stream()
                    .map(id -> gameQueryService.findPermanentById(gameData, id))
                    .filter(Objects::nonNull)
                    .filter(perm -> restriction.filter() == null
                            || predicateEvaluationService.matchesPermanentPredicate(
                            gameData, perm, restriction.filter()))
                    .count();
            if (matching > restriction.maxUntap()) {
                throw new IllegalStateException("At most " + restriction.maxUntap()
                        + " of these permanents can untap");
            }
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        return switch (context) {
            case MultiPermanentChoiceContext.StaticOrbUntap ctx -> {
                untapUnderLock(gameData, permanentIds, ctx);
                yield Epilogue.NONE;
            }
            default -> throw new IllegalStateException("Not an untap step multi-permanent choice: "
                    + context);
        };
    }

    private void untapUnderLock(GameData gameData, List<UUID> permanentIds,
                                MultiPermanentChoiceContext.StaticOrbUntap context) {
        UUID activePlayerId = context.activePlayerId();

        List<Card> untappedCards = new ArrayList<>();
        for (UUID permId : permanentIds) {
            Permanent perm = gameQueryService.findPermanentById(gameData, permId);
            if (perm != null) {
                untappedCards.add(perm.getCard());
            }
        }
        String playerName = gameData.playerIdToName.get(activePlayerId);
        if (untappedCards.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(playerName + " untaps no permanents (untap lock)."));
        } else {
            gameLogService.append(gameData,
                    appendCards(GameLog.builder().text(playerName + " untaps "), untappedCards)
                            .text(" (untap lock).").build());
        }

        // Resume the untap step: of the permanents matching the lock's filter only the chosen ones
        // untap; permanents the filter excludes untap normally, and the rest of the untap-step
        // bookkeeping and turn advance proceed as normal.
        turnProgressionService.resumeStaticOrbUntap(gameData, activePlayerId, new HashSet<>(permanentIds),
                context.filter(), context.remainingRestrictions(), context.excludedIds());
    }

    /** Appends {@code cards} as comma-separated card segments (each hoverable) to {@code builder}. */
    private static GameLog.Builder appendCards(GameLog.Builder builder, List<Card> cards) {
        for (int i = 0; i < cards.size(); i++) {
            if (i > 0) {
                builder.text(", ");
            }
            builder.card(cards.get(i));
        }
        return builder;
    }
}
