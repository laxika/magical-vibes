package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardPrinting;
import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SavannahLions;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ConjureCandidates;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ExpansiveReapplication.class, GrizzlyBears.class, Cancel.class, SavannahLions.class})
class ExpansiveReapplicationTest extends BaseCardTest {

    private ConjureCandidates conjureCandidates;

    /**
     * The conjured creature is chosen at random from every creature with the right mana value, and a random
     * one-drop can die to zero toughness or bring tokens and triggers with it, so mana value 1 is pinned to a
     * vanilla creature.
     */
    @BeforeEach
    void pinConjuredCreature() {
        conjureCandidates = ConjureCandidates.pinning().pin(CardType.CREATURE, 1, new CardPrinting("9ED", "41",
                SavannahLions.class.getName(), "SavannahLions", false, SavannahLions::new));
    }

    @AfterEach
    void restoreConjuredCreatures() {
        conjureCandidates.restore();
    }

    @Test
    @DisplayName("Counters the target spell and conjures a creature with mana value X")
    void countersTargetSpellAndConjuresPermanentCreatureWithMatchingManaValue() {
        GrizzlyBears bears = castTargetSpell();

        harness.castInstant(player1, 0, 1, bears.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .singleElement()
                .satisfies(permanent -> {
                    assertThat(permanent.getCard().hasType(CardType.CREATURE)).isTrue();
                    assertThat(permanent.getCard().getManaValue()).isEqualTo(1);
                });
    }

    @Test
    @DisplayName("Cannot be cast with X of 0")
    void cannotCastWithZeroX() {
        GrizzlyBears bears = castTargetSpell();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("X must be at least 1");
    }

    @Test
    @DisplayName("Cannot target a player")
    void cannotTargetAPlayer() {
        harness.setHand(player1, List.of(new ExpansiveReapplication()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, 1, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private GrizzlyBears castTargetSpell() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.castFromHand(player1, bears, "{1}{G}");
        harness.setHand(player1, List.of(new ExpansiveReapplication()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        return bears;
    }

    @Test
    @DisplayName("Conjures the creature for its controller when it counters an opponent's spell")
    void conjuresForItsControllerWhenCounteringOpponentsSpell() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, bears, "{1}{G}");
        harness.setHand(player1, List.of(new ExpansiveReapplication()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0, 1, bears.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .singleElement()
                .satisfies(permanent -> {
                    assertThat(permanent.getCard().hasType(CardType.CREATURE)).isTrue();
                    assertThat(permanent.getCard().getManaValue()).isEqualTo(1);
                    assertThat(permanent.getCard().getOwnerId()).isEqualTo(player1.getId());
                });
    }

    @Test
    @DisplayName("Does nothing when its target spell has already been countered")
    void doesNotConjureWhenTargetSpellHasAlreadyBeenCountered() {
        GrizzlyBears bears = castTargetSpell();
        harness.castInstant(player1, 0, 1, bears.getId());
        harness.setHand(player2, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castInstant(player2, 0, bears.getId());

        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Expansive Reapplication");
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }
}
