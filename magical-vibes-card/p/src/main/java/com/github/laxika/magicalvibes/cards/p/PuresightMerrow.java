package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "SHM", collectorNumber = "146")
public class PuresightMerrow extends Card {

    public PuresightMerrow() {
        // {W/U}, {Q}: Look at the top card of your library. You may exile that card.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{W/U}",
                List.of(
                        LookAtTopCardsOfTargetLibraryEffect.lookingAt(1, Subjects.you()),
                        ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.LOOK), 1, "one of those cards")
                                .pickingInSearchWindow("You may exile one of these cards. "
                                        + "The rest will be put on top of the library."),
                        ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)),
                        PutCardsIntoLibraryEffect.onTop(Subjects.theRest(StepKind.LOOK)).arrangedBy(Subjects.you())),
                "{W/U}, {Q}: Look at the top card of your library. You may exile that card."
        ).withRequiresUntap());
    }
}
