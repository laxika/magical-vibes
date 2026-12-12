package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Empower Jace N: puts its instructions next in the resolution as steps of their own, the way amass does — the Jace
 * planeswalker token when the controller controls none, the choice of one Jace planeswalker token they control, and N
 * loyalty counters put on it. The token enters with 0 loyalty; state-based actions aren't checked until the counters
 * are on it.
 */
@Component
@RequiredArgsConstructor
public class EmpowerJaceEffectHandler implements NormalEffectHandlerBean {

    private static final PermanentPredicate JACE_PLANESWALKER_TOKEN = new PermanentAllOfPredicate(List.of(
            new PermanentIsPlaneswalkerPredicate(),
            new PermanentHasSubtypePredicate(CardSubtype.JACE),
            new PermanentIsTokenPredicate()));

    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EmpowerJaceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        EmpowerJaceEffect empower = (EmpowerJaceEffect) effect;
        UUID playerId = entry.getControllerId();
        PlayerSubject empowerer = Subjects.player(playerId);
        List<CardEffect> steps = new ArrayList<>();
        if (!controlsJaceToken(gameData, playerId)) {
            steps.add(jaceToken().forController(empowerer));
        }
        steps.add(ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(empowerer, JACE_PLANESWALKER_TOKEN),
                "a Jace planeswalker token you control").chosenBy(empowerer));
        steps.add(new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.LOYALTY,
                new Fixed(empower.count())).placedByEachController());
        entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, steps);
    }

    private static CreateTokenEffect jaceToken() {
        return new CreateTokenEffect(CardType.PLANESWALKER, 1, "Jace", 0, 0, CardColor.BLUE, null,
                List.of(CardSubtype.JACE), Set.of(), Set.of(), false, false, List.of(),
                List.of(new ActivatedAbility(-1, List.of(new SurveilEffect(1)), "−1: Surveil 1."),
                        new ActivatedAbility(-3, List.of(new DrawCardEffect(1)), "−3: Draw a card.")),
                false, false, false, 0, Set.of());
    }

    private boolean controlsJaceToken(GameData gameData, UUID playerId) {
        FilterContext context = FilterContext.of(gameData).withSourceControllerId(playerId);
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .anyMatch(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        permanent, JACE_PLANESWALKER_TOKEN, context));
    }
}
