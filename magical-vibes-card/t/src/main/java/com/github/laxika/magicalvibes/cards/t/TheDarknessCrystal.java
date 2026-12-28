package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.ExileOpponentCreaturesInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceCastCostForMatchingSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "FIN", collectorNumber = "96")
@CardRegistration(set = "FIN", collectorNumber = "335")
public class TheDarknessCrystal extends Card {

    public TheDarknessCrystal() {
        addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(
                new CardColorPredicate(CardColor.BLACK), 1, CostModificationScope.SELF));
        addStaticEffect(ExileOpponentCreaturesInsteadOfDyingEffect.withLifeGain(2));
        addActivatedAbility(new ActivatedAbility(
                true, "{4}{B}{B}",
                List.of(new PutCardsOntoBattlefieldEffect(
                        Subjects.targetCardExiledWithSource(new CardTypePredicate(CardType.CREATURE)))
                        .enteringTapped().underControlOf(Subjects.you())
                        .withEntryCounter(CounterType.PLUS_ONE_PLUS_ONE, 2, null)),
                "Put target creature card exiled with The Darkness Crystal onto the battlefield tapped under your control with two additional +1/+1 counters on it."));
    }
}
