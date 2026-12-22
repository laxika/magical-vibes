package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.j.JackalPup;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.d.DrogskolReaver;
import com.github.laxika.magicalvibes.cards.p.PyromancersSwath;
import com.github.laxika.magicalvibes.cards.b.BoggartRamGang;
import com.github.laxika.magicalvibes.cards.f.Flensermite;
import com.github.laxika.magicalvibes.cards.k.KrakenHatchling;
import com.github.laxika.magicalvibes.cards.s.SerraAvatar;
import com.github.laxika.magicalvibes.cards.t.TyphoidRats;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlphaBrawl.class, GrizzlyBears.class, HillGiant.class, LlanowarElves.class,
        DrogskolReaver.class, PyromancersSwath.class, JackalPup.class, BoggartRamGang.class,
        TyphoidRats.class, KrakenHatchling.class, AjanisSunstriker.class, SerraAvatar.class,
        Flensermite.class})
class AlphaBrawlTest extends BaseCardTest {

    @Test
    @DisplayName("A target with wither shrinks the other creatures before they deal damage back")
    void witherReducesTheDamageDealtBack() {
        Permanent ramGang = harness.addToBattlefieldAndReturn(player2, new BoggartRamGang());
        harness.addToBattlefield(player2, new HillGiant());
        harness.setHand(player1, List.of(new AlphaBrawl()));
        harness.addMana(player1, ManaColor.RED, 8);

        harness.castAndResolveSorcery(player1, 0, ramGang.getId());

        harness.assertInGraveyard(player2, "Hill Giant");
        harness.assertOnBattlefield(player2, "Boggart Ram-Gang");
        assertThat(ramGang.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("A creature with deathtouch dealing damage back destroys the target")
    void deathtouchAppliesToDamageDealtBack() {
        Permanent hatchling = harness.addToBattlefieldAndReturn(player2, new KrakenHatchling());
        harness.addToBattlefield(player2, new TyphoidRats());
        harness.setHand(player1, List.of(new AlphaBrawl()));
        harness.addMana(player1, ManaColor.RED, 8);

        harness.castAndResolveSorcery(player1, 0, hatchling.getId());

        harness.assertInGraveyard(player2, "Kraken Hatchling");
        harness.assertOnBattlefield(player2, "Typhoid Rats");
    }

    @Test
    @DisplayName("Life gained from the target's lifelink raises a life-based power before damage is dealt back")
    void targetLifelinkCountsBeforeDamageIsDealtBack() {
        Permanent reaver = harness.addToBattlefieldAndReturn(player2, new DrogskolReaver());
        harness.addToBattlefield(player2, new SerraAvatar());
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        harness.setLife(player2, 1);
        harness.setHand(player1, List.of(new AlphaBrawl()));
        harness.addMana(player1, ManaColor.RED, 8);

        harness.castAndResolveSorcery(player1, 0, reaver.getId());

        harness.assertLife(player2, 4);
        assertThat(reaver.getMarkedDamage()).isEqualTo(4);
        harness.assertOnBattlefield(player2, "Drogskol Reaver");
        harness.assertOnBattlefield(player2, "Serra Avatar");
    }

    @Test
    @DisplayName("Lifelink of one creature dealing damage back does not raise another's simultaneous damage")
    void lifelinkDoesNotChangeSimultaneousDamageDealtBack() {
        Permanent hatchling = harness.addToBattlefieldAndReturn(player2, new KrakenHatchling());
        harness.addToBattlefield(player2, new AjanisSunstriker());
        harness.addToBattlefield(player2, new SerraAvatar());
        harness.setLife(player2, 1);
        harness.setHand(player1, List.of(new AlphaBrawl()));
        harness.addMana(player1, ManaColor.RED, 8);

        harness.castAndResolveSorcery(player1, 0, hatchling.getId());

        harness.assertLife(player2, 3);
        harness.assertOnBattlefield(player2, "Kraken Hatchling");
        assertThat(hatchling.getMarkedDamage()).isEqualTo(3);
    }

    @Test
    @DisplayName("A target with both infect and lifelink gains its controller life for the damage it deals")
    void infectDamageStillGainsLifeThroughLifelink() {
        Permanent flensermite = harness.addToBattlefieldAndReturn(player2, new Flensermite());
        harness.addToBattlefield(player2, new HillGiant());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new AlphaBrawl()));
        harness.addMana(player1, ManaColor.RED, 8);

        harness.castAndResolveSorcery(player1, 0, flensermite.getId());

        harness.assertInGraveyard(player2, "Flensermite");
        assertThat(findPermanent(player2, "Hill Giant").getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
        harness.assertLife(player2, 21);
    }

    @Test
    @DisplayName("The creatures deal their damage back at once, so \"whenever this is dealt damage\" triggers once")
    void damageBackFromSeveralCreaturesIsOneEvent() {
        Permanent pup = harness.addToBattlefieldAndReturn(player2, new JackalPup());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new AlphaBrawl()));
        harness.addMana(player1, ManaColor.RED, 8);

