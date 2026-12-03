package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterNextDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryForCardsToExileFaceDownPileEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "MIR", collectorNumber = "309")
public class MangarasTome extends Card {

    public MangarasTome() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new SearchLibraryForCardsToExileFaceDownPileEffect(5));
        addActivatedAbility(new ActivatedAbility(false, "{2}",
                List.of(RegisterNextDrawReplacementEffect.of(
                        new PutCardsIntoHandEffect(Subjects.topOf(Subjects.exiledWithSource())))),
                "{2}: The next time you would draw a card this turn, instead put the top card of the "
                        + "exiled pile into its owner's hand."));
    }
}
