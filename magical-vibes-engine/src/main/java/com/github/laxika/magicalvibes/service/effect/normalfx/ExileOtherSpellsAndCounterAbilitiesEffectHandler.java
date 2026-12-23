package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileOtherSpellsAndCounterAbilitiesEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.state.StateTriggerService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Summary Dismissal: exile every other spell still on the stack (including uncounterable ones), and
 * counter every activated/triggered ability. The resolving spell itself is still on the stack while it
 * resolves (CR 608.2n puts it into the graveyard only as the final part of resolution), so it is skipped here.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExileOtherSpellsAndCounterAbilitiesEffectHandler implements NormalEffectHandlerBean {

    private static final Set<StackEntryType> SPELL_TYPES = Set.of(
            StackEntryType.CREATURE_SPELL, StackEntryType.ENCHANTMENT_SPELL,
            StackEntryType.SORCERY_SPELL, StackEntryType.INSTANT_SPELL,
            StackEntryType.ARTIFACT_SPELL, StackEntryType.PLANESWALKER_SPELL, StackEntryType.BATTLE_SPELL);

    private final CounterSupport counterSupport;
    private final ExileService exileService;
    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final StateTriggerService stateTriggerService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileOtherSpellsAndCounterAbilitiesEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        // Snapshot — removing mutates the stack.
        List<StackEntry> remaining = new ArrayList<>(gameData.stack);

        for (StackEntry se : remaining) {
            if (se == entry || !gameData.stack.contains(se)) {
                continue;
            }

            StackEntryType type = se.getEntryType();
            if (type == StackEntryType.ACTIVATED_ABILITY || type == StackEntryType.TRIGGERED_ABILITY) {
                if (gameQueryService.areAbilitiesUncounterable(gameData)) {
                    log.info("Game {} - {}'s ability cannot be countered", gameData.id, se.getCard().getName());
                    continue;
                }
                counterSupport.counterSpell(gameData, entry, se);
                continue;
            }

            if (!SPELL_TYPES.contains(type)) {
                continue;
            }

            // Exile — not a counter event (uncounterable spells still leave; Guile does not apply).
            gameData.stack.remove(se);
            stateTriggerService.cleanupResolvedStateTrigger(gameData, se);
            if (SpellDeparture.replaceExile(gameData, gameLogService, se)) {
                continue;
            }
            if (!se.isCopy()) {
                exileService.exileCard(gameData, se.getOwnerId(), se.getPhysicalCard());
            }
            gameLogService.append(gameData, GameLog.cardThen(se.getCard(), " is exiled."));
            log.info("Game {} - {} exiled from stack by {}",
                    gameData.id, se.getCard().getName(), entry.getCard().getName());
        }
    }
}
