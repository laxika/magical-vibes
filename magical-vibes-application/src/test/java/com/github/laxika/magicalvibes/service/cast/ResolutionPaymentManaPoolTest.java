package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.cards.a.AshnodsAltar;
import com.github.laxika.magicalvibes.cards.b.BirdsOfParadise;
import com.github.laxika.magicalvibes.cards.b.BloodPet;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Spellbook;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link PotentialManaService#buildResolutionPaymentManaPool}: the mana a player could make while a resolving effect
 * asks them for a payment, a sacrifice for mana included (CR 605.3a).
 */
@CardUsed({BloodPet.class, AshnodsAltar.class, GrizzlyBears.class, BirdsOfParadise.class, Spellbook.class})
class ResolutionPaymentManaPoolTest extends BaseCardTest {

    private VirtualManaPool pool() {
        return GameTestEngineContext.get().getBean(PotentialManaService.class)
                .buildResolutionPaymentManaPool(gd, player1.getId());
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
}
