package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.g.GarrukWildspeaker;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.w.WildGrowth;
import com.github.laxika.magicalvibes.model.Card;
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

@CardUsed({RefuteDestiny.class, AirElemental.class, GarrukWildspeaker.class, GrizzlyBears.class,
        SerraAngel.class, WildGrowth.class})
class RefuteDestinyTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles a green creature, then surveil can put the top card into the graveyard")
    void exilesGreenCreatureAndSurveilsToGraveyard() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card top = new GrizzlyBears();
        gd.playerDecks.get(player1.getId()).add(0, top);

        resolveAt(target.getId());
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(target.getCard());
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(top);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(top);
    }

    @Test
    @DisplayName("Exiles a blue creature, and surveil can leave the top card on the library")
    void exilesBlueCreatureAndKeepsTopCard() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        Card top = new GrizzlyBears();
        gd.playerDecks.get(player1.getId()).add(0, top);

        resolveAt(target.getId());
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(target.getCard());
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(top);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(top);
    }

    @Test
    @DisplayName("A green planeswalker is a legal target")
    void exilesGreenPlaneswalker() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GarrukWildspeaker());
        target.setCounterCount(CounterType.LOYALTY, 3);

        resolveAt(target.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(target.getCard());
    }

    @Test
    @DisplayName("A creature that is neither green nor blue cannot be targeted")
    void cannotTargetWhiteCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new SerraAngel());

        assertThatThrownBy(() -> castAt(target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A green noncreature nonplaneswalker permanent cannot be targeted")
    void cannotTargetGreenEnchantment() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new WildGrowth());

        assertThatThrownBy(() -> castAt(target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void resolveAt(UUID targetId) {
        prepareSpell();
        harness.castAndResolveSorcery(player1, 0, targetId);
    }

    private void castAt(UUID targetId) {
        prepareSpell();
        harness.castSorcery(player1, 0, targetId);
    }

    private void prepareSpell() {
        harness.setHand(player1, List.of(new RefuteDestiny()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }
}
