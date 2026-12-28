package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ConsumingVapors.class, GrizzlyBears.class, GiantSpider.class})
class ConsumingVaporsTest extends BaseCardTest {

    @Test
    void targetPlayerSacrificesCreatureAndControllerGainsLifeEqualToToughness() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        int lifeBefore = gd.getLife(player1.getId());

        harness.setHand(player1, List.of(new ConsumingVapors()));
        addMana();
        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(creature);
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 2);
    }

    @Test
    void targetPlayerChoosesCreatureWhenTheyControlMultiple() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent spider = harness.addToBattlefieldAndReturn(player2, new GiantSpider());
        int lifeBefore = gd.getLife(player1.getId());

        harness.setHand(player1, List.of(new ConsumingVapors()));
        addMana();
        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player2, spider.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears).doesNotContain(spider);
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 4);
    }

    @Test
    void reboundCastsAgainAtNextUpkeep() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        ConsumingVapors card = new ConsumingVapors();
        harness.setHand(player1, List.of(card));
        addMana();

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.addToBattlefield(player2, new GiantSpider());

        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isNotEmpty();

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(26);
        harness.assertInGraveyard(player1, "Consuming Vapors");
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    void canTargetControllerAndSacrificeTheirCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new ConsumingVapors()));
        addMana();

        harness.castAndResolveSorcery(player1, 0, player1.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(creature);
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertLife(player1, 22);
        harness.assertLife(player2, 20);
    }

    @Test
    void noCreatureMeansNoLifeGainButSpellStillRebounds() {
        ConsumingVapors card = new ConsumingVapors();
        harness.setHand(player1, List.of(card));
        addMana();

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isNotEmpty();
    }

    @Test
    void lifeGainUsesModifiedToughnessBeforeSacrifice() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.setHand(player1, List.of(new ConsumingVapors()));
        addMana();

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(creature);
        harness.assertLife(player1, 25);
        harness.assertLife(player2, 20);
    }

    @Test
    void decliningReboundLeavesCardExiledWithoutAnotherDelayedCast() {
        ConsumingVapors card = new ConsumingVapors();
        harness.setHand(player1, List.of(card));
        addMana();
        harness.castAndResolveSorcery(player1, 0, player2.getId());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(gd.stack).isEmpty();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
        harness.assertLife(player1, 20);
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }
}
