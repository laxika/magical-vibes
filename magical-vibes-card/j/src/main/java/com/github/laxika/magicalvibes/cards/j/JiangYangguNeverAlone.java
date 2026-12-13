package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "261")
public class JiangYangguNeverAlone extends Card {

    public JiangYangguNeverAlone() {
        // When Jiang Yanggu enters, create Mowu, a legendary 3/3 green Dog creature token.
        CreateTokenEffect mowu = new CreateTokenEffect(
                CardType.CREATURE, 1, "Mowu", 3, 3, CardColor.GREEN, null, List.of(CardSubtype.DOG),
                Set.of(), Set.of(), true, false, List.of(), List.of(), false, false, true, 0, Set.of());
        addTrigger(Triggers.enters(ObjectRelation.THIS), mowu);

        // At the beginning of your end step, untap all tokens you control.
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                new UntapPermanentsEffect(Subjects.controlledBy(Subjects.you(), new PermanentIsTokenPredicate())));
    }
}
