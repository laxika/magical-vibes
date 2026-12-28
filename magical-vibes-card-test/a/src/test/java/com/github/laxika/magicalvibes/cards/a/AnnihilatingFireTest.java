package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GolgariLonglegs;
import com.github.laxika.magicalvibes.cards.j.JaceArchitectOfThought;
import com.github.laxika.magicalvibes.cards.l.LotlethTroll;
import com.github.laxika.magicalvibes.cards.p.PalisadeGiant;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnnihilatingFire.class, GrizzlyBears.class, SerraAngel.class,
        GolgariLonglegs.class, AugerSpree.class, LotlethTroll.class, PalisadeGiant.class,
        JaceArchitectOfThought.class})
class AnnihilatingFireTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 3 damage to target player")
    void dealsThreeDamageToPlayer() {
        harness.setHand(player1, List.of(new AnnihilatingFire()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.setLife(player2, 20);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Creature killed by Annihilating Fire is exiled instead of going to graveyard")
    void killedCreatureIsExiled() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AnnihilatingFire()));
        harness.addMana(player1, ManaColor.RED, 3);

        UUID targetId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.castAndResolveInstant(player1, 0, targetId);

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(c -> c.getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("Creature that survives the damage is not exiled")
    void survivingCreatureIsNotExiled() {
        harness.addToBattlefield(player2, new SerraAngel());
        harness.setHand(player1, List.of(new AnnihilatingFire()));
        harness.addMana(player1, ManaColor.RED, 3);

        UUID targetId = harness.getPermanentId(player2, "Serra Angel");
        harness.castAndResolveInstant(player1, 0, targetId);

        harness.assertOnBattlefield(player2, "Serra Angel");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .noneMatch(c -> c.getName().equals("Serra Angel"));
    }

    @Test
    @DisplayName("A damaged creature that survives is exiled if it dies later in the turn for another reason")
    void survivingCreatureIsExiledIfItDiesLaterThisTurn() {
        harness.addToBattlefield(player2, new GolgariLonglegs());
        harness.setHand(player1, List.of(new AnnihilatingFire(), new AugerSpree()));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.addMana(player1, ManaColor.BLACK, 1);
        UUID targetId = harness.getPermanentId(player2, "Golgari Longlegs");

        harness.castAndResolveInstant(player1, 0, targetId);
        harness.assertOnBattlefield(player2, "Golgari Longlegs");
        harness.castAndResolveInstant(player1, 0, targetId);

        harness.assertNotOnBattlefield(player2, "Golgari Longlegs");
        harness.assertNotInGraveyard(player2, "Golgari Longlegs");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(c -> c.getName().equals("Golgari Longlegs"));
    }

    @Test
    @DisplayName("A damaged creature can still regenerate, and is exiled if it dies later that turn")
    void damagedCreatureCanRegenerate() {
        Permanent troll = harness.addToBattlefieldAndReturn(player2, new LotlethTroll());
        WaitingEffects.addRegenerationShields(gd, troll.getId(), 1);
        harness.setHand(player1, List.of(new AnnihilatingFire(), new AugerSpree()));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveInstant(player1, 0, troll.getId());

        harness.assertOnBattlefield(player2, "Lotleth Troll");
        assertThat(troll.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(troll.getId())).isZero();

        harness.castAndResolveInstant(player1, 0, troll.getId());

        harness.assertNotOnBattlefield(player2, "Lotleth Troll");
        harness.assertNotInGraveyard(player2, "Lotleth Troll");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(c -> c.getName().equals("Lotleth Troll"));
    }

    @Test
    @DisplayName("A creature that was dealt the damage by redirection is exiled if it dies this turn")
    void redirectedDamageMarksTheCreatureActuallyDamaged() {
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new PalisadeGiant());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new AnnihilatingFire(), new AugerSpree()));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertLife(player2, 20);
        assertThat(giant.getMarkedDamage()).isEqualTo(3);

        harness.castAndResolveInstant(player1, 0, giant.getId());

        harness.assertNotOnBattlefield(player2, "Palisade Giant");
        harness.assertNotInGraveyard(player2, "Palisade Giant");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(c -> c.getName().equals("Palisade Giant"));
    }

    @Test
    @DisplayName("A target creature whose damage was redirected elsewhere is not exiled when it dies")
    void targetNotDealtDamageGoesToGraveyard() {
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new PalisadeGiant());
        Permanent longlegs = harness.addToBattlefieldAndReturn(player2, new GolgariLonglegs());
        harness.setHand(player1, List.of(new AnnihilatingFire(), new AugerSpree()));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveInstant(player1, 0, longlegs.getId());

        assertThat(longlegs.getMarkedDamage()).isZero();
        assertThat(giant.getMarkedDamage()).isEqualTo(3);

        harness.castAndResolveInstant(player1, 0, longlegs.getId());

        harness.assertInGraveyard(player2, "Golgari Longlegs");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .noneMatch(c -> c.getName().equals("Golgari Longlegs"));
    }

    @Test
    @DisplayName("A noncreature planeswalker killed by the damage goes to the graveyard, not to exile")
    void killedPlaneswalkerIsNotExiled() {
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceArchitectOfThought());
        jace.setCounterCount(CounterType.LOYALTY, 3);
        harness.setHand(player1, List.of(new AnnihilatingFire()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveInstant(player1, 0, jace.getId());

        harness.assertNotOnBattlefield(player2, "Jace, Architect of Thought");
        harness.assertInGraveyard(player2, "Jace, Architect of Thought");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .noneMatch(c -> c.getName().equals("Jace, Architect of Thought"));
    }

    @Test
    @DisplayName("The exile replacement no longer applies on the next turn")
    void exileReplacementExpiresAfterTheTurn() {
        harness.addToBattlefield(player2, new GolgariLonglegs());
        harness.setHand(player1, List.of(new AnnihilatingFire(), new AugerSpree()));
        harness.addMana(player1, ManaColor.RED, 3);
        UUID targetId = harness.getPermanentId(player2, "Golgari Longlegs");

        harness.castAndResolveInstant(player1, 0, targetId);
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castAndResolveInstant(player1, 0, targetId);

        harness.assertNotOnBattlefield(player2, "Golgari Longlegs");
        harness.assertInGraveyard(player2, "Golgari Longlegs");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .noneMatch(c -> c.getName().equals("Golgari Longlegs"));
    }
}
