package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;
import java.util.Set;

@CardRegistration(set = "MH1", collectorNumber = "145")
@CardRegistration(set = "2X2", collectorNumber = "123")
public class SeasonedPyromancer extends Card {

    public SeasonedPyromancer() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                new DiscardEffect(2, Subjects.you()),
                new DrawCardEffect(2),
                new CreateTokenEffect(
                        AmountThisWay.discardedCards(new CardNotPredicate(new CardTypePredicate(CardType.LAND))),
                        "Elemental", 1, 1, CardColor.RED, List.of(CardSubtype.ELEMENTAL), Set.of(), Set.of())
        ));

        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{3}{R}{R}",
                List.of(
                        new ExileSelfFromGraveyardCost(),
                        new CreateTokenEffect(
                                2, "Elemental", 1, 1, CardColor.RED,
                                List.of(CardSubtype.ELEMENTAL), Set.of(), Set.of())
                ),
                "{3}{R}{R}, Exile this card from your graveyard: Create two 1/1 red Elemental creature tokens."
        ));
    }
}
