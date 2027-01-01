package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AmassGoblinsEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Amass (CR 701.47a): finds the amassing player and N, then puts the amass's instructions next in the resolution as
 * steps of their own, so a token replacement that stops for an answer finishes before the Army is chosen and the
 * choice is the resolution's CHOOSE step ("the amassed Army", CR 701.47c): the Army token when the player controls no
 * Army creature, the choice of one Army creature they control, N +1/+1 counters put on it by that player, and the
 * subtype granted to it.
 */
@Component
@RequiredArgsConstructor
public class AmassGoblinsEffectHandler implements NormalEffectHandlerBean {

    private static final PermanentPredicate ARMY_CREATURE = new PermanentAllOfPredicate(List.of(
            new PermanentIsCreaturePredicate(),
            new PermanentHasSubtypePredicate(CardSubtype.ARMY)));

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AmassGoblinsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        AmassGoblinsEffect amass = (AmassGoblinsEffect) effect;
        UUID playerId = subjectResolutionService.player(gameData, entry, effect, amass.amasser());
        if (playerId == null) {
            return;
        }
        Permanent source = entry.getSourcePermanentId() == null
                ? entry.getSourcePermanentSnapshot()
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        int count = Math.max(0, amountEvaluationService.evaluate(gameData, amass.count(),
                AmountContext.forStackEntry(entry, source)));

        PlayerSubject amasser = Subjects.player(playerId);
        List<CardEffect> steps = new ArrayList<>();
        if (!controlsArmy(gameData, playerId)) {
            steps.add(
                    CreateTokenEffect.creature(amass.subtype().getDisplayName() + " Army", 0, 0, CardColor.BLACK, amass.subtype(),
                            CardSubtype.ARMY)
                            .forController(amasser));
        }
        steps.add(ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(amasser, ARMY_CREATURE),
                "an Army you control").chosenBy(amasser));
        steps.add(new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.PLUS_ONE_PLUS_ONE,
                new Fixed(count)).placedByEachController());
        // "If it isn't a [subtype]": an Army that is one as this step applies gets no type-changing effect.
        steps.add(new GrantStaticEffectToPermanentsEffect(GrantSubtypeEffect.adds(amass.subtype()),
                Subjects.thisWay(StepKind.CHOOSE,
                        new PermanentNotPredicate(new PermanentHasSubtypePredicate(amass.subtype())))));
        entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, steps);
    }

    private boolean controlsArmy(GameData gameData, UUID playerId) {
        FilterContext context = FilterContext.of(gameData).withSourceControllerId(playerId);
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .anyMatch(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        permanent, ARMY_CREATURE, context));
    }
}
