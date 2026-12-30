package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "VOC", collectorNumber = "30")
@CardRegistration(set = "VOC", collectorNumber = "68")
public class SinisterWaltz extends Card {

    public SinisterWaltz() {
        CardSubject.TargetGraveyardCards targets = Subjects.targetGraveyardCards(
                new CardTypePredicate(CardType.CREATURE), GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 3).exactly();
        CardSubject atRandom = Subjects.cardsThisWay(StepKind.CHOOSE);
        addSpellEffect(ChooseCardEffect.atRandom(targets, new Fixed(2), "creature cards"));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(atRandom));
        addSpellEffect(PutCardsIntoLibraryEffect.onBottom(Subjects.except(targets, atRandom)));
    }
}
