package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "97")
@CardRegistration(set = "WOE", collectorNumber = "339")
@CardRegistration(set = "SLZ", collectorNumber = "46")
@CardRegistration(set = "SLZ", collectorNumber = "167")
@CardRegistration(set = "SLZ", collectorNumber = "288")
public class LordSkitterSewerKing extends Card {

    public LordSkitterSewerKing() {
        addTrigger(Triggers.enters(
                        new PermanentHasSubtypePredicate(CardSubtype.RAT),
                        ObjectRelation.ANOTHER_YOU_CONTROL),
                ExileCardsEffect.cards(Subjects.targetGraveyardCards(null,
                        GraveyardSearchScope.OPPONENT_GRAVEYARD, 1)));
        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                CreateTokenEffect.creature("Rat", 1, 1, CardColor.BLACK, CardSubtype.RAT)
                        .withAbilities(List.of(StaticAbility.of(new CantBlockEffect()))));
    }
}