        harness.castAndResolveSorcery(player1, 0, pup.getId());

        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getName().equals("Jackal Pup")).hasSize(1);
        harness.passBothPriorities();
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Spell damage bonuses do not increase the creatures' damage")
    void spellDamageBonusDoesNotApplyToCreatureSources() {
        harness.addToBattlefield(player1, new PyromancersSwath());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.addToBattlefield(player2, new LlanowarElves());
        harness.setHand(player1, List.of(new AlphaBrawl()));
        harness.addMana(player1, ManaColor.RED, 8);

        harness.castAndResolveSorcery(player1, 0, giant.getId());

        harness.assertOnBattlefield(player2, "Hill Giant");
        assertThat(giant.getMarkedDamage()).isEqualTo(1);
        harness.assertInGraveyard(player2, "Llanowar Elves");
    }

    @Test
    @DisplayName("The targeted creature's lifelink gains life for its controller")
    void targetLifelinkGainsLifeForOpponent() {
        Permanent reaver = harness.addToBattlefieldAndReturn(player2, new DrogskolReaver());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new AlphaBrawl()));
        harness.addMana(player1, ManaColor.RED, 8);

        harness.castAndResolveSorcery(player1, 0, reaver.getId());

        harness.assertLife(player2, 23);
        harness.assertLife(player1, 20);
        assertThat(reaver.getMarkedDamage()).isEqualTo(2);
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("A creature dealing damage back also gains life through lifelink")
    void returningDamageUsesCreatureLifelink() {
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        Permanent reaver = harness.addToBattlefieldAndReturn(player2, new DrogskolReaver());
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new AlphaBrawl()));
        harness.addMana(player1, ManaColor.RED, 8);

        harness.castAndResolveSorcery(player1, 0, giant.getId());

        harness.assertLife(player2, 23);
        harness.assertLife(player1, 20);
        harness.assertInGraveyard(player2, "Hill Giant");
        assertThat(reaver.getMarkedDamage()).isEqualTo(3);
    }

    @Test
    @DisplayName("Target creature deals power damage to each other creature, then they deal back")
    void targetDealsDamageToOthersAndViceVersa() {
        // Opponent controls Hill Giant (3/3), Grizzly Bears (2/2), and Llanowar Elves (1/1)
        // Target Hill Giant:
        //   Step 1: Hill Giant deals 3 to Bears (lethal) and 3 to Elves (lethal)
        //   Step 2: Bears deal 2 to Hill Giant, Elves deal 1 to Hill Giant = 3 total to Hill Giant (lethal)
        harness.addToBattlefield(player2, new HillGiant());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new LlanowarElves());
        harness.setHand(player1, List.of(new AlphaBrawl()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        UUID hillGiantId = harness.getPermanentId(player2, "Hill Giant");
        harness.castAndResolveSorcery(player1, 0, hillGiantId);

        // All three creatures should die
        harness.assertNotOnBattlefield(player2, "Hill Giant");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Llanowar Elves");
        harness.assertInGraveyard(player2, "Hill Giant");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Llanowar Elves");
    }

    @Test
    @DisplayName("Target creature survives if total power of others is less than its toughness")
    void targetSurvivesWhenDamageInsufficient() {
        // Opponent controls Hill Giant (3/3) and Llanowar Elves (1/1)
        // Target Hill Giant:
        //   Step 1: Hill Giant deals 3 to Elves (lethal)
        //   Step 2: Elves deal 1 to Hill Giant (survives with 1 damage marked)
        harness.addToBattlefield(player2, new HillGiant());
        harness.addToBattlefield(player2, new LlanowarElves());
        harness.setHand(player1, List.of(new AlphaBrawl()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        UUID hillGiantId = harness.getPermanentId(player2, "Hill Giant");
        harness.castAndResolveSorcery(player1, 0, hillGiantId);

        harness.assertOnBattlefield(player2, "Hill Giant");
        harness.assertNotOnBattlefield(player2, "Llanowar Elves");
        harness.assertInGraveyard(player2, "Llanowar Elves");

        Permanent hillGiant = findPermanent(player2, "Hill Giant");
        assertThat(hillGiant.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Does nothing when target is the only creature opponent controls")
    void doesNothingWithSingleCreature() {
        // Opponent controls only Hill Giant (3/3)
        // No other creatures to deal damage to or receive damage from
        harness.addToBattlefield(player2, new HillGiant());
        harness.setHand(player1, List.of(new AlphaBrawl()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        UUID hillGiantId = harness.getPermanentId(player2, "Hill Giant");
        harness.castAndResolveSorcery(player1, 0, hillGiantId);

        // Hill Giant should survive undamaged
        harness.assertOnBattlefield(player2, "Hill Giant");
        Permanent hillGiant = gd.playerBattlefields.get(player2.getId()).getFirst();
        assertThat(hillGiant.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Cannot target own creature")
    void cannotTargetOwnCreature() {
        harness.addToBattlefield(player1, new HillGiant());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AlphaBrawl()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        UUID ownGiantId = harness.getPermanentId(player1, "Hill Giant");

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, ownGiantId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Spell fizzles when target is removed before resolution")
    void fizzlesWhenTargetRemoved() {
        harness.addToBattlefield(player2, new HillGiant());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AlphaBrawl()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        UUID hillGiantId = harness.getPermanentId(player2, "Hill Giant");
        harness.castSorcery(player1, 0, hillGiantId);

        // Remove target before resolution
        gd.playerBattlefields.get(player2.getId()).removeIf(p -> p.getId().equals(hillGiantId));

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("fizzles"));
        // Other creature should be unharmed
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Small target creature still takes damage from all others")
    void smallTargetTakesMassiveDamage() {
        // Opponent controls Llanowar Elves (1/1), Hill Giant (3/3), and Grizzly Bears (2/2)
        // Target Llanowar Elves:
        //   Step 1: Elves deal 1 to Hill Giant (survives) and 1 to Bears (survives)
        //   Step 2: Hill Giant deals 3 to Elves and Bears deal 2 to Elves = 5 total (very lethal)
        harness.addToBattlefield(player2, new LlanowarElves());
        harness.addToBattlefield(player2, new HillGiant());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AlphaBrawl()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        UUID elvesId = harness.getPermanentId(player2, "Llanowar Elves");
        harness.castAndResolveSorcery(player1, 0, elvesId);

        // Elves die from damage dealt by Hill Giant and Bears
        harness.assertNotOnBattlefield(player2, "Llanowar Elves");
        harness.assertInGraveyard(player2, "Llanowar Elves");
        // Hill Giant and Bears survive with 1 damage each
        harness.assertOnBattlefield(player2, "Hill Giant");
        harness.assertOnBattlefield(player2, "Grizzly Bears");

        Permanent hillGiant = findPermanent(player2, "Hill Giant");
        assertThat(hillGiant.getMarkedDamage()).isEqualTo(1);

        Permanent bears = findPermanent(player2, "Grizzly Bears");
        assertThat(bears.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Does not affect caster's creatures")
    void doesNotAffectCasterCreatures() {
        // Player 1 has a creature, player 2 has two creatures
        // Alpha Brawl should only affect player 2's creatures
        harness.addToBattlefield(player1, new HillGiant());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new LlanowarElves());
        harness.setHand(player1, List.of(new AlphaBrawl()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.castAndResolveSorcery(player1, 0, bearsId);

        // Player 1's Hill Giant should be completely unaffected
        harness.assertOnBattlefield(player1, "Hill Giant");
        Permanent hillGiant = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(hillGiant.getMarkedDamage()).isZero();
    }
}
