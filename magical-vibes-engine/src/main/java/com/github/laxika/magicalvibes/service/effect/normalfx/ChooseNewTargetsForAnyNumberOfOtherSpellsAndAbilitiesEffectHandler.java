package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseNewTargetsForAnyNumberOfOtherSpellsAndAbilitiesEffect;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class ChooseNewTargetsForAnyNumberOfOtherSpellsAndAbilitiesEffectHandler
        implements NormalEffectHandlerBean {

    private static final Set<StackEntryType> SPELLS_AND_ABILITIES = StackEntryType.SPELLS_AND_ABILITIES;

    private final PsychicBattleSupport psychicBattleSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseNewTargetsForAnyNumberOfOtherSpellsAndAbilitiesEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        for (int stackIndex = gameData.stack.size() - 1; stackIndex >= 0; stackIndex--) {
            StackEntry targetEntry = gameData.stack.get(stackIndex);
            if (targetEntry == entry
                    || targetEntry.isNonTargeting()
                    || !SPELLS_AND_ABILITIES.contains(targetEntry.getEntryType())) {
                continue;
            }

            // Each spell or ability gets its own per-target sequence, so a change that needs a later target
            // changed too is finished before the next one is offered (CR 115.7d).
            PendingMayAbility prompt = psychicBattleSupport.nextChoicePrompt(
                    gameData, entry.getCard(), entry.getControllerId(), targetEntry);
            if (prompt != null) {
                gameData.pendingMayAbilities.addFirst(prompt);
            }
        }
    }
}
