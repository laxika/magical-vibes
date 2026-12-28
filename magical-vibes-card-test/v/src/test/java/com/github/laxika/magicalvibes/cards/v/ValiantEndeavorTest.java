package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.PixieGuide;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.effect.normalfx.DiceRollService;
import com.github.laxika.magicalvibes.service.effect.normalfx.RollTwoDiceChooseOneEffectHandler;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ValiantEndeavor.class, PixieGuide.class, AirElemental.class, GrizzlyBears.class})
class ValiantEndeavorTest extends BaseCardTest {

    private RollTwoDiceChooseOneEffectHandler effectHandler;
    private DiceRollService originalDiceRollService;

    @BeforeEach
    void captureDiceRollService() {
        effectHandler = GameTestEngineContext.get().getBean(RollTwoDiceChooseOneEffectHandler.class);
        originalDiceRollService = (DiceRollService) ReflectionTestUtils.getField(effectHandler, "diceRollService");
    }

    @AfterEach
    void restoreDiceRollService() {
        ReflectionTestUtils.setField(effectHandler, "diceRollService", originalDiceRollService);
    }

    @Test
    @DisplayName("Choosing first roll destroys creatures at least that power and creates the other number of knights")
    void choosingFirstRollDestroysCreaturesAtLeastThatPowerAndCreatesTheOtherNumberOfKnights() {
        castWithRolls(4, 2);

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.options()).containsExactly("4", "2");

        harness.handleListChoice(player1, "4");

        assertThat(countPermanents(player1, "Knight")).isEqualTo(2);
        assertThat(countPermanents(player2, "Air Elemental")).isZero();
        assertThat(countPermanents(player2, "Grizzly Bears")).isEqualTo(1);
    }

    @Test
    @DisplayName("Choosing second roll uses the first roll for knight count")
    void choosingSecondRollUsesTheFirstRollForKnightCount() {
        castWithRolls(2, 4);

        harness.handleListChoice(player1, "4");

        assertThat(countPermanents(player1, "Knight")).isEqualTo(2);
        assertThat(countPermanents(player2, "Air Elemental")).isZero();
        assertThat(countPermanents(player2, "Grizzly Bears")).isEqualTo(1);
    }

    @Test
    @DisplayName("Equal rolls resolve without a choice")
    void equalRollsResolveWithoutAChoice() {
        castWithRolls(3, 3);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(countPermanents(player1, "Knight")).isEqualTo(3);
        assertThat(countPermanents(player2, "Air Elemental")).isZero();
        assertThat(countPermanents(player2, "Grizzly Bears")).isEqualTo(1);
    }

    @Test
    @DisplayName("Low threshold destroys both players creatures before creating knights")
    void lowThresholdDestroysBothPlayersCreaturesBeforeCreatingKnights() {
        harness.addToBattlefield(player1, new AirElemental());
        harness.addToBattlefield(player1, new GrizzlyBears());
        castWithRolls(2, 6);

        harness.handleListChoice(player1, "2");

        harness.assertInGraveyard(player1, "Air Elemental");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Air Elemental");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(countPermanents(player1, "Knight")).isEqualTo(6);
        assertThat(countPermanents(player2, "Knight")).isZero();
        var knight = findPermanent(player1, "Knight");
        assertThat(knight.getCard().isToken()).isTrue();
        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, knight)).isEqualTo(2);
        assertThat(knight.getCard().getColors()).containsExactly(CardColor.WHITE);
        assertThat(knight.getCard().getSubtypes()).contains(CardSubtype.KNIGHT);
        assertThat(knight.getCard().getKeywords()).contains(Keyword.VIGILANCE);
    }

    @Test
    @DisplayName("Creates knights even when no creatures meet the threshold")
    void createsKnightsEvenWhenNoCreaturesMeetTheThreshold() {
        castWithRolls(6, 1);

        harness.handleListChoice(player1, "6");

        harness.assertOnBattlefield(player2, "Air Elemental");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(countPermanents(player1, "Knight")).isEqualTo(1);
    }

    @Test
    @DisplayName("Uses current power including counters")
    void usesCurrentPowerIncludingCounters() {
        var bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        castWithRolls(4, 1);

        harness.handleListChoice(player1, "4");

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(countPermanents(player1, "Knight")).isEqualTo(1);
    }
    private void castWithRolls(int... rolls) {
        FixedDiceRollService dice = new FixedDiceRollService(rolls);
        ReflectionTestUtils.setField(dice, "gameQueryService", gqs);
        ReflectionTestUtils.setField(effectHandler, "diceRollService", dice);
        harness.addToBattlefield(player2, new AirElemental());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.castFromHand(player1, new ValiantEndeavor(), "{4}{W}{W}");
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Pixie Guide adds one die to the two-die roll and the lowest of the three is ignored")
    void pixieGuideAddsOneDieToTheWholeRoll() {
        harness.addToBattlefield(player1, new PixieGuide());
        castWithRolls(4, 2, 6);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("4", "6");
        harness.handleListChoice(player1, "6");

        assertThat(countPermanents(player1, "Knight")).isEqualTo(4);
    }

    private static final class FixedDiceRollService extends DiceRollService {

        private final int[] results;
        private int index;

        private FixedDiceRollService(int... results) {
            this.results = results;
        }

        @Override
        public int roll(GameData gameData, int sides) {
            return results[Math.min(index++, results.length - 1)];
        }
    }
}
