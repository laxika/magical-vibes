package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Untaps the permanents an {@link UntapPermanentsEffect}'s subject names, found by {@link SubjectResolutionService}. A
 * set subject ("untap all creatures you control", those a CHOOSE step chose) is found once and its tapped permanents
 * untapped together.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UntapPermanentsEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameLogService gameLogService;
    private final TapUntapSupport tapUntapSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return UntapPermanentsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (UntapPermanentsEffect) effect;
        PermanentSubject subject = e.subject();
        List<Permanent> permanents = subjectResolutionService.permanents(gameData, entry, effect, subject);
        // The Radiance subject names a group, so it untaps and logs like a set.
        if (!subject.isSet() && !(subject instanceof PermanentSubject.WithCreaturesSharingAColor)) {
            for (Permanent permanent : permanents) {
                untapNamed(gameData, entry, subject, permanent);
            }
            return;
        }
        List<Permanent> untapped = tapUntapSupport.untapPermanents(gameData,
                permanents.stream().filter(Permanent::isTapped).toList());
        gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                " untaps " + untapped.size() + " permanent(s)."));
        log.info("Game {} - {} untaps {} permanent(s)", gameData.id, entry.getCard().getName(), untapped.size());
    }

    private void untapNamed(GameData gameData, StackEntry entry, PermanentSubject subject, Permanent permanent) {
        tapUntapSupport.untapPermanent(gameData, permanent);
        if (subject instanceof PermanentSubject.Source) {
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(), " untaps."));
        } else {
            gameLogService.append(gameData,
                    GameLog.cardTextCard(entry.getCard(), " untaps ", permanent.getCard(), "."));
        }
        log.info("Game {} - {} untaps {}", gameData.id, entry.getCard().getName(), permanent.getCard().getName());
    }
}
