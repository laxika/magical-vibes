package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "277")
public class VraskaSoulOfStone extends Card {

    public VraskaSoulOfStone() {
        // Artifact creatures you control have vigilance.
        addStaticEffect(new GrantKeywordEffect(Keyword.VIGILANCE, Subjects.creaturesYouControl(),
                new PermanentIsArtifactPredicate()));

        // Whenever you cast a noncreature spell, create a 1/1 colorless Sculpture Treasure artifact
        // creature token with "{T}, Sacrifice this token: Add one mana of any color."
        addTrigger(Triggers.youCastSpell().withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))),
                new CreateTokenEffect(CardType.CREATURE, 1, "Sculpture Treasure", 1, 1, null, null,
                        List.of(CardSubtype.SCULPTURE, CardSubtype.TREASURE), Set.of(), Set.of(CardType.ARTIFACT),
                        false, false, List.of(),
                        List.of(new ActivatedAbility(true, null,
                                List.of(new SacrificeSelfCost(), new AwardAnyColorManaEffect()),
                                "{T}, Sacrifice this token: Add one mana of any color.")),
                        false, false, false, 0, Set.of()));
    }
}
