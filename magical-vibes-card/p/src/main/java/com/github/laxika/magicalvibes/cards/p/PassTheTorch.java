package com.github.laxika.magicalvibes.cards.p;

import java.util.List;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.RemovePerpetualTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "YSNC", collectorNumber = "11")
public class PassTheTorch extends Card {

    public PassTheTorch() {
        CardEffect combatDamageAbility = CastCardEffect.of(Subjects.targetCard(
                        new CardAllOfPredicate(List.of(CardPredicateUtils.instantOrSorcery(),
                                new CardNamedPredicate("Pass the Torch"))),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                .withoutPayingItsManaCost()
                .ifCast(new RemovePerpetualTriggeredAbilityEffect(
                        Triggers.dealsCombatDamageToPlayer(),
                        CastCardEffect.class));
        addSpellEffect(DealDamageEffect.toAnyTarget(2));
        addSpellEffect(ChooseCardEffect.announced(
                Subjects.cardsInYourHand(new CardTypePredicate(CardType.CREATURE)), "a creature card in your hand"));
        addSpellEffect(new PerpetuallyGrantAbilitiesEffect(Subjects.cardsThisWay(StepKind.CHOOSE),
                Triggers.dealsCombatDamageToPlayer(), combatDamageAbility));
    }
}
