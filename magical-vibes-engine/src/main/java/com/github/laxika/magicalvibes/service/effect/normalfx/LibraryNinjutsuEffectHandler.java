package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.LibraryNinjutsuEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** Resolves the battlefield half of a library-ninjutsu ability. */
@Slf4j
@Component
@RequiredArgsConstructor
public class LibraryNinjutsuEffectHandler implements NormalEffectHandlerBean {

    private final BattlefieldEntryService battlefieldEntryService;
    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return LibraryNinjutsuEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        LibraryNinjutsuEffect libraryNinjutsu = (LibraryNinjutsuEffect) effect;
        UUID controllerId = entry.getControllerId();
        Card card = entry.getCard();
        List<Card> library = gameData.playerDecks.get(controllerId);
        if (card == null || library == null || library.stream().noneMatch(candidate -> candidate.getId().equals(card.getId()))) {
            return;
        }
        if (gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, Zone.LIBRARY)) {
            gameLogService.append(gameData, GameLog.cardThen(card, " can't enter the battlefield and stays in the library."));
            return;
        }
        library.removeIf(candidate -> candidate.getId().equals(card.getId()));

        Permanent permanent = new Permanent(card, Zone.LIBRARY);
        permanent.tap();
        permanent.enterAttacking(true);
        permanent.setAttackTarget(libraryNinjutsu.attackTargetId());
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, permanent);
        if (gameQueryService.findPermanentById(gameData, permanent.getId()) == null) {
            // An as-enters choice paused its entry, or it entered elsewhere.
            return;
        }

        gameLogService.append(gameData, GameLog.cardThen(permanent.getCard(), permanent.isAttacking()
                ? " enters the battlefield tapped and attacking." : " enters the battlefield tapped."));
        log.info("Game {} - {} enters via library ninjutsu", gameData.id, card.getName());
        battlefieldEntryService.handleCreatureEnteredBattlefield(gameData, controllerId, card, null, false);
    }
}
