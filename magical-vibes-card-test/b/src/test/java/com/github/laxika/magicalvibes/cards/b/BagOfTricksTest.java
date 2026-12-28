package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.PixieGuide;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.effect.normalfx.DiceRollService;
import com.github.laxika.magicalvibes.service.effect.normalfx.RollDiceEffectHandler;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BagOfTricks.class, BrazenDwarf.class, Forest.class, GrafdiggersCage.class, GrizzlyBears.class,
        PixieGuide.class})
class BagOfTricksTest extends BaseCardTest {

    private RollDiceEffectHandler effectHandler;
    private DiceRollService originalDiceRollService;

    @BeforeEach
    void captureDiceRollService() {
        effectHandler = GameTestEngineContext.get().getBean(RollDiceEffectHandler.class);
        originalDiceRollService = (DiceRollService) ReflectionTestUtils.getField(effectHandler, "diceRollService");
    }

    @AfterEach
    void restoreDiceRollService() {
        ReflectionTestUtils.setField(effectHandler, "diceRollService", originalDiceRollService);
    }

    @Test
    @DisplayName("Puts the creature card with mana value equal to the roll onto the battlefield")
    void rollsAndPutsCreatureWithMatchingManaValueOntoBattlefield() {
        ReflectionTestUtils.setField(effectHandler, "diceRollService", new FixedDiceRollService(2));
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfTricks());
        harness.setLibrary(player1, List.of(new Forest(), new GrizzlyBears(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(bag.isTapped()).isTrue();
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Forest", "Forest");
    }

    @Test
    @DisplayName("Puts the whole library back when no creature card matches the roll")
    void putsAllRevealedCardsOnBottomWhenNoCreatureMatchesTheRoll() {
        ReflectionTestUtils.setField(effectHandler, "diceRollService", new FixedDiceRollService(3));
        harness.addToBattlefieldAndReturn(player1, new BagOfTricks());
        harness.setLibrary(player1, List.of(new Forest(), new GrizzlyBears(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Forest", "Grizzly Bears", "Forest");
    }

    @Test
    @DisplayName("Skips a noncreature card with the right mana value and stops at the first matching creature card")
    void skipsMatchingNoncreatureAndStopsAtFirstMatchingCreature() {
        ReflectionTestUtils.setField(effectHandler, "diceRollService", new FixedDiceRollService(2));
        harness.addToBattlefield(player1, new BagOfTricks());
        BagOfTricks revealedArtifact = new BagOfTricks();
        Forest revealedLand = new Forest();
        GrizzlyBears firstCreature = new GrizzlyBears();
        GrizzlyBears secondCreature = new GrizzlyBears();
        Forest unrevealedLand = new Forest();
        harness.setLibrary(player1, List.of(revealedArtifact, revealedLand, firstCreature,
                secondCreature, unrevealedLand));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getId().equals(firstCreature.getId()))
                .hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().getId().equals(revealedArtifact.getId())
                        || permanent.getCard().getId().equals(secondCreature.getId()));
        List<Card> library = gd.playerDecks.get(player1.getId());
        assertThat(library).hasSize(4);
        assertThat(library.subList(0, 2)).containsExactly(secondCreature, unrevealedLand);
        assertThat(library.subList(2, 4)).containsExactlyInAnyOrder(revealedArtifact, revealedLand);
    }

    @Test
    @DisplayName("Does nothing with an empty library and leaves the opponent's library alone")
    void resolvesWithAnEmptyLibraryWithoutDrawingOrUsingOpponentsLibrary() {
        ReflectionTestUtils.setField(effectHandler, "diceRollService", new FixedDiceRollService(2));
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfTricks());
        harness.setLibrary(player1, List.of());
        GrizzlyBears opponentsCreature = new GrizzlyBears();
        harness.setLibrary(player2, List.of(opponentsCreature));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(bag.isTapped()).isTrue();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opponentsCreature);
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("With Pixie Guide, the creature card is found with the higher of two rolls")
    void usesTheRollThatWasNotIgnored() {
        FixedDiceRollService dice = new FixedDiceRollService(2, 4);
        ReflectionTestUtils.setField(dice, "gameQueryService", gqs);
        ReflectionTestUtils.setField(effectHandler, "diceRollService", dice);
        harness.addToBattlefield(player1, new BagOfTricks());
        harness.addToBattlefield(player1, new PixieGuide());
        GrizzlyBears lowerRollCreature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(lowerRollCreature));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(lowerRollCreature);
    }

    @Test
    @DisplayName("An ability that triggers on the roll waits until the creature is on the battlefield")
    void diceTriggerWaitsForTheWholeAbilityToResolve() {
        ReflectionTestUtils.setField(effectHandler, "diceRollService", new FixedDiceRollService(2));
        harness.addToBattlefield(player1, new BagOfTricks());
        harness.addToBattlefield(player1, new BrazenDwarf());
        harness.setLibrary(player1, List.of(new Forest(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertLife(player2, 20);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("With Grafdigger's Cage, the creature card stays in the library and the rest go to the bottom")
    void creatureThatCannotEnterStaysInTheLibrary() {
        ReflectionTestUtils.setField(effectHandler, "diceRollService", new FixedDiceRollService(2));
        harness.addToBattlefield(player1, new BagOfTricks());
        harness.addToBattlefield(player2, new GrafdiggersCage());
        Forest revealedLand = new Forest();
        GrizzlyBears creature = new GrizzlyBears();
        Forest unrevealedLand = new Forest();
        harness.setLibrary(player1, List.of(revealedLand, creature, unrevealedLand));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(creature, unrevealedLand, revealedLand);
    }

    /** Rolls the given results in order, repeating the last one. */
    private static final class FixedDiceRollService extends DiceRollService {

        private final int[] results;
        private int index;

        private FixedDiceRollService(int... results) {
            this.results = results;
        }

        @Override
        public int roll(GameData gameData, int sides) {
            assertThat(sides).isEqualTo(8);
            return results[Math.min(index++, results.length - 1)];
        }
    }
}
