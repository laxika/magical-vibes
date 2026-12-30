package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.MatchingPermanentsDoesntUntapEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "JUD", collectorNumber = "48")
public class MistOfStagnation extends Card {

    public MistOfStagnation() {
        addStaticEffect(new MatchingPermanentsDoesntUntapEffect(new PermanentTruePredicate()));
        CardsInGraveyard cardsInTheirGraveyard = new CardsInGraveyard(null, CountScope.TARGET_PLAYER);
        addTrigger(Triggers.upkeep(ActivePlayer.ANY),
                SequenceEffect.of(
                        new ChoosePermanentsEffect(Subjects.allPermanents(), cardsInTheirGraveyard, cardsInTheirGraveyard,
                                null, "a permanent to untap for each card in your graveyard")
                                .chosenBy(Subjects.activePlayer()),
                        new UntapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE))));
    }
}
