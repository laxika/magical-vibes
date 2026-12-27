package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.cards.m.Millstone;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.StormtideLeviathan;
import com.github.laxika.magicalvibes.cards.z.ZodiacGoat;
import com.github.laxika.magicalvibes.cards.p.PriestOfYawgmoth;
import com.github.laxika.magicalvibes.cards.h.Haruspex;
import com.github.laxika.magicalvibes.cards.h.HeritageDruid;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.p.PentadPrism;
import com.github.laxika.magicalvibes.cards.t.TreasonousOgre;
import com.github.laxika.magicalvibes.cards.p.PetalmaneBaku;
import com.github.laxika.magicalvibes.cards.s.SpringjackPasture;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.a.AshnodsAltar;
import com.github.laxika.magicalvibes.cards.b.BirdsOfParadise;
import com.github.laxika.magicalvibes.cards.b.BloodPet;
import com.github.laxika.magicalvibes.cards.b.BorosGuildgate;
import com.github.laxika.magicalvibes.cards.f.FireLitThicket;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.p.PriestOfTitania;
import com.github.laxika.magicalvibes.cards.s.SimicSignet;
import com.github.laxika.magicalvibes.cards.s.SkyshroudElf;
import com.github.laxika.magicalvibes.cards.s.Spellbook;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.u.UnknownShores;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link PotentialManaService#buildManaWindowPool}: the mana a player could make while a resolving effect
 * asks them for a payment, a sacrifice for mana included (CR 605.3a).
 */
@CardUsed({BloodPet.class, AshnodsAltar.class, GrizzlyBears.class, BirdsOfParadise.class, Spellbook.class,
        SimicSignet.class, UnknownShores.class, FireLitThicket.class, SkyshroudElf.class, BorosGuildgate.class,
        PriestOfTitania.class, Plains.class, Swamp.class, SpringjackPasture.class, PetalmaneBaku.class,
        Haruspex.class, PriestOfYawgmoth.class, ZodiacGoat.class, Millstone.class,
        Mountain.class, StormtideLeviathan.class, PentadPrism.class, TreasonousOgre.class, HeritageDruid.class,
        LlanowarElves.class})
class ManaWindowPoolTest extends BaseCardTest {

    private VirtualManaPool pool() {
        return GameTestEngineContext.get().getBean(PotentialManaService.class)
                .buildManaWindowPool(gd, player1.getId());
    }

    @Test
    @DisplayName("A creature that sacrifices itself for mana counts its mana once, though the plain pool leaves it out")
    void sacrificeSelfManaCountsOnce() {
        harness.addToBattlefield(player1, new BloodPet());

        assertThat(GameTestEngineContext.get().getBean(PotentialManaService.class)
                .buildVirtualManaPool(gd, player1.getId()).getTotal()).isZero();
        VirtualManaPool pool = pool();
        assertThat(pool.get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(new ManaCost("{B}").canPayResolutionCost(pool)).isTrue();
        assertThat(new ManaCost("{B}{B}").canPayResolutionCost(pool)).isFalse();
    }

    @Test
    @DisplayName("An ability that sacrifices another permanent counts once for each permanent it could take")
    void sacrificeOtherCountsOncePerCandidate() {
        harness.addToBattlefield(player1, new AshnodsAltar());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new Spellbook());

        assertThat(new ManaCost("{4}").canPayResolutionCost(pool())).isTrue();
        assertThat(new ManaCost("{5}").canPayResolutionCost(pool())).isFalse();
    }

    @Test
    @DisplayName("An ability that removes a counter counts once for each counter")
    void counterCostCountsOncePerCounter() {
        harness.addToBattlefieldAndReturn(player1, new PentadPrism()).setCounterCount(CounterType.CHARGE, 3);

        assertThat(new ManaCost("{3}").canPayResolutionCost(pool())).isTrue();
        assertThat(new ManaCost("{4}").canPayResolutionCost(pool())).isFalse();
    }

    @Test
    @DisplayName("An ability that costs life counts as often as its player can pay that life")
    void lifeCostCountsAsOftenAsLifeLasts() {
        harness.addToBattlefield(player1, new TreasonousOgre());
        harness.setLife(player1, 7);

        assertThat(new ManaCost("{R}{R}").canPayResolutionCost(pool())).isTrue();
        assertThat(new ManaCost("{3}").canPayResolutionCost(pool())).isFalse();
    }

