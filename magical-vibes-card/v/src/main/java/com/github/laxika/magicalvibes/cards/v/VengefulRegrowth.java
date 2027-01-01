package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;


@CardRegistration(set = "OTC", collectorNumber = "35")
@CardRegistration(set = "OTC", collectorNumber = "71")
public class VengefulRegrowth extends Card {

    public VengefulRegrowth() {
        CardPredicate land = new CardTypePredicate(CardType.LAND);
        addSpellEffect(new PutCardsOntoBattlefieldEffect(
                Subjects.targetGraveyardCards(land, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 3)).enteringTapped());
        addSpellEffect(
                CreateTokenEffect.creature("Plant Warrior", 4, 2, CardColor.GREEN,
                        CardSubtype.PLANT, CardSubtype.WARRIOR)
                        .withAmount(new AmountThisWay(StepKind.RETURN)).withKeywords(Keyword.REACH));
        addCastingOption(new FlashbackCast("{6}{G}{G}"));
    }
}
