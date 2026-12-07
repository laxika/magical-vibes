package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "USG", collectorNumber = "105")
@CardRegistration(set = "VMA", collectorNumber = "99")
@CardRegistration(set = "DMR", collectorNumber = "70")
public class Turnabout extends Card {

    public Turnabout() {
        // Choose artifact, creature, or land. Tap all untapped permanents of the chosen type target player controls,
        // or untap all tapped permanents of that type that player controls. Both choices are made on resolution
        // (its ruling), so they are one choice among the six combinations, made as the spell resolves.
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"))
                .addSpellEffect(new ChooseOneAtResolutionEffect(new ChooseOneEffect(List.of(
                        tap("artifacts", new PermanentIsArtifactPredicate()),
                        tap("creatures", new PermanentIsCreaturePredicate()),
                        tap("lands", new PermanentIsLandPredicate()),
                        untap("artifacts", new PermanentIsArtifactPredicate()),
                        untap("creatures", new PermanentIsCreaturePredicate()),
                        untap("lands", new PermanentIsLandPredicate())))));
    }

    private static ChooseOneEffect.ChooseOneOption tap(String type, PermanentPredicate filter) {
        return new ChooseOneEffect.ChooseOneOption("Tap all untapped " + type + " that player controls",
                new TapPermanentsEffect(theirs(filter)));
    }

    private static ChooseOneEffect.ChooseOneOption untap(String type, PermanentPredicate filter) {
        return new ChooseOneEffect.ChooseOneOption("Untap all tapped " + type + " that player controls",
                new UntapPermanentsEffect(theirs(filter)));
    }

    private static PermanentSubject theirs(PermanentPredicate filter) {
        return Subjects.controlledBy(Subjects.targetPlayerDeclaredElsewhere(), filter);
    }
}
