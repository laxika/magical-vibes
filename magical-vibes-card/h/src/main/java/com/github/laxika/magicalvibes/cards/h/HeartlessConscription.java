package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "OTC", collectorNumber = "21")
@CardRegistration(set = "OTC", collectorNumber = "57")
public class HeartlessConscription extends Card {

    public HeartlessConscription() {
        addSpellEffect(ExileTargetPermanentEffect.all(new PermanentIsCreaturePredicate()));
        addSpellEffect(AllowPlayCardsFromExileEffect.whileExiled(Subjects.cardsThisWay(StepKind.EXILE))
                .withAnyManaType());
        addSpellEffect(new ExileSpellEffect());
    }
}
