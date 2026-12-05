package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.SeekLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "YTDM", collectorNumber = "25")
public class SongOfSeasons extends Card {

    public SongOfSeasons() {
        CardTypePredicate land = new CardTypePredicate(CardType.LAND);
        CardSubtypePredicate mountain = new CardSubtypePredicate(CardSubtype.MOUNTAIN);
        CardSubtypePredicate forest = new CardSubtypePredicate(CardSubtype.FOREST);
        CardSubject sought = Subjects.cardsThisWay(StepKind.SEEK);
        CardSubject chosen = Subjects.cardsThisWay(StepKind.CHOOSE);
        addSpellEffect(SeekLibraryEffect.oneCardEach(List.of(
                new CardAllOfPredicate(List.of(land, mountain)),
                new CardAllOfPredicate(List.of(land, forest)),
                new CardAllOfPredicate(List.of(land, new CardNotPredicate(mountain), new CardNotPredicate(forest))))));
        addSpellEffect(ChooseCardEffect.oneOf(sought, "one of those cards to put onto the battlefield"));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(chosen));
        addSpellEffect(ChooseCardEffect.oneOf(sought, "one of the other cards to put into your graveyard"));
        addSpellEffect(new PutExiledCardsIntoOwnersGraveyardEffect(chosen));
    }
}
