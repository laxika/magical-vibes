package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.r.RagnarokDivineDeliverance;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanentCount;
import com.github.laxika.magicalvibes.model.effect.MeldWithNamedCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FIN", collectorNumber = "211")
@CardRegistration(set = "FIN", collectorNumber = "392")
@CardRegistration(set = "FIN", collectorNumber = "475")
@CardRegistration(set = "FIN", collectorNumber = "537")
public class VanilleCheerfulLCie extends Card {

    private static final String PARTNER_NAME = "Fang, Fearless l'Cie";

    public VanilleCheerfulLCie() {
        setBackFaceCard(new RagnarokDivineDeliverance());

        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                new MillEffect(2, Subjects.you()),
                ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.HAND)
                        .filter(new CardIsPermanentPredicate())
                        .mandatory(true)
                        .build()));

        addTrigger(Triggers.precombatMainPhase(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(
                        new AllOf(List.of(
                                new ControlsPermanentCount(1, new PermanentAllOfPredicate(List.of(
                                        new PermanentIsSourceCardPredicate(),
                                        new PermanentOwnedBySourceControllerPredicate()))),
                                new ControlsPermanentCount(1, new PermanentAllOfPredicate(List.of(
                                        new PermanentNamedPredicate(PARTNER_NAME),
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentOwnedBySourceControllerPredicate())))))),
                UnlessPaysEffect.youMayPay("{3}{B}{G}", new MeldWithNamedCreatureEffect("Vanille, Cheerful l'Cie", PARTNER_NAME))
                        .withPrompt("Pay {3}{B}{G} to meld Vanille and Fang?"));
    }

    @Override
    public String getBackFaceClassName() {
        return "RagnarokDivineDeliverance";
    }
}
