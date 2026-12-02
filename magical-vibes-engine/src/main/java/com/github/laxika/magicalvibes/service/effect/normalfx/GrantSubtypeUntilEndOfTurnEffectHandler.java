package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Resolves {@link GrantSubtypeUntilEndOfTurnEffect}: one floating {@link GrantSubtypeEffect} per subtype on each
 * permanent the subject names as it resolves, stamped in order (CR 613.1d, 613.7); with {@code overriding} the first
 * of them replaces the permanent's subtypes of its kind (CR 205.1a), so a type-adding effect that begins later is kept.
 */
@Component
@RequiredArgsConstructor
public class GrantSubtypeUntilEndOfTurnEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GrantSubtypeUntilEndOfTurnEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (GrantSubtypeUntilEndOfTurnEffect) effect;
        // A "for as long as" duration tracking a source that has already left never starts (CR 611.2b).
        if (e.duration().asLongAs() != null && e.duration().asLongAs().endsAsSourcePhasesOut()
                && (entry.getSourcePermanentId() == null
                || gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()) == null)) {
            return;
        }
        if (e.subject().declaresPlayerTarget()) {
            if (subjectResolutionService.players(gameData, entry, effect, Subjects.targetPlayer()).isEmpty()) {
                return;
            }
            grantToSet(gameData, entry, e, Subjects.narrowed(e.subject(), e.filter()));
            return;
        }

        if (e.subject().isSet()) {
            grantToSet(gameData, entry, e, Subjects.narrowed(e.subject(), e.filter()));
            return;
        }

        if (e.subject() instanceof PermanentSubject.Source) {
            Permanent self = subjectResolutionService.permanent(gameData, entry, effect, e.subject());
            if (self == null) {
                return;
            }
            grant(gameData, entry, e, self);
            logOne(gameData, e, self);
            return;
        }

        // A target group of this effect that was left empty names nothing, not another effect's target.
        if (entry.targetsForEffect(e).isEmpty() && entry.getTargetingCard() != null
                && entry.getTargetingCard().hasEffectTargetIndex(e)) {
            return;
        }
        for (Permanent target : subjectResolutionService.permanents(gameData, entry, effect,
                e.subject().declaresTarget() ? Subjects.target() : e.subject())) {
            grant(gameData, entry, e, target);
            logOne(gameData, e, target);
        }
    }

    private void grantToSet(GameData gameData, StackEntry entry, GrantSubtypeUntilEndOfTurnEffect e,
                            PermanentSubject subject) {
        int count = 0;
        for (Permanent permanent : subjectResolutionService.permanents(gameData, entry, e, subject)) {
            grant(gameData, entry, e, permanent);
            count++;
        }
        String verb = e.overriding() ? " makes " + count + " creature(s) into " + subtypeNames(e) + "s"
                : " grants " + subtypeNames(e) + " to " + count + " creature(s)";
        gameLogService.append(gameData, GameLog.builder().card(entry.getCard())
                .text(verb + durationText(e) + ".").build());
    }

    private void grant(GameData gameData, StackEntry entry, GrantSubtypeUntilEndOfTurnEffect e, Permanent target) {
        List<CardSubtype> subtypes = e.subtypes();
        for (int i = 0; i < subtypes.size(); i++) {
            gameData.addEffectOnPermanent(entry,
                    new GrantSubtypeEffect(subtypes.get(i), Subjects.target(), e.overriding() && i == 0),
                    target.getId(), e.duration());
        }
    }

    private void logOne(GameData gameData, GrantSubtypeUntilEndOfTurnEffect e, Permanent permanent) {
        gameLogService.append(gameData, GameLog.builder().card(permanent.getCard())
                .text(" becomes a " + subtypeNames(e)
                        + (e.overriding() ? "" : " in addition to its other types") + durationText(e) + ".")
                .build());
    }

    private static String subtypeNames(GrantSubtypeUntilEndOfTurnEffect e) {
        return e.subtypes().stream().map(CardSubtype::getDisplayName).collect(Collectors.joining(" "));
    }

    private static String durationText(GrantSubtypeUntilEndOfTurnEffect e) {
        return Duration.UNTIL_END_OF_TURN.equals(e.duration()) ? " until end of turn" : "";
    }
}
