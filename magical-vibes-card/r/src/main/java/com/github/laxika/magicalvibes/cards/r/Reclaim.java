package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ORI", collectorNumber = "195")
@CardRegistration(set = "M12", collectorNumber = "191")
@CardRegistration(set = "9ED", collectorNumber = "264")
@CardRegistration(set = "7ED", collectorNumber = "263")
@CardRegistration(set = "EXO", collectorNumber = "120")
public class Reclaim extends Card {

    public Reclaim() {
        addSpellEffect(PutCardsIntoLibraryEffect.onTop(Subjects.targetCard(
                null,
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD)));
    }
}
