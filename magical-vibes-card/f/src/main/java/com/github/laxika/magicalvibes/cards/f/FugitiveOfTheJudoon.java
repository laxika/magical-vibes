package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WHO", collectorNumber = "103")
@CardRegistration(set = "WHO", collectorNumber = "708")
public class FugitiveOfTheJudoon extends Card {

    public FugitiveOfTheJudoon() {
        CreateTokenEffect humanToken = CreateTokenEffect.creature("Human", 1, 1, CardColor.WHITE, CardSubtype.HUMAN)
                .withKeywords(Keyword.WARD)
                .withAbilities(List.of(new TriggeredAbility(Triggers.becomesTargetOfOpponentSpellOrAbility(),
                        UnlessPaysEffect.counterUnlessPays(2))));
        CreateTokenEffect rhinoToken =
                CreateTokenEffect.creature("Alien Rhino", 4, 4, CardColor.WHITE, CardSubtype.ALIEN, CardSubtype.RHINO);

        addTrigger(Triggers.chapter(1), SequenceEffect.of(humanToken, rhinoToken));
        addTrigger(Triggers.chapter(2), CreateTokenEffect.investigate(1));
        addTrigger(Triggers.chapter(3), new MayEffect(
                SequenceEffect.of(
                        ChoosePermanentsEffect.eachChoosesOneOfEach(Subjects.you(), Subjects.permanentsYouControl(),
                                "a Human and an artifact to exile",
                                new ChoosePermanentsEffect.Each(new PermanentHasSubtypePredicate(CardSubtype.HUMAN),
                                        "a Human"),
                                new ChoosePermanentsEffect.Each(new PermanentIsArtifactPredicate(), "an artifact"))
                                .inFullOrNotAtAll().toExile(),
                        new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)),
                        // "If you do" checks the choice to pay the exile cost, not what was exiled (CR 118.12).
                        new ConditionalEffect(HappenedThisWay.atLeast(StepKind.CHOOSE, 2),
                                new SearchLibraryEffect(new CardSubtypePredicate(CardSubtype.DOCTOR),
                                        LibrarySearchDestination.BATTLEFIELD))),
                "Exile a Human you control and an artifact you control?"));
    }
}
