package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.SourceMatchesPermanentPredicate;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DamageMatch;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerControlsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "CHR", collectorNumber = "96")
@CardRegistration(set = "LEG", collectorNumber = "276")
@CardRegistration(set = "ME4", collectorNumber = "186")
public class BronzeHorse extends Card {

    public BronzeHorse() {
        addStaticEffect(new ConditionalEffect(
                new SourceMatchesPermanentPredicate(
                        new PermanentControllerControlsPermanentPredicate(new PermanentIsCreaturePredicate(), true)),
                PreventDamageToRecipientsEffect.to(Subjects.source()).fromSpells()
                        .where(DamageMatch.Relation.TARGETS_RECIPIENT)));
    }
}
