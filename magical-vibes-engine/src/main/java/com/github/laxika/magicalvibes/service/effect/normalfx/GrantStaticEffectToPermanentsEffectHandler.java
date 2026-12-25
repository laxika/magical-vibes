package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSupertypeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseSupertypeEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.GainableAbilities;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Resolves {@link GrantStaticEffectToPermanentsEffect}: one floating effect on each permanent the subject names now
 * (CR 611.2c), each with its own timestamp in the order found (CR 613.7).
 */
@Component
@RequiredArgsConstructor
public class GrantStaticEffectToPermanentsEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GrantStaticEffectToPermanentsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var grant = (GrantStaticEffectToPermanentsEffect) effect;
        // A "for as long as" duration tracking a source that has already left never starts (CR 611.2b).
        if (grant.duration().asLongAs() != null && grant.duration().asLongAs().endsAsSourcePhasesOut()
                && (entry.getSourcePermanentId() == null
                || gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()) == null)) {
            return;
        }
        // A target group of this effect that was left empty names nothing, not another effect's target.
        if (grant.subject().declaresTarget() && entry.targetsForEffect(effect).isEmpty()
                && entry.getTargetingCard() != null && entry.getTargetingCard().hasEffectTargetIndex(effect)) {
            return;
        }
        List<Permanent> permanents = subjectResolutionService.permanents(gameData, entry, effect, grant.subject())
                .stream().filter(permanent -> grant.whileCounterRemains() == null
                        || permanent.getCounterCount(grant.whileCounterRemains()) > 0).toList();
        permanents.forEach(permanent -> apply(gameData, entry, grant, permanent));

        String change = changeText(grant.staticEffect());
        if (permanents.isEmpty() || change == null) {
            return;
        }
        if (grant.subject().isSet()) {
            gameLogService.append(gameData, GameLog.builder().card(entry.getCard()).text(" affects "
                    + permanents.size() + " permanent(s): each " + change + durationText(grant.duration()) + ".").build());
            return;
        }
        for (Permanent permanent : permanents) {
            gameLogService.append(gameData, GameLog.builder().ref(FaceDownVisibility.ref(gameData, permanent))
                    .text(" " + change + durationText(grant.duration()) + ".").build());
        }
    }

    private void apply(GameData gameData, StackEntry entry, GrantStaticEffectToPermanentsEffect grant,
                       Permanent permanent) {
        if (grant.staticEffect() instanceof GrantKeywordEffect keyword && !GainableAbilities.keywords(
                gameQueryService, gameData, permanent, keyword.keywords()).containsAll(keyword.keywords())) {
            return;
        }
        PermanentPredicate whileItHas = grant.whileCounterRemains() == null ? null : new PermanentHasCountersPredicate(
                grant.whileCounterRemains(),
                permanent.getLastCounterRemovalVersions().getOrDefault(grant.whileCounterRemains(), 0L));
        gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(),
                FaceDownVisibility.ref(gameData, entry).renderPublic(), entry.getSourcePermanentId(),
                entry.getControllerId(), grant.staticEffect(), permanent.getId(), null, whileItHas,
                grant.duration(), 0));
    }

    /** What a permanent becomes, {@code null} for a change to its keywords, which its card shows. */
    private static String changeText(CardEffect staticEffect) {
        return switch (staticEffect) {
            case GrantSubtypeEffect grant -> "becomes " + withArticle(grant.subtype().getDisplayName())
                    + (grant.overriding() ? "" : " in addition to its other types");
            case GrantCardTypeEffect grant -> "becomes " + withArticle(grant.cardType().getDisplayName().toLowerCase())
                    + " in addition to its other types";
            case GrantSupertypeEffect grant -> "becomes " + grant.supertype().getDisplayName().toLowerCase();
            case LoseSupertypeEffect lose -> "is no longer " + lose.supertype().getDisplayName().toLowerCase();
            default -> null;
        };
    }

    private static String withArticle(String noun) {
        return ("AEIOaeio".indexOf(noun.charAt(0)) >= 0 ? "an " : "a ") + noun;
    }

    private static String durationText(Duration duration) {
        return Duration.UNTIL_END_OF_TURN.equals(duration) ? " until end of turn" : "";
    }
}
