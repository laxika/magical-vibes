package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DralnuLichLord;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AlibouAncientWitness.class, Ornithopter.class, AccordersShield.class, GrizzlyBears.class, Forest.class, Unsummon.class})
class AlibouAncientWitnessTestMarRegression extends BaseCardTest {

    @Test
    @DisplayName("Gives other artifact creatures you control haste")
    void givesOtherArtifactCreaturesHaste() {
        Permanent alibou = addCreatureReady(player1, new AlibouAncientWitness());
        Permanent artifactCreature = addCreatureReady(player1, new Ornithopter());
        Permanent nonArtifactCreature = addCreatureReady(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, alibou, Keyword.HASTE)).isFalse();
        assertThat(gqs.hasKeyword(gd, artifactCreature, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, nonArtifactCreature, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Deals damage and scries based on tapped artifacts after an artifact creature attacks")
    void attacksTriggerDamageAndScry() {
        addCreatureReady(player1, new AlibouAncientWitness());
        addCreatureReady(player1, new Ornithopter());
        Permanent tappedArtifact = harness.addToBattlefieldAndReturn(player1, new AccordersShield());
        tappedArtifact.tap();
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        declareAttackers(List.of(1));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.Scry.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class).cards()).hasSize(2);

        gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(0, 1), List.of()));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Does not trigger when only a nonartifact creature attacks")
    void doesNotTriggerForNonartifactAttacker() {
        addCreatureReady(player1, new AlibouAncientWitness());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(1));

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("Alibou, Ancient Witness"));
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Does not give haste to an opponent's artifact creatures")
    void doesNotGrantHasteToOpponentsArtifactCreatures() {
        harness.addToBattlefield(player1, new AlibouAncientWitness());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new Ornithopter());

        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Can target its own controller with the damage and still scries")
    void canDamageItsControllerAndScry() {
        addCreatureReady(player1, new AlibouAncientWitness());
        addCreatureReady(player1, new Ornithopter());
        harness.setLife(player1, 20);
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));

        declareAttackers(List.of(1));
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 19);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class).cards()).hasSize(1);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0), List.of()));
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Still resolves after the only attacking artifact creature leaves the battlefield")
    void triggerStillResolvesAfterOnlyArtifactAttackerLeaves() {
        addCreatureReady(player1, new AlibouAncientWitness());
        Permanent attacker = addCreatureReady(player1, new Ornithopter());
        harness.addToBattlefieldAndReturn(player1, new AccordersShield()).tap();
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        declareAttackers(List.of(1));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.castInstant(player1, 0, attacker.getId());
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Ornithopter");
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class).cards()).hasSize(1);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0), List.of()));
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Counts tapped artifacts you control as the trigger resolves, ignoring an opponent's")
    void countsArtifactsTappedAfterTriggeringAndOnlyThoseControlledByYou() {
        addCreatureReady(player1, new AlibouAncientWitness());
        addCreatureReady(player1, new Ornithopter());
        Permanent shield = harness.addToBattlefieldAndReturn(player1, new AccordersShield());
        harness.addToBattlefieldAndReturn(player2, new AccordersShield()).tap();
        harness.setLife(player2, 20);
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));

        declareAttackers(List.of(1));
        harness.handlePermanentChosen(player1, player2.getId());
        shield.tap();
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class).cards()).hasSize(2);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0, 1), List.of()));
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Deals no damage and does not scry when you control no tapped artifacts on resolution")
    void noTappedArtifactsMeansNoDamageOrScry() {
        addCreatureReady(player1, new AlibouAncientWitness());
        Permanent attacker = addCreatureReady(player1, new Ornithopter());
        harness.setLife(player2, 20);
        harness.setLibrary(player1, List.of(new Forest()));

        declareAttackers(List.of(1));
        harness.handlePermanentChosen(player1, player2.getId());
        attacker.untap();
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Does not scry when the damage target is illegal on resolution")
    void illegalTargetPreventsScry() {
        addCreatureReady(player1, new AlibouAncientWitness());
        addCreatureReady(player1, new Ornithopter());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        declareAttackers(List.of(1));
        harness.handlePermanentChosen(player1, target.getId());
        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Triggers for Alibou's own attack and counts Alibou as a tapped artifact")
    void ownAttackTriggersAndCountsItself() {
        addCreatureReady(player1, new AlibouAncientWitness());
        harness.setLife(player2, 20);
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));

        declareAttackers(List.of(0));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        PendingInteraction.Scry scry = gd.interaction.activeInteraction(PendingInteraction.Scry.class);
        assertThat(scry).isNotNull();
        assertThat(scry.cards()).hasSize(1);
    }

    @Test
    @DisplayName("Does not trigger when an opponent's artifact creature attacks")
    void doesNotTriggerForOpponentsArtifactAttacker() {
        addCreatureReady(player1, new AlibouAncientWitness());
        addCreatureReady(player2, new Ornithopter());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        declareAttackers(player2, List.of(0));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Still deals damage and scries when Alibou leaves the battlefield before the trigger resolves")
    void triggerResolvesAfterAlibouLeaves() {
        Permanent alibou = addCreatureReady(player1, new AlibouAncientWitness());
        addCreatureReady(player1, new Ornithopter());
        harness.setLife(player2, 20);
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        declareAttackers(List.of(1));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.castInstant(player1, 0, alibou.getId());
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Alibou, Ancient Witness");
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        PendingInteraction.Scry scry = gd.interaction.activeInteraction(PendingInteraction.Scry.class);
        assertThat(scry).isNotNull();
        assertThat(scry.cards()).hasSize(1);
    }

    @Test
    @CardUsed(DralnuLichLord.class)
    @DisplayName("Scries the same X as the damage when the damage is replaced by sacrificing the tapped artifacts")
    void scriesSameXWhenDamageIsReplacedBySacrificingTappedArtifacts() {
        addCreatureReady(player1, new AlibouAncientWitness());
        Permanent attacker = addCreatureReady(player1, new Ornithopter());
        Permanent shield = harness.addToBattlefieldAndReturn(player1, new AccordersShield());
        shield.tap();
        Permanent dralnu = addCreatureReady(player1, new DralnuLichLord());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));

        declareAttackers(List.of(1));
        harness.handlePermanentChosen(player1, dralnu.getId());
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(attacker.getId(), shield.getId()));

        harness.assertInGraveyard(player1, "Ornithopter");
        harness.assertInGraveyard(player1, "Accorder's Shield");
        PendingInteraction.Scry scry = gd.interaction.activeInteraction(PendingInteraction.Scry.class);
        assertThat(scry).isNotNull();
        assertThat(scry.cards()).hasSize(2);
    }
}
