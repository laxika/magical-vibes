package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "MAT", collectorNumber = "35")
@CardRegistration(set = "MAT", collectorNumber = "85")
@CardRegistration(set = "MAT", collectorNumber = "135")
@CardRegistration(set = "MAT", collectorNumber = "170")
@CardRegistration(set = "MAT", collectorNumber = "214")
public class KioraSovereignOfTheDeep extends Card {

    public KioraSovereignOfTheDeep() {
        addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(), UnlessPaysEffect.counterUnlessPays(3));

        addTrigger(Triggers.youCastSpell().withFilter(new CardAnyOfPredicate(List.of(
                        new CardSubtypePredicate(CardSubtype.KRAKEN),
                        new CardSubtypePredicate(CardSubtype.LEVIATHAN),
                        new CardSubtypePredicate(CardSubtype.OCTOPUS),
                        new CardSubtypePredicate(CardSubtype.SERPENT)))).castFrom(Zone.HAND),
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(new TargetSpellManaValue(), Subjects.you()),
                CastCardsWithoutPayingManaCostEffect.upTo(1, Subjects.cardsThisWay(StepKind.LOOK))
                        .eachWithManaValueAtMost(new Sum(new TargetSpellManaValue(), new Fixed(-1))),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.cardsThisWay(StepKind.LOOK)));
    }
}
