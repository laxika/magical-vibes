package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CopySpellRetargetEffect;
import com.github.laxika.magicalvibes.model.effect.CopyThisSpellForTargetControllerEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CopyThisSpellForTargetControllerEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final CopySupport copySupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CopyThisSpellForTargetControllerEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID targetId = entry.getTargetId();
        if (targetId == null) {
            return;
        }
        UUID copyControllerId = gameData.playerIds.contains(targetId)
                ? targetId
                : gameQueryService.findPermanentController(gameData, targetId);
        if (copyControllerId == null) {
            copyControllerId = entry.getRemovedPermanentControllers().getOrDefault(
                    targetId, entry.getControllerId());
        }

        Card spellCard = entry.getCard();

        // CR 707.10 — a spell that "can't be copied" is not copied.
        if (spellCard.isCantBeCopied()) {
            log.info("Game {} - {} can't be copied", gameData.id, spellCard.getName());
            return;
        }

        Card copyCard = copySupport.createCopyCard(spellCard);
        StackEntry copyEntry = copySupport.createCopyStackEntry(entry, copyCard, copyControllerId, targetId);
        copyEntry.getEffectsToResolve().clear();
        copyEntry.getEffectsToResolve().addAll(copyCard.getCastingCostsAndSpellEffects());
        copyEntry.setEntryType(copyCard.hasType(CardType.INSTANT)
                ? StackEntryType.INSTANT_SPELL : StackEntryType.SORCERY_SPELL);
        copySupport.addCopyToStack(gameData, copyEntry, new PendingMayAbility(
                spellCard,
                copyControllerId,
                List.of(new CopySpellRetargetEffect()),
                GameText.builder()
                        .text("Choose new targets for the copy of ")
                        .ref(FaceDownVisibility.ref(gameData, spellCard))
                        .text("?")
                        .build(),
                copyCard.getId()
        ));

        gameLogService.append(gameData, GameLog.textCardText("A copy of ", spellCard, " is created."));
        log.info("Game {} - copy of {} created for target's controller", gameData.id, spellCard.getName());
    }
}
