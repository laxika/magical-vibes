package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Rider mana a cast's payments spent is forgotten when that cast won't claim it")
class GameDataSpellRiderManaTest {

    private GameData gameData;
    private ManaPool pool;
    private Card spell;

    @BeforeEach
    void setUp() {
        UUID playerId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "riders", playerId, "Caster");
        pool = new ManaPool();
        gameData.playerManaPools.put(playerId, pool);
        spell = new Card();
        pool.add(ManaColor.RED, 1);
        pool.addRider(ManaColor.RED, 1, new ManaRider.Riot());
        new ManaCost("{R}").pay(pool, ManaSpendContext.spell(spell), 0);
    }

    @Test
    @DisplayName("A new cast of the card begins without the rider mana an earlier, unfinished cast spent")
    void newCastForgetsEarlierRiderMana() {
        gameData.forgetEarlierCastSnapshots(spell.getId());

        assertThat(pool.takeSpentSpellRiderMana(spell.getId()).units()).isEmpty();
    }

    @Test
    @DisplayName("An undone cast forgets the rider mana its payments spent")
    void undoneCastForgetsRiderMana() {
        gameData.forgetUndoneCast(spell.getId());

        assertThat(pool.takeSpentSpellRiderMana(spell.getId()).units()).isEmpty();
    }

    @Test
    @DisplayName("Another card's cast leaves the rider mana kept for this one")
    void otherCastKeepsRiderMana() {
        gameData.forgetEarlierCastSnapshots(new Card().getId());

        assertThat(pool.takeSpentSpellRiderMana(spell.getId()).total()).isEqualTo(1);
    }
}
