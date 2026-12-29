package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.cards.p.PaintersServant;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HornetSting;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({PaintersServant.class, FireServant.class, Blaze.class, FlamewaveInvoker.class, FurnaceOfRath.class,
        GrizzlyBears.class, HornetSting.class, SerraAngel.class, Shock.class})
class FireServantTest extends BaseCardTest {

    @Test
    @DisplayName("Doubles Shock (red instant) damage to a player")
    void doublesRedInstantDamageToPlayer() {
        harness.addToBattlefield(player1, new FireServant());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setLife(player2, 20);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        // 2 damage doubled to 4
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("Doubles Shock (red instant) damage to a creature")
    void doublesRedInstantDamageToCreature() {
        harness.addToBattlefield(player1, new FireServant());
        harness.addToBattlefield(player2, new SerraAngel()); // 4/4
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        UUID serraId = harness.getPermanentId(player2, "Serra Angel");
        harness.castInstant(player1, 0, serraId);
        harness.passBothPriorities();

        // 2 damage doubled to 4 — kills Serra Angel (4/4)
        harness.assertNotOnBattlefield(player2, "Serra Angel");
        harness.assertInGraveyard(player2, "Serra Angel");
    }

    @Test
    @DisplayName("Doubles Blaze (red sorcery) X damage to a player")
    void doublesRedSorceryDamageToPlayer() {
        harness.addToBattlefield(player1, new FireServant());
        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.setLife(player2, 20);

        harness.castSorcery(player1, 0, 3, player2.getId());
        harness.passBothPriorities();

        // 3 damage doubled to 6
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
    }

    @Test
    @DisplayName("Does not double unblocked combat damage")
    void doesNotDoubleCombatDamage() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new FireServant()); // 4/3

        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(1)); // bear is at index 1 (Fire Servant at 0)

        // 2 combat damage — NOT doubled (combat damage is not from an instant/sorcery spell)
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Does not double activated ability damage")
    void doesNotDoubleActivatedAbilityDamage() {
        harness.addToBattlefield(player1, new FireServant());
        addCreatureReady(player1, new FlamewaveInvoker());
        harness.addMana(player1, ManaColor.RED, 8);
        harness.setLife(player2, 20);

        harness.activateAbility(player1, 1, null, player2.getId());
        harness.passBothPriorities();

        // 5 damage — NOT doubled (activated ability is not an instant/sorcery spell)
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(15);
    }

    @Test
    @DisplayName("Does not double opponent's red spells")
    void doesNotDoubleOpponentsRedSpells() {
        harness.addToBattlefield(player1, new FireServant());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.setLife(player1, 20);

        harness.forceActivePlayer(player2);
        harness.castInstant(player2, 0, player1.getId());
        harness.passBothPriorities();

        // 2 damage — NOT doubled (opponent's spell, not Fire Servant controller's)
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Two Fire Servants quadruple red spell damage")
    void twoFireServantsQuadrupleDamage() {
        harness.addToBattlefield(player1, new FireServant());
        harness.addToBattlefield(player1, new FireServant());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setLife(player2, 20);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        // 2 * 2 * 2 = 8 damage
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(12);
    }

    @Test
    @DisplayName("Fire Servant stacks with Furnace of Rath for red spells")
    void stacksWithFurnaceOfRath() {
        harness.addToBattlefield(player1, new FireServant());
        harness.addToBattlefield(player1, new FurnaceOfRath());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setLife(player2, 20);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        // 2 * 2 (Furnace global) * 2 (Fire Servant spell) = 8 damage
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(12);
    }

    @Test
    @DisplayName("Removing Fire Servant from battlefield stops doubling")
    void removingStopsDoubling() {
        harness.addToBattlefield(player1, new FireServant());
        harness.setLife(player2, 20);

        // Deal doubled damage first
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        // 2 * 2 = 4 damage
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);

        // Remove Fire Servant from battlefield
        gd.playerBattlefields.get(player1.getId())
                .removeIf(p -> p.getCard().getName().equals("Fire Servant"));

        // Deal damage again without Fire Servant
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        // 2 damage (not doubled), life goes from 16 to 14
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
    }

    @Test
    @DisplayName("Does not double a green instant's damage")
    void doesNotDoubleNonredSpellDamage() {
        harness.addToBattlefield(player1, new FireServant());
        harness.setHand(player1, List.of(new HornetSting()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.setLife(player2, 20);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Doubles red spell damage dealt to its controller")
    void doublesDamageToController() {
        harness.addToBattlefield(player1, new FireServant());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setLife(player1, 20);

        harness.castInstant(player1, 0, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 16);
    }

    @Test
    @DisplayName("Doubling a zero-damage Blaze still deals no damage")
    void zeroDamageRemainsZero() {
        harness.addToBattlefield(player1, new FireServant());
        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setLife(player2, 20);

        harness.castSorcery(player1, 0, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Doubles the damage of a green instant that an effect also makes red")
    void doublesDamageOfSpellMadeRed() {
        harness.addToBattlefield(player1, new FireServant());
        harness.addToBattlefieldAndReturn(player1, new PaintersServant()).setChosenColor(CardColor.RED);
        harness.setHand(player1, List.of(new HornetSting()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.setLife(player2, 20);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }
}
