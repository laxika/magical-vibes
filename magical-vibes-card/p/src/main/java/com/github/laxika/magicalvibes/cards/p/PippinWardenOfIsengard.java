package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.MayChoicePlayer;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LTC", collectorNumber = "65")
@CardRegistration(set = "LTC", collectorNumber = "146")
@CardRegistration(set = "LTC", collectorNumber = "472")
public class PippinWardenOfIsengard extends Card {

    private static final String PARTNER_NAME = "Merry, Warden of Isengard";

    public PippinWardenOfIsengard() {
        var otherCreatures = new PermanentNotPredicate(new PermanentIsSourceCardPredicate());

        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                new SearchLibraryEffect(new CardNamedPredicate(PARTNER_NAME))
                        .searchedBy(Subjects.targetPlayer()),
                "Have target player put " + PARTNER_NAME + " into their hand from their library?",
                null,
                MayChoicePlayer.TARGET_PLAYER));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(CreateTokenEffect.ofFoodToken(1)),
                "{1}, {T}: Create a Food token."
        ));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        SacrificePermanentCost.of(4,
                                new PermanentHasSubtypePredicate(CardSubtype.FOOD)),
                        BoostEffect.creaturesYouControl(3, 3, otherCreatures),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.otherCreaturesYouControl(), otherCreatures)
                ),
                "{T}, Sacrifice four Foods: Other creatures you control get +3/+3 and gain haste until end of turn. "
                        + "Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }
}
