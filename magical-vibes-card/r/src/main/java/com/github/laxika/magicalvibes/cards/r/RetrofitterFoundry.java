package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "SLC", collectorNumber = "18")
@CardRegistration(set = "SLC", collectorNumber = "45")
@CardRegistration(set = "HA6", collectorNumber = "10")
@CardRegistration(set = "C18", collectorNumber = "57")
@CardRegistration(set = "DRC", collectorNumber = "136")
public class RetrofitterFoundry extends Card {

    public RetrofitterFoundry() {
        // {3}: Untap this artifact.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}",
                List.of(new UntapPermanentsEffect(Subjects.source())),
                "{3}: Untap Retrofitter Foundry."
        ));

        // {2}, {T}: Create a 1/1 colorless Servo artifact creature token.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(CreateTokenEffect.colorlessCreature("Servo", 1, 1, CardSubtype.SERVO)
                        .withTypes(CardType.ARTIFACT)),
                "{2}, {T}: Create a 1/1 colorless Servo artifact creature token."
        ));

        // {1}, {T}, Sacrifice a Servo: Create a 1/1 colorless Thopter artifact creature token
        // with flying.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(
                        new SacrificePermanentCost(
                                new PermanentHasSubtypePredicate(CardSubtype.SERVO),
                                "Sacrifice a Servo", false),
                        CreateTokenEffect.colorlessCreature("Thopter", 1, 1, CardSubtype.THOPTER)
                                .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING)),
                "{1}, {T}, Sacrifice a Servo: Create a 1/1 colorless Thopter artifact creature token with flying."
        ));

        // {T}, Sacrifice a Thopter: Create a 4/4 colorless Construct artifact creature token.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new SacrificePermanentCost(
                                new PermanentHasSubtypePredicate(CardSubtype.THOPTER),
                                "Sacrifice a Thopter", false),
                        CreateTokenEffect.colorlessCreature("Construct", 4, 4, CardSubtype.CONSTRUCT)
                                .withTypes(CardType.ARTIFACT)),
                "{T}, Sacrifice a Thopter: Create a 4/4 colorless Construct artifact creature token."
        ));
    }
}
