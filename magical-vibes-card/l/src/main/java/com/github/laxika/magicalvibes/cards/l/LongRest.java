package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.StartingLifeTotal;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SetLifeTotalEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "AFR", collectorNumber = "193")
public class LongRest extends Card {

    public LongRest() {
        setMultiTargetConstraint(MultiTargetConstraint.DIFFERENT_MANA_VALUES);
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, new XValue()).exactly()));
        addSpellEffect(new ConditionalEffect(HappenedThisWay.atLeast(StepKind.RETURN, 8),
                new SetLifeTotalEffect(new StartingLifeTotal())));
        addSpellEffect(new ExileSpellEffect());
    }
}
