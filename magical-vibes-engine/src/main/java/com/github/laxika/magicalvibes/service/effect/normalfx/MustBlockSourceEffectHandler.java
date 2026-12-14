package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.model.effect.Duration;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@Slf4j
@Component
@RequiredArgsConstructor
public class MustBlockSourceEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final SubjectResolutionService subjectResolutionService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MustBlockSourceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (MustBlockSourceEffect) effect;
        // The target (of its own group when it names one), else each creature the blockers subject names (an earlier
        // step's choice).
        List<Permanent> blockers = e.blockers() instanceof PermanentSubject.Target target && target.group() == null
                ? Stream.ofNullable(gameQueryService.findPermanentById(gameData, entry.getTargetId())).toList()
                : subjectResolutionService.permanents(gameData, entry, effect, e.blockers()).stream()
                        .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                        .toList();
        // Activated abilities snapshot their source onto the effect; a triggered ability names it on the stack entry:
        // its source, or the permanent the trigger event was about (an Equipment's "block it", Grappling Hook). A
        // target to block is only named, not acted on, so one that became illegal is still the creature to block
        // while that object stays on the battlefield (Feral Contest's ruling, CR 608.2b); one that left is a new
        // object (CR 400.7).
        UUID sourceId = e.sourcePermanentId() != null ? e.sourcePermanentId()
                : e.blocked() instanceof PermanentSubject.Target target
                ? entry.declaredTargetsForGroup(target.group()).stream()
                        .filter(id -> gameQueryService.findPermanentById(gameData, id) != null)
                        .findFirst().orElse(null)
                : subjectResolutionService.permanentIds(gameData, entry, effect, e.blocked()).stream()
                        .findFirst().orElse(null);
        if (blockers.isEmpty() || sourceId == null) {
            return;
        }

        Permanent source = gameQueryService.findPermanentById(gameData, sourceId);
        // A triggering permanent that has left is named by the event, not by the ability's source.
        GameText sourceName = source != null ? GameText.of(FaceDownVisibility.ref(gameData, source))
                : e.blocked() instanceof PermanentSubject.Triggering ? GameText.plain("that creature")
                : GameText.of(FaceDownVisibility.ref(gameData, entry));

        String duration = e.untilEndOfCombat() ? "this combat" : "this turn";
        for (Permanent blocker : blockers) {
            gameData.addEffectOnPermanent(entry, new MustBlockSourceEffect(sourceId, null, e.untilEndOfCombat()),
                    blocker.getId(), e.untilEndOfCombat() ? Duration.UNTIL_END_OF_COMBAT : Duration.UNTIL_END_OF_TURN);
            gameLogService.append(gameData, GameLog.builder().card(blocker.getCard())
                    .text(" must block ").text(sourceName).text(" " + duration + " if able.").build());
            log.info("Game {} - {} must block {} {} if able", gameData.id, blocker.getCard().getName(), sourceName,
                    duration);
        }
    }
}
