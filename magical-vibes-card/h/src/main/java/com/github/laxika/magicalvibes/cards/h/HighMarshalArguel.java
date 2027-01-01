package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNamedPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YLCI", collectorNumber = "24")
public class HighMarshalArguel extends Card {

    public HighMarshalArguel() {
        AllConditions controlsArguelsBloodFastAndTemple = new AllConditions(List.of(
                new ControlsPermanent(new PermanentAllOfPredicate(List.of(
                        new PermanentIsEnchantmentPredicate(),
                        new PermanentNamedPredicate("Arguel's Blood Fast")))),
                new ControlsPermanent(new PermanentAllOfPredicate(List.of(
                        new PermanentIsLandPredicate(),
                        new PermanentNamedPredicate("Temple of Aclazotz"))))));

        CreateTokenEffect vampireDemons =
                CreateTokenEffect.creature("Vampire Demon", 4, 3, List.of(CardColor.WHITE, CardColor.BLACK),
                        CardSubtype.VAMPIRE, CardSubtype.DEMON)
                        .withAmount(2).withKeywords(Keyword.FLYING);

        addTrigger(Triggers.dies(ObjectRelation.THIS), new ConditionalReplacementEffect(
                controlsArguelsBloodFastAndTemple,
                SequenceEffect.of(
                        ConjureCardsEffect.named("XLN", "90", ConjureDestination.ontoBattlefield()),
                        new MayEffect(new TransformSelfEffect(Subjects.createdThisResolution()), "Transform it?")),
                vampireDemons));
    }
}
