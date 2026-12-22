package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.c.ChatterfangSquirrelGeneral;
import com.github.laxika.magicalvibes.cards.e.EsixFractalBloom;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.cards.s.Scrollshift;
import com.github.laxika.magicalvibes.cards.u.UnholyHeat;
import com.github.laxika.magicalvibes.cards.w.WordOfSeizing;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BarbedSpike.class, GrizzlyBears.class, BreakTies.class, ChatterfangSquirrelGeneral.class,
        EsixFractalBloom.class, ParallelLives.class, Scrollshift.class, UnholyHeat.class, WordOfSeizing.class})
class BarbedSpikeTest extends BaseCardTest {

    @Test
    @DisplayName("Entering creates a flying Thopter and attaches Barbed Spike to it")
    void createsAndEquipsAThopter() {
        castAndResolveBarbedSpike();

        Permanent spike = findPermanent(player1, "Barbed Spike");
        Permanent thopter = findPermanent(player1, "Thopter");

        assertThat(spike.getAttachedTo()).isEqualTo(thopter.getId());
        assertThat(thopter.getCard().getType()).isEqualTo(CardType.CREATURE);
        assertThat(gqs.getEffectivePower(gd, thopter)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, thopter)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, thopter, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Equip moves Barbed Spike off its Thopter")
    void equipMovesBarbedSpikeOffItsThopter() {
        castAndResolveBarbedSpike();
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.activateAbility(player1, 0, null, bears.getId());
        harness.passBothPriorities();

        Permanent spike = findPermanent(player1, "Barbed Spike");
        Permanent thopter = findPermanent(player1, "Thopter");

        assertThat(spike.getAttachedTo()).isEqualTo(bears.getId());
        assertThat(thopter.getCard().getType()).isEqualTo(CardType.CREATURE);
        assertThat(gqs.getEffectivePower(gd, thopter)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
    }

    @Test
    @DisplayName("Attaches to the Thopter without offering the Squirrel Chatterfang adds")
    void attachesToTheThopterNotTheSquirrelChatterfangAdds() {
        harness.addToBattlefield(player1, new ChatterfangSquirrelGeneral());
        castAndResolveBarbedSpike();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        Permanent spike = findPermanent(player1, "Barbed Spike");
        Permanent thopter = findPermanent(player1, "Thopter");
        Permanent squirrel = findPermanent(player1, "Squirrel");
        assertThat(countPermanents(player1, "Thopter")).isEqualTo(1);
        assertThat(countPermanents(player1, "Squirrel")).isEqualTo(1);
        assertThat(spike.getAttachedTo()).isEqualTo(thopter.getId());
        assertThat(gqs.getEffectivePower(gd, thopter)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, squirrel)).isEqualTo(1);
    }

    @Test
    @DisplayName("Attaches to the copy Esix creates instead of the Thopter, not to the Squirrel Chatterfang adds")
    void attachesToTheEsixCopyNotTheSquirrelChatterfangAdds() {
        harness.addToBattlefield(player1, new EsixFractalBloom());
        harness.addToBattlefield(player1, new ChatterfangSquirrelGeneral());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new BarbedSpike()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        Permanent copy = findPermanents(player1, "Grizzly Bears").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst().orElseThrow();
        Permanent squirrel = findPermanent(player1, "Squirrel");
        assertThat(countPermanents(player1, "Thopter")).isZero();
        assertThat(findPermanent(player1, "Barbed Spike").getAttachedTo()).isEqualTo(copy.getId());
        assertThat(gqs.getEffectivePower(gd, copy)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, squirrel)).isEqualTo(1);
    }

    @Test
    @DisplayName("With a token doubler, its controller chooses which Thopter gets Barbed Spike")
    void controllerChoosesBetweenDoubledThopters() {
        harness.addToBattlefield(player1, new ParallelLives());
        castAndResolveBarbedSpike();

        List<Permanent> thopters = findPermanents(player1, "Thopter");
        assertThat(thopters).hasSize(2);
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds())
                .containsExactlyInAnyOrder(thopters.get(0).getId(), thopters.get(1).getId());

