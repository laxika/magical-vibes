package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "SCD", collectorNumber = "140")
public class ExplosionOfRiches extends Card {

    public ExplosionOfRiches() {
        DealDamageEffect damage = DealDamageEffect.to(Subjects.targetPlayerChosenAtRandom(), 5);
        // The spell targets nothing: each reflexive ability's random target is an opponent (its rulings).
        target(new PlayerPredicateTargetFilter(new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent")).bindEffect(damage);
        // Your draw and the other players' draws add up to the one DRAW step "a card drawn this way" reads.
        addSpellEffect(RepeatEffect.addingUp(new Fixed(1), StepKind.DRAW, SequenceEffect.of(
                new DrawCardEffect(1),
                EachPlayerMayEffect.of(Subjects.except(Subjects.eachPlayer(), Subjects.you()), "Draw a card?",
                        players -> new DrawCardEffect(1, players)))));
        addSpellEffect(new RepeatEffect(new AmountThisWay(StepKind.DRAW), new QueueReflexiveAbilityEffect(damage)));
    }
}
