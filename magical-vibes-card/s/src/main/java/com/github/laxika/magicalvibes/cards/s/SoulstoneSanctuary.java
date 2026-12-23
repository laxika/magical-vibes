package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;
import java.util.Set;

@CardRegistration(set = "FDN", collectorNumber = "133")
@CardRegistration(set = "FDN", collectorNumber = "356")
@CardRegistration(set = "FDN", collectorNumber = "416")
@CardRegistration(set = "FDN", collectorNumber = "487")
public class SoulstoneSanctuary extends Card {

    public SoulstoneSanctuary() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{4}",
                List.of(new AnimatePermanentsEffect(3, 3, CardSubtype.creatureTypes(),
                        Set.of(Keyword.VIGILANCE), null,
                        Set.of(CardType.CREATURE), Subjects.source(), Duration.PERMANENT)),
                "{4}: This land becomes a 3/3 creature with vigilance and all creature types. It's still a land."
        ));
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));
    }
}
