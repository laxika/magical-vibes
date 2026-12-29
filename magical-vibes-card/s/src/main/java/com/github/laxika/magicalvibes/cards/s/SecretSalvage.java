package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithCardsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "AER", collectorNumber = "71")
public class SecretSalvage extends Card {

    public SecretSalvage() {
        addSpellEffect(ExileCardsEffect.cards(
                Subjects.targetCard(new CardNotPredicate(new CardTypePredicate(CardType.LAND)),
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD)));
        addSpellEffect(new SearchLibraryEffect(new CardsInLibrary(CountScope.CONTROLLER),
                new CardSharesNameWithCardsPredicate(Subjects.cardsThisWay(StepKind.EXILE)),
                LibrarySearchDestination.HAND));
    }
}
