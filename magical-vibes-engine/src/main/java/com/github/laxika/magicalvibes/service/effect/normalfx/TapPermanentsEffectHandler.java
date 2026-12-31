package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Taps the permanents a {@link TapPermanentsEffect}'s subject names, found by {@link SubjectResolutionService}. A set
 * subject ("tap all creatures target player controls", those a CHOOSE step chose) is found once and tapped together.
 *
 * <p>A {@link StepKind#TAP} step: it records the permanents it tapped, those already tapped or unable to become tapped
 * left out ("for each creature tapped this way").
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TapPermanentsEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameLogService gameLogService;
    private final TapUntapSupport tapUntapSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return TapPermanentsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (TapPermanentsEffect) effect;
        PermanentSubject subject = e.subject();
        List<Permanent> permanents = subjectResolutionService.permanents(gameData, entry, effect, subject);
        entry.recordStep(StepKind.TAP, StepOutcome.NONE);
        List<UUID> tappers = e.tappedBy() == null ? List.of(entry.getControllerId())
                : subjectResolutionService.players(gameData, entry, effect, e.tappedBy());
        List<Permanent> tapped = new ArrayList<>();
        if (!subject.isSet()) {
            for (Permanent permanent : permanents) {
                if (tapNamed(gameData, entry, subject, permanent, tapper(gameData, tappers, permanent))) {
                    tapped.add(permanent);
                }
            }
            record(gameData, entry, tapped);
            return;
        }
        for (Permanent permanent : permanents) {
            if (tapUntapSupport.tapPermanent(gameData, permanent, tapper(gameData, tappers, permanent))) {
                tapped.add(permanent);
            }
        }
        record(gameData, entry, tapped);
        gameLogService.append(gameData, GameLog.cardThen(entry.getCard(), " taps " + tapped.size() + " permanent(s)."));
        log.info("Game {} - {} taps {} permanent(s)", gameData.id, entry.getCard().getName(), tapped.size());
    }

    /** The one player who taps, or of several the one who controls {@code permanent}. */
    private static UUID tapper(GameData gameData, List<UUID> tappers, Permanent permanent) {
        return tappers.size() == 1 ? tappers.getFirst() : tappers.stream()
                .filter(playerId -> gameData.playerBattlefields.getOrDefault(playerId, List.of()).contains(permanent))
                .findFirst().orElse(null);
    }

    /** Records what the step tapped, with each one's controller, for the steps after it. */
    public static void record(GameData gameData, StackEntry entry, List<Permanent> tapped) {
        if (entry == null) {
            return;
        }
        List<UUID> controllers = new ArrayList<>();
        for (Permanent permanent : tapped) {
            gameData.forEachBattlefield((playerId, battlefield) -> {
                if (battlefield.stream().anyMatch(onField -> onField.getId().equals(permanent.getId()))) {
                    controllers.add(playerId);
                }
            });
        }
        entry.recordStep(StepKind.TAP, StepOutcome.ofObjects(tapped.stream().map(Permanent::getId).toList(),
                controllers));
    }

    private boolean tapNamed(GameData gameData, StackEntry entry, PermanentSubject subject, Permanent permanent,
                             UUID tapperId) {
        boolean newlyTapped = tapUntapSupport.tapPermanent(gameData, permanent, tapperId);
        if (subject instanceof PermanentSubject.Source) {
            gameLogService.append(gameData, GameLog.cardThen(permanent.getCard(), " taps itself."));
        } else {
            gameLogService.append(gameData, GameLog.cardTextCard(entry.getCard(), " taps ", permanent.getCard(), "."));
        }
        log.info("Game {} - {} taps {}", gameData.id, entry.getCard().getName(), permanent.getCard().getName());
        return newlyTapped;
    }
}
