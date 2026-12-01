package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.m.MarkovsServant;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "DKA", collectorNumber = "55")
public class ChosenOfMarkov extends Card {

    public ChosenOfMarkov() {
        setBackFaceCard(new MarkovsServant());

        // {T}, Tap an untapped Vampire you control: Transform Chosen of Markov.
        addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentHasSubtypePredicate(CardSubtype.VAMPIRE))
                                .withDescription("Vampire"),
                        new TransformSelfEffect()),
                "{T}, Tap an untapped Vampire you control: Transform Chosen of Markov."
        ));
    }

    @Override
    public String getBackFaceClassName() {
        return "MarkovsServant";
    }
}
