package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.FinishManifestDreadEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Raises the manifest dread event with the cards the player put into their graveyard doing it. */
@Component
@RequiredArgsConstructor
public class FinishManifestDreadEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return FinishManifestDreadEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        ActionEvents.manifestedDread(gameData, ((FinishManifestDreadEffect) effect).playerId(),
                subjectResolutionService.locatedCards(gameData, entry, effect,
                                Subjects.cardsThisWay(StepKind.PUT_INTO_GRAVEYARD)).stream()
                        .filter(located -> located.zone() == Zone.GRAVEYARD)
                        .map(LocatedCard::card).toList());
    }
}
