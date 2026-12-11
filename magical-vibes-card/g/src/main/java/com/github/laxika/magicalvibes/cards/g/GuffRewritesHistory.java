package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleTargetPermanentIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import java.util.List;

@CardRegistration(set = "CMM", collectorNumber = "737")
@CardRegistration(set = "CMM", collectorNumber = "767")
public class GuffRewritesHistory extends Card {

    public GuffRewritesHistory() {
        PermanentPredicate nonenchantmentNonland = new PermanentAllOfPredicate(List.of(
                new PermanentNotPredicate(new PermanentIsEnchantmentPredicate()),
                new PermanentNotPredicate(new PermanentIsLandPredicate())));
        CardSubject exiledNonland = Subjects.cardsThisWay(StepKind.EXILE, ExileCardsFromTopUntilEffect.NONLAND);

        setMultiTargetConstraint(MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE);
        target(new PermanentPredicateTargetFilter(
                nonenchantmentNonland,
                "Target must be a nonenchantment, nonland permanent"), 0, 99)
                .addSpellEffect(new ShuffleTargetPermanentIntoLibraryEffect(nonenchantmentNonland));
        // "Each player who controlled one of those permanents": as each last existed on the battlefield (CR 608.2h).
        addSpellEffect(ExileCardsFromTopUntilEffect.untilNonland(
                Subjects.controllerOf(Subjects.departedThisWay(StepKind.SHUFFLE_INTO_LIBRARY))));
        addSpellEffect(PutCardsIntoLibraryEffect.onBottomInRandomOrder(
                Subjects.except(Subjects.cardsThisWay(StepKind.EXILE), exiledNonland)));
        // "Each player may cast the nonland card they exiled": offered to each of them in turn order (CR 101.4).
        addSpellEffect(RepeatEffect.forEachPlayer(Subjects.ownersOf(exiledNonland),
                CastCardEffect.of(Subjects.ownedBy(exiledNonland, Subjects.triggeringPlayer()))
                        .withoutPayingItsManaCost()
                        .castBy(Subjects.triggeringPlayer())));
    }
}
