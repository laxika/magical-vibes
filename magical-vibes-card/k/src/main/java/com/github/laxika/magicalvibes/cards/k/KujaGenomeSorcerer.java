package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.t.TranceKujaFateDefied;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FIN", collectorNumber = "232")
@CardRegistration(set = "FIN", collectorNumber = "399")
@CardRegistration(set = "FIN", collectorNumber = "497")
@CardRegistration(set = "FIN", collectorNumber = "544")
public class KujaGenomeSorcerer extends Card {

    public KujaGenomeSorcerer() {
        setBackFaceCard(new TranceKujaFateDefied());

        addTrigger(Triggers.endStep(ActivePlayer.YOU), SequenceEffect.of(
                CreateTokenEffect.creature("Wizard", 0, 1, CardColor.BLACK, CardSubtype.WIZARD)
                        .withAbilities(List.of(
                                new TriggeredAbility(Triggers.youCastSpell()
                                                .withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))),
                                        DealDamageEffect.to(Subjects.eachOpponent(), 1))))
                        .tapped(),
                new ConditionalEffect(
                        Conditions.controlsAtLeast(4, new PermanentHasSubtypePredicate(CardSubtype.WIZARD)),
                        new TransformSelfEffect())));
    }

    @Override
    public String getBackFaceClassName() {
        return "TranceKujaFateDefied";
    }
}
