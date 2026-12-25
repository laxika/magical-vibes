package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.GreatestManaValueAmongControlled;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceCastCostForMatchingSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "MSH", collectorNumber = "203")
public class ArmorWars extends Card {

    public ArmorWars() {
        addTrigger(Triggers.chapter(1), new MayEffect(
                SequenceEffect.of(
                        new DrawCardEffect(new PermanentCount(
                                new PermanentIsArtifactPredicate(), CountScope.CONTROLLER)),
                        new DrawCardEffect(1, Subjects.eachOpponent())),
                "Draw cards for each artifact you control?"));

        addTrigger(Triggers.chapter(2),
                GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                        new ReduceCastCostForMatchingSpellsEffect(new CardTypePredicate(CardType.ARTIFACT), 1,
                                CostModificationScope.SELF)));

        addTrigger(Triggers.chapter(3),
                DealDamageEffect.to(Subjects.targetPlayer(),
                        new GreatestManaValueAmongControlled(new PermanentIsArtifactPredicate())));
        setSagaChapterTargetFilter(3, Set.of(
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                        "Must target an opponent")));
    }
}
