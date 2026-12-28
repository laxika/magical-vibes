package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.a.AshnodsAltar;
import com.github.laxika.magicalvibes.cards.b.BloodPet;
import com.github.laxika.magicalvibes.cards.c.CityOfTraitors;
import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.cards.s.Spellbook;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FadeAway.class, RagingGoblin.class, Spellbook.class, CityOfTraitors.class, BloodPet.class,
        AshnodsAltar.class})
class FadeAwayTest extends BaseCardTest {

    @Test
    @DisplayName("A creature paid for may be sacrificed for another creature's unpaid obligation")
    void canSacrificeCreaturePaidFor() {
        Permanent paidCreature = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        Permanent unpaidCreature = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        Permanent spellbook = harness.addToBattlefieldAndReturn(player2, new Spellbook());
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castFromHand(player1, new FadeAway(), "{2}{U}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player2, List.of(paidCreature.getId()));
        harness.handleMultiplePermanentsChosen(player2, List.of(paidCreature.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .contains(unpaidCreature, spellbook).doesNotContain(paidCreature);
        harness.assertInGraveyard(player2, "Raging Goblin");
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A player may decline payment even when sufficient mana is available")
    void canDeclinePaymentWithManaAvailable() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        Permanent spellbook = harness.addToBattlefieldAndReturn(player2, new Spellbook());
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castFromHand(player1, new FadeAway(), "{2}{U}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player2, List.of());
        harness.handleMultiplePermanentsChosen(player2, List.of(spellbook.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature).doesNotContain(spellbook);
        harness.assertInGraveyard(player2, "Spellbook");
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("Players without creatures do not pay or sacrifice anything")
    void noCreaturesMeansNoSacrifices() {
        Permanent ownArtifact = harness.addToBattlefieldAndReturn(player1, new Spellbook());
        Permanent opponentArtifact = harness.addToBattlefieldAndReturn(player2, new Spellbook());

        harness.castFromHand(player1, new FadeAway(), "{2}{U}");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(ownArtifact);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opponentArtifact);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "Fade Away");
    }

    @Test
    @DisplayName("Sacrificing creatures does not reduce the number of required sacrifices")
    void sacrificesEveryCreatureWhenNoManaOrOtherPermanents() {
        harness.addToBattlefield(player2, new RagingGoblin());
        harness.addToBattlefield(player2, new RagingGoblin());

        harness.castFromHand(player1, new FadeAway(), "{2}{U}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Raging Goblin");
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A player can pay for some creatures and sacrifice other permanents for the rest")
    void paysForSomeCreaturesAndSacrificesOtherPermanent() {
        Permanent keptCreature = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        harness.addToBattlefield(player2, new RagingGoblin());
        Permanent spellbook = harness.addToBattlefieldAndReturn(player2, new Spellbook());
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castFromHand(player1, new FadeAway(), "{2}{U}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMultiplePermanentsChosen(player2, List.of(keptCreature.getId()));

        harness.handleMultiplePermanentsChosen(player2, List.of(spellbook.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).filteredOn(
                permanent -> permanent.getCard().getName().equals("Raging Goblin")).hasSize(2);
        harness.assertInGraveyard(player2, "Spellbook");
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Pays once for each creature when enough mana is available")
    void paysForEachCreature() {
        Permanent firstCreature = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        harness.addToBattlefield(player2, new Spellbook());
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castFromHand(player1, new FadeAway(), "{2}{U}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).maxCount())
                .isEqualTo(2);
        harness.handleMultiplePermanentsChosen(player2,
                List.of(firstCreature.getId(), secondCreature.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).filteredOn(
                permanent -> permanent.getCard().getName().equals("Raging Goblin")).hasSize(2);
        harness.assertNotInGraveyard(player2, "Spellbook");
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Sacrifices are deferred until every player has made their choice")
    void sacrificesAreDeferredUntilAllPlayersChoose() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new RagingGoblin());
        Permanent ownArtifact = harness.addToBattlefieldAndReturn(player1, new Spellbook());
        harness.addToBattlefield(player2, new RagingGoblin());
        Permanent opponentArtifact = harness.addToBattlefieldAndReturn(player2, new Spellbook());

        harness.castFromHand(player1, new FadeAway(), "{2}{U}");
        harness.passBothPriorities();

        harness.handleMultiplePermanentsChosen(player1, List.of(ownArtifact.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(ownCreature, ownArtifact);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).playerId())
                .isEqualTo(player2.getId());

        harness.handleMultiplePermanentsChosen(player2, List.of(opponentArtifact.getId()));

        harness.assertOnBattlefield(player1, "Raging Goblin");
        harness.assertOnBattlefield(player2, "Raging Goblin");
        harness.assertInGraveyard(player1, "Spellbook");
        harness.assertInGraveyard(player2, "Spellbook");
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ownArtifact);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(opponentArtifact);
    }

    @Test
    @DisplayName("A player can activate a mana ability while choosing creatures to pay for")
    void canActivateManaAbilityWhileChoosingPayments() {
        Permanent firstCreature = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        Permanent cityOfTraitors = harness.addToBattlefieldAndReturn(player2, new CityOfTraitors());
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castFromHand(player1, new FadeAway(), "{2}{U}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).maxCount())
                .isEqualTo(2);
        gs.activateAbility(gd, player2, gd.playerBattlefields.get(player2.getId()).indexOf(cityOfTraitors), null, null, null, null, null, null, null, null);
        harness.handleMultiplePermanentsChosen(player2,
                List.of(firstCreature.getId(), secondCreature.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).filteredOn(
                permanent -> permanent.getCard().getName().equals("Raging Goblin")).hasSize(2);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("An answer the mana pool doesn't pay is rejected and the choice stays open")
    void answerThePoolCannotPayIsRejected() {
        Permanent goblin = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        harness.addToBattlefield(player2, new CityOfTraitors());

        harness.castFromHand(player1, new FadeAway(), "{2}{U}");
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player2, List.of(goblin.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.assertOnBattlefield(player2, "Raging Goblin");
    }

    @Test
    @DisplayName("A creature sacrificed for mana while choosing still counts toward the sacrifices")
    void creatureSacrificedForManaWhileChoosingStillCounts() {
        Permanent bloodPet = harness.addToBattlefieldAndReturn(player2, new BloodPet());
        Permanent goblin = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        Permanent spellbook = harness.addToBattlefieldAndReturn(player2, new Spellbook());

        harness.castFromHand(player1, new FadeAway(), "{2}{U}");
        harness.passBothPriorities();

        gs.activateAbility(gd, player2, gd.playerBattlefields.get(player2.getId()).indexOf(bloodPet), null, null, null, null, null, null, null, null);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        harness.assertInGraveyard(player2, "Blood Pet");

        harness.handleMultiplePermanentsChosen(player2, List.of(goblin.getId()));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).maxCount())
                .isEqualTo(1);
        harness.handleMultiplePermanentsChosen(player2, List.of(spellbook.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(goblin).doesNotContain(spellbook, bloodPet);
        harness.assertInGraveyard(player2, "Spellbook");
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A creature sacrificed to Ashnod's Altar while choosing still counts toward the sacrifices")
    void creatureSacrificedToAltarWhileChoosingStillCounts() {
        Permanent altar = harness.addToBattlefieldAndReturn(player2, new AshnodsAltar());
        Permanent fodder = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        Permanent keptCreature = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());

        harness.castFromHand(player1, new FadeAway(), "{2}{U}");
        harness.passBothPriorities();

        gs.activateAbility(gd, player2, gd.playerBattlefields.get(player2.getId()).indexOf(altar), null, null, null, null, null, null, null, null);
        harness.handlePermanentChosen(player2, fodder.getId());
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS)).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(fodder);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMultiplePermanentsChosen(player2, List.of(keptCreature.getId()));
        harness.handleMultiplePermanentsChosen(player2, List.of(altar.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(keptCreature);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(1);
    }
}
