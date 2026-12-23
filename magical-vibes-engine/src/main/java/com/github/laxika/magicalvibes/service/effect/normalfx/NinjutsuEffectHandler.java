package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.NinjutsuEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link NinjutsuEffect}: puts the source card from its controller's hand onto the
 * battlefield tapped and attacking (CR 702.49a).
 *
 * <p>The ninja enters attacking the same player or planeswalker the creature returned as part of the
 * cost was attacking (CR 702.49c) — that defender was captured at activation time and travels on the
 * effect. It was never declared as an attacker, so no attack triggers or attack legality checks apply
 * (CR 508.4). When that player, planeswalker or battle is no longer there to be attacked, it enters tapped but isn't
 * attacking (CR 508.4a, settled as it enters).
 *
 * <p>If the card has left the owner's hand in response (discarded, milled, stolen), the ability does
 * nothing, even if the card has come back to the hand since: it is a new object (CR 400.7).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NinjutsuEffectHandler implements NormalEffectHandlerBean {

    private final BattlefieldEntryService battlefieldEntryService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return NinjutsuEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        NinjutsuEffect e = (NinjutsuEffect) effect;
        UUID controllerId = entry.getControllerId();
        Card card = entry.getCard();
        List<Card> hand = gameData.playerHands.get(controllerId);
        if (card == null || hand == null
                || !entry.isSourceCardHandStay(gameData.handEntryVersions.getOrDefault(card.getId(), 0L))
                || !hand.remove(card)) {
            return;
        }

        Permanent permanent = new Permanent(card, Zone.HAND);
        permanent.tap();
        permanent.enterAttacking(true);
        permanent.setAttackTarget(e.attackTargetId());
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, permanent);

        if (gameQueryService.findPermanentById(gameData, permanent.getId()) == null) {
            // An as-enters choice paused its entry, or it entered elsewhere.
            return;
        }
        gameLogService.append(gameData, GameLog.cardThen(permanent.getCard(), permanent.isAttacking()
                ? " enters the battlefield tapped and attacking." : " enters the battlefield tapped."));
        log.info("Game {} - {} enters via ninjutsu", gameData.id, card.getName());

        battlefieldEntryService.handleCreatureEnteredBattlefield(gameData, controllerId, card, null, false);
    }
}
