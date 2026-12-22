package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BlurredMongoose;
import com.github.laxika.magicalvibes.cards.b.Bonesplitter;
import com.github.laxika.magicalvibes.cards.e.ElectrostaticBolt;
import com.github.laxika.magicalvibes.cards.s.SeatOfTheSynod;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AssertAuthority.class, AuriokTransfixer.class, BlurredMongoose.class, Bonesplitter.class,
        ElectrostaticBolt.class, SeatOfTheSynod.class})
class AssertAuthorityTest extends BaseCardTest {

    @Test
    @DisplayName("Counters a creature spell and exiles it instead of putting it into the graveyard")
    void countersCreatureSpellAndExilesIt() {
        AuriokTransfixer transfixer = new AuriokTransfixer();
        harness.setHand(player1, List.of(transfixer));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.setHand(player2, List.of(new AssertAuthority()));
        harness.addMana(player2, ManaColor.BLUE, 7);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, transfixer.getId());

        GameData gd = harness.getGameData();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Auriok Transfixer"));
        harness.assertNotInGraveyard(player1, "Auriok Transfixer");
        harness.assertNotOnBattlefield(player1, "Auriok Transfixer");
    }

    @Test
    @DisplayName("Counters an instant spell and exiles it instead of putting it into the graveyard")
    void countersNonCreatureSpellAndExilesIt() {
        AuriokTransfixer transfixer = new AuriokTransfixer();
        harness.addToBattlefield(player1, transfixer);

        ElectrostaticBolt bolt = new ElectrostaticBolt();
        harness.setHand(player1, List.of(bolt));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.setHand(player2, List.of(new AssertAuthority()));
        harness.addMana(player2, ManaColor.BLUE, 7);

        harness.castInstant(player1, 0, harness.getPermanentId(player1, "Auriok Transfixer"));
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, bolt.getId());

        GameData gd = harness.getGameData();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Electrostatic Bolt"));
        harness.assertNotInGraveyard(player1, "Electrostatic Bolt");
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("Electrostatic Bolt"));
    }

    @Test
    @DisplayName("Costs {1} less for each artifact you control")
    void affinityForArtifactsReducesGenericCost() {
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(player2, new Bonesplitter());
        }

        AuriokTransfixer transfixer = new AuriokTransfixer();
        harness.setHand(player1, List.of(transfixer));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castCreature(player1, 0);
        harness.setHand(player2, List.of(new AssertAuthority()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, transfixer.getId());

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Artifacts an opponent controls don't reduce the cost")
    void affinityCountsOnlyArtifactsControlledBySpellCaster() {
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(player1, new Bonesplitter());
        }

        AuriokTransfixer transfixer = new AuriokTransfixer();
        harness.setHand(player1, List.of(transfixer));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        harness.setHand(player2, List.of(new AssertAuthority()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, transfixer.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Nonartifact permanents you control don't reduce the cost")
    void affinityDoesNotCountNonArtifacts() {
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player2, new Bonesplitter());
        }
        harness.addToBattlefield(player2, new AuriokTransfixer());

        AuriokTransfixer transfixer = new AuriokTransfixer();
        harness.setHand(player1, List.of(transfixer));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        harness.setHand(player2, List.of(new AssertAuthority()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, transfixer.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("With more than five artifacts it can still be cast for {U}{U}")
    void excessArtifactsStillAllowCastingForTwoBlueMana() {
        for (int i = 0; i < 7; i++) {
            harness.addToBattlefield(player2, new Bonesplitter());
        }

        AuriokTransfixer transfixer = new AuriokTransfixer();
        harness.setHand(player1, List.of(transfixer));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        harness.setHand(player2, List.of(new AssertAuthority()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player2, 0, transfixer.getId());

        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(transfixer);
        harness.assertInGraveyard(player2, "Assert Authority");
        harness.assertNotInGraveyard(player1, "Auriok Transfixer");
    }

    @Test
    @DisplayName("Extra artifacts don't reduce the blue mana in the cost")
    void excessArtifactsCannotReduceBlueManaRequirement() {
        for (int i = 0; i < 7; i++) {
            harness.addToBattlefield(player2, new Bonesplitter());
        }

        AuriokTransfixer transfixer = new AuriokTransfixer();
        harness.setHand(player1, List.of(transfixer));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        harness.setHand(player2, List.of(new AssertAuthority()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, transfixer.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        assertThat(gd.stack).hasSize(1);
        harness.assertInHand(player2, "Assert Authority");
    }

    @Test
    @DisplayName("Artifact lands tapped to pay for it still reduce the cost")
    void tappedArtifactLandsCountForAffinity() {
        harness.addToBattlefield(player2, new SeatOfTheSynod());
        harness.addToBattlefield(player2, new SeatOfTheSynod());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player2, new Bonesplitter());
        }

        AuriokTransfixer transfixer = new AuriokTransfixer();
        harness.setHand(player1, List.of(transfixer));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.setHand(player2, List.of(new AssertAuthority()));
        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        harness.tapPermanent(player2, 0);
        harness.tapPermanent(player2, 1);
        harness.castAndResolveInstant(player2, 0, transfixer.getId());

        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(transfixer);
    }

    @Test
    @DisplayName("A spell that can't be countered is neither countered nor exiled")
    void uncounterableSpellIsNotExiled() {
        BlurredMongoose mongoose = new BlurredMongoose();
        harness.setHand(player1, List.of(mongoose));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.setHand(player2, List.of(new AssertAuthority()));
        harness.addMana(player2, ManaColor.BLUE, 7);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, mongoose.getId());

        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        harness.assertInGraveyard(player2, "Assert Authority");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Blurred Mongoose");
    }

    @Test
    @DisplayName("Countering an Assert Authority exiles it and its target still resolves")
    void countersAnotherAssertAuthority() {
        AuriokTransfixer transfixer = new AuriokTransfixer();
        AssertAuthority countered = new AssertAuthority();
        harness.setHand(player1, List.of(transfixer));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.setHand(player2, List.of(countered));
        harness.addMana(player2, ManaColor.BLUE, 7);

        harness.castCreature(player1, 0);
        harness.setHand(player1, List.of(new AssertAuthority()));
        harness.addMana(player1, ManaColor.BLUE, 7);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, transfixer.getId());
        harness.passPriority(player2);
        harness.castAndResolveInstant(player1, 0, countered.getId());

        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(countered);
        harness.assertNotInGraveyard(player2, "Assert Authority");
        harness.assertInGraveyard(player1, "Assert Authority");

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Auriok Transfixer");
    }

    @Test
    @DisplayName("Doesn't resolve and goes to its owner's graveyard if its target has left the stack")
    void doesNotResolveWhenTargetHasLeftTheStack() {
        AuriokTransfixer transfixer = new AuriokTransfixer();
        harness.setHand(player1, List.of(transfixer));
        harness.addMana(player1, ManaColor.WHITE, 1);
        AssertAuthority first = new AssertAuthority();
        AssertAuthority second = new AssertAuthority();
        harness.setHand(player2, List.of(first, second));
        harness.addMana(player2, ManaColor.BLUE, 14);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, transfixer.getId());
        harness.castAndResolveInstant(player2, 0, transfixer.getId());

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(transfixer);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(transfixer);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(first, second);
    }
}
