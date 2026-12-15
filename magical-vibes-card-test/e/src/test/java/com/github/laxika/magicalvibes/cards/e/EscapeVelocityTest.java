package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.n.NyxbornColossus;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({EscapeVelocity.class, NyxbornColossus.class})
class EscapeVelocityTest extends BaseCardTest {

    @Test
    @DisplayName("Enchanted creature gets +1/+0 and haste")
    void enchantedCreatureGetsBoostAndHaste() {
        Permanent bears = addCreatureReady(player1, new NyxbornColossus());
        Permanent aura = new Permanent(new EscapeVelocity());
        aura.setAttachedTo(bears.getId());
        gd.playerBattlefields.get(player1.getId()).add(aura);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(7);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Escape exiles two other graveyard cards and enchants a creature")
    void escapeExilesTwoOtherCardsAndEnchantsCreature() {
        Permanent bears = addCreatureReady(player1, new NyxbornColossus());
        Card escapeVelocity = new EscapeVelocity();
        Card first = new NyxbornColossus();
        Card second = new NyxbornColossus();
        harness.setGraveyard(player1, List.of(escapeVelocity, first, second));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).targetId(bears.getId())
                .pay(CostPayment.graveyardCards(CostKey.permission(0), List.of(0, 1))).build());
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .containsExactlyInAnyOrder(first, second);

        harness.passBothPriorities();

        Permanent aura = findPermanent(player1, "Escape Velocity");
        assertThat(aura.getAttachedTo()).isEqualTo(bears.getId());
        assertThat(aura.isEscaped()).isTrue();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(7);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Escape requires two other cards in the graveyard")
    void escapeRequiresTwoOtherCards() {
        Permanent bears = addCreatureReady(player1, new NyxbornColossus());
        harness.setGraveyard(player1, List.of(new EscapeVelocity(), new NyxbornColossus()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).targetId(bears.getId())
                .pay(CostPayment.graveyardCards(CostKey.permission(0), List.of(0))).build()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Normal casting can enchant an opponent's creature without escape costs")
    void normalCastCanEnchantOpponentsCreature() {
        Permanent creature = addCreatureReady(player2, new NyxbornColossus());
        harness.setHand(player1, List.of(new EscapeVelocity()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castEnchantment(player1, 0, creature.getId());
        harness.passBothPriorities();

        Permanent aura = findPermanent(player1, "Escape Velocity");
        assertThat(aura.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(aura.isEscaped()).isFalse();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(7);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Escape's exiles count the graveyard without the spell, so its former index names the next card")
    void escapeExileIndicesCountTheGraveyardWithoutTheSpell() {
        Permanent creature = addCreatureReady(player1, new NyxbornColossus());
        Card aura = new EscapeVelocity();
        Card first = new NyxbornColossus();
        Card second = new NyxbornColossus();
        Card third = new NyxbornColossus();
        harness.setGraveyard(player1, List.of(first, aura, second, third));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(1).targetId(creature.getId())
                .pay(CostPayment.graveyardCards(CostKey.permission(0), List.of(1, 2))).build());

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(second, third);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(first);
        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(aura));
    }
}
