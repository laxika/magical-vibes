package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.AmassGoblinsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "WAR", collectorNumber = "227")
@CardRegistration(set = "SLD", collectorNumber = "527")
public class AngrathCaptainOfChaos extends Card {

    public AngrathCaptainOfChaos() {
        addStaticEffect(new GrantKeywordEffect(Keyword.MENACE, Subjects.creaturesYouControl()));

        addActivatedAbility(new ActivatedAbility(
                -2,
                List.of(new AmassGoblinsEffect(2, CardSubtype.ZOMBIE)),
                "−2: Amass Zombies 2."
        ));
    }
}
