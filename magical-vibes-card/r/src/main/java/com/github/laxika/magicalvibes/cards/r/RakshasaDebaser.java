package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.EncoreEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SCD", collectorNumber = "100")
public class RakshasaDebaser extends Card {

    public RakshasaDebaser() {
        addTrigger(Triggers.attacks(),
                new PutCardsOntoBattlefieldEffect(Subjects.targetCard(
                        new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.THAT_PLAYERS_GRAVEYARD))
                        .underControlOf(Subjects.you()));

        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{6}{B}{B}",
                List.of(new ExileSelfFromGraveyardCost(), new EncoreEffect()),
                "Encore {6}{B}{B}",
                ActivationTimingRestriction.SORCERY_SPEED));
    }
}
