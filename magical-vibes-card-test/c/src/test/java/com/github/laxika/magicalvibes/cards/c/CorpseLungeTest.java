package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.b.BoneyardWurm;
import com.github.laxika.magicalvibes.cards.w.WalkingCorpse;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CorpseLunge.class, GrizzlyBears.class, RagingGoblin.class, Shock.class, BoneyardWurm.class, WalkingCorpse.class})
class CorpseLungeTest extends BaseCardTest {

    @Test
    @DisplayName("Damage uses Boneyard Wurm's power in exile, excluding the Wurm itself")
    void characteristicDefiningPowerInExileDeterminesDamage() {
        harness.setGraveyard(player1, List.of(new BoneyardWurm(), new WalkingCorpse()));
        Permanent target = harness.addToBattlefieldAndReturn(player2, new WalkingCorpse());
        harness.setHand(player1, List.of(new CorpseLunge()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstantWithGraveyardExile(player1, 0, target.getId(), 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Walking Corpse");
        assertThat(target.getMarkedDamage()).isEqualTo(1);
        harness.assertInGraveyard(player1, "Walking Corpse");
        harness.assertNotInGraveyard(player1, "Boneyard Wurm");
    }

    @Test
    @DisplayName("Damage uses the exiled creature's power at resolution")
    void characteristicDefiningPowerChangesBeforeResolution() {
        harness.setGraveyard(player1, List.of(new BoneyardWurm(), new WalkingCorpse()));
        Permanent target = harness.addToBattlefieldAndReturn(player2, new WalkingCorpse());
        harness.setHand(player1, List.of(new CorpseLunge()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstantWithGraveyardExile(player1, 0, target.getId(), 0);
        harness.setGraveyard(player1, List.of(new WalkingCorpse(), new WalkingCorpse()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Walking Corpse");
        harness.assertInGraveyard(player2, "Walking Corpse");
    }

    @Test
    @DisplayName("Exiling a zero-power creature deals no damage")
    void zeroPowerDealsNoDamage() {
        harness.setGraveyard(player1, List.of(new BoneyardWurm()));
        Permanent target = harness.addToBattlefieldAndReturn(player2, new WalkingCorpse());
        harness.setHand(player1, List.of(new CorpseLunge()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstantWithGraveyardExile(player1, 0, target.getId(), 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Walking Corpse");
        assertThat(target.getMarkedDamage()).isZero();
        harness.assertNotInGraveyard(player1, "Boneyard Wurm");
    }


    @Test
    @DisplayName("Casting Corpse Lunge exiles a creature from graveyard and stores its power as X")
    void castingExilesCreatureAndStoresPower() {
        GrizzlyBears bears = new GrizzlyBears(); // 2/2
        harness.setGraveyard(player1, List.of(bears));

        Permanent target = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());

        harness.setHand(player1, List.of(new CorpseLunge()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstantWithGraveyardExile(player1, 0, target.getId(), 0);

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.INSTANT_SPELL);
        assertThat(entry.getXValue()).isEqualTo(2); // Grizzly Bears has 2 power

        // Creature card should be exiled from graveyard
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).anyMatch(c -> c.getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("Cannot cast Corpse Lunge without a creature in graveyard")
    void cannotCastWithoutCreatureInGraveyard() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());

        harness.setHand(player1, List.of(new CorpseLunge()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castInstantWithGraveyardExile(player1, 0, target.getId(), 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot exile a non-creature card from graveyard")
    void cannotExileNonCreatureCard() {
        Shock shock = new Shock(); // Instant, not a creature
        harness.setGraveyard(player1, List.of(shock, new GrizzlyBears()));

        Permanent target = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());

        harness.setHand(player1, List.of(new CorpseLunge()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castInstantWithGraveyardExile(player1, 0, target.getId(), 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature");
    }


    @Test
    @DisplayName("Corpse Lunge deals damage equal to exiled creature's power to target creature")
    void dealsDamageToCreature() {
        GrizzlyBears bears = new GrizzlyBears(); // 2/2
        harness.setGraveyard(player1, List.of(bears));

        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new CorpseLunge()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstantWithGraveyardExile(player1, 0, target.getId(), 0);
        harness.passBothPriorities();

        // Target creature should be dead (2 damage to 2 toughness)
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Corpse Lunge with 1-power creature deals 1 damage")
    void onePowerCreatureDealsOneDamage() {
        RagingGoblin goblin = new RagingGoblin(); // 1/1
        harness.setGraveyard(player1, List.of(goblin));

        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new CorpseLunge()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstantWithGraveyardExile(player1, 0, target.getId(), 0);
        harness.passBothPriorities();

        // Target creature took 1 damage but survives (2 toughness)
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Exile cost is paid even if spell fizzles due to target removal")
    void exileCostPaidEvenIfSpellFizzles() {
        GrizzlyBears bears = new GrizzlyBears(); // 2/2
        harness.setGraveyard(player1, List.of(bears));

        Permanent target = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());

        harness.setHand(player1, List.of(new CorpseLunge()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstantWithGraveyardExile(player1, 0, target.getId(), 0);

        // Exile cost already paid
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).anyMatch(c -> c.getName().equals("Grizzly Bears"));

        // Remove target before resolution
        gd.playerBattlefields.get(player2.getId()).removeIf(p -> p.getId().equals(target.getId()));

        harness.passBothPriorities();

        // Creature was still exiled (cost is not refunded)
        assertThat(gd.getPlayerExiledCards(player1.getId())).anyMatch(c -> c.getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("Can exile second creature from graveyard when multiple are present")
    void exilesCorrectCreatureByIndex() {
        RagingGoblin goblin = new RagingGoblin(); // 1/1
        GrizzlyBears bears = new GrizzlyBears(); // 2/2
        harness.setGraveyard(player1, List.of(goblin, bears));

        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new CorpseLunge()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        // Exile the Grizzly Bears (index 1) to get 2 power
        harness.castInstantWithGraveyardExile(player1, 0, target.getId(), 1);
        harness.passBothPriorities();

        // 2 damage kills a 2/2
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        // Grizzly Bears exiled, Raging Goblin still in graveyard, Corpse Lunge went to graveyard after resolution
        harness.assertInGraveyard(player1, "Raging Goblin");
        harness.assertInGraveyard(player1, "Corpse Lunge");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).anyMatch(c -> c.getName().equals("Grizzly Bears"));
    }
}
