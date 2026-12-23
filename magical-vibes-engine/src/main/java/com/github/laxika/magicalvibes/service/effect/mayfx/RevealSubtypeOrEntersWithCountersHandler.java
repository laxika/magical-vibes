package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealSubtypeOrEntersWithCountersEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.PreEntryChoiceSupport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Resolves "as this enters, you may reveal a [subtype] card from your hand", asked before the permanent enters: a
 * reveal instructs it to enter with the counters, and the paused entry resumes.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RevealSubtypeOrEntersWithCountersHandler implements MayEffectHandlerBean {

    private final GameLogService gameLogService;
    private final ObjectProvider<PreEntryChoiceSupport> preEntryChoiceSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RevealSubtypeOrEntersWithCountersEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        RevealSubtypeOrEntersWithCountersEffect reveal = ability.effects().stream()
                .filter(RevealSubtypeOrEntersWithCountersEffect.class::isInstance)
                .map(RevealSubtypeOrEntersWithCountersEffect.class::cast)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("The reveal choice is missing its effect"));
        BattlefieldEntryRequest request = reveal.entryRequest();
        if (request == null) {
            throw new IllegalStateException("The reveal question has no paused entry");
        }
        PreEntryChoiceSupport entries = preEntryChoiceSupport.getObject();
        Permanent entering = request.permanent();
        entering.answerEntryChoice(RevealSubtypeOrEntersWithCountersEffect.class);
        List<Card> revealable = entries.revealableForCounters(gameData, request.controllerId(), entering, reveal);
        if (accepted && !revealable.isEmpty()) {
            Card revealed = revealable.getFirst();
            entering.enterWithCounters(reveal.counterType(), reveal.counterCount());
            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " reveals " + revealed.getName()
                    + " — ", ability.sourceCard(), " enters with a counter."));
            log.info("Game {} - {} reveals {} to have {} enter with counters", gameData.id,
                    player.getUsername(), revealed.getName(), ability.sourceCard().getName());
        } else {
            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " declines to reveal for ",
                    ability.sourceCard(), "."));
        }
        entries.resumeEntry(gameData, request);
    }
}
