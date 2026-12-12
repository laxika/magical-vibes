package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CrawWurm;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AwakenTheInferno.class, CrawWurm.class, Forest.class, GrizzlyBears.class})
class AwakenTheInfernoTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 6 damage to an opponent's creature and puts a +1/+1 counter on your creature")
    void damagesOpponentCreatureAndCountersOwnCreature() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent wurm = harness.addToBattlefieldAndReturn(player2, new CrawWurm());
        castWithTargets(List.of(wurm.getId(), own.getId()));

        harness.assertInGraveyard(player2, "Craw Wurm");
        assertThat(own.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The +1/+1 counter target can be omitted")
    void counterTargetIsOptional() {
        Permanent wurm = harness.addToBattlefieldAndReturn(player2, new CrawWurm());
        castWithTargets(List.of(wurm.getId()));

        harness.assertInGraveyard(player2, "Craw Wurm");
    }

    @Test
    @DisplayName("Deals 6 damage to an opponent's planeswalker")
    void damagesOpponentPlaneswalker() {
        Permanent walker = addPlaneswalker(player2, 7);
        castWithTargets(List.of(walker.getId()));

        assertThat(walker.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot deal the damage to a creature you control")
    void cannotDamageOwnCreature() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AwakenTheInferno()));
        addMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(own.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot put the counter on an opponent's creature")
    void cannotCounterOpponentCreature() {
        Permanent wurm = harness.addToBattlefieldAndReturn(player2, new CrawWurm());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AwakenTheInferno()));
        addMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(wurm.getId(), bears.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Basic landcycling finds a basic land")
    void basicLandcycling() {
        harness.setHand(player1, List.of(new AwakenTheInferno()));
        harness.setLibrary(player1, List.of(new Forest(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Awaken the Inferno");
        harness.assertInHand(player1, "Forest");
    }

    private void castWithTargets(List<java.util.UUID> targets) {
        harness.setHand(player1, List.of(new AwakenTheInferno()));
        addMana();
        harness.castSorcery(player1, 0, targets);
        harness.passBothPriorities();
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
    }

    private Permanent addPlaneswalker(Player player, int loyalty) {
        Card card = new Card();
        card.setName("Test Planeswalker");
        card.setType(CardType.PLANESWALKER);
        card.setLoyalty(loyalty);
        Permanent permanent = harness.addToBattlefieldAndReturn(player, card);
        permanent.setCounterCount(CounterType.LOYALTY, loyalty);
        return permanent;
    }
}
