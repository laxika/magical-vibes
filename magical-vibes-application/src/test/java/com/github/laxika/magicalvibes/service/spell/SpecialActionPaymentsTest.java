package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SpecialActionPaymentsTest {

    @Mock private LifeSupport lifeSupport;

    private final UUID playerId = UUID.randomUUID();
    private final GameData gameData = new GameData(UUID.randomUUID(), "test", playerId, "Alice");
    private final ManaPool pool = new ManaPool();
    private final ManaCost cost = new ManaCost("{1}{G/P}");

    private void pay() {
        SpecialActionPayments payments = new SpecialActionPayments(null, lifeSupport);
        ManaSpendContext context = payments.context(gameData, playerId, pool, new ManaPaidFor.SpecialAction());
        payments.pay(gameData, playerId, cost, pool, context, 0);
    }

    private int lifePayments() {
        ManaSpendContext context = new SpecialActionPayments(null, lifeSupport)
                .context(gameData, playerId, pool, new ManaPaidFor.SpecialAction());
        return SpecialActionPayments.lifePayments(cost, pool, context, 0);
    }

    @Test
    @DisplayName("Phyrexian mana the pool can't pay is paid with 2 life, one life payment")
    void phyrexianManaPaidWithLife() {
        pool.add(ManaColor.COLORLESS, 1);

        assertThat(lifePayments()).isEqualTo(1);
        assertThat(pool.getTotal()).as("asking pays nothing").isEqualTo(1);
        pay();

        assertThat(pool.getTotal()).isZero();
        verify(lifeSupport).applyLifePayment(gameData, playerId, 2, "Phyrexian mana");
    }

    @Test
    @DisplayName("Phyrexian mana the pool can pay takes no life")
    void phyrexianManaPaidWithMana() {
        pool.add(ManaColor.COLORLESS, 1);
        pool.add(ManaColor.GREEN, 1);

        assertThat(lifePayments()).isZero();
        pay();

        assertThat(pool.getTotal()).isZero();
        verifyNoInteractions(lifeSupport);
    }
}
