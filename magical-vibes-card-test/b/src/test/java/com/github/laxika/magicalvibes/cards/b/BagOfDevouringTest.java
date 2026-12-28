package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.l.LumberingFalls;
import com.github.laxika.magicalvibes.cards.o.OrazcaRelic;
import com.github.laxika.magicalvibes.cards.p.ParadiseDruid;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.effect.normalfx.DiceRollService;
import com.github.laxika.magicalvibes.service.effect.normalfx.RollDiceEffectHandler;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BagOfDevouring.class, ParadiseDruid.class, OrazcaRelic.class, LumberingFalls.class})
class BagOfDevouringTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrificing another nontoken creature exiles it with the Bag and draws a card")
    void sacrificesCreatureExilesItAndDraws() {
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfDevouring());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new ParadiseDruid());
        Card drawn = new ParadiseDruid();
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(creature.getCard().getId()).sourcePermanentId()).isEqualTo(bag.getId());
        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(drawn.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bag);
    }

    @Test
    @DisplayName("Sacrificing the Bag rolls a d10 and returns up to that many tracked cards")
    void sacrificeBagReturnsChosenTrackedCards() {
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfDevouring());
        Permanent sacrificed = harness.addToBattlefieldAndReturn(player1, new ParadiseDruid());
        harness.setLibrary(player1, List.of(new ParadiseDruid()));
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();
        bag.untap();

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handleMultipleCardsChosen(player1, List.of(sacrificed.getCard().getId()));

        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(sacrificed.getCard().getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(bag.getCard().getId()));
        assertThat(gd.getCardsExiledByPermanent(bag.getId())).isEmpty();
    }

    @Test
    @DisplayName("Sacrificing a noncreature artifact exiles it and the return may choose no cards")
    void sacrificesNoncreatureArtifactAndCanReturnNoCards() {
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfDevouring());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new OrazcaRelic());
        harness.setLibrary(player1, List.of(new ParadiseDruid()));
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(artifact.getCard().getId()).sourcePermanentId()).isEqualTo(bag.getId());
        bag.untap();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.findExiledCard(artifact.getCard().getId())).isNotNull();
        assertThat(gd.playerHands.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(artifact.getCard().getId()));
        assertThat(gd.findExiledCard(bag.getCard().getId())).isNull();
        harness.assertInGraveyard(player1, "Bag of Devouring");
    }

    @Test
    @DisplayName("Sacrificing the Bag with no exiled cards asks for no choice")
    void sacrificingBagWithNoExiledCardsNeedsNoChoice() {
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfDevouring());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.findExiledCard(bag.getCard().getId())).isNull();
        harness.assertInGraveyard(player1, "Bag of Devouring");
    }

    @Test
    @DisplayName("A land animated as a creature is exiled when sacrificed")
    void exilesSacrificedLandThatWasAnimatedAsCreature() {
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfDevouring());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new LumberingFalls());
        harness.setLibrary(player1, List.of(new ParadiseDruid()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 1, 1, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        if (!gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }

        assertThat(gd.findExiledCard(land.getCard().getId())).isNotNull();
        assertThat(gd.findExiledCard(land.getCard().getId()).sourcePermanentId()).isEqualTo(bag.getId());
        harness.assertNotInGraveyard(player1, "Lumbering Falls");
        harness.assertInHand(player1, "Paradise Druid");
    }

    @Test
    @DisplayName("Sacrificing a token draws a card without triggering the exile ability")
    void sacrificedTokenIsNotExiled() {
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfDevouring());
        Card tokenCard = new ParadiseDruid();
        tokenCard.setToken(true);
        Permanent token = harness.addToBattlefieldAndReturn(player1, tokenCard);
        harness.setLibrary(player1, List.of(new OrazcaRelic()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        harness.assertInHand(player1, "Orazca Relic");
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(token);
        assertThat(gd.getCardsExiledByPermanent(bag.getId())).isEmpty();
    }

    @Test
    @DisplayName("The Bag can't be sacrificed to its own draw ability")
    void drawAbilityNeedsAnotherPermanent() {
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfDevouring());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bag);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("No more cards than the d10 result can be returned, and the rest stay in exile")
    void returnIsLimitedByTheRoll() {
        withRoll(1, () -> {
            Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfDevouring());
            Card first = sacrificeToBag(bag, new ParadiseDruid());
            Card second = sacrificeToBag(bag, new OrazcaRelic());

            activateReturn();

            assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                    List.of(first.getId(), second.getId())))
                    .isInstanceOf(IllegalStateException.class);
            harness.handleMultipleCardsChosen(player1, List.of(second.getId()));

            assertThat(gd.playerHands.get(player1.getId())).contains(second).doesNotContain(first);
            assertThat(gd.findExiledCard(first.getId())).isNotNull();
        });
    }

    @Test
    @DisplayName("Cards are returned to their owners' hands, not the hand of the player who sacrificed them")
    void returnsCardsToTheirOwnersHands() {
        withRoll(2, () -> {
            Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfDevouring());
            Card own = sacrificeToBag(bag, new OrazcaRelic());
            Permanent borrowed = harness.addToBattlefieldAndReturn(player1, new ParadiseDruid());
            setOwnerAndController(borrowed, player2, player1);
            activateDraw(bag);
            Card opponents = borrowed.getCard();
            assertThat(gd.findExiledCard(opponents.getId()).sourcePermanentId()).isEqualTo(bag.getId());

            activateReturn();
            harness.handleMultipleCardsChosen(player1, List.of(own.getId(), opponents.getId()));

            assertThat(gd.playerHands.get(player1.getId())).contains(own).doesNotContain(opponents);
            assertThat(gd.playerHands.get(player2.getId())).contains(opponents).doesNotContain(own);
        });
    }

    private Card sacrificeToBag(Permanent bag, Card card) {
        Permanent sacrificed = harness.addToBattlefieldAndReturn(player1, card);
        activateDraw(bag);
        return sacrificed.getCard();
    }

    /** Activates the draw ability while only one other permanent can be sacrificed, and resolves everything. */
    private void activateDraw(Permanent bag) {
        harness.setLibrary(player1, List.of(new ParadiseDruid()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, 0, null, null);
        resolveAllTriggers();
        bag.untap();
    }

    private void activateReturn() {
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    private void withRoll(int result, Runnable test) {
        RollDiceEffectHandler handler = GameTestEngineContext.get().getBean(RollDiceEffectHandler.class);
        Object original = ReflectionTestUtils.getField(handler, "diceRollService");
        ReflectionTestUtils.setField(handler, "diceRollService", new DiceRollService() {
            @Override
            public int roll(GameData gameData, int sides) {
                return result;
            }
        });
        try {
            test.run();
        } finally {
            ReflectionTestUtils.setField(handler, "diceRollService", original);
        }
    }
}
