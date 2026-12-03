package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.PlayerCount;
import com.github.laxika.magicalvibes.model.effect.ChooseOptionEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "NCC", collectorNumber = "52")
@CardRegistration(set = "NCC", collectorNumber = "152")
@CardRegistration(set = "OTC", collectorNumber = "179")
public class SeizeTheSpotlight extends Card {

    static final String FAME = "Fame";
    static final String FORTUNE = "Fortune";

    public SeizeTheSpotlight() {
        PlayerSubject fame = Subjects.playersWhoChose(FAME);
        PlayerSubject fortune = Subjects.playersWhoChose(FORTUNE);

        addSpellEffect(ChooseOptionEffect.each(Subjects.eachOpponent(), FAME, FORTUNE));
        addSpellEffect(ChoosePermanentsEffect.oneForEach(fame,
                Subjects.controlledBy(fame, new PermanentIsCreaturePredicate()), "a creature"));
        addSpellEffect(GainControlOfTargetEffect.of(Subjects.thisWay(StepKind.CHOOSE), Duration.UNTIL_END_OF_TURN));
        addSpellEffect(new UntapPermanentsEffect(Subjects.thisWay(StepKind.GAIN_CONTROL)));
        addSpellEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.thisWay(StepKind.GAIN_CONTROL)));
        addSpellEffect(new DrawCardEffect(new PlayerCount(fortune)));
        addSpellEffect(CreateTokenEffect.ofTreasureToken(new PlayerCount(fortune)));
    }
}
