package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.e.ElvishLookout;
import com.github.laxika.magicalvibes.cards.h.HulkingOgre;
import com.github.laxika.magicalvibes.cards.r.RecklessAbandon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.PermanentStatusHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({YavimayaHollow.class, HulkingOgre.class, ElvishLookout.class, RecklessAbandon.class})
class YavimayaHollowTest extends BaseCardTest {

    @Test
    @DisplayName("Tapping for colorless mana adds {C}")
    void tapForColorlessMana() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new YavimayaHollow());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(land.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("The regeneration ability grants a shield to target creature")
    void regeneratesTargetCreature() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new YavimayaHollow());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new HulkingOgre());
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, 1, null, creature.getId());
        harness.passBothPriorities();

        assertThat(land.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(creature.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("The regeneration ability can target an opponent's creature")
    void regeneratesOpponentsCreature() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new YavimayaHollow());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new HulkingOgre());
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, 1, null, creature.getId());
        harness.passBothPriorities();

        assertThat(land.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(creature.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("The regeneration ability can target a creature you control")
    void regeneratesOwnCreature() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new YavimayaHollow());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new HulkingOgre());
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, 1, null, creature.getId());
        harness.passBothPriorities();

        assertThat(land.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(creature.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("The regeneration ability cannot target a noncreature permanent")
    void cannotTargetNonCreature() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new YavimayaHollow());
        Permanent noncreature = harness.addToBattlefieldAndReturn(player2, new YavimayaHollow());
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, noncreature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
        assertThat(land.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("The regeneration ability requires green mana")
    void regenerationRequiresGreenMana() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new YavimayaHollow());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new HulkingOgre());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        assertThat(land.isTapped()).isFalse();
        assertThat(gd.regenerationShieldCount(creature.getId())).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The regeneration ability requires an untapped source")
    void regenerationRequiresUntappedSource() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new YavimayaHollow());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new HulkingOgre());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(land.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(creature.getId())).isZero();
    }

    @Test
    @DisplayName("The regeneration ability cannot target a creature with shroud")
    void cannotTargetCreatureWithShroud() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new YavimayaHollow());
        Permanent shroudedCreature = harness.addToBattlefieldAndReturn(player2, new ElvishLookout());
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, shroudedCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(land.isTapped()).isFalse();
        assertThat(gd.regenerationShieldCount(shroudedCreature.getId())).isZero();
    }

    @Test
    @DisplayName("A regeneration shield saves a creature from lethal damage once")
    void shieldReplacesLethalDamageOnce() {
        harness.addToBattlefield(player1, new YavimayaHollow());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new HulkingOgre());
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new ElvishLookout());
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, 1, null, creature.getId());
        harness.passBothPriorities();

        assertThat(creature.isTapped()).isFalse();
        assertThat(PermanentStatusHistory.timesRegenerated(gd.turnHistory(), creature.getId())).isZero();

        harness.setHand(player1, List.of(new RecklessAbandon()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castSorceryWithSacrifice(player1, 0, creature.getId(), sacrifice.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Hulking Ogre");
        assertThat(creature.isTapped()).isTrue();
        assertThat(creature.getMarkedDamage()).isZero();
        assertThat(gd.regenerationShieldCount(creature.getId())).isZero();
        assertThat(PermanentStatusHistory.timesRegenerated(gd.turnHistory(), creature.getId())).isEqualTo(1);

        Permanent secondSacrifice = harness.addToBattlefieldAndReturn(player1, new ElvishLookout());
        harness.setHand(player1, List.of(new RecklessAbandon()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castSorceryWithSacrifice(player1, 0, creature.getId(), secondSacrifice.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Hulking Ogre");
        harness.assertInGraveyard(player1, "Hulking Ogre");
    }

    @Test
    @DisplayName("Regeneration does not prevent sacrificing the protected creature")
    void shieldDoesNotPreventSacrifice() {
        harness.addToBattlefield(player1, new YavimayaHollow());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new HulkingOgre());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, 1, null, creature.getId());
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new RecklessAbandon()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castSorceryWithSacrifice(player1, 0, player2.getId(), creature.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Hulking Ogre");
        harness.assertInGraveyard(player1, "Hulking Ogre");
        assertThat(PermanentStatusHistory.timesRegenerated(gd.turnHistory(), creature.getId())).isZero();
    }
}
