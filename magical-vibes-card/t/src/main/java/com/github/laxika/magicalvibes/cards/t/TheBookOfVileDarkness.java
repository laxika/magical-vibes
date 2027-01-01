package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenWithTriggeredAbilitiesOfExiledCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNamedPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "AFR", collectorNumber = "91")
public class TheBookOfVileDarkness extends Card {

    public TheBookOfVileDarkness() {
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.lifeLostThisTurnAtLeast(2)),
                CreateTokenEffect.blackZombie(1));

        PermanentAllOfPredicate eyeOfVecna = artifactNamed("Eye of Vecna");
        PermanentAllOfPredicate handOfVecna = artifactNamed("Hand of Vecna");
        CreateTokenEffect vecna =
                CreateTokenEffect.creature("Vecna", 8, 8, CardColor.BLACK, CardSubtype.ZOMBIE, CardSubtype.GOD)
                        .legendary().withKeywords(Keyword.INDESTRUCTIBLE);

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new ExileSelfCost(true),
                        new ExilePermanentCost(eyeOfVecna, "an artifact named Eye of Vecna", true, false, true),
                        new ExilePermanentCost(handOfVecna, "an artifact named Hand of Vecna", true, false, true),
                        new CreateTokenWithTriggeredAbilitiesOfExiledCardsEffect(vecna)
                ),
                "{T}, Exile The Book of Vile Darkness and artifacts you control named Eye of Vecna and Hand of Vecna: "
                        + "Create Vecna, a legendary 8/8 black Zombie God creature token with indestructible and all "
                        + "triggered abilities of the exiled cards."
        ));
    }

    private static PermanentAllOfPredicate artifactNamed(String name) {
        return new PermanentAllOfPredicate(List.of(
                new PermanentIsArtifactPredicate(),
                new PermanentNamedPredicate(name)
        ));
    }
}
