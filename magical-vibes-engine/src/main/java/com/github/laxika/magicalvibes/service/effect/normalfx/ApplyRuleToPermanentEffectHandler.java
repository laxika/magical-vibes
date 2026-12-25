package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.CanBlockAnyNumberOfCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeRegeneratedEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantAdditionalBlockEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentFiltersFixedWhenFloatedEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Resolves {@link ApplyRuleToPermanentEffect}: the rule floats as it is on each permanent the subject names that is
 * still on the battlefield, for the effect's duration (CR 611.2a). What this resolution chose is written into the
 * rule's filter first (CR 608.2h); "creatures that player controls" then covers whatever that player controls when the
 * rule is read (CR 611.2c).
 */
@Component
@RequiredArgsConstructor
public class ApplyRuleToPermanentEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ApplyRuleToPermanentEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var apply = (ApplyRuleToPermanentEffect) effect;
        List<Permanent> permanents = subjectResolutionService.permanents(gameData, entry, effect, apply.subject());
        if (permanents.isEmpty()) {
            return;
        }
        CardEffect rule = apply.rule() instanceof PermanentFiltersFixedWhenFloatedEffect filtered
                ? filtered.withFiltersFixed(filter ->
                        subjectResolutionService.bindChosenValues(gameData, entry, effect, filter))
                : apply.rule();
        String says = ruleText(rule);
        for (Permanent permanent : permanents) {
            gameData.addEffectOnPermanent(entry, rule, permanent.getId(), apply.duration());
            GameLog.Builder line = says == null
                    ? GameLog.builder().card(entry.getCard()).text(" affects ").card(permanent.getCard())
                    : GameLog.builder().card(permanent.getCard()).text(says);
            gameLogService.append(gameData, line.text(durationText(apply.duration()) + ".").build());
        }
    }

    /** What the log says the permanent can or can't do, or {@code null} to say only what affects it. */
    private static String ruleText(CardEffect rule) {
        return switch (rule) {
            case CanBeBlockedOnlyByFilterEffect only ->
                    " can't be blocked except by " + only.allowedBlockersDescription();
            case CanBlockAnyNumberOfCreaturesEffect ignored -> " can block any number of creatures";
            case CantBeRegeneratedEffect ignored -> " can't be regenerated";
            case GrantAdditionalBlockEffect grant ->
                    " can block " + grant.additionalBlocks() + " additional creature(s)";
            default -> null;
        };
    }

    private static String durationText(Duration duration) {
        if (Duration.UNTIL_END_OF_TURN.equals(duration)) {
            return " this turn";
        }
        return Duration.UNTIL_END_OF_COMBAT.equals(duration) ? " this combat" : "";
    }
}
