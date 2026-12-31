package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.cards.s.SavagebornHydra;
import com.github.laxika.magicalvibes.cards.t.TurnBurn;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({VarolzTheScarStriped.class, GrizzlyBears.class, HillGiant.class,
        LightningBolt.class, TurnBurn.class, SavagebornHydra.class, MindStone.class})
class VarolzTheScarStripedTest extends BaseCardTest {

    private Permanent addVarolz() {
        return addCreatureReady(player1, new VarolzTheScarStriped());
    }

    @Test
    @DisplayName("Grants scavenge for the card's own mana cost to a creature card in your graveyard")
    void grantsScavengeEqualToManaCost() {
        addVarolz();
        Permanent target = addCreatureReady(player1, new HillGiant());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        // Grizzly Bears costs {1}{G}, so scavenge costs {1}{G}
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateGraveyardAbility(player1, 0, target.getId());
        harness.passBothPriorities();

        // Grizzly Bears' power is 2
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Granted scavenge cannot be activated without enough mana for the card's mana cost")
    void grantedScavengeNeedsTheFullManaCost() {
        addVarolz();
        Permanent target = addCreatureReady(player1, new HillGiant());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Grants scavenge to a graveyard card that is a creature only by a perpetual change")
    void grantsScavengeToACardThatPerpetuallyBecameACreature() {
        addVarolz();
        MindStone artifact = new MindStone();
        harness.setGraveyard(player1, List.of(artifact));
        gd.changePerpetually(artifact.getId(), changes -> changes.withCardTypes(Set.of(CardType.CREATURE)));

        assertThat(gqs.computeGrantedGraveyardAbilitiesForOwnedCard(gd, player1.getId(), artifact)).isNotEmpty();
    }

    @Test
    @DisplayName("Does not grant scavenge to a noncreature card in your graveyard")
    void doesNotGrantScavengeToNoncreatureCard() {
        addVarolz();
        Permanent target = addCreatureReady(player1, new HillGiant());
        harness.setGraveyard(player1, List.of(new LightningBolt()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Without Varolz on the battlefield, a creature card in the graveyard has no scavenge")
    void noScavengeWithoutVarolz() {
        Permanent target = addCreatureReady(player1, new HillGiant());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Sacrificing another creature grants Varolz a regeneration shield")
    void sacrificeGrantsRegenerationShield() {
        Permanent varolz = addVarolz();
        addCreatureReady(player1, new GrizzlyBears());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.regenerationShieldCount(varolz.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Varolz itself cannot be sacrificed to its own ability")
    void cannotSacrificeItself() {
        Permanent varolz = addVarolz();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Varolz, the Scar-Striped");
        assertThat(gd.regenerationShieldCount(varolz.getId())).isEqualTo(0);
    }

    @Test
    @DisplayName("The regeneration shield saves Varolz from lethal combat damage")
    void regenerationSavesFromLethalDamage() {
        Permanent varolz = addVarolz();
        WaitingEffects.addRegenerationShields(gd, varolz.getId(), 1);
        varolz.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new HillGiant());
        attacker.setAttacking(true);
        blockAttackerAt(varolz, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Varolz, the Scar-Striped");
        assertThat(varolz.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(varolz.getId())).isEqualTo(0);
    }

    @Test
    void losingAbilitiesStopsGrantingScavenge() {
        Permanent varolz = addVarolz();
        Permanent target = addCreatureReady(player1, new HillGiant());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.setHand(player1, List.of(new TurnBurn()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castInstant(player1, 0, 0, varolz.getId());
        harness.passBothPriorities();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    void scavengeCanTargetAnOpponentsCreatureAndExilesAsACost() {
        addVarolz();
        Permanent target = addCreatureReady(player2, new HillGiant());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateGraveyardAbility(player1, 0, target.getId());

        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.passBothPriorities();
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    void scavengeCannotBeActivatedDuringCombat() {
        addVarolz();
        Permanent target = addCreatureReady(player1, new HillGiant());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    void doesNotGrantScavengeToOpponentsGraveyard() {
        addVarolz();
        Permanent target = addCreatureReady(player2, new HillGiant());
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player2, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player2, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void activatedScavengeResolvesAfterVarolzLeavesBattlefield() {
        Permanent varolz = addVarolz();
        Permanent target = addCreatureReady(player1, new HillGiant());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.activateGraveyardAbility(player1, 0, target.getId());
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, varolz.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Varolz, the Scar-Striped");
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    void scavengeTreatsXInManaCostAsZero() {
        addVarolz();
        Permanent target = addCreatureReady(player1, new HillGiant());
        harness.setGraveyard(player1, List.of(new SavagebornHydra()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateGraveyardAbility(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.assertNotInGraveyard(player1, "Savageborn Hydra");
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void cannotChooseNonzeroXForGrantedScavenge() {
        addVarolz();
        Permanent target = addCreatureReady(player1, new HillGiant());
        harness.setGraveyard(player1, List.of(new SavagebornHydra()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> gs.activateGraveyardAbility(gd, player1, 0, 0, 3, target.getId(), null))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Savageborn Hydra");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(5);
    }
}
