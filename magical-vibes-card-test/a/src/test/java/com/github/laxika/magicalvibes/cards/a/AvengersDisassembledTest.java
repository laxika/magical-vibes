package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DarksteelCitadel;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.NaturesRevolt;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvengersDisassembled.class, AirElemental.class, DarksteelCitadel.class, Forest.class, GrizzlyBears.class,
        NaturesRevolt.class, Plains.class})
class AvengersDisassembledTest extends BaseCardTest {

    @Test
    @DisplayName("The creature mode deals exactly 3 damage to a creature and leaves noncreature lands alone")
    void creatureModeDealsExactlyThreeDamage() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.addToBattlefield(player2, new Forest());
        cast(new int[]{0}, List.of());

        harness.assertOnBattlefield(player2, "Air Elemental");
        assertThat(elemental.getMarkedDamage()).isEqualTo(3);
        harness.assertOnBattlefield(player2, "Forest");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("An indestructible land survives, but its controller may still search")
    void indestructibleLandStillAllowsSearch() {
        Permanent citadel = harness.addToBattlefieldAndReturn(player2, new DarksteelCitadel());
        harness.setLibrary(player2, List.of(new Plains()));
        cast(new int[]{1}, List.of(citadel.getId()));

        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);

        harness.assertOnBattlefield(player2, "Darksteel Citadel");
        assertThat(findPermanent(player2, "Plains").isTapped()).isTrue();
    }

    @Test
    @DisplayName("The caster may destroy their own land and search their own library")
    void casterCanTargetOwnLand() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setLibrary(player1, List.of(new Plains()));
        cast(new int[]{1}, List.of(forest.getId()));

        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Forest");
        assertThat(findPermanent(player1, "Plains").isTapped()).isTrue();
    }

    @Test
    @DisplayName("The search can find only a basic land card")
    void searchWithoutBasicLandFindsNothing() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setLibrary(player2, List.of(new DarksteelCitadel()));
        cast(new int[]{1}, List.of(forest.getId()));

        harness.handleMayAbilityChosen(player2, true);

        harness.assertInGraveyard(player2, "Forest");
        harness.assertNotOnBattlefield(player2, "Darksteel Citadel");
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("With both modes, a land creature dealt lethal damage is still destroyed and replaced by an undamaged land")
    void bothModesOnLandCreatureStillAllowSearch() {
        harness.addToBattlefield(player1, new NaturesRevolt());
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setLibrary(player2, List.of(new Plains()));
        cast(new int[]{0, 1}, List.of(forest.getId()));

        // The damaged creature isn't destroyed until the spell has finished resolving.
        harness.assertInGraveyard(player2, "Forest");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);

        harness.assertInGraveyard(player2, "Grizzly Bears");
        Permanent plains = findPermanent(player2, "Plains");
        assertThat(plains.isTapped()).isTrue();
        assertThat(plains.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("The creature mode deals 3 damage to each creature and none to players")
    void creatureModeDealsThreeDamageToEachCreature() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        cast(new int[]{0}, List.of());

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The land mode destroys the land and its controller may put a basic land onto the battlefield tapped")
    void landModeDestroysLandAndOffersTappedBasicLandSearch() {
        harness.addToBattlefield(player2, new Forest());
        UUID targetId = harness.getPermanentId(player2, "Forest");
        harness.setLibrary(player2, List.of(new Plains()));
        cast(new int[]{1}, List.of(targetId));

        harness.assertInGraveyard(player2, "Forest");
        harness.handleMayAbilityChosen(player2, true);
        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().playerId()).isEqualTo(player2.getId());
        assertThat(search.params().destination()).isEqualTo(LibrarySearchDestination.BATTLEFIELD_TAPPED);
        assertThat(search.params().cards()).hasSize(1);

        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getCard().getName().equals("Plains") && permanent.isTapped());
    }

    @Test
    @DisplayName("Both modes can be chosen and both resolve")
    void bothModesResolveAndLandModeStillTargetsOnlyLands() {
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new GrizzlyBears());
        UUID landId = harness.getPermanentId(player2, "Forest");
        harness.setLibrary(player2, List.of());
        cast(new int[]{0, 1}, List.of(landId));
        harness.handleMayAbilityChosen(player2, false);

        harness.assertNotOnBattlefield(player2, "Forest");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The land mode can't target a nonland permanent")
    void landModeRejectsNonlandTarget() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        UUID creatureId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.setHand(player1, List.of(new AvengersDisassembled()));
        addMana();

        assertThatThrownBy(() -> harness.castModalSorceryWithModes(
                player1, 0, 1, 2, new int[]{1}, List.of(creatureId), null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The land's controller may decline to search, and then doesn't shuffle")
    void landControllerCanDeclineSearchingWithoutShuffling() {
        harness.addToBattlefield(player2, new Forest());
        UUID landId = harness.getPermanentId(player2, "Forest");
        Plains plains = new Plains();
        Forest forest = new Forest();
        harness.setLibrary(player2, List.of(plains, forest));

        cast(new int[]{1}, List.of(landId));

        harness.assertInGraveyard(player2, "Forest");
        PendingInteraction.MayAbilityChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(plains, forest);
        harness.assertNotOnBattlefield(player2, "Plains");
        harness.assertNotOnBattlefield(player2, "Forest");
    }

    @Test
    @DisplayName("With both modes chosen, the spell does nothing when its only target is illegal")
    void illegalLandTargetPreventsBothModesFromResolving() {
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new GrizzlyBears());
        UUID landId = harness.getPermanentId(player2, "Forest");
        harness.setLibrary(player2, List.of(new Plains()));
        harness.setHand(player1, List.of(new AvengersDisassembled()));
        addMana();
        harness.castModalSorceryWithModes(player1, 0, 1, 2,
                new int[]{0, 1}, List.of(landId), null);

        gd.playerBattlefields.get(player2.getId()).removeIf(permanent -> permanent.getId().equals(landId));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Plains");
        harness.assertInGraveyard(player1, "Avengers Disassembled");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private void cast(int[] modes, List<UUID> targetIds) {
        harness.setHand(player1, List.of(new AvengersDisassembled()));
        addMana();
        harness.castModalSorceryWithModes(player1, 0, 1, 2, modes, targetIds, null);
        harness.passBothPriorities();
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }
}
