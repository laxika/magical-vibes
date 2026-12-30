package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RollD20Effect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "AFR", collectorNumber = "44")
public class AberrantMindSorcerer extends Card {

    public AberrantMindSorcerer() {
        CardAnyOfPredicate instantOrSorcery = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT),
                new CardTypePredicate(CardType.SORCERY)));
        PutCardsIntoLibraryEffect returnToTop = PutCardsIntoLibraryEffect.onTop(Subjects.targetCard(
                instantOrSorcery,
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD));
        PutCardsIntoHandEffect returnToHand = PutCardsIntoHandEffect.targetFromYourGraveyard(instantOrSorcery);

        addTrigger(Triggers.enters(ObjectRelation.THIS), new RollD20Effect(
                new MayEffect(returnToTop, "Put the targeted card on top of your library?"),
                returnToHand));
    }
}
