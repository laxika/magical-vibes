package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Whether a player offered to draw ("you may draw a card", "each player may draw a card") can choose to: one an effect
 * stops from drawing that many cards can't (CR 121.3, 121.2b), so whatever is written after the draw doesn't happen
 * either. An empty library doesn't stop the choice (CR 121.3).
 */
@Component
@RequiredArgsConstructor
public class OptionalDrawSupport {

    private final DrawService drawService;
    private final AmountEvaluationService amountEvaluationService;
    private final GameQueryService gameQueryService;

    /** Whether {@code playerId} couldn't draw every card {@code draw} would make them draw now. */
    public boolean cannotChooseToDraw(GameData gameData, StackEntry entry, DrawCardEffect draw, UUID playerId) {
        Permanent source = entry.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        AmountContext context = AmountContext.forStackEntry(entry,
                source != null ? source : entry.getSourcePermanentSnapshot());
        int amount = amountEvaluationService.evaluate(gameData, draw.amount(),
                draw.amountPerPlayer() ? context.withControllerId(playerId) : context);
        return amount > 0 && drawService.isDrawPrevented(gameData, playerId, amount - 1);
    }

    /**
     * The most cards, up to {@code max}, a player offered to draw "up to" a number of cards can choose: no more than
     * they could draw now (CR 121.2b, 121.3).
     */
    public int mostChoosable(GameData gameData, UUID playerId, int max) {
        int most = 0;
        while (most < max && !drawService.isDrawPrevented(gameData, playerId, most)) {
            most++;
        }
        return most;
    }

    /** {@link #cannotChooseToDraw} for one of the draws the optional {@code action} offers ({@link #offeredDraws}). */
    public boolean offersImpossibleDraw(GameData gameData, StackEntry entry, CardEffect action, UUID playerId) {
        return offeredDraws(action).stream().anyMatch(draw -> cannotChooseToDraw(gameData, entry, draw, playerId));
    }

    /**
     * The draws a player offered {@code action} chooses to make: the action itself or its first step, and every draw of
     * a {@link SequenceEffect#oneAction}. A later step of a plain sequence only follows the offered action ("you may
     * discard your hand. If you do, draw ...").
     */
    static List<DrawCardEffect> offeredDraws(CardEffect action) {
        return switch (action) {
            case DrawCardEffect draw -> List.of(draw);
            case SequenceEffect sequence when sequence.oneAction() -> sequence.steps().stream()
                    .flatMap(step -> offeredDraws(step).stream()).toList();
            case SequenceEffect sequence -> offeredDraws(sequence.steps().getFirst());
            case null, default -> List.of();
        };
    }
}
