package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

@CardRegistration(set = "VOC", collectorNumber = "5")
@CardRegistration(set = "VOC", collectorNumber = "43")
public class DrogskolReinforcements extends Card {

    public DrogskolReinforcements() {
        // Other Spirits you control have melee.
        addStaticEffect(new GrantKeywordEffect(Keyword.MELEE, Subjects.otherCreaturesYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.SPIRIT)));

        // Prevent all noncombat damage that would be dealt to Spirits you control.
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.narrowed(Subjects.creaturesYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.SPIRIT))).noncombatOnly());
    }
}
