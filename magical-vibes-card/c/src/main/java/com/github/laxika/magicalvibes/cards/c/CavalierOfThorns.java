package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.condition.SourceCardInGraveyard;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "M20", collectorNumber = "167")
@CardRegistration(set = "ECC", collectorNumber = "100")
public class CavalierOfThorns extends Card {

    public CavalierOfThorns() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                LookAtTopCardsEffect.putOneMatchingOntoBattlefieldRestToGraveyard(
                        5, new CardTypePredicate(CardType.LAND)));
        addTrigger(Triggers.dies(ObjectRelation.THIS), new MayEffect(
                new ConditionalEffect(new SourceCardInGraveyard(), SequenceEffect.of(
                        ExileCardsEffect.cards(Subjects.sourceCard()),
                        PutCardsIntoLibraryEffect.onTop(Subjects.targetCard(
                                new CardNotPredicate(new CardIsSelfPredicate()),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD)))),
                "Exile Cavalier of Thorns and put another target card from your graveyard on top of your library?"));
    }
}
