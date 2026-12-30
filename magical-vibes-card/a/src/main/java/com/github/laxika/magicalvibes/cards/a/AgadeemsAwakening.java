package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CardSubject.TargetGraveyardCards.Together;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValueXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "ZNR", collectorNumber = "90")
public class AgadeemsAwakening extends Card {

    public AgadeemsAwakening() {
        setBackFaceCard(new AgadeemTheUndercrypt());
        setModalDoubleFaced(true);

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Agadeem's Awakening", List.of(
                        new PutCardsOntoBattlefieldEffect(
                                Subjects.targetGraveyardCards(new CardAllOfPredicate(List.of(
                                        new CardTypePredicate(CardType.CREATURE),
                                        new CardMaxManaValueXPredicate())),
                                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD, new Sum(new Fixed(1), new XValue()))
                        .choosing(new Together.WithDifferentManaValues()))
                )),
                new ChooseOneEffect.ChooseOneOption("Agadeem, the Undercrypt", List.of())
        )));
    }

    @Override
    public String getBackFaceClassName() {
        return "AgadeemTheUndercrypt";
    }
}
