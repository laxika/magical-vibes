package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellIfNameFoundElsewhereEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Bazaar of Wonders: counters the triggering spell only if a card with the same name sits in any
 * graveyard, or a nontoken permanent with the same name is on any battlefield. The spell itself is
 * on the stack while this resolves, so it never matches itself.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CounterSpellIfNameFoundElsewhereEffectHandler implements NormalEffectHandlerBean {

    private final CounterSupport counterSupport;
    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CounterSpellIfNameFoundElsewhereEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID targetCardId = entry.getTargetId();
        if (targetCardId == null) return;

        StackEntry targetEntry = counterSupport.findCounterTarget(gameData, targetCardId, entry);
        if (targetEntry == null) return;

        // A face-down spell has no name (CR 708.2), so no card has the same one.
        if (targetEntry.isCastFaceDown() || !nameFoundElsewhere(gameData, CardNames.of(targetEntry.getCard()))) {
            GameText shownName = GameText.of(FaceDownVisibility.ref(gameData, targetEntry));
            gameLogService.append(gameData, GameLog.builder().text(entry.getCard().getName() + " does not counter ")
                    .text(shownName).text(" — no card with that name in a graveyard or on the battlefield.").build());
            return;
        }

        counterSupport.counterSpell(gameData, entry, targetEntry);
    }

    private boolean nameFoundElsewhere(GameData gameData, List<String> spellNames) {
        for (List<Card> graveyard : gameData.playerGraveyards.values()) {
            for (Card card : graveyard) {
                if (CardNames.share(spellNames, CardNames.of(card))) return true;
            }
        }
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            for (Permanent permanent : battlefield) {
                Card card = permanent.getCard();
                if (!card.isToken()
                        && CardNames.share(spellNames, gameQueryService.namesOf(gameData, permanent))) return true;
            }
        }
        return false;
    }
}
