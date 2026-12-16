package com.github.laxika.magicalvibes.cards.g;

import java.util.Set;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.c.CopperMyr;
import com.github.laxika.magicalvibes.cards.f.FlamebornViron;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.ShrineOfBurningRage;
import com.github.laxika.magicalvibes.cards.s.SlashPanther;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Geosurge.class, AirElemental.class, CopperMyr.class, Shock.class,
        GoblinEliteInfantry.class, FlamebornViron.class, ShrineOfBurningRage.class, SlashPanther.class,
        GutShot.class})
class GeosurgeTest extends BaseCardTest {

    

    @Test
    @DisplayName("Geosurge adds 7 restricted red mana on resolution")
    void addsRestrictedRedMana() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Geosurge()));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castAndResolveSorcery(player1, 0, 0);

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT))::equals, ManaColor.RED)).isEqualTo(7);
    }

    @Test
    @DisplayName("Restricted red mana can be used to cast creature spells")
    void restrictedManaCanCastCreatures() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        // Cast Geosurge first to get the restricted mana
        harness.setHand(player1, List.of(new Geosurge()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castAndResolveSorcery(player1, 0, 0);

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT))::equals, ManaColor.RED)).isEqualTo(7);

        // Air Elemental costs {3}{U}{U} — we need 2 blue + 3 from restricted red
        harness.setHand(player1, List.of(new AirElemental()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        // 3 restricted red used for generic, 4 remaining
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT))::equals, ManaColor.RED)).isEqualTo(4);
    }

    @Test
    @DisplayName("Restricted red mana can be used to cast artifact spells")
    void restrictedManaCanCastArtifacts() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        // Cast Geosurge first
        harness.setHand(player1, List.of(new Geosurge()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castAndResolveSorcery(player1, 0, 0);

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT))::equals, ManaColor.RED)).isEqualTo(7);

        // Copper Myr costs {2} — castable with restricted red for generic
        harness.setHand(player1, List.of(new CopperMyr()));
        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT))::equals, ManaColor.RED)).isEqualTo(5);
    }

    @Test
    @DisplayName("Restricted red mana cannot be used to cast non-creature non-artifact spells")
    void restrictedManaCannotCastOtherSpells() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        // Give player only restricted red mana (plus enough to cast Geosurge)
        harness.setHand(player1, List.of(new Geosurge()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castAndResolveSorcery(player1, 0, 0);

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT))::equals, ManaColor.RED)).isEqualTo(7);

        // Shock costs {R} — it's an instant, not a creature or artifact
        harness.setHand(player1, List.of(new Shock()));
        assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Restricted red mana can pay for colored red costs of creature spells")
    void restrictedRedPaysColoredRedCosts() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        // Directly set restricted mana in pool instead of casting Geosurge
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT)).applyTo(pool, ManaColor.RED, 7);

        // A creature that costs red mana — use Geosurge's restricted red
        // GoblinEliteInfantry costs {1}{R}
        var goblin = new GoblinEliteInfantry();
        harness.setHand(player1, List.of(goblin));
        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        // {1}{R} = 1 generic + 1 red colored, both from restricted pool
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT))::equals, ManaColor.RED)).isEqualTo(5);
    }

    @Test
    @DisplayName("Restricted red mana is cleared on mana pool clear")
    void restrictedManaIsCleared() {
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT)).applyTo(pool, ManaColor.RED, 7);

        pool.clear();

        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT))::equals, ManaColor.RED)).isEqualTo(0);
    }

    @Test
    void restrictedManaCanCastNoncreatureArtifacts() {
        resolveGeosurge();
        harness.setHand(player1, List.of(new ShrineOfBurningRage()));

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Shrine of Burning Rage");
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT))::equals, ManaColor.RED)).isEqualTo(5);
    }

    @Test
    void producedManaPaysBothGenericAndColoredCreatureCosts() {
        resolveGeosurge();
        harness.setHand(player1, List.of(new FlamebornViron()));

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Flameborn Viron");
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT))::equals, ManaColor.RED)).isEqualTo(1);
    }

    @Test
    void restrictedManaCannotPayArtifactActivatedAbilityCosts() {
        resolveGeosurge();
        harness.addToBattlefield(player1, new ShrineOfBurningRage());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Shrine of Burning Rage");
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT))::equals, ManaColor.RED)).isEqualTo(7);
    }

    @Test
    void restrictedManaCannotCastAnotherGeosurge() {
        resolveGeosurge();
        harness.setHand(player1, List.of(new Geosurge()));

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT))::equals, ManaColor.RED)).isEqualTo(7);
    }

    private void resolveGeosurge() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Geosurge()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castAndResolveSorcery(player1, 0, 0);
    }

    @Test
    void restrictedManaPaysRedPhyrexianSymbolWhenManaPaymentIsChosen() {
        resolveGeosurge();
        harness.setHand(player1, List.of(new SlashPanther()));
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        harness.ensurePriority(player1);

        gs.playCard(gd, player1, CastRequest.forCard(0).phyrexianLifeCount(0).build());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Slash Panther");
        harness.assertLife(player1, lifeBefore);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT))::equals, ManaColor.RED)).isEqualTo(2);
    }

    @Test
    @DisplayName("Restricted red can't pay {R/P} of an instant, so paying that symbol with mana is rejected")
    void restrictedManaCannotPayPhyrexianSymbolOfInstant() {
        resolveGeosurge();
        harness.setHand(player1, List.of(new GutShot()));
        harness.ensurePriority(player1);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0).targetId(player2.getId())
                .phyrexianLifeCount(0).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT))::equals, ManaColor.RED)).isEqualTo(7);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        harness.assertInHand(player1, "Gut Shot");
    }
}
