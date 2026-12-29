package com.github.laxika.magicalvibes.cards.e;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SkirkVolcanist;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.h.HordeAmbusher;
import com.github.laxika.magicalvibes.cards.f.FathomSeer;
import com.github.laxika.magicalvibes.cards.s.ScornfulEgotist;
import com.github.laxika.magicalvibes.cards.d.DogWalker;
import com.github.laxika.magicalvibes.cards.p.PutridRaptor;
import com.github.laxika.magicalvibes.cards.z.ZombieCutthroat;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ExiledDoomsayer.class, ScornfulEgotist.class, PutridRaptor.class, ZombieCutthroat.class, DogWalker.class})
class ExiledDoomsayerTest extends BaseCardTest {
    @Test
    void doesNotIncreaseDisguiseCost() {
        harness.addToBattlefield(player1, new ExiledDoomsayer());
        harness.setHand(player1, List.of(new DogWalker()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();

        Permanent walker = findPermanent(player1, "Dog Walker");
        harness.addMana(player1, ManaColor.RED, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(walker));
        resolveAllTriggers();

        assertThat(walker.isFaceDown()).isFalse();
        assertThat(countPermanents(player1, "Dog")).isEqualTo(2);
    }
    @Test
    void multipleDoomsayersAddTheirSurcharges() {
        harness.addToBattlefield(player1, new ExiledDoomsayer());
        harness.addToBattlefield(player2, new ExiledDoomsayer());
        harness.setHand(player1, List.of(new ScornfulEgotist()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();

        Permanent egotist = findPermanent(player1, "Scornful Egotist");
        int index = gd.playerBattlefields.get(player1.getId()).indexOf(egotist);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        assertThatThrownBy(() -> harness.turnFaceUp(player1, index))
                .isInstanceOf(IllegalStateException.class);
        assertThat(egotist.isFaceDown()).isTrue();

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, index);
        assertThat(egotist.isFaceDown()).isFalse();
    }

    @Test
    void surchargeEndsWhenDoomsayerLeavesBattlefield() {
        harness.addToBattlefield(player1, new ExiledDoomsayer());
        harness.setHand(player1, List.of(new ScornfulEgotist()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();

        Permanent egotist = findPermanent(player1, "Scornful Egotist");
        Permanent doomsayer = findPermanent(player1, "Exiled Doomsayer");
        gd.playerBattlefields.get(player1.getId()).remove(doomsayer);
        gd.playerGraveyards.get(player1.getId()).add(doomsayer.getCard());
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(egotist));
        assertThat(egotist.isFaceDown()).isFalse();
    }

    @Test
    void discardMorphCostAlsoRequiresTwoMana() {
        harness.addToBattlefield(player1, new ExiledDoomsayer());
        ZombieCutthroat zombie = new ZombieCutthroat();
        harness.setHand(player1, List.of(new PutridRaptor(), zombie));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();

        Permanent raptor = findPermanent(player1, "Putrid Raptor");
        int index = gd.playerBattlefields.get(player1.getId()).indexOf(raptor);
        assertThatThrownBy(() -> harness.turnFaceUp(player1, index, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(raptor.isFaceDown()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(zombie);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.turnFaceUp(player1, index, 0);
        assertThat(raptor.isFaceDown()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(zombie);
    }

    @Test
    void lifeMorphCostAlsoRequiresTwoMana() {
        harness.addToBattlefield(player1, new ExiledDoomsayer());
        harness.setHand(player1, List.of(new ZombieCutthroat()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();

        Permanent zombie = findPermanent(player1, "Zombie Cutthroat");
        int index = gd.playerBattlefields.get(player1.getId()).indexOf(zombie);
        int life = gd.playerLifeTotals.get(player1.getId());
        assertThatThrownBy(() -> harness.turnFaceUp(player1, index))
                .isInstanceOf(IllegalStateException.class);
        assertThat(zombie.isFaceDown()).isTrue();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(life);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.turnFaceUp(player1, index);
        assertThat(zombie.isFaceDown()).isFalse();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(life - 5);
    }

    @Test
    void increasesMorphCostWithoutIncreasingFaceDownCastCost() {
        harness.addToBattlefield(player1, new ExiledDoomsayer());
        harness.setHand(player1, List.of(new ScornfulEgotist()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();

        Permanent egotist = findPermanent(player1, "Scornful Egotist");
        assertThat(egotist.isFaceDown()).isTrue();

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        assertThatThrownBy(() -> harness.turnFaceUp(
                player1, gd.playerBattlefields.get(player1.getId()).indexOf(egotist)))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(egotist));

        assertThat(egotist.isFaceDown()).isFalse();
    }

    @Test
    void increasesOpponentsMorphCost() {
        harness.addToBattlefield(player1, new ExiledDoomsayer());
        harness.setHand(player2, List.of(new ScornfulEgotist()));
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.forceActivePlayer(player2);
        harness.castCreatureWithMorph(player2, 0);
        resolveAllTriggers();

        Permanent egotist = findPermanent(player2, "Scornful Egotist");
        assertThat(egotist.isFaceDown()).isTrue();

        harness.addMana(player2, ManaColor.BLUE, 1);
        assertThatThrownBy(() -> harness.turnFaceUp(
                player2, gd.playerBattlefields.get(player2.getId()).indexOf(egotist)))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.turnFaceUp(player2, gd.playerBattlefields.get(player2.getId()).indexOf(egotist));

        assertThat(egotist.isFaceDown()).isFalse();
    }

    @Test
    @CardUsed({HordeAmbusher.class, Shock.class})
    @DisplayName("A morph cost of revealing a card also requires {2}, and nothing is revealed without it")
    void revealMorphCostAlsoRequiresTwoMana() {
        harness.addToBattlefield(player1, new ExiledDoomsayer());
        Permanent ambusher = castFaceDown(new HordeAmbusher());
        harness.setHand(player1, List.of(new Shock()));
        int index = gd.playerBattlefields.get(player1.getId()).indexOf(ambusher);

        assertThatThrownBy(() -> harness.turnFaceUp(player1, index, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(ambusher.isFaceDown()).isTrue();
        assertThat(gd.gameLog).noneMatch(entry -> entry.plainText().contains("reveals"));

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.turnFaceUp(player1, index, 0);

        assertThat(ambusher.isFaceDown()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.gameLog).anyMatch(entry -> entry.plainText().contains("reveals Shock"));
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @CardUsed({SkirkVolcanist.class, Mountain.class})
    @DisplayName("Mountains aren't sacrificed for a morph cost whose {2} increase can't be paid")
    void sacrificeMorphCostWithoutTheManaSacrificesNothing() {
        harness.addToBattlefield(player1, new ExiledDoomsayer());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Mountain());
        first.tap();
        second.tap();
        Permanent volcanist = castFaceDown(new SkirkVolcanist());

        assertThatThrownBy(() -> harness.turnFaceUp(player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(volcanist), List.of(first.getId(), second.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(volcanist.isFaceDown()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(first, second);
    }

    @Test
    @CardUsed({FathomSeer.class, Island.class})
    @DisplayName("Islands aren't returned for a morph cost whose {2} increase can't be paid")
    void returnMorphCostWithoutTheManaReturnsNothing() {
        harness.addToBattlefield(player1, new ExiledDoomsayer());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Island());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Island());
        first.tap();
        second.tap();
        Permanent seer = castFaceDown(new FathomSeer());

        assertThatThrownBy(() -> harness.turnFaceUp(player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(seer), List.of(first.getId(), second.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(seer.isFaceDown()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(first, second);
    }

    private Permanent castFaceDown(Card card) {
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();
        return findPermanent(player1, card.getName());
    }

    @Test
    @CardUsed({SkirkVolcanist.class, Mountain.class, Island.class})
    @DisplayName("Tapping lands for the {2} increase keeps the Mountains named for the sacrifice")
    void namedMountainsAreKeptWhileLandsAreTappedForTheIncrease() {
        harness.addToBattlefield(player1, new ExiledDoomsayer());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
        Permanent otherIsland = harness.addToBattlefieldAndReturn(player1, new Island());
        Permanent volcanist = castFaceDown(new SkirkVolcanist());
        List<Permanent> battlefield = gd.playerBattlefields.get(player1.getId());

        harness.turnFaceUp(player1, battlefield.indexOf(volcanist), List.of(first.getId(), second.getId()));
        gs.tapPermanent(gd, player1, battlefield.indexOf(island), null);
        gs.tapPermanent(gd, player1, battlefield.indexOf(otherIsland), null);
        harness.handleXValueChosen(player1, 0);

        assertThat(volcanist.isFaceDown()).isFalse();
        assertThat(battlefield).doesNotContain(first, second);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }
}
