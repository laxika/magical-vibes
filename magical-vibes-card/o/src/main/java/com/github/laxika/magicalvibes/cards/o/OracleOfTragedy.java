package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtTriggerTimeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "MOM", collectorNumber = "71")
public class OracleOfTragedy extends Card {

    public OracleOfTragedy() {
        ChooseOneAtTriggerTimeEffect triggeredAbility = new ChooseOneAtTriggerTimeEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Draw a card, then discard a card",
                        List.of(new DrawCardEffect(1), new DiscardEffect(1, Subjects.you()))),
                new ChooseOneEffect.ChooseOneOption(
                        "Shuffle up to four target cards with mana value 3 or greater from your graveyard into your library",
                        PutCardsIntoLibraryEffect.shuffledIn(
                                Subjects.targetGraveyardCards(new CardMinManaValuePredicate(3),
                                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 4))
                                .alwaysShuffling(Subjects.you()))
        )));

        addTrigger(Triggers.enters(ObjectRelation.THIS), triggeredAbility);
        addTrigger(Triggers.dies(ObjectRelation.THIS), triggeredAbility);
    }
}
