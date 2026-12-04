package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.condition.PermanentLeftBattlefieldUnderYourControlThisTurn;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "TMT", collectorNumber = "71")
@CardRegistration(set = "TMT", collectorNumber = "266")
public class RatKingVerminister extends Card {

    public RatKingVerminister() {
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(new PermanentLeftBattlefieldUnderYourControlThisTurn()),
                SequenceEffect.of(
                        new CreateTokenEffect(1, "Rat", 1, 1, CardColor.BLACK,
                                List.of(CardSubtype.RAT), Set.of(), Set.of()),
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)));

        CardPredicate creature = new CardTypePredicate(CardType.CREATURE);
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        SacrificePermanentCost.of(3,
                                new PermanentHasSubtypePredicate(CardSubtype.RAT)),
                        DeclareTargetEffect.of(TargetPredicates.graveyardCards(
                                creature, GraveyardSearchScope.CONTROLLERS_GRAVEYARD)),
                        new PutCardsOntoBattlefieldEffect(Subjects.cardsInYourGraveyardSharingNameWith(
                                Subjects.targetCard(creature, GraveyardSearchScope.CONTROLLERS_GRAVEYARD)))
                                .enteringTapped()),
                "{T}, Sacrifice three Rats: Return target creature card and all other cards with the same name as that card from your graveyard to the battlefield tapped."
        ));
    }
}
