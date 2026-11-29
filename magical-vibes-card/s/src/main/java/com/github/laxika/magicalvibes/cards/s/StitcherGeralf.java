package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardsEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "CMM", collectorNumber = "121")
@CardRegistration(set = "CMM", collectorNumber = "496")
@CardRegistration(set = "C14", collectorNumber = "17")
@CardRegistration(set = "MIC", collectorNumber = "104")
public class StitcherGeralf extends Card {

    public StitcherGeralf() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}{U}",
                List.of(new MillEffect(3, Subjects.eachPlayer()),
                        ChooseCardEffect.upTo(Subjects.inAGraveyard(
                                        Subjects.cardsThisWay(StepKind.MILL, new CardTypePredicate(CardType.CREATURE))),
                                2, "up to two creature cards put into graveyards this way"),
                        ExileGraveyardCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)),
                        new CreateTokenEffect("Zombie", AmountThisWay.exiledPower(), AmountThisWay.exiledPower(),
                                CardColor.BLUE, List.of(CardSubtype.ZOMBIE), Set.of(), Set.of())),
                "{2}{U}, {T}: Each player mills three cards. Exile up to two creature cards put into "
                        + "graveyards this way. Create an X/X blue Zombie creature token, where X is "
                        + "the total power of the cards exiled this way."
        ));
    }
}
