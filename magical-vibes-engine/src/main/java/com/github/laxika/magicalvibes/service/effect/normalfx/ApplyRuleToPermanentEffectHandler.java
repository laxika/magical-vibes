package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.effect.GrantNonAbilityEffectEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.CanBlockAnyNumberOfCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.CantAttackEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeRegeneratedEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantAdditionalBlockEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachAttackingCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.FloatedRuleFixingService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Resolves {@link ApplyRuleToPermanentEffect}: the rule floats as it is on each permanent the subject names that is
 * still on the battlefield, for the effect's duration (CR 611.2a). What this resolution fixes is written into the rule
 * first ({@link FloatedRuleFixingService}); "creatures that player controls" then covers whatever that player controls
 * when the rule is read (CR 611.2c). What can target a permanent is asked of its layered state, so such a restriction
 * floats as a {@link GrantNonAbilityEffectEffect}, over a set by the float's scope.
 */
@Component
@RequiredArgsConstructor
public class ApplyRuleToPermanentEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final FloatedRuleFixingService floatedRuleFixingService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ApplyRuleToPermanentEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var apply = (ApplyRuleToPermanentEffect) effect;
        if (apply.subject() instanceof PermanentSubject.ControlledBy set && !apply.lockedIn()) {
            floatOverSet(gameData, entry, apply, set);
            return;
        }
        List<Permanent> permanents = subjectResolutionService.permanents(gameData, entry, effect, apply.subject());
        if (permanents.isEmpty()) {
            return;
        }
        for (Permanent permanent : permanents) {
            CardEffect rule = floatedRuleFixingService.fixed(gameData, entry, effect, apply.rule(), permanent);
            if (rule == null) {
                continue;
            }
            gameData.addEffectOnPermanent(entry, payload(rule), permanent.getId(), apply.duration());
            gameLogService.append(gameData, line(gameData, entry, rule, permanent, durationText(apply.duration())));
        }
    }

    private void floatOverSet(GameData gameData, StackEntry entry, ApplyRuleToPermanentEffect apply,
                              PermanentSubject.ControlledBy set) {
        PermanentPredicate scope = subjectResolutionService.lastingRule(gameData, entry, apply, set);
        if (scope == null) {
            return;
        }
        CardEffect rule = floatedRuleFixingService.fixed(gameData, entry, apply, apply.rule());
        gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(), entry.getCard().getName(), null,
                entry.getControllerId(), payload(rule), null, null, scope, apply.duration(), 0));
        gameLogService.append(gameData, GameLog.builder().card(entry.getCard())
                .text(" affects " + (Subjects.permanentsYouControl().equals(set) ? "permanents" : "creatures")
                        + " its controller controls" + durationText(apply.duration()) + ".").build());
    }

    private static CardEffect payload(CardEffect rule) {
        return rule instanceof TargetingRestrictionEffect
                ? new GrantNonAbilityEffectEffect(rule, Subjects.target()) : rule;
    }

    /** What the log says the permanent can or can't do, or only what affects it. */
    private GameLogEntry line(GameData gameData, StackEntry entry, CardEffect rule, Permanent permanent, String when) {
        GameText.ObjectRef affected = FaceDownVisibility.ref(gameData, permanent);
        GameLog.Builder line = GameLog.builder();
        return switch (rule) {
            case CanBeBlockedOnlyByFilterEffect only -> line.ref(affected)
                    .text(" can't be blocked except by " + only.allowedBlockersDescription() + when + ".").build();
            case CanBlockAnyNumberOfCreaturesEffect ignored ->
                    line.ref(affected).text(" can block any number of creatures" + when + ".").build();
            case CantAttackEffect ignored -> line.ref(affected).text(" can't attack" + when + ".").build();
            case CantBlockEffect ignored -> line.ref(affected).text(" can't block" + when + ".").build();
            case CantBeRegeneratedEffect ignored ->
                    line.ref(affected).text(" can't be regenerated" + when + ".").build();
            case GrantAdditionalBlockEffect grant -> line.ref(affected)
                    .text(" can block " + grant.additionalBlocks() + " additional creature(s)" + when + ".").build();
            case MustAttackEffect attack -> {
                line.ref(affected).text(" must attack");
                Permanent planeswalker = attack.requiredAttackTargetId() == null ? null
                        : gameQueryService.findPermanentById(gameData, attack.requiredAttackTargetId());
                if (planeswalker != null) {
                    line.text(" ").ref(FaceDownVisibility.ref(gameData, planeswalker));
                } else if (attack.requiredAttackTargetId() != null) {
                    line.text(" " + gameData.playerIdToName.get(attack.requiredAttackTargetId()));
                }
                yield line.text(when + " if able.").build();
            }
            case MustAttackPlayerEffect ignored ->
                    line.ref(affected).text(" must attack a player" + when + " if able.").build();
            case MustBlockEachCombatEffect ignored -> line.ref(affected).text(" blocks" + when + " if able.").build();
            case MustBlockEachAttackingCreatureEffect ignored ->
                    line.ref(affected).text(" must block each attacking creature" + when + " if able.").build();
            case MustBeBlockedIfAbleEffect ignored ->
                    line.ref(affected).text(" must be blocked" + when + " if able.").build();
            case MustBeBlockedByAllCreaturesEffect ignored ->
                    line.text("All creatures able to block ").ref(affected).text(when + " do so.").build();
            default -> line.card(entry.getCard()).text(" affects ").ref(affected).text(when + ".").build();
        };
    }

    private static String durationText(Duration duration) {
        if (Duration.UNTIL_END_OF_TURN.equals(duration)) {
            return " this turn";
        }
        if (Duration.DURING_AFFECTED_PLAYERS_NEXT_TURN.equals(duration)) {
            return " during its controller's next turn";
        }
        if (Duration.DURING_AFFECTED_CONTROLLERS_NEXT_COMBAT.equals(duration)) {
            return " during its controller's next combat phase";
        }
        if (Duration.UNTIL_YOUR_NEXT_TURN.equals(duration)) {
            return " until its source's controller's next turn";
        }
        return Duration.UNTIL_END_OF_COMBAT.equals(duration) ? " this combat" : "";
    }
}
