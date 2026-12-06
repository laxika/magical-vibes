package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.PlayWithHandsRevealedEffect;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;

@CardRegistration(set = "5ED", collectorNumber = "138")
@CardRegistration(set = "9ED", collectorNumber = "114")
@CardRegistration(set = "8ED", collectorNumber = "116")
@CardRegistration(set = "6ED", collectorNumber = "108")
@CardRegistration(set = "ICE", collectorNumber = "110")
public class ZursWeirding extends Card {

    public ZursWeirding() {
        addStaticEffect(new PlayWithHandsRevealedEffect());
        addStaticEffect(DrawReplacementEffect.instead(PlayerRelation.ANY,
                new RevealTopCardOfLibraryEffect(Subjects.triggeringPlayer()),
                UnlessPaysEffect.unlessPaysLife(Subjects.except(Subjects.eachPlayer(), Subjects.triggeringPlayer()), 2,
                                new DrawCardEffect(1, Subjects.triggeringPlayer()))
                        .ifPaid(new PutExiledCardsIntoOwnersGraveyardEffect(Subjects.cardsThisWay(StepKind.REVEAL)))));
    }
}
