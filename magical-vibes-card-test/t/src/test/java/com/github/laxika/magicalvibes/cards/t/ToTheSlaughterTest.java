package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.a.AlexiosDeimosOfKosmos;
import com.github.laxika.magicalvibes.cards.d.DevilthornFox;
import com.github.laxika.magicalvibes.cards.g.GideonBlackblade;
import com.github.laxika.magicalvibes.cards.j.JaceUnravelerOfSecrets;
import com.github.laxika.magicalvibes.cards.m.MagnifyingGlass;
import com.github.laxika.magicalvibes.cards.d.DualShot;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ToTheSlaughter.class, DevilthornFox.class, JaceUnravelerOfSecrets.class,
        Forest.class, DualShot.class, MagnifyingGlass.class})
class ToTheSlaughterTest extends BaseCardTest {

    @Test
    @DisplayName("Without delirium, the target player chooses a creature or planeswalker")
    void withoutDeliriumTargetPlayerChoosesOnePermanent() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new DevilthornFox());
        Permanent planeswalker = addReadyJace(player2);

        castToTheSlaughter(player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();
        harness.handleMultiplePermanentsChosen(player2, List.of(planeswalker.getId()));

        harness.assertOnBattlefield(player2, "Devilthorn Fox");
        harness.assertInGraveyard(player2, "Jace, Unraveler of Secrets");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
    }

    @Test
    @DisplayName("With delirium, sacrifices a creature and a planeswalker")
    void withDeliriumSacrificesBothTypes() {
        setDelirium();
        harness.addToBattlefieldAndReturn(player2, new DevilthornFox());
        addReadyJace(player2);

        castToTheSlaughter(player2.getId());

        harness.assertInGraveyard(player2, "Devilthorn Fox");
        harness.assertInGraveyard(player2, "Jace, Unraveler of Secrets");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("With delirium, only the creature is chosen when there is one planeswalker, and both types are sacrificed")
    void withDeliriumRequiresBothTypesWhenPossible() {
        setDelirium();
        Permanent firstCreature = harness.addToBattlefieldAndReturn(player2, new DevilthornFox());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(player2, new DevilthornFox());
        addReadyJace(player2);

        castToTheSlaughter(player2.getId());

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.validIds()).containsExactlyInAnyOrder(firstCreature.getId(), secondCreature.getId());

        harness.handlePermanentChosen(player2, firstCreature.getId());

        harness.assertInGraveyard(player2, "Devilthorn Fox");
        harness.assertInGraveyard(player2, "Jace, Unraveler of Secrets");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(secondCreature);
    }

    @Test
    @DisplayName("To the Slaughter can target only a player")
    void targetMustBePlayer() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new DevilthornFox());
        harness.setHand(player1, List.of(new ToTheSlaughter()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void deliriumSacrificesOnlyOneCreatureWhenNoPlaneswalkerExists() {
        setDelirium();
        Permanent first = harness.addToBattlefieldAndReturn(player2, new DevilthornFox());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new DevilthornFox());

        castToTheSlaughter(player2.getId());
        harness.handlePermanentChosen(player2, first.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(second);
        harness.assertInGraveyard(player2, "Devilthorn Fox");
    }

    @Test
    void deliriumSacrificesPlaneswalkerWhenNoCreatureExists() {
        setDelirium();
        addReadyJace(player2);

        castToTheSlaughter(player2.getId());

        harness.assertInGraveyard(player2, "Jace, Unraveler of Secrets");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void emptyBattlefieldDoesNotRequireSacrificeChoice() {
        setDelirium();
        harness.addToBattlefield(player2, new MagnifyingGlass());

        castToTheSlaughter(player2.getId());

        harness.assertOnBattlefield(player2, "Magnifying Glass");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void spellOnStackDoesNotSupplyFourthGraveyardType() {
        harness.setGraveyard(player1, List.of(new DevilthornFox(), new Forest(), new MagnifyingGlass()));
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new DevilthornFox());
        Permanent planeswalker = addReadyJace(player2);

        castToTheSlaughter(player2.getId());
        harness.handleMultiplePermanentsChosen(player2, List.of(planeswalker.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
        harness.assertInGraveyard(player2, "Jace, Unraveler of Secrets");
    }

    @Test
    void deliriumIsCheckedAtResolution() {
        harness.addToBattlefield(player2, new DevilthornFox());
        addReadyJace(player2);
        harness.setHand(player1, List.of(new ToTheSlaughter()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castInstant(player1, 0, player2.getId());
        setDelirium();

        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Devilthorn Fox");
        harness.assertInGraveyard(player2, "Jace, Unraveler of Secrets");
    }

    @Test
    @CardUsed({AlexiosDeimosOfKosmos.class})
    void deliriumCannotSacrificeCreatureThatCannotBeSacrificed() {
        setDelirium();
        harness.addToBattlefield(player2, new AlexiosDeimosOfKosmos());
        addReadyJace(player2);

        castToTheSlaughter(player2.getId());

        harness.assertOnBattlefield(player2, "Alexios, Deimos of Kosmos");
        harness.assertInGraveyard(player2, "Jace, Unraveler of Secrets");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void withoutDeliriumPlayerCanChooseCreatureInsteadOfPlaneswalker() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new DevilthornFox());
        Permanent planeswalker = addReadyJace(player2);

        castToTheSlaughter(player2.getId());
        harness.handleMultiplePermanentsChosen(player2, List.of(creature.getId()));

        harness.assertInGraveyard(player2, "Devilthorn Fox");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(planeswalker);
    }

    @Test
    void targetPlayersGraveyardDoesNotEnableCastersDelirium() {
        harness.setGraveyard(player2, List.of(
                new DevilthornFox(), new Forest(), new DualShot(), new MagnifyingGlass()));
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new DevilthornFox());
        Permanent planeswalker = addReadyJace(player2);

        castToTheSlaughter(player2.getId());
        harness.handleMultiplePermanentsChosen(player2, List.of(planeswalker.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
        harness.assertInGraveyard(player2, "Jace, Unraveler of Secrets");
    }

    @Test
    void casterCanTargetThemselves() {
        setDelirium();
        harness.addToBattlefield(player1, new DevilthornFox());
        addReadyJace(player1);

        castToTheSlaughter(player1.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Jace, Unraveler of Secrets");
    }

    private void castToTheSlaughter(java.util.UUID targetId) {
        harness.setHand(player1, List.of(new ToTheSlaughter()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castInstant(player1, 0, targetId);
        harness.passBothPriorities();
    }

    private void setDelirium() {
        harness.setGraveyard(player1, List.of(
                new DevilthornFox(), new Forest(), new DualShot(), new MagnifyingGlass()));
    }

    private Permanent addReadyJace(Player player) {
        Permanent jace = harness.addToBattlefieldAndReturn(player, new JaceUnravelerOfSecrets());
        jace.setCounterCount(CounterType.LOYALTY, 5);
        return jace;
    }

    @Test
    @DisplayName("With delirium, the creature and the planeswalker are chosen before either is sacrificed")
    void bothAreChosenBeforeEitherIsSacrificed() {
        setDelirium();
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new DevilthornFox());
        Permanent keptCreature = harness.addToBattlefieldAndReturn(player2, new DevilthornFox());
        Permanent planeswalker = addReadyJace(player2);
        Permanent keptPlaneswalker = harness.addToBattlefieldAndReturn(player2, new GideonBlackblade());
        keptPlaneswalker.setCounterCount(CounterType.LOYALTY, 4);

        castToTheSlaughter(player2.getId());
        harness.handlePermanentChosen(player2, creature.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(4);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactlyInAnyOrder(planeswalker.getId(), keptPlaneswalker.getId());
        harness.handlePermanentChosen(player2, planeswalker.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(keptCreature, keptPlaneswalker);
    }

    @Test
    @DisplayName("With delirium, a planeswalker that is a creature is sacrificed with another creature (2016-04-08 ruling)")
    void planeswalkerCreatureIsOnlyOneOfTheTwo() {
        setDelirium();
        // Gideon Blackblade is a creature too on its controller's turn.
        Permanent gideon = harness.addToBattlefieldAndReturn(player1, new GideonBlackblade());
        gideon.setCounterCount(CounterType.LOYALTY, 4);
        harness.addToBattlefield(player1, new DevilthornFox());

        castToTheSlaughter(player1.getId());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }
}
