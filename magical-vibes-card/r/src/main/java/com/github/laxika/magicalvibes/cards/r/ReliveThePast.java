package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "MKM", collectorNumber = "226")
@CardRegistration(set = "MKM", collectorNumber = "419")
public class ReliveThePast extends Card {

    public ReliveThePast() {
        CardPredicate nonAuraEnchantment = new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.ENCHANTMENT),
                new CardNotPredicate(new CardSubtypePredicate(CardSubtype.AURA))));

        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.allOf(
                Subjects.targetGraveyardCards(new CardTypePredicate(CardType.ARTIFACT),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1),
                Subjects.targetGraveyardCards(new CardTypePredicate(CardType.LAND),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1),
                Subjects.targetGraveyardCards(nonAuraEnchantment, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1)))
                .enteringWith(new SetBasePowerToughnessEffect(5, 5, Subjects.target(), Duration.PERMANENT, null),
                        new GrantCardTypeEffect(CardType.CREATURE, Subjects.target()),
                        new GrantSubtypeEffect(CardSubtype.ELEMENTAL, Subjects.target())));
    }
}
