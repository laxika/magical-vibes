package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnDelayedGraveyardCardUnderControlEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Resolves the delayed "put that card onto the battlefield under [a player's] control at the
 * beginning of the next end step" trigger (Seraph, Grave Betrayal, Endless Whispers, Shirei). The
 * trigger uses the stack when the end step begins, so this runs only when it resolves.
 *
 * <p>The card enters through the entry batch, which keeps it under the return's controller, gives it the return's
 * counters and colour and subtype grants as it enters, asks what an Aura card (one that died animated) enchants or
 * leaves it in the graveyard with nothing to enchant (CR 303.4f, 303.4g), and records it as returned this resolution
 * for a control-loss sacrifice step that follows (Seraph).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReturnDelayedGraveyardCardUnderControlEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnDelayedGraveyardCardUnderControlEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var returnEffect = (ReturnDelayedGraveyardCardUnderControlEffect) effect;
        UUID cardId = entry.getTriggeringCardId();
        Card cardToReturn = cardId == null ? null : gameQueryService.findCardInGraveyardById(gameData, cardId);
        if (cardToReturn == null) {
            // No longer in a graveyard (moved/exiled/reanimated already, or it was a token) —
            // you don't get it back.
            log.info("Game {} - Delayed return under control for card {} skipped (no longer in a graveyard)",
                    gameData.id, cardId);
            return;
        }
        if (!entry.isTriggeringCardIncarnation(gameData.graveyardEntryVersion(cardToReturn.getId()))) {
            // The card left the graveyard and came back, so this is a new object the delayed
            // return was not made for (CR 400.7).
            log.info("Game {} - Delayed return under control for card {} skipped (new graveyard object)",
                    gameData.id, cardId);
            return;
        }
        if (gameQueryService.cantEnterFaceUp(cardToReturn)) {
            return;
        }
        if (gameQueryService.isCardBlockedFromEnteringFromZone(gameData, cardToReturn, Zone.GRAVEYARD)) {
            gameLogService.append(gameData,
                    GameLog.cardThen(cardToReturn, " can't return from the graveyard; it stays in the graveyard."));
            return;
        }

        // "with an additional +1/+1 counter on it" / "is a black Zombie in addition to its other colors and types"
        // (Grave Betrayal) — in effect as it enters.
        List<CardEffect> grants = new ArrayList<>();
        if (returnEffect.grantColor() != null) {
            grants.add(new GrantColorEffect(returnEffect.grantColor(), Subjects.target()));
        }
        if (returnEffect.grantSubtype() != null) {
            grants.add(new GrantSubtypeEffect(returnEffect.grantSubtype(), Subjects.target()));
        }
        boolean withCounters = returnEffect.counterType() != null && returnEffect.counterAmount() > 0;
        var entering = new PutCardsOntoBattlefieldEffect.EnteringAs(null,
                withCounters ? returnEffect.counterType() : null,
                new Fixed(withCounters ? returnEffect.counterAmount() : 0), grants, null);
        battlefieldEntryBatchSupport.begin(gameData, List.of(new BattlefieldEntryCard(
                returnEffect.returnControllerId(), gameQueryService.findGraveyardOwnerById(gameData, cardId),
                cardToReturn, Zone.GRAVEYARD, null, null, null, List.of(), false, entering, null, null)
                .recordingReturn()));
    }
}
