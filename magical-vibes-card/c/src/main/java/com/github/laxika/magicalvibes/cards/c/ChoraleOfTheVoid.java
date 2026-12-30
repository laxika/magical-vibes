package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.VoidCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "EOE", collectorNumber = "91")
public class ChoraleOfTheVoid extends Card {

    public ChoraleOfTheVoid() {
        target(TargetFilters.creatureYouControl())
                .addTrigger(Triggers.attacks(), new PutCardsOntoBattlefieldEffect(Subjects.targetCard(
                        new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.THAT_PLAYERS_GRAVEYARD)).underControlOf(Subjects.you())
                        .enteringTappedAndAttacking());
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                new ConditionalEffect(new NotCondition(new VoidCondition()), new SacrificeSelfEffect()));
    }
}
