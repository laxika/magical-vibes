package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;

import java.util.List;

@CardRegistration(set = "ALL", collectorNumber = "117")
@CardRegistration(set = "ME2", collectorNumber = "203")
public class AshnodsCylix extends Card {

    public AshnodsCylix() {
        // {3}, {T}: Target player looks at the top three cards of their library, puts one of them
        // back on top of their library, then exiles the rest.
        addActivatedAbility(new ActivatedAbility(
                true, "{3}",
                List.of(
                        new DeclareTargetEffect(TargetSpec.harmful(TargetPredicates.player())),
                        LookAtTopCardsOfTargetLibraryEffect.lookingAt(3, Subjects.targetPlayerDeclaredElsewhere())
                                .by(Subjects.targetPlayerDeclaredElsewhere()),
                        ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.LOOK), "one of those cards")
                                .by(Subjects.targetPlayerDeclaredElsewhere())
                                .pickingInSearchWindow("Put one of these cards back on top of your library. The rest "
                                        + "will be exiled."),
                        PutCardsIntoLibraryEffect.onTop(Subjects.cardsThisWay(StepKind.CHOOSE)),
                        ExileCardsEffect.cards(Subjects.theRest(StepKind.LOOK))),
                "{3}, {T}: Target player looks at the top three cards of their library, puts one of them back on top of their library, then exiles the rest."
        ));
    }
}
