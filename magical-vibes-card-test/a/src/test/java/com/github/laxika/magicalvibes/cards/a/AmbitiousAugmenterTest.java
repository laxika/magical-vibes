package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.cards.e.ElementalBond;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Hurricane;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Skinrender;
import com.github.laxika.magicalvibes.cards.w.WrathOfGod;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AmbitiousAugmenter.class, AnointedProcession.class, Counterspell.class, ElementalBond.class,
        GrizzlyBears.class, Hurricane.class, Shock.class, Skinrender.class, WrathOfGod.class})
class AmbitiousAugmenterTest extends BaseCardTest {

    private Permanent addAugmenter(Player player) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new AmbitiousAugmenter());
        perm.setSummoningSick(false);
        return perm;
    }

    private void setUpMainPhase(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    

    @Nested
    @DisplayName("Increment")
    @CardUsed({AmbitiousAugmenter.class, GrizzlyBears.class, Hurricane.class, Shock.class})
    class IncrementTests {

        @Test
        @DisplayName("Casting a two-mana spell puts a +1/+1 counter on the 1/1 (2 > 1)")
        void twoManaSpellAddsCounter() {
            Permanent augmenter = addAugmenter(player1);
            setUpMainPhase(player1);

            harness.addMana(player1, ManaColor.GREEN, 2);
            harness.setHand(player1, List.of(new GrizzlyBears()));
            harness.castCreature(player1, 0);
            harness.passBothPriorities();

            assertThat(augmenter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        }

        @Test
        @DisplayName("Casting a one-mana spell adds no counter (1 is not greater than power or toughness)")
        void oneManaSpellAddsNoCounter() {
            Permanent augmenter = addAugmenter(player1);
            setUpMainPhase(player1);

            harness.addMana(player1, ManaColor.RED, 1);
            harness.setHand(player1, List.of(new Shock()));
            harness.castAndResolveInstant(player1, 0, player2.getId());

            assertThat(augmenter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        }

        @Test
        @DisplayName("Increment compares against the creature's current power/toughness")
        void comparesAgainstCurrentStats() {
            Permanent augmenter = addAugmenter(player1);
            augmenter.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1); // now a 2/2
            setUpMainPhase(player1);

            // Two-mana spell: 2 is not greater than 2 power or 2 toughness -> no counter.
            harness.addMana(player1, ManaColor.GREEN, 2);
            harness.setHand(player1, List.of(new GrizzlyBears()));
            harness.castCreature(player1, 0);
            harness.passBothPriorities();
            assertThat(augmenter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

            // Three-mana spell ({2}{G} Hurricane with X=2): 3 > 2 -> counter added.
            harness.addMana(player1, ManaColor.GREEN, 3);
            harness.setHand(player1, List.of(new Hurricane()));
            harness.castAndResolveSorcery(player1, 0, 2);
            assertThat(augmenter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        }

        @Test
        @DisplayName("Increment triggers on power OR toughness — mana greater than power alone suffices")
        void powerOrToughness() {
            Permanent augmenter = addAugmenter(player1);
            PermanentGrants.setToughnessBoost(gd, augmenter, 2); // now a 1/3
            setUpMainPhase(player1);

            // Two-mana spell: 2 > power (1) even though 2 is not greater than toughness (3).
            harness.addMana(player1, ManaColor.GREEN, 2);
            harness.setHand(player1, List.of(new GrizzlyBears()));
            harness.castCreature(player1, 0);
            harness.passBothPriorities();

            assertThat(augmenter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Death trigger")
    @CardUsed({AmbitiousAugmenter.class, WrathOfGod.class})
    class DeathTriggerTests {

        // The opponent casts the removal so Increment (a controller-casts-spell trigger) does not
        // fire and add counters before the augmenter dies.
        @Test
        @DisplayName("Dying with counters creates a Fractal token carrying those counters")
        void dyingWithCountersCreatesFractal() {
            Permanent augmenter = addAugmenter(player1);
            augmenter.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.setHand(player2, List.of(new WrathOfGod()));
            harness.addMana(player2, ManaColor.WHITE, 4);
            harness.castSorcery(player2, 0);
            harness.passBothPriorities(); // Wrath resolves — augmenter dies, death trigger goes on stack
            harness.passBothPriorities(); // Death trigger resolves

            List<Permanent> fractals = findPermanents(player1, "Fractal");
            assertThat(fractals).hasSize(1);

            Permanent fractal = fractals.getFirst();
            assertThat(fractal.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
            assertThat(gqs.getEffectivePower(gd, fractal)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, fractal)).isEqualTo(2);
            assertThat(fractal.getCard().isToken()).isTrue();
        }

        @Test
        @DisplayName("Dying with no counters creates no token (intervening-if fails)")
        void dyingWithoutCountersCreatesNoToken() {
            addAugmenter(player1);

            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.setHand(player2, List.of(new WrathOfGod()));
            harness.addMana(player2, ManaColor.WHITE, 4);
            harness.castSorcery(player2, 0);
            harness.passBothPriorities(); // Wrath resolves — augmenter dies, no death trigger fires

            GameData gd = harness.getGameData();
            assertThat(gd.stack).isEmpty();
            harness.assertNotOnBattlefield(player1, "Fractal");
        }
    }

    @Test
    @DisplayName("Every kind of counter the creature had is put on the Fractal, not just +1/+1 counters")
    void deathTransfersEveryCounterType() {
        Permanent augmenter = addAugmenter(player1);
        augmenter.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        augmenter.setCounterCount(CounterType.FLYING, 1);
        augmenter.setCounterCount(CounterType.STUN, 3);
        setUpMainPhase(player2);
        harness.setHand(player2, List.of(new WrathOfGod()));
        harness.addMana(player2, ManaColor.WHITE, 4);
        harness.castAndResolveSorcery(player2, 0, 0);
        harness.passBothPriorities();

        List<Permanent> fractals = findPermanents(player1, "Fractal");
        assertThat(fractals).hasSize(1);
        assertThat(fractals.getFirst().getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(fractals.getFirst().getCounterCount(CounterType.FLYING)).isEqualTo(1);
        assertThat(fractals.getFirst().getCounterCount(CounterType.STUN)).isEqualTo(3);
    }

    @Test
    @DisplayName("Dying with only a stun counter still triggers, and the 0/0 Fractal then dies")
    void deathWithOnlyNonStatCountersStillTriggers() {
        Permanent augmenter = addAugmenter(player1);
        augmenter.setCounterCount(CounterType.STUN, 1);
        setUpMainPhase(player2);
        harness.setHand(player2, List.of(new WrathOfGod()));
        harness.addMana(player2, ManaColor.WHITE, 4);
        harness.castAndResolveSorcery(player2, 0, 0);

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        // The resulting 0/0 Fractal dies after the ability finishes resolving.
        harness.assertNotOnBattlefield(player1, "Fractal");
    }

    @Test
    @DisplayName("Increment does nothing if the mana spent no longer exceeds either stat as it resolves")
    void incrementRechecksStatsAtResolution() {
        Permanent augmenter = addAugmenter(player1);
        setUpMainPhase(player1);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        PermanentGrants.setPowerBoost(gd, augmenter, 1);
        PermanentGrants.setToughnessBoost(gd, augmenter, 1);
        harness.passBothPriorities();

        assertThat(augmenter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Increment triggers when the mana spent exceeds only the creature's toughness")
    void incrementCanCompareAgainstToughnessAlone() {
        Permanent augmenter = addAugmenter(player1);
        PermanentGrants.setPowerBoost(gd, augmenter, 2);
        setUpMainPhase(player1);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(augmenter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("An opponent's spell doesn't trigger increment")
    void opponentSpellDoesNotTriggerIncrement() {
        Permanent augmenter = addAugmenter(player1);
        setUpMainPhase(player2);
        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(augmenter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Increment still resolves after the spell that triggered it is countered")
    void incrementResolvesAfterSpellIsCountered() {
        Permanent augmenter = addAugmenter(player1);
        setUpMainPhase(player1);
        GrizzlyBears bears = new GrizzlyBears();
        harness.castFromHand(player1, bears, "{1}{G}");
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, bears.getId());

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(augmenter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        resolveAllTriggers();
        assertThat(augmenter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("When token creation is doubled, each Fractal gets all of the counters")
    void eachDoubledFractalGetsAllCounters() {
        Permanent augmenter = addAugmenter(player1);
        augmenter.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.addToBattlefield(player1, new AnointedProcession());
        setUpMainPhase(player2);
        harness.castFromHand(player2, new WrathOfGod(), "{2}{W}{W}");
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Fractal")).hasSize(2)
                .allSatisfy(fractal -> assertThat(fractal.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2));
    }

    @Test
    @DisplayName("Both the +1/+1 and the -1/-1 counters it died with are put on the Fractal")
    void minusCountersThatKilledItAreIncluded() {
        Permanent augmenter = addAugmenter(player1);
        augmenter.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 4);
        PermanentGrants.setToughnessBoost(gd, augmenter, -2); // now a 5/3
        setUpMainPhase(player2);
        harness.setHand(player2, List.of(new Skinrender()));
        harness.addMana(player2, ManaColor.BLACK, 4);
        harness.castCreature(player2, 0, augmenter.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Ambitious Augmenter");
        List<Permanent> fractals = findPermanents(player1, "Fractal");
        assertThat(fractals).hasSize(1);
        // Four +1/+1 and three -1/-1 counters were put on it; state-based actions then removed three pairs.
        assertThat(fractals.getFirst().getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(fractals.getFirst().getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
        assertThat(gqs.getEffectiveToughness(gd, fractals.getFirst())).isEqualTo(1);
    }

    @Test
    @DisplayName("The Fractal enters as a 0/0 and gets its counters afterwards, so Elemental Bond doesn't trigger")
    void fractalEntersBeforeReceivingCounters() {
        Permanent augmenter = addAugmenter(player1);
        augmenter.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.addToBattlefield(player1, new ElementalBond());
        setUpMainPhase(player2);
        harness.setHand(player2, List.of(new WrathOfGod()));
        harness.addMana(player2, ManaColor.WHITE, 4);
        harness.castAndResolveSorcery(player2, 0, 0);
        harness.passBothPriorities();

        List<Permanent> fractals = findPermanents(player1, "Fractal");
        assertThat(fractals).hasSize(1);
        assertThat(fractals.getFirst().getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
    }
}
