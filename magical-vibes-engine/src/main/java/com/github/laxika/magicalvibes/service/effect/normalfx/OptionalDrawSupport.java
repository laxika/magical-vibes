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
        return drawService.isDrawPrevented(gameData, playerId, Math.max(0, amount - 1));
    }

    /** {@link #cannotChooseToDraw} for an optional {@code action} that is a draw or starts with one; else false. */
    public boolean startsWithImpossibleDraw(GameData gameData, StackEntry entry, CardEffect action, UUID playerId) {
        CardEffect leading = action instanceof SequenceEffect sequence && !sequence.steps().isEmpty()
                ? sequence.steps().getFirst() : action;
        return leading instanceof DrawCardEffect draw && cannotChooseToDraw(gameData, entry, draw, playerId);
    }
}
