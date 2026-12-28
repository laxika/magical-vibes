package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.a.AvianChangeling;
import com.github.laxika.magicalvibes.cards.c.Conspiracy;
import com.github.laxika.magicalvibes.cards.d.Dodecapod;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.n.NamelessInversion;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TsabosDecree.class, AvianChangeling.class, Forest.class, GrizzlyBears.class, HillGiant.class,
        NamelessInversion.class, Conspiracy.class, Dodecapod.class})
class TsabosDecreeTest extends BaseCardTest {

    @Test
    @DisplayName("Discards matching creature cards and destroys matching creatures target player controls")
    void discardsAndDestroysChosenType() {
        Permanent ownBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent targetBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        WaitingEffects.addRegenerationShields(gd, targetBear.getId(), 1);
        harness.addToBattlefield(player2, new HillGiant());
        harness.setHand(player2, new ArrayList<>(List.of(
                new GrizzlyBears(), new HillGiant(), new Forest(), new GrizzlyBears(), new AvianChangeling())));

        castDecree(player2.getId());
        harness.handleListChoice(player1, "BEAR");

        assertThat(ownBear).isIn(gd.playerBattlefields.get(player1.getId()));
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .extracting(permanent -> permanent.getCard().getName())
                .containsExactly("Hill Giant");
        assertThat(gd.playerHands.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Hill Giant", "Forest");
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .extracting(Card::getName)
                .contains("Grizzly Bears", "Avian Changeling");
        assertThat(gameLogContains("Bob reveals their hand:")).isTrue();
    }

    @Test
    @DisplayName("Does nothing to another type when the chosen type is absent")
    void absentChosenTypeDoesNothing() {
        Permanent targetBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player2, new ArrayList<>(List.of(new HillGiant(), new Forest())));

        castDecree(player2.getId());
        harness.handleListChoice(player1, "GOBLIN");

        assertThat(targetBear).isIn(gd.playerBattlefields.get(player2.getId()));
        assertThat(gd.playerHands.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Hill Giant", "Forest");
    }

    @Test
    @DisplayName("Destroys a matching changeling creature on the target player's battlefield")
    void destroysMatchingChangelingCreature() {
        Permanent changeling = harness.addToBattlefieldAndReturn(player2, new AvianChangeling());
        harness.addToBattlefield(player2, new HillGiant());
        harness.setHand(player2, List.of(new Forest()));

        castDecree(player2.getId());
        harness.handleListChoice(player1, "BEAR");

        assertThat(changeling).isNotIn(gd.playerBattlefields.get(player2.getId()));
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .extracting(permanent -> permanent.getCard().getName())
                .containsExactly("Hill Giant");
    }

    @Test
    @DisplayName("Still destroys matching creatures when the target player's hand is empty")
    void destroysMatchingCreatureWithEmptyHand() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player2, new ArrayList<>());

        castDecree(player2.getId());
        harness.handleListChoice(player1, "BEAR");

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Does not discard a noncreature card that has the chosen subtype")
    void doesNotDiscardNoncreatureCardOfChosenSubtype() {
        harness.setHand(player2, List.of(new NamelessInversion()));

        castDecree(player2.getId());
        harness.handleListChoice(player1, "BEAR");

        assertThat(gd.playerHands.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Nameless Inversion");
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Rejects a non-player target")
    void rejectsNonPlayerTarget() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.setHand(player1, List.of(new TsabosDecree()));

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Does not discard printed types or changeling types replaced by Conspiracy")
    void respectsReplacedCreatureTypesInHand() {
        Permanent conspiracy = harness.addToBattlefieldAndReturn(player2, new Conspiracy());
        conspiracy.setChosenSubtype(CardSubtype.GOBLIN);
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new GrizzlyBears(), new AvianChangeling()));

        castDecree(player2.getId());
        harness.handleListChoice(player1, "BEAR");

        assertThat(gd.playerHands.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Grizzly Bears", "Avian Changeling");
        assertThat(bear).isIn(gd.playerBattlefields.get(player2.getId()));
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Discards creatures whose chosen type is supplied by Conspiracy")
    void discardsReplacedCreatureType() {
        Permanent conspiracy = harness.addToBattlefieldAndReturn(player2, new Conspiracy());
        conspiracy.setChosenSubtype(CardSubtype.GOBLIN);
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new GrizzlyBears(), new AvianChangeling(), new Forest()));

        castDecree(player2.getId());
        harness.handleListChoice(player1, "GOBLIN");

        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getName).containsExactly("Forest");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(conspiracy).isIn(gd.playerBattlefields.get(player2.getId()));
    }

    @Test
    @DisplayName("Destroys a matching creature put onto the battlefield by its discard replacement")
    void destroysCreatureEnteringFromDiscardReplacement() {
        harness.setHand(player2, List.of(new Dodecapod()));

        castDecree(player2.getId());
        harness.handleListChoice(player1, "GOLEM");

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player2, "Dodecapod");
    }

    @Test
    @DisplayName("May target its controller and discard their creatures without an opponent-discard replacement")
    void canTargetController() {
        harness.addToBattlefield(player1, new Dodecapod());
        Permanent opposingGolem = harness.addToBattlefieldAndReturn(player2, new Dodecapod());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.setHand(player1, List.of(new TsabosDecree(), new Dodecapod(), new Forest()));

        harness.castAndResolveInstant(player1, 0, player1.getId());
        harness.handleListChoice(player1, "GOLEM");

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName)
                .containsSubsequence("Dodecapod", "Dodecapod");
        assertThat(opposingGolem).isIn(gd.playerBattlefields.get(player2.getId()));
    }

    private void castDecree(java.util.UUID targetPlayerId) {
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.setHand(player1, List.of(new TsabosDecree()));
        harness.castAndResolveInstant(player1, 0, targetPlayerId);
    }
}
