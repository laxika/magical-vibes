package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnDamagedCreaturesThatDiedUnderControlEffect;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Resolves Krovikan Vampire's end-step return: each creature card this source damaged that died
 * this turn and is still continuously in a graveyard enters under the ability's controller. They enter
 * together through the entry batch, which keeps each under that controller, asks what an Aura card (one that died
 * animated) enchants or leaves it in the graveyard with nothing to enchant (CR 303.4f, 303.4g), and records them as
 * returned this resolution for the control-loss sacrifice step that follows.
 */
@Component
@RequiredArgsConstructor
public class ReturnDamagedCreaturesThatDiedUnderControlEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnDamagedCreaturesThatDiedUnderControlEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID sourcePermanentId = entry.getSourcePermanentId();
        if (sourcePermanentId == null) {
            return;
        }
        Set<UUID> cardIds = DamageHistory.damagedCreatureCardsInGraveyard(gameData.turnHistory(),
                DamageHistory.by(sourcePermanentId));
        if (cardIds == null || cardIds.isEmpty()) {
            return;
        }

        List<BattlefieldEntryCard> batch = new ArrayList<>();
        // Snapshot — returning removes from the tracking set via leave-graveyard cleanup.
        for (UUID cardId : new ArrayList<>(cardIds)) {
            Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
            if (card == null) {
                cardIds.remove(cardId);
                continue;
            }
            batch.add(new BattlefieldEntryCard(entry.getControllerId(),
                    gameQueryService.findGraveyardOwnerById(gameData, cardId), card, Zone.GRAVEYARD,
                    null, null, null, List.of(), false, PutCardsOntoBattlefieldEffect.EnteringAs.NOTHING_ELSE,
                    null, null).recordingReturn());
        }
        if (!batch.isEmpty()) {
            battlefieldEntryBatchSupport.begin(gameData, batch);
        }
    }
}
