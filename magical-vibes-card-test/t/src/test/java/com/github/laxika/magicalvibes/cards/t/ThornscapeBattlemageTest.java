package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.e.ErtaisTrickery;
import com.github.laxika.magicalvibes.cards.m.MaggotCarrier;
import com.github.laxika.magicalvibes.cards.m.ManaCylix;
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

@CardUsed({ThornscapeBattlemage.class, ManaCylix.class, MaggotCarrier.class})
class ThornscapeBattlemageTest extends BaseCardTest {

    @Test
    @DisplayName("Without either kicker, neither ability resolves")
    void noKicker() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new ManaCylix());
        harness.setHand(player1, List.of(new ThornscapeBattlemage()));
        addMana(ManaColor.GREEN);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Thornscape Battlemage");
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(artifact);
    }

    @Test
    @DisplayName("Red kicker deals 2 damage to any target")
    void redKickerDealsDamageToPlayer() {
        harness.setHand(player1, List.of(new ThornscapeBattlemage()));
        addMana(ManaColor.RED, ManaColor.GREEN);

        harness.castKickedCreature(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Red kicker deals 2 damage to a target creature")
    void redKickerDealsDamageToCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new MaggotCarrier());
        harness.setHand(player1, List.of(new ThornscapeBattlemage()));
        addMana(ManaColor.RED, ManaColor.GREEN);

        harness.castKickedCreature(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Maggot Carrier");
        harness.assertInGraveyard(player2, "Maggot Carrier");
    }

    @Test
    @DisplayName("White kicker destroys a target artifact")
    void whiteKickerDestroysArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new ManaCylix());
        harness.setHand(player1, List.of(new ThornscapeBattlemage()));
        addMana(ManaColor.WHITE);

        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{W}"));
        harness.passBothPriorities();

        harness.handlePermanentChosen(player1, artifact.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Mana Cylix");
        harness.assertInGraveyard(player2, "Mana Cylix");
    }

    @Test
    @DisplayName("Both kicker abilities resolve independently")
    void bothKickers() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new ManaCylix());
        harness.setHand(player1, List.of(new ThornscapeBattlemage()));
        addMana(ManaColor.RED, ManaColor.WHITE, ManaColor.GREEN);

        castWithAdditionalCosts(List.of("{W}"), player2.getId(), true);
        harness.passBothPriorities();

        harness.handlePermanentChosen(player1, artifact.getId());
        // The two kicker abilities are separate triggers, so each needs its own resolution.
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        harness.assertNotOnBattlefield(player2, "Mana Cylix");
        harness.assertInGraveyard(player2, "Mana Cylix");
    }

    @Test
    @DisplayName("White kicker only permits an artifact target")
    void whiteKickerOnlyTargetsArtifacts() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new ManaCylix());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new MaggotCarrier());
        harness.setHand(player1, List.of(new ThornscapeBattlemage()));
        addMana(ManaColor.WHITE);

        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{W}"));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(artifact.getId())
                .doesNotContain(creature.getId(), player1.getId());
    }

    @Test
    @DisplayName("Both kickers create two separate triggered abilities")
    void bothKickersCreateSeparateTriggeredAbilities() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new ManaCylix());
        harness.setHand(player1, List.of(new ThornscapeBattlemage()));
        addMana(ManaColor.RED, ManaColor.WHITE);

        castWithAdditionalCosts(List.of("{W}"), player2.getId(), true);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, artifact.getId());

        assertThat(gd.stack).hasSize(2);
        harness.assertLife(player2, 20);
        harness.assertOnBattlefield(player2, "Mana Cylix");
    }

    @Test
    @DisplayName("White kicker can be paid when there are no artifacts")
    void whiteKickerWithoutLegalTarget() {
        harness.setHand(player1, List.of(new ThornscapeBattlemage()));
        addMana(ManaColor.WHITE);

        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{W}"));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Thornscape Battlemage");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Entering without being cast does not trigger either kicker ability")
    void enteringWithoutCastingDoesNotTriggerKickers() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new ManaCylix());

        harness.enterBattlefieldAndReturn(player1, new ThornscapeBattlemage());

        harness.assertOnBattlefield(player1, "Thornscape Battlemage");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(artifact);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Both kickers still deal damage when there is no artifact target")
    void bothKickersWithoutArtifactStillDealDamage() {
        harness.setHand(player1, List.of(new ThornscapeBattlemage()));
        addMana(ManaColor.RED, ManaColor.WHITE);

        castWithAdditionalCosts(List.of("{W}"), player2.getId(), true);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Thornscape Battlemage");
        harness.assertLife(player2, 18);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private void addMana(ManaColor... colored) {
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);
        for (ManaColor color : colored) {
            harness.addMana(player1, color, 1);
        }
    }

    private void castWithAdditionalCosts(List<String> payments, UUID targetId, boolean kicked) {
        if (kicked) {
            harness.castKickedCreatureWithRepeatedCosts(player1, 0, targetId, payments);
        } else {
            harness.castCreatureWithRepeatedCosts(player1, 0, targetId, payments);
        }
    }

    @Test
    @CardUsed({ErtaisTrickery.class})
    @DisplayName("Paying only the white kicker makes it a kicked spell that Ertai's Trickery counters")
    void whiteKickerAloneCountsAsKickedSpell() {
        ThornscapeBattlemage spell = new ThornscapeBattlemage();
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{W}"));
        harness.passPriority(player1);
        harness.setHand(player2, List.of(new ErtaisTrickery()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player2, 0, spell.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(spell);
    }
}
