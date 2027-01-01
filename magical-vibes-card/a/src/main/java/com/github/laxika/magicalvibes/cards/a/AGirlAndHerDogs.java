package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenWithChosenNameEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MB2", collectorNumber = "279")
@CardRegistration(set = "MB2", collectorNumber = "515")
public class AGirlAndHerDogs extends Card {

    private static final CreateTokenEffect DOG_TOKEN =
            CreateTokenEffect.creature("Dog", 1, 1, CardColor.WHITE, CardSubtype.DOG).legendary();

    public AGirlAndHerDogs() {
        CreateTokenWithChosenNameEffect createNamedDog = new CreateTokenWithChosenNameEffect(DOG_TOKEN);
        addTrigger(Triggers.enters(ObjectRelation.THIS), createNamedDog);
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), createNamedDog);

        PermanentCount legendaryCreatures = new PermanentCount(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentHasSupertypePredicate(CardSupertype.LEGENDARY))),
                CountScope.CONTROLLER);
        addTrigger(Triggers.attacks(), BoostEffect.self(legendaryCreatures, legendaryCreatures));
    }
}
