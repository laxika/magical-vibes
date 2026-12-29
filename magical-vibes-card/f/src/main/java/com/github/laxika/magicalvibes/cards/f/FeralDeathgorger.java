package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.d.DuskSight;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.OmenCast;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TDM", collectorNumber = "80")
public class FeralDeathgorger extends Card {

    public FeralDeathgorger() {
        setBackFaceCard(new DuskSight());
        addCastingOption(new OmenCast());
        addTrigger(Triggers.enters(ObjectRelation.THIS), ExileCardsEffect.cards(
                Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 2).fromASingleGraveyard()));
    }

    @Override
    public String getBackFaceClassName() {
        return "DuskSight";
    }
}
