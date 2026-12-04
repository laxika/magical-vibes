package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.ColorsAmongControlledPermanents;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "ECL", collectorNumber = "241")
@CardRegistration(set = "ECL", collectorNumber = "378")
public class SanarInnovativeFirstYear extends Card {

    public SanarInnovativeFirstYear() {
        addTrigger(Triggers.precombatMainPhase(ActivePlayer.YOU),
                new RevealCardsFromTopUntilEffect(Subjects.you(),
                        new CardNotPredicate(new CardTypePredicate(CardType.LAND)),
                        new ColorsAmongControlledPermanents()),
                ChooseCardEffect.upToOneOfEach(Subjects.revealedThisWay(),
                                ifControlled(CardColor.WHITE, "a white card"),
                                ifControlled(CardColor.BLUE, "a blue card"),
                                ifControlled(CardColor.BLACK, "a black card"),
                                ifControlled(CardColor.RED, "a red card"),
                                ifControlled(CardColor.GREEN, "a green card"))
                        .offeringEachOnce(),
                ExileGraveyardCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)),
                new ShuffleLibraryEffect(Subjects.you()),
                AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.EXILE)).mayOnlyCast());
    }

    /** A card of {@code color}, offered while it is a color among permanents you control. */
    private static ChooseCardEffect.Each ifControlled(CardColor color, String label) {
        return new ChooseCardEffect.Each(new CardColorPredicate(color), label)
                .when(new ControlsPermanent(new PermanentColorInPredicate(Set.of(color))));
    }
}
