package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "CHK", collectorNumber = "62")
@CardRegistration(set = "V09", collectorNumber = "4")
@CardRegistration(set = "MMA", collectorNumber = "46")
@CardRegistration(set = "MM3", collectorNumber = "40")
@CardRegistration(set = "SS1", collectorNumber = "5")
@CardRegistration(set = "2X2", collectorNumber = "51")
public class GiftsUngiven extends Card {

    public GiftsUngiven() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "You must target an opponent."
        ))
                .addSpellEffect(new SearchLibraryEffect(new Fixed(4), null, LibrarySearchDestination.REVEAL_ONLY, null, true)
                        .withoutShuffle())
                .addSpellEffect(ChooseCardEffect.announced(Subjects.revealedThisWay(), 2,
                                "two of the revealed cards to put into the graveyard; the rest go to the hand")
                        .by(Subjects.targetPlayerDeclaredElsewhere()))
                .addSpellEffect(new PutCardsIntoGraveyardEffect(Subjects.cardsThisWay(StepKind.CHOOSE)))
                .addSpellEffect(new PutCardsIntoHandEffect(
                        Subjects.except(Subjects.revealedThisWay(), Subjects.cardsThisWay(StepKind.CHOOSE))))
                .addSpellEffect(new ShuffleLibraryEffect(false));
    }
}
