package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardNameAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeForSourceEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Asks the chooser for a card name; the answer is recorded as the entry's {@link StepKind#NAME} step
 * ({@code ChoiceHandlerService}). A chooser who has left the game chooses nothing.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChooseCardNameAtResolutionEffectHandler implements NormalEffectHandlerBean {

    private final PlayerInputService playerInputService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseCardNameAtResolutionEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        ChooseCardNameAtResolutionEffect choose = (ChooseCardNameAtResolutionEffect) effect;
        entry.recordStep(StepKind.NAME, StepOutcome.NONE);
        if (choose.chooser() == null) {
            begin(gameData, entry.getCard(), entry.getControllerId(), entry.getSourcePermanentId(), choose, null);
            return;
        }
        UUID chooserId = subjectResolutionService.player(gameData, entry, effect, choose.chooser());
        if (chooserId == null || !gameData.playerIds.contains(chooserId)) {
            return;
        }
        // Another chooser's name is the resolution's only: it never becomes the source's chosen name.
        begin(gameData, entry.getCard(), chooserId, null, choose, null);
    }

    /**
     * Starts the name choice. A non-null {@code followUpSubtypeChoice} is made right after the name, for an
     * "as this becomes attached" pair of choices that is not a triggered ability.
     */
    public void begin(GameData gameData, Card sourceCard, UUID controllerId, UUID sourcePermanentId,
                      ChooseCardNameAtResolutionEffect chooseEffect,
                      ChooseSubtypeForSourceEffect followUpSubtypeChoice) {
        playerInputService.beginCardNameAtResolutionChoice(gameData,
                new ChoiceContext.ChooseCardNameAtResolutionChoice(
                        sourceCard, controllerId, sourcePermanentId, chooseEffect, followUpSubtypeChoice));

        log.info("Game {} - Awaiting {} to choose a card name for {}",
                gameData.id, gameData.playerIdToName.get(controllerId), sourceCard.getName());
    }
}
