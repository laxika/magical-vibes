package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PlayersAsked;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.BidLifeEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves the life-bid step {@link BidLifeEffect}. The controller opens the bidding (at the opening bid, or asked for
 * "a bid of any number"); then each other bidder, in turn order from the controller (CR 101.4), is asked in a
 * {@link PendingInteraction.LifeBidChoice} to top the high bid or pass, round after round, until the bidding comes back
 * to the high bidder with no raise. A lone bidder's opening bid stands at once, unasked.
 *
 * <p>The bidding is the entry's {@link PlayersAsked}: the bidders in the order they are asked, each going to the end once
 * they answered, and the standing bid as its one answer. The handler resolves again on each answer and changes nothing
 * but that and the bid log lines, so a later step may read it: once the high bid
 * stands it records {@link StepKind#BID} (the high bid, the high bidder). The life loss and the prize are the steps
 * that follow, so a Lich's Duel Mastery sacrifice replacing that loss asks its CR 616.1 questions in the loss's own step
 * without redoing the bidding.
 */
@Component
@RequiredArgsConstructor
public class BidLifeEffectHandler implements NormalEffectHandlerBean {

    /** A bid is a life loss, not a payment: any number may be bid (rulings). */
    static final int MAX_BID = Integer.MAX_VALUE;

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return BidLifeEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var bid = (BidLifeEffect) effect;
        PlayersAsked asked = entry.playersAsked(entry.getResolvingEffectIndex());
        asked = asked == null ? opened(gameData, entry, bid)
                : afterLastBid(gameData, entry, asked);
        PlayersAsked.Number high = asked.answers().isEmpty() ? null
                : asked.answers(PlayersAsked.Number.class).getFirst();
        // A bidder who left the game isn't asked; a high bid still stands without its player.
        while (asked.current() != null && !gameData.playerIds.contains(asked.current())
                && (high == null || !asked.current().equals(high.playerId()))) {
            asked = asked.skipped();
        }
        UUID next = asked.current();
        gameData.rerunCurrentEffectAfterInteraction = false;
        if (next == null || high != null && next.equals(high.playerId())) {
            entry.endProgress(entry.getResolvingEffectIndex());
            entry.recordStep(StepKind.BID, high == null ? StepOutcome.NONE
                    : StepOutcome.ofAmount(high.value(), List.of(high.playerId())));
            return;
        }
        entry.setProgress(asked);
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LifeBidChoice(next,
                high == null ? 0 : high.value(), MAX_BID, GameText.of(FaceDownVisibility.ref(gameData, entry)),
                high == null ? next : high.playerId(), high == null, bid.prize(),
                bid.prize() == BidLifeEffect.Prize.CARDS ? null : entry.getTargetId()));
    }

    /** The bidding before anyone is asked: the controller first, their bid standing unless it is "of any number". */
    private PlayersAsked opened(GameData gameData, StackEntry entry, BidLifeEffect bid) {
        UUID controllerId = entry.getControllerId();
        List<UUID> bidders = subjectResolutionService.players(gameData, entry, bid, bid.bidders());
        PlayersAsked asked = PlayersAsked.asking(entry.getResolvingEffectIndex(),
                SubjectResolutionService.turnOrderFrom(gameData, controllerId).stream()
                        .filter(playerId -> playerId.equals(controllerId) || bidders.contains(playerId))
                        .toList());
        if (bid.openingBid() == null) {
            return asked;
        }
        var opening = new PlayersAsked.Number(controllerId, bid.openingBid());
        return nextRound(asked.answered(opening), controllerId, opening);
    }

    /** The bid just made tops the standing one or passes, and its bidder is asked again after the others. */
    private PlayersAsked afterLastBid(GameData gameData, StackEntry entry, PlayersAsked asked) {
        List<PlayersAsked.Number> bids = asked.answers(PlayersAsked.Number.class);
        if (bids.isEmpty() || asked.remaining().contains(bids.getLast().playerId())) {
            // Resolved again without a new bid.
            return asked;
        }
        PlayersAsked.Number last = bids.getLast();
        boolean raises = bids.size() == 1 || last.value() > bids.getFirst().value();
        gameLogService.append(gameData, GameLog.builder().text(gameData.playerIdToName.get(last.playerId())
                        + (raises ? " bids " + last.value() + " life for " : " passes on "))
                .text(GameText.of(FaceDownVisibility.ref(gameData, entry))).text(".").build());
        return nextRound(asked, last.playerId(), raises ? last : bids.getFirst());
    }

    private static PlayersAsked nextRound(PlayersAsked asked, UUID lastBidderId, PlayersAsked.Number high) {
        List<UUID> order = new ArrayList<>(asked.remaining());
        order.add(lastBidderId);
        return new PlayersAsked(asked.effectIndex(), order, List.of(high));
    }
}
