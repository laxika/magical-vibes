package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingOpponentOfSourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "HBG", collectorNumber = "241")
@CardRegistration(set = "HBG", collectorNumber = "283")
public class MazzyTrueswordPaladin extends Card {

    public MazzyTrueswordPaladin() {
        addTrigger(Triggers.creatureAttacks()
                        .withFilter(new PermanentAllOfPredicate(List.of(
                                new PermanentIsEnchantedPredicate(),
                                new PermanentIsAttackingOpponentOfSourceControllerPredicate()))),
                SequenceEffect.of(
                        BoostEffect.target(2, 0),
                        new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.target())));

        // "Whenever an Aura you control is put into your graveyard from the battlefield": one you own too, since
        // a card goes to its owner's graveyard.
        addTrigger(Triggers.dies(new PermanentAllOfPredicate(List.of(
                                Triggers.AURA_OR_EQUIPMENT, new PermanentHasSubtypePredicate(CardSubtype.AURA),
                                new PermanentOwnedBySourceControllerPredicate())),
                        ObjectRelation.YOU_CONTROL),
                SequenceEffect.of(
                        ExileCardsEffect.cards(Subjects.triggeringCards()),
                        AllowPlayCardsFromExileEffect.untilEndOfYourNextTurn(Subjects.cardsThisWay(StepKind.EXILE)).mayOnlyCast()));
    }
}