        harness.handlePermanentChosen(player1, thopters.get(1).getId());
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Barbed Spike").getAttachedTo()).isEqualTo(thopters.get(1).getId());
    }

    @Test
    @DisplayName("Creates the Thopter even when Barbed Spike is destroyed before its trigger resolves")
    void createsThopterEvenWhenEquipmentIsDestroyedBeforeTriggerResolves() {
        harness.setHand(player1, List.of(new BarbedSpike()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        Permanent spike = findPermanent(player1, "Barbed Spike");
        harness.setHand(player2, List.of(new BreakTies()));
        harness.addMana(player2, ManaColor.WHITE, 3);
        harness.castModalInstant(player2, 0, 0, List.of(spike.getId()));
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Barbed Spike");
        harness.assertInGraveyard(player1, "Barbed Spike");
        assertThat(countPermanents(player1, "Thopter")).isEqualTo(1);
        Permanent thopter = findPermanent(player1, "Thopter");
        assertThat(gqs.getEffectivePower(gd, thopter)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, thopter)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, thopter, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Stays on the battlefield unattached when its Thopter dies")
    void staysOnBattlefieldWhenThopterDies() {
        castAndResolveBarbedSpike();
        harness.setHand(player2, List.of(new UnholyHeat()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, findPermanent(player1, "Thopter").getId());
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Thopter")).isZero();
        assertThat(findPermanent(player1, "Barbed Spike").getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("A Barbed Spike flickered in response stays on the Thopter its new trigger made")
    void originalTriggerDoesNotMoveFlickeredBarbedSpike() {
        castBarbedSpikeLeavingTriggerOnStack();
        Permanent original = findPermanent(player1, "Barbed Spike");
        harness.setHand(player1, List.of(new Scrollshift()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castInstant(player1, 0, original.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent returned = findPermanent(player1, "Barbed Spike");
        Permanent firstThopter = findPermanent(player1, "Thopter");
        assertThat(returned.getId()).isNotEqualTo(original.getId());
        assertThat(returned.getAttachedTo()).isEqualTo(firstThopter.getId());

        resolveAllTriggers();

        assertThat(countPermanents(player1, "Thopter")).isEqualTo(2);
        assertThat(returned.getAttachedTo()).isEqualTo(firstThopter.getId());
    }

    @Test
    @DisplayName("A Barbed Spike stolen in response is still attached to its original controller's Thopter")
    void stolenBarbedSpikeAttachesToOriginalControllersThopter() {
        castBarbedSpikeLeavingTriggerOnStack();
        stealBarbedSpikeInResponse();

        resolveAllTriggers();

        Permanent thopter = findPermanent(player1, "Thopter");
        assertThat(countPermanents(player2, "Thopter")).isZero();
        assertThat(findPermanent(player2, "Barbed Spike").getAttachedTo()).isEqualTo(thopter.getId());
        assertThat(gqs.getEffectivePower(gd, thopter)).isEqualTo(2);
    }

    @Test
    @DisplayName("The player who stole Barbed Spike chooses which doubled Thopter it equips")
    void stolenBarbedSpikesControllerChoosesBetweenDoubledThopters() {
        harness.addToBattlefield(player1, new ParallelLives());
        castBarbedSpikeLeavingTriggerOnStack();
        stealBarbedSpikeInResponse();

        resolveAllTriggers();

        assertThat(findPermanents(player1, "Thopter")).hasSize(2);
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
    }

    private void castBarbedSpikeLeavingTriggerOnStack() {
        harness.setHand(player1, List.of(new BarbedSpike()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
    }

    private void stealBarbedSpikeInResponse() {
        harness.setHand(player2, List.of(new WordOfSeizing()));
        harness.addMana(player2, ManaColor.RED, 5);
        harness.castInstant(player2, 0, findPermanent(player1, "Barbed Spike").getId());
        harness.passBothPriorities();
        assertThat(countPermanents(player2, "Barbed Spike")).isEqualTo(1);
    }

    private void castAndResolveBarbedSpike() {
        harness.setHand(player1, List.of(new BarbedSpike()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castArtifact(player1, 0);
        resolveAllTriggers();
    }
}
