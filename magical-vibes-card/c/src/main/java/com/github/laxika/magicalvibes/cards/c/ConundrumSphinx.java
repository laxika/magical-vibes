package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseCardNameAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardHasNameChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "M11", collectorNumber = "51")
@CardRegistration(set = "CMD", collectorNumber = "42")
@CardRegistration(set = "C18", collectorNumber = "84")
public class ConundrumSphinx extends Card {

    public ConundrumSphinx() {
        CardHasNameChosenThisResolutionPredicate theirName = CardHasNameChosenThisResolutionPredicate.byItsOwner();
        addTrigger(Triggers.attacks(),
                RepeatEffect.forEachPlayer(Subjects.eachPlayer(),
                        new ChooseCardNameAtResolutionEffect().by(Subjects.triggeringPlayer())),
                new RevealTopCardOfLibraryEffect(Subjects.eachPlayer()),
                new PutCardsIntoHandEffect(Subjects.revealedThisWay(theirName)),
                PutCardsIntoLibraryEffect.onBottom(Subjects.restRevealedThisWay(theirName)));
    }
}
