package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.u.Unsubstantiate;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HallOfTheBanditLord.class, HumbleBudoka.class, CounselOfTheSoratami.class, Unsubstantiate.class})
class HallOfTheBanditLordTest extends BaseCardTest {

    @Test
    @DisplayName("Hall of the Bandit Lord enters tapped")
    void entersTapped() {
        harness.setHand(player1, List.of(new HallOfTheBanditLord()));

        harness.playLand(player1, 0);

        assertThat(findPermanent(player1, "Hall of the Bandit Lord").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Tapping and paying 3 life adds {C}")
    void activatingAddsColorlessAndPaysLife() {
        Permanent hall = harness.addToBattlefieldAndReturn(player1, new HallOfTheBanditLord());
        hall.untap();
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, null, null);

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(1);
        harness.assertLife(player1, 17);
        assertThat(gd.stack).isEmpty();
        assertThat(hall.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A creature spell paid for with Hall's mana gains haste")
    void creatureCastWithHallManaGainsHaste() {
        Permanent hall = harness.addToBattlefieldAndReturn(player1, new HallOfTheBanditLord());
        hall.untap();
        harness.activateAbility(player1, 0, null, null);

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.setHand(player1, List.of(new HumbleBudoka()));
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Humble Budoka"), Keyword.HASTE)).isTrue();
        assertThat(als.canAttack(gd, findPermanent(player1, "Humble Budoka"), player1.getId())).isTrue();
    }

    @Test
    @DisplayName("A creature spell paid for with ordinary mana does not gain haste")
    void creatureCastWithOrdinaryManaHasNoHaste() {
        harness.castFromHand(player1, new HumbleBudoka(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Humble Budoka"), Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Mana spent on a noncreature spell does not grant haste to a later creature spell")
    void manaSpentOnNoncreatureSpellDoesNotGrantHasteLater() {
        Permanent hall = harness.addToBattlefieldAndReturn(player1, new HallOfTheBanditLord());
        hall.untap();
        harness.setLibrary(player1, List.of(new HumbleBudoka(), new HumbleBudoka()));

        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setHand(player1, List.of(new CounselOfTheSoratami()));
        harness.castAndResolveSorcery(player1, 0, 0);

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setHand(player1, List.of(new HumbleBudoka()));
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Humble Budoka"), Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Haste granted by Hall persists after the turn ends")
    void hastePersistsAfterEndOfTurn() {
        Permanent hall = harness.addToBattlefieldAndReturn(player1, new HallOfTheBanditLord());
        hall.untap();
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.setHand(player1, List.of(new HumbleBudoka()));
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent budoka = findPermanent(player1, "Humble Budoka");
        assertThat(gqs.hasKeyword(gd, budoka, Keyword.HASTE)).isTrue();

        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gqs.hasKeyword(gd, budoka, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Hall cannot activate without enough life to pay its cost")
    void cannotActivateWithInsufficientLife() {
        Permanent hall = harness.addToBattlefieldAndReturn(player1, new HallOfTheBanditLord());
        harness.setLife(player1, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough life");

        harness.assertLife(player1, 2);
        assertThat(hall.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("Hall cannot activate while tapped after entering the battlefield")
    void cannotActivateWhileTapped() {
        harness.setHand(player1, List.of(new HallOfTheBanditLord()));
        harness.playLand(player1, 0);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertLife(player1, 20);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(findPermanent(player1, "Hall of the Bandit Lord").isTapped()).isTrue();
    }

    @Test
    @DisplayName("A creature spell returned to hand and cast again with other mana has no haste (CR 400.7)")
    void spellCastAgainWithOtherManaHasNoHaste() {
        Permanent hall = harness.addToBattlefieldAndReturn(player1, new HallOfTheBanditLord());
        hall.untap();
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.GREEN, 1);
        HumbleBudoka budoka = new HumbleBudoka();
        harness.setHand(player1, List.of(budoka));
        harness.castCreature(player1, 0);
        returnToHand(budoka);

        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Humble Budoka"), Keyword.HASTE)).isFalse();
    }

    private void returnToHand(Card spell) {
        harness.setHand(player2, List.of(new Unsubstantiate()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.ensurePriority(player2);
        harness.castAndResolveInstant(player2, 0, spell.getId());
        assertThat(gd.playerHands.get(player1.getId())).contains(spell);
        harness.ensurePriority(player1);
    }
}
