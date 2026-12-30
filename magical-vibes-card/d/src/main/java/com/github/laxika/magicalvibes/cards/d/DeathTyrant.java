package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBlockingPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "AFC", collectorNumber = "23")
public class DeathTyrant extends Card {

    public DeathTyrant() {
        addTrigger(Triggers.creatureDies(new PermanentIsAttackingPredicate(), ObjectRelation.YOU_CONTROL),
                CreateTokenEffect.blackZombie(1));
        addTrigger(Triggers.creatureDies(new PermanentIsBlockingPredicate(), ObjectRelation.OPPONENT_CONTROLS),
                CreateTokenEffect.blackZombie(1));

        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{5}{B}",
                List.of(new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()).enteringTapped()),
                "{5}{B}: Return this card from your graveyard to the battlefield tapped."
        ));
    }
}