    @Test
    @DisplayName("An ability that taps other permanents counts once for each set of untapped ones")
    void tapOthersCountsOncePerSet() {
        harness.addToBattlefield(player1, new HeritageDruid());
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefieldAndReturn(player1, new LlanowarElves()).setSummoningSick(true);
        }

        assertThat(new ManaCost("{6}").canPayResolutionCost(pool())).isTrue();
        assertThat(new ManaCost("{7}").canPayResolutionCost(pool())).isFalse();
    }

    @Test
    @DisplayName("An ability with nothing to sacrifice adds no mana")
    void sacrificeWithNoCandidateAddsNothing() {
        harness.addToBattlefield(player1, new AshnodsAltar());

        assertThat(pool().getTotal()).isZero();
    }

    @Test
    @DisplayName("A tapped creature can still be sacrificed for mana")
    void tappedSacrificeSourceStillCounts() {
        Permanent bloodPet = harness.addToBattlefieldAndReturn(player1, new BloodPet());
        bloodPet.tap();

        assertThat(pool().get(ManaColor.BLACK)).isEqualTo(1);
    }

    @Test
    @DisplayName("A tap mana ability is still counted, once")
    void tapManaAbilityCountsOnce() {
        Permanent birds = harness.addToBattlefieldAndReturn(player1, new BirdsOfParadise());
        birds.setSummoningSick(false);

        VirtualManaPool pool = pool();
        assertThat(new ManaCost("{G}").canPayResolutionCost(pool)).isTrue();
        assertThat(new ManaCost("{2}").canPayResolutionCost(pool)).isFalse();
    }

    private boolean canPay(String cost) {
        return new ManaCost(cost).canPayResolutionCost(pool());
    }

    @Test
    @DisplayName("An ability that costs mana counts what it makes of the mana of another source")
    void signetConvertsAnotherSourcesMana() {
        harness.addToBattlefield(player1, new SimicSignet());
        assertThat(pool().getTotal()).isZero();

        harness.addToBattlefield(player1, new Plains());

        assertThat(canPay("{G}{U}")).isTrue();
        assertThat(canPay("{3}")).isFalse();
    }

    @Test
    @DisplayName("A land's own free mana doesn't pay for its other ability, nor count beside it")
    void ownFreeManaDoesNotPayForTheSameLand() {
        harness.addToBattlefield(player1, new UnknownShores());
        assertThat(canPay("{1}")).isTrue();
        assertThat(canPay("{G}")).isFalse();

        harness.addToBattlefield(player1, new Plains());

        assertThat(canPay("{G}")).isTrue();
        assertThat(canPay("{2}")).isTrue();
        assertThat(canPay("{3}")).isFalse();
    }

    @Test
    @DisplayName("One conversion may pay for another, whichever entered first")
    void conversionsChain() {
        harness.addToBattlefield(player1, new FireLitThicket());
        harness.addToBattlefield(player1, new SimicSignet());
        harness.addToBattlefield(player1, new Plains());

        // The Plains pays for the Signet's {G}{U}, and its {G} for {R}{R}.
        assertThat(canPay("{R}{R}{U}")).isTrue();
        assertThat(canPay("{4}")).isFalse();
    }

    @Test
    @DisplayName("A conversion that doesn't tap counts as often as the mana can pay for it, without adding to the total")
    void untappingConversionRepeats() {
        harness.addToBattlefield(player1, new SkyshroudElf());
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new Swamp());

        assertThat(canPay("{R}{R}")).isTrue();
        assertThat(canPay("{3}")).isFalse();
    }

    @Test
    @DisplayName("A choice of two colors counts as either of them, once")
    void choiceOfListedColorsCountsAsEither() {
        harness.addToBattlefield(player1, new BorosGuildgate());

        assertThat(canPay("{R}")).isTrue();
        assertThat(canPay("{W}")).isTrue();
        assertThat(canPay("{G}")).isFalse();
        assertThat(canPay("{R}{W}")).isFalse();
    }

    @Test
    @DisplayName("Mana for each creature of a type counts as many as there are")
    void countedManaIsEvaluated() {
        addCreatureReady(player1, new PriestOfTitania());
        harness.addToBattlefield(player1, new PriestOfTitania());

        assertThat(canPay("{G}{G}")).isTrue();
        assertThat(canPay("{3}")).isFalse();
    }

    @Test
    @DisplayName("X mana for the X Goats sacrificed counts with every Goat instead of the land's {C}")
    void sacrificedXCountsEveryCandidate() {
        harness.addToBattlefield(player1, new SpringjackPasture());
        assertThat(canPay("{1}")).isTrue();
        assertThat(canPay("{2}")).isFalse();

        harness.addToBattlefield(player1, new ZodiacGoat());
        harness.addToBattlefield(player1, new ZodiacGoat());

        assertThat(canPay("{G}{G}")).isTrue();
        assertThat(canPay("{3}")).isFalse();
    }

    @Test
    @DisplayName("X mana for the X counters removed counts every counter on the source")
    void removedXCountsEveryCounter() {
        Permanent haruspex = harness.addToBattlefieldAndReturn(player1, new Haruspex());
        haruspex.setSummoningSick(false);
        assertThat(pool().getTotal()).isZero();

        haruspex.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        assertThat(canPay("{B}{B}{B}")).isTrue();
        assertThat(canPay("{4}")).isFalse();

        haruspex.tap();
        assertThat(pool().getTotal()).isZero();
    }

    @Test
    @DisplayName("X mana for counters removed at a price of {1} counts once the {1} can be paid")
    void removedXWithAManaCost() {
        Permanent baku = harness.addToBattlefieldAndReturn(player1, new PetalmaneBaku());
        baku.setCounterCount(CounterType.KI, 3);
        assertThat(pool().getTotal()).isZero();

        harness.addToBattlefield(player1, new Plains());

        assertThat(canPay("{R}{R}{R}")).isTrue();
        assertThat(canPay("{4}")).isFalse();
    }

    @Test
    @DisplayName("Mana equal to the sacrificed permanent's mana value counts the greatest one")
    void sacrificedManaValueCountsTheGreatest() {
        Permanent priest = harness.addToBattlefieldAndReturn(player1, new PriestOfYawgmoth());
        priest.setSummoningSick(false);
        assertThat(pool().getTotal()).isZero();

        harness.addToBattlefield(player1, new Millstone());

        assertThat(canPay("{B}{B}")).isTrue();
        assertThat(canPay("{3}")).isFalse();
    }

    @Test
    @DisplayName("A basic land given a second basic land type pays for one mana of either color, never both")
    void landWithTwoBasicLandTypesCountsOnce() {
        harness.addToBattlefield(player2, new StormtideLeviathan());
        harness.addToBattlefield(player1, new Mountain());

        PotentialManaService service = GameTestEngineContext.get().getBean(PotentialManaService.class);
        assertThat(List.of(pool(), service.buildVirtualManaPool(gd, player1.getId()),
                service.buildLandOnlyVirtualManaPool(gd, player1.getId()))).allSatisfy(pool -> {
            assertThat(new ManaCost("{U}").canPay(pool)).isTrue();
            assertThat(new ManaCost("{R}").canPay(pool)).isTrue();
            assertThat(new ManaCost("{2}").canPay(pool)).isFalse();
            assertThat(new ManaCost("{U}{R}").canPay(pool)).isFalse();
        });

        harness.addToBattlefield(player1, new Mountain());

        assertThat(canPay("{U}{R}")).isTrue();
        assertThat(canPay("{3}")).isFalse();
    }

    @Test
    @DisplayName("The plain pool counts an ability that isn't just tapped for only when the caller asks for it")
    void countsTheAbilitiesTheCallerNames() {
        PotentialManaService service = GameTestEngineContext.get().getBean(PotentialManaService.class);
        harness.addToBattlefield(player1, new Swamp());
        Permanent prism = harness.addToBattlefieldAndReturn(player1, new PentadPrism());
        prism.setCounterCount(CounterType.CHARGE, 1);

        VirtualManaPool named = service.buildVirtualManaPoolWith(gd, player1.getId(), ability -> !ability.isRequiresTap());

        assertThat(new ManaCost("{B}{R}").canPay(named)).isTrue();
        assertThat(service.buildVirtualManaPoolWith(gd, player1.getId(), ability -> false).getTotal()).isEqualTo(1);
        assertThat(service.buildVirtualManaPool(gd, player1.getId()).getTotal()).isEqualTo(1);
    }
}
