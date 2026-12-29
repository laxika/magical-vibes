package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "TOR", collectorNumber = "135")
@CardRegistration(set = "VMA", collectorNumber = "222")
public class NostalgicDreams extends Card {

    public NostalgicDreams() {
        addCastingCost(new DiscardXCardsCost());
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, new XValue()).exactly()));
        addSpellEffect(new ExileSpellEffect());
    }
}
