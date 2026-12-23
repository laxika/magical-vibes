package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnThisSpellToHandThenDiscardAtRandomEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Hanabi Blast: return this spell to its owner's hand, then discard a card at random.
 *
 * <p>The spell is back in hand before the discard, so it is one of the candidates — with an empty
 * hand it discards itself, which is what keeps the card from being free repeatable damage. The
 * engine moves a resolved spell off the stack only after resolution finishes, so instead of putting
 * the card into the hand here the handler picks uniformly among the hand plus the spell card and
 * then sets the spell's disposition: return-to-hand when some other card was discarded, the default
 * graveyard when the spell picked itself.
 */
@Component
@RequiredArgsConstructor
public class ReturnThisSpellToHandThenDiscardAtRandomEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final PlayerInteractionSupport playerInteractionSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnThisSpellToHandThenDiscardAtRandomEffect.class;
    }

    /**
     * The spell card itself returns to its owner's hand before the discard, so it is one of the cards that can be
     * discarded, unless flashback exiles it instead (CR 702.34a). A copy isn't a card and joins no hand.
     */
    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        if (entry.getCard() == null) {
            return;
        }
        if (entry.isCastWithFlashback()) {
            entry.setReturnToHandAfterResolving(true);
        } else if (!entry.isCopy()) {
            gameData.addCardToHand(entry.getOwnerId(), entry.getPhysicalCard());
            entry.setSpellDispositionHandled(true);
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(), " is returned to its owner's hand."));
        }
        // Self-inflicted discard, so no opponent-discard punishers apply.
        gameData.discardCausedByOpponent = false;
        playerInteractionSupport.resolveRandomDiscardCards(gameData, entry.getControllerId(),
                entry.getCard().getName(), 1);
    }
}
