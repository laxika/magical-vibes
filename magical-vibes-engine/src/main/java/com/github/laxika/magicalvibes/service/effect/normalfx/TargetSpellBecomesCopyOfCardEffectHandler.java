package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.TargetSpellBecomesCopyOfCardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class TargetSpellBecomesCopyOfCardEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return TargetSpellBecomesCopyOfCardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        TargetSpellBecomesCopyOfCardEffect copyEffect = (TargetSpellBecomesCopyOfCardEffect) effect;
        UUID targetId = entry.getTargetId();
        if (targetId == null || copyEffect.copyOfCard() == null) {
            return;
        }

        StackEntry targetSpell = gameData.stack.stream()
                .filter(stackEntry -> stackEntry.isIdentifiedBy(targetId))
                .findFirst()
                .orElse(null);
        if (targetSpell == null) {
            log.info("Game {} - Target spell no longer on stack for copy-characteristics effect", gameData.id);
            return;
        }

        Card originalCard = targetSpell.getCard();
        Card copiedCard = originalCard.createRuntimeCopyWithFace(copyEffect.copyOfCard());
        // CR 702.34a: the exile-instead replacement is part of the flashback ability, which the
        // spell no longer has once it has become Lightning Bolt.
        targetSpell.setCastWithFlashback(false);
        targetSpell.setCastCard(copiedCard);
        targetSpell.setDescription(copiedCard.getName());
        targetSpell.replaceEffectsToResolve(copiedCard.getCastingCostsAndSpellEffects());
        // As the spell becomes the card it stops having any targets; its controller choosing new targets is what
        // gives it one (Transcantation's ruling), a step the card composes after this one.
        targetSpell.setTargetFilter(copiedCard.getTargetFilter());
        targetSpell.setTargetFilters(List.of());
        targetSpell.setTargetZone(null);
        targetSpell.setTargetId(null);
        targetSpell.setMultiTargetConstraint(null);
        targetSpell.setTargetCardIds(List.of());
        targetSpell.setTargetCardGroupSizes(List.of());
        targetSpell.setPrimaryTargetStoredSeparately(false);
        targetSpell.setDeclaredTargetIds(List.of());
        if (copiedCard.hasType(CardType.INSTANT)) {
            targetSpell.setEntryType(StackEntryType.INSTANT_SPELL);
        } else if (copiedCard.hasType(CardType.SORCERY)) {
            targetSpell.setEntryType(StackEntryType.SORCERY_SPELL);
        }

        gameLogService.append(gameData,
                GameLog.textCardText(originalCard.getName() + " becomes a copy of ", copiedCard, "."));
        log.info("Game {} - {} becomes a copy of {}", gameData.id, originalCard.getName(), copiedCard.getName());
    }
}
