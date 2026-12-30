package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.a.AttunedHunter;
import com.github.laxika.magicalvibes.cards.s.ShamblingGoblin;
import com.github.laxika.magicalvibes.cards.d.Duress;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Corpseweft.class, AttunedHunter.class, ShamblingGoblin.class, Duress.class})
class CorpseweftTest extends BaseCardTest {

    @Test
    void exilesCreatureCardsAndCreatesTappedZombieHorrorTwiceTheirNumber() {
        harness.addToBattlefield(player1, new Corpseweft());
        ShamblingGoblin first = new ShamblingGoblin();
        ShamblingGoblin second = new ShamblingGoblin();
        Duress noncreature = new Duress();
        harness.setGraveyard(player1, List.of(first, second, noncreature));
        addMana();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.CardPick.class);
        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(first, second);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(noncreature);

        Permanent token = findPermanent(player1, "Zombie Horror");
        assertThat(token.isTapped()).isTrue();
        assertThat(token.getCard().getColor()).isEqualTo(CardColor.BLACK);
        assertThat(token.getCard().getSubtypes()).containsExactlyInAnyOrder(CardSubtype.ZOMBIE, CardSubtype.HORROR);
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(4);
    }

    @Test
    void mustExileAtLeastOneCreatureCard() {
        harness.addToBattlefield(player1, new Corpseweft());
        addMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
        assertThat(countPermanents(player1, "Zombie Horror")).isZero();
    }

    @Test
    @DisplayName("The ability is available only while your graveyard has a creature card to exile")
    void availableOnlyWithCreatureCardInOwnGraveyard() {
        Permanent corpseweft = harness.addToBattlefieldAndReturn(player1, new Corpseweft());
        harness.setGraveyard(player1, List.of(new Duress()));
        harness.setGraveyard(player2, List.of(new ShamblingGoblin()));
        addMana();

        assertThat(gs.canActivateAbility(gd, player1.getId(), corpseweft, 0,
                gd.playerManaPools.get(player1.getId()))).isFalse();

        harness.setGraveyard(player1, List.of(new Duress(), new ShamblingGoblin()));

        assertThat(gs.canActivateAbility(gd, player1.getId(), corpseweft, 0,
                gd.playerManaPools.get(player1.getId()))).isTrue();
    }

    @Test
    void rejectsEmptyNoncreatureOpponentAndDuplicateSelections() {
        harness.addToBattlefield(player1, new Corpseweft());
        ShamblingGoblin creature = new ShamblingGoblin();
        ShamblingGoblin otherCreature = new ShamblingGoblin();
        ShamblingGoblin opponentCreature = new ShamblingGoblin();
        Duress noncreature = new Duress();
        harness.setGraveyard(player1, List.of(creature, otherCreature, noncreature));
        harness.setGraveyard(player2, List.of(opponentCreature));
        addMana();

        harness.activateAbility(player1, 0, 0, null, null);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(noncreature.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(opponentCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(creature.getId(), creature.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(creature, otherCreature,
                noncreature);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opponentCreature);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
        assertThat(countPermanents(player1, "Zombie Horror")).isZero();
    }

    @Test
    void separateActivationsKeepTheirOwnExiledCardCounts() {
        harness.addToBattlefield(player1, new Corpseweft());
        ShamblingGoblin first = new ShamblingGoblin();
        ShamblingGoblin second = new ShamblingGoblin();
        ShamblingGoblin third = new ShamblingGoblin();
        harness.setGraveyard(player1, List.of(first, second, third));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleMultipleCardsChosen(player1, List.of(first.getId()));
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(first);
        assertThat(countPermanents(player1, "Zombie Horror")).isZero();
        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleMultipleCardsChosen(player1, List.of(second.getId(), third.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();

        harness.passBothPriorities();
        harness.passBothPriorities();

        List<Permanent> tokens = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals("Zombie Horror"))
                .toList();
        assertThat(tokens).hasSize(2).allMatch(Permanent::isTapped);
        assertThat(tokens).extracting(token -> gqs.getEffectivePower(gd, token))
                .containsExactlyInAnyOrder(2, 4);
        assertThat(tokens).extracting(token -> gqs.getEffectiveToughness(gd, token))
                .containsExactlyInAnyOrder(2, 4);
        assertThat(countPermanents(player2, "Zombie Horror")).isZero();
    }

    @Test
    @DisplayName("The creature cards exiled for X leave the graveyard together, and the trigger goes above the ability")
    void exiledCardsLeaveGraveyardAsOneEvent() {
        harness.addToBattlefield(player1, new Corpseweft());
        harness.addToBattlefield(player1, new AttunedHunter());
        ShamblingGoblin first = new ShamblingGoblin();
        ShamblingGoblin second = new ShamblingGoblin();
        harness.setGraveyard(player1, List.of(first, second));
        addMana();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Corpseweft");
        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Attuned Hunter");
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }
}
