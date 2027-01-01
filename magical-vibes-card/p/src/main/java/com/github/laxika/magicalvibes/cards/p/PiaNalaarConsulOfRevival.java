package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastFromZonePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MAT", collectorNumber = "42")
@CardRegistration(set = "MAT", collectorNumber = "92")
@CardRegistration(set = "MAT", collectorNumber = "142")
@CardRegistration(set = "MAT", collectorNumber = "177")
@CardRegistration(set = "MAT", collectorNumber = "221")
public class PiaNalaarConsulOfRevival extends Card {

    public PiaNalaarConsulOfRevival() {
        addStaticEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.creaturesYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.THOPTER)));

        CardEffect createThopter = CreateTokenEffect.colorlessCreature("Thopter", 1, 1, CardSubtype.THOPTER)
                .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING);
        addTrigger(Triggers.youPlayLand().playedFrom(Zone.EXILE), createThopter);
        addTrigger(Triggers.youCastSpell().withStackEntryFilter(new StackEntryCastFromZonePredicate(Zone.EXILE)),
                createThopter);
    }
}
