package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.g.GravitationalShift;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Static abilities that apply as long as a graveyard holds enough cards, on cards put together for the test. */
class GraveyardThresholdMechanicTest extends BaseCardTest {

    @Test
    @DisplayName("Threshold is on as soon as a creature that dies is the seventh card, though triggers look back past it")
    void seventhCardDies() {
        Card flying = new GrizzlyBears();
        flying.addStaticEffect(new ConditionalEffect(Conditions.cardsInGraveyardAtLeast(7),
                new GrantKeywordEffect(Keyword.FLYING, Subjects.source())));
        Permanent threshold = harness.addToBattlefieldAndReturn(player1, flying);
        Card watching = new GrizzlyBears();
        watching.addTrigger(Triggers.dies(Triggers.CREATURE, ObjectRelation.OPPONENT_CONTROLS), new DrawCardEffect(1));
        harness.addToBattlefield(player1, watching);
        Permanent dying = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setGraveyard(player1, Stream.<Card>generate(GrizzlyBears::new).limit(6).toList());
        assertThat(gqs.hasKeyword(gd, threshold, Keyword.FLYING)).isFalse();

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, dying));

        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(7);
        assertThat(gqs.hasKeyword(gd, threshold, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Flying gained by threshold counts for another effect on creatures with flying")
    void laterLayersSeeTheThresholdKeyword() {
        Card flying = new GrizzlyBears();
        flying.addStaticEffect(new ConditionalEffect(Conditions.cardsInGraveyardAtLeast(7),
                new GrantKeywordEffect(Keyword.FLYING, Subjects.source())));
        Permanent threshold = harness.addToBattlefieldAndReturn(player1, flying);
        harness.addToBattlefield(player1, new GravitationalShift());
        harness.setGraveyard(player1, Stream.<Card>generate(GrizzlyBears::new).limit(6).toList());
        assertThat(gqs.getEffectivePower(gd, threshold)).isZero();

        harness.setGraveyard(player1, Stream.<Card>generate(GrizzlyBears::new).limit(7).toList());
        assertThat(gqs.getEffectivePower(gd, threshold)).isEqualTo(4);
    }
}
