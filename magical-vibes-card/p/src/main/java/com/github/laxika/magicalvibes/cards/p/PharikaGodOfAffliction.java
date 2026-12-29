package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCardTypeFromAttachedPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "JOU", collectorNumber = "154")
@CardRegistration(set = "SLD", collectorNumber = "82")
@CardRegistration(set = "PIO", collectorNumber = "315")
public class PharikaGodOfAffliction extends Card {

    public PharikaGodOfAffliction() {
        addStaticEffect(new ConditionalEffect(
                new NotCondition(Conditions.devotionAtLeast(7, ManaColor.BLACK, ManaColor.GREEN)),
                new RemoveCardTypeFromAttachedPermanentEffect(CardType.CREATURE, Subjects.source())));

        CreateTokenEffect snake = new CreateTokenEffect(
                CardType.CREATURE, 1, "Snake", 1, 1,
                CardColor.BLACK, Set.of(CardColor.BLACK, CardColor.GREEN),
                List.of(CardSubtype.SNAKE), Set.of(Keyword.DEATHTOUCH), Set.of(CardType.ENCHANTMENT),
                false, false, List.of(), List.of(), false, false, false, 0, Set.of());
        addActivatedAbility(new ActivatedAbility(
                false,
                "{B}{G}",
                List.of(ExileCardsEffect.cards(Subjects.targetCard(new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.ALL_GRAVEYARDS)),
                        snake.forController(Subjects.playersThisWay(StepKind.EXILE))),
                "{B}{G}: Exile target creature card from a graveyard. Its owner creates a 1/1 black and green Snake enchantment creature token with deathtouch."));
    }
}
