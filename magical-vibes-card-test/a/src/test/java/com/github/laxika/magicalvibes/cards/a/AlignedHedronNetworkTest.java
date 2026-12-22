package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BriselaVoiceOfNightmares;
import com.github.laxika.magicalvibes.cards.b.BrunaTheFadingLight;
import com.github.laxika.magicalvibes.cards.c.ColossalDreadmaw;
import com.github.laxika.magicalvibes.cards.c.CrawWurm;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GiselaTheBrokenBlade;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.cards.s.Shatter;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AlignedHedronNetwork.class, ColossalDreadmaw.class, CrawWurm.class, GrizzlyBears.class, Shatter.class,
        GiantGrowth.class, GiselaTheBrokenBlade.class, BrunaTheFadingLight.class, BriselaVoiceOfNightmares.class,
        MarchOfTheMachines.class, GloriousAnthem.class})
class AlignedHedronNetworkTest extends BaseCardTest {

    @Test
    @DisplayName("ETB exiles every creature with power 5 or greater")
    void etbExilesCreaturesWithPowerFiveOrGreater() {
        harness.addToBattlefield(player1, new CrawWurm());
        harness.addToBattlefield(player2, new ColossalDreadmaw());
        harness.addToBattlefield(player2, new GrizzlyBears());

        castAndResolveNetwork();

        harness.assertNotOnBattlefield(player1, "Craw Wurm");
        harness.assertNotOnBattlefield(player2, "Colossal Dreadmaw");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Aligned Hedron Network");
    }

    @Test
    @DisplayName("Exiled creatures return under their owners' control when the network leaves")
    void exiledCreaturesReturnWhenNetworkLeaves() {
        Permanent wurm = harness.addToBattlefieldAndReturn(player1, new CrawWurm());
        wurm.tap();
        harness.addToBattlefield(player2, new ColossalDreadmaw());

        castAndResolveNetwork();

        UUID networkId = harness.getPermanentId(player1, "Aligned Hedron Network");
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shatter()));
        harness.addMana(player2, ManaColor.RED, 3);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, networkId);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Craw Wurm");
        harness.assertOnBattlefield(player2, "Colossal Dreadmaw");
        assertThat(findPermanent(player1, "Craw Wurm").isTapped()).isFalse();
    }

    @Test
    @DisplayName("Power is checked as the enters ability resolves")
    void powerIsCheckedOnResolution() {
        UUID bearsId = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()).getId();
        castNetworkWithTriggerOnStack();

        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0, bearsId);
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("No creature is exiled if the network leaves before its enters ability resolves")
    void nothingIsExiledIfNetworkLeavesFirst() {
        harness.addToBattlefield(player1, new CrawWurm());
        harness.addToBattlefield(player2, new ColossalDreadmaw());
        castNetworkWithTriggerOnStack();

        harness.setHand(player1, List.of(new Shatter()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Aligned Hedron Network"));
        harness.assertInGraveyard(player1, "Aligned Hedron Network");
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Craw Wurm");
        harness.assertOnBattlefield(player2, "Colossal Dreadmaw");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Both cards of an exiled melded creature return when the network leaves")
    void bothCardsOfMeldedCreatureReturn() {
        harness.addToBattlefield(player1, new GiselaTheBrokenBlade());
        harness.addToBattlefield(player1, new BrunaTheFadingLight());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Brisela, Voice of Nightmares");

        castAndResolveNetwork();
        harness.assertNotOnBattlefield(player1, "Brisela, Voice of Nightmares");
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(2);

        harness.setHand(player1, List.of(new Shatter()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Aligned Hedron Network"));

        harness.assertOnBattlefield(player1, "Gisela, the Broken Blade");
        harness.assertOnBattlefield(player1, "Bruna, the Fading Light");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A network that is a creature with power 5 exiles itself and every exiled card returns immediately")
    void networkExilingItselfReturnsEverything() {
        harness.addToBattlefield(player1, new MarchOfTheMachines());
        harness.addToBattlefield(player1, new GloriousAnthem());
        harness.addToBattlefield(player2, new ColossalDreadmaw());
        castNetworkWithTriggerOnStack();
        UUID originalNetworkId = harness.getPermanentId(player1, "Aligned Hedron Network");

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Aligned Hedron Network");
        harness.assertOnBattlefield(player2, "Colossal Dreadmaw");
        assertThat(harness.getPermanentId(player1, "Aligned Hedron Network")).isNotEqualTo(originalNetworkId);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    private void castAndResolveNetwork() {
        castNetworkWithTriggerOnStack();
        harness.passBothPriorities();
    }

    private void castNetworkWithTriggerOnStack() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new AlignedHedronNetwork()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
    }
}
