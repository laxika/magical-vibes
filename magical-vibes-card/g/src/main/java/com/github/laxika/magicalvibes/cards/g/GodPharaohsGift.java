package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfCardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "HOU", collectorNumber = "161")
@CardRegistration(set = "AKR", collectorNumber = "272")
@CardRegistration(set = "DRC", collectorNumber = "131")
public class GodPharaohsGift extends Card {

    public GodPharaohsGift() {
        // At the beginning of combat on your turn, you may exile a creature card from your graveyard.
        // If you do, create a token that's a copy of that card, except it's a 4/4 black Zombie.
        // It gains haste until end of turn.
        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                SequenceEffect.of(
                        ExileCardsEffect.chosen(ChooseCardEffect.upTo(
                                Subjects.cardsInYourGraveyard(new CardTypePredicate(CardType.CREATURE)), 1,
                                "a creature card from your graveyard to exile")),
                        CreateTokenCopyOfCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE),
                                        CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                                                .except(CopyExceptions.withBasePowerToughness(4, 4)
                                                .alsoOfCreatureTypes(CardSubtype.ZOMBIE).alsoOfColor(CardColor.BLACK))
                                                .gainingHasteUntilEndOfTurn())));
    }
}
