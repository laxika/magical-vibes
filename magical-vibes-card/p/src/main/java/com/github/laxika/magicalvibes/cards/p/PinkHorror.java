package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "40K", collectorNumber = "136")
public class PinkHorror extends Card {

    private static final CardPredicate INSTANT_OR_SORCERY = new CardAnyOfPredicate(List.of(
            new CardTypePredicate(CardType.INSTANT),
            new CardTypePredicate(CardType.SORCERY)));

    public PinkHorror() {
        addTrigger(Triggers.youCastSpell().withFilter(INSTANT_OR_SORCERY), DealDamageEffect.toAnyTarget(2));

        List<Ability> blueHorrorEffects = List.of(
                new TriggeredAbility(Triggers.youCastSpell().withFilter(INSTANT_OR_SORCERY),
                        DealDamageEffect.toAnyTarget(1)));
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Blue Horror", 2, 2, List.of(CardColor.BLUE, CardColor.RED),
                        CardSubtype.DEMON, CardSubtype.HORROR)
                        .withAmount(2).withAbilities(blueHorrorEffects));
    }
}
