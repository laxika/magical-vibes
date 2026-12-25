package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "OGW", collectorNumber = "130")
@CardRegistration(set = "MB1", collectorNumber = "130")
public class ElementalUprising extends Card {

    public ElementalUprising() {
        target(TargetFilters.landYouControl())
                .addSpellEffect(new AnimatePermanentsEffect(
                        4, 4,
                        List.of(CardSubtype.ELEMENTAL),
                        Set.of(Keyword.HASTE),
                        null, Set.of(),
                        Subjects.target(), Duration.UNTIL_END_OF_TURN))
                .addSpellEffect(new ApplyRuleToPermanentEffect(new MustBeBlockedIfAbleEffect(), Subjects.target(),
                        Duration.UNTIL_END_OF_TURN, TargetPredicates.permanent(), false));
    }
}
