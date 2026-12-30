package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "EMN", collectorNumber = "141")
@CardRegistration(set = "SIR", collectorNumber = "176")
public class ShredsOfSanity extends Card {

    public ShredsOfSanity() {
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.allOf(
                Subjects.upToOneTargetCard(new CardTypePredicate(CardType.INSTANT),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD),
                Subjects.upToOneTargetCard(new CardTypePredicate(CardType.SORCERY),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))));
        addSpellEffect(new DiscardEffect(1, Subjects.you()));
        addSpellEffect(new ExileSpellEffect());
    }
}
