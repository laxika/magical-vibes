package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.ExiledCostCardMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "FEM", collectorNumber = "43")
@CardRegistration(set = "FEM", collectorNumber = "148")
@CardRegistration(set = "ME2", collectorNumber = "111")
public class SoulExchange extends Card {

    public SoulExchange() {
        addCastingCost(new ExilePermanentCost(new PermanentIsCreaturePredicate(), "a creature", false));
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE)));
        addSpellEffect(new ConditionalEffect(
                new ExiledCostCardMatches(new CardSubtypePredicate(CardSubtype.THRULL), "a Thrull"),
                new PutCountersEffect(Subjects.returned(), CounterType.PLUS_TWO_PLUS_TWO)));
    }
}
