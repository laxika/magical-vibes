package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MKC", collectorNumber = "28")
@CardRegistration(set = "MKC", collectorNumber = "338")
public class ForebodingSteamboat extends Card {

    public ForebodingSteamboat() {
        PermanentPredicate eligibleCreature = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentNotPredicate(new PermanentIsTokenPredicate()),
                new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.VEHICLE))
        ));

        // When this Vehicle enters, each player chooses two nontoken, non-Vehicle creatures they control. Exile them
        // until this Vehicle leaves the battlefield.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(), 2,
                        Subjects.controlledBy(Subjects.eachPlayer(), eligibleCreature),
                        "two nontoken, non-Vehicle creatures").toExileUntilThisLeaves(),
                ExileTargetPermanentUntilSourceLeavesEffect.chosen());

        // Whenever this Vehicle attacks, put a card exiled with it into its owner's graveyard. If you do, investigate.
        // The card is chosen on resolution (not targeted).
        addTrigger(Triggers.attacks(),
                ChooseCardEffect.oneOf(Subjects.exiledWithSource(),
                        "a card exiled with this Vehicle to put into its owner's graveyard"),
                new PutCardsIntoGraveyardEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                new ConditionalEffect(new HappenedThisWay(StepKind.CHOOSE), CreateTokenEffect.ofClueToken(1)));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(new CrewCost(2), AnimatePermanentsEffect.crew()),
                "Crew 2"
        ));
    }
}
