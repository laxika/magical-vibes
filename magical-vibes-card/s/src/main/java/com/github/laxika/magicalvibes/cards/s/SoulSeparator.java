package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfCardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "INR", collectorNumber = "270")
@CardRegistration(set = "INR", collectorNumber = "446")
@CardRegistration(set = "EMN", collectorNumber = "199")
@CardRegistration(set = "SIR", collectorNumber = "258")
public class SoulSeparator extends Card {

    public SoulSeparator() {
        // {5}, {T}, Sacrifice this artifact: Exile target creature card from your graveyard. Create a
        // token that's a copy of that card, except it's 1/1, it's a Spirit in addition to its other
        // types, and it has flying. Create a black Zombie creature token with power equal to that
        // card's power and toughness equal to that card's toughness.
        addActivatedAbility(new ActivatedAbility(
                true, "{5}",
                List.of(new SacrificeSelfCost(),
                        ExileCardsEffect.cards(Subjects.targetCard(new CardTypePredicate(CardType.CREATURE),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD)),
                        CreateTokenCopyOfCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE),
                                CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                                        .except(CopyExceptions.withSubtypes(CardSubtype.SPIRIT)
                                        .alsoWithBasePowerToughness(1, 1).alsoWithKeywords(Keyword.FLYING))),
                        CreateTokenEffect.creature("Zombie", 0, 0, CardColor.BLACK, CardSubtype.ZOMBIE)
                                .withPowerToughness(AmountThisWay.exiledPower().keepingNegative(), AmountThisWay.exiledToughness().keepingNegative())),
                "{5}, {T}, Sacrifice Soul Separator: Exile target creature card from your graveyard. "
                        + "Create a token that's a copy of that card, except it's 1/1, it's a Spirit in addition to "
                        + "its other types, and it has flying. Create a black Zombie creature token with power equal "
                        + "to that card's power and toughness equal to that card's toughness."));
    }
}
