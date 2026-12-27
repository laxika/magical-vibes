package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.cards.d.DiamondLion;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** {@link PotentialManaService#buildVirtualManaPoolForCast}: the mana a player could pay for a spell with. */
@CardUsed({DiamondLion.class, Forest.class})
class CastManaPoolTest extends BaseCardTest {

    private PotentialManaService service;

    @BeforeEach
    void setUpPriority() {
        service = GameTestEngineContext.get().getBean(PotentialManaService.class);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Diamond Lion's mana counts with priority but not for casting a spell")
    void leavesOutDiamondLion() {
        harness.addToBattlefieldAndReturn(player1, new DiamondLion()).setSummoningSick(false);
        harness.addToBattlefield(player1, new Forest());

        assertThat(service.buildVirtualManaPool(gd, player1.getId()).getTotal()).isEqualTo(4);
        VirtualManaPool pool = service.buildVirtualManaPoolForCast(gd, player1.getId(), Set.of());
        assertThat(pool.getTotal()).isEqualTo(1);
        assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("An excluded permanent gives no mana for casting a spell")
    void leavesOutExcludedPermanents() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());

        assertThat(service.buildVirtualManaPoolForCast(gd, player1.getId(), Set.of(forest.getId())).getTotal())
                .isEqualTo(1);
    }
}
