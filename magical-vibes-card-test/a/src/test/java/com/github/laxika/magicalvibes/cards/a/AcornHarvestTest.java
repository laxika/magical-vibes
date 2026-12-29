package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AcornHarvest.class, Counterspell.class})
class AcornHarvestTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Acorn Harvest creates two 1/1 green Squirrel tokens")
    void createsTwoSquirrelTokens() {
        harness.castFromHand(player1, new AcornHarvest(), "{3}{G}");
        harness.passBothPriorities();

        List<Permanent> squirrels = findPermanents(player1, "Squirrel");
        assertThat(squirrels).hasSize(2);
        assertThat(squirrels).allSatisfy(squirrel -> {
            assertThat(squirrel.getCard().getPower()).isEqualTo(1);
            assertThat(squirrel.getCard().getToughness()).isEqualTo(1);
            assertThat(squirrel.getCard().getColor()).isEqualTo(CardColor.GREEN);
            assertThat(squirrel.getCard().getSubtypes()).contains(CardSubtype.SQUIRREL);
            assertThat(squirrel.getCard().isToken()).isTrue();
        });
    }

    @Test
    @DisplayName("A normally cast Acorn Harvest can be flashed back once from its graveyard")
    void normalCastThenFlashback() {
        harness.castFromHand(player1, new AcornHarvest(), "{3}{G}");
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertInGraveyard(player1, "Acorn Harvest");
        assertThat(findPermanents(player1, "Squirrel")).hasSize(2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFlashback(player1, 0);

        harness.assertLife(player1, 17);
        harness.assertNotInGraveyard(player1, "Acorn Harvest");
        assertThat(findPermanents(player1, "Squirrel")).hasSize(2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();

        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Squirrel")).hasSize(4);
        harness.assertLife(player1, 17);
        harness.assertNotInGraveyard(player1, "Acorn Harvest");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .singleElement().satisfies(card -> assertThat(card.getName()).isEqualTo("Acorn Harvest"));
    }

    @Test
    @DisplayName("Flashback creates Squirrels, pays 3 life, and exiles Acorn Harvest")
    void flashbackCreatesSquirrelsPaysLifeAndExiles() {
        harness.setGraveyard(player1, List.of(new AcornHarvest()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castFlashback(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Squirrel")).hasSize(2);
        harness.assertLife(player1, 17);
        harness.assertNotInGraveyard(player1, "Acorn Harvest");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Acorn Harvest"));
    }

    @Test
    @DisplayName("A countered flashback cast is exiled, makes no Squirrels and keeps the life paid")
    void counteredFlashbackIsExiled() {
        harness.setGraveyard(player1, List.of(new AcornHarvest()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castFlashback(player1, 0);
        harness.castAndResolveInstant(player2, 0, gd.stack.getFirst().getCard().getId());

        assertThat(gd.stack).isEmpty();
        assertThat(findPermanents(player1, "Squirrel")).isEmpty();
        harness.assertLife(player1, 17);
        harness.assertNotInGraveyard(player1, "Acorn Harvest");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .singleElement().satisfies(card -> assertThat(card.getName()).isEqualTo("Acorn Harvest"));
    }

    @Test
    @DisplayName("Flashback still requires sorcery timing and pays no life when refused")
    void flashbackCannotBeCastDuringUpkeep() {
        harness.setGraveyard(player1, List.of(new AcornHarvest()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertLife(player1, 20);
        harness.assertInGraveyard(player1, "Acorn Harvest");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Flashback cannot be cast when its life cost cannot be paid")
    void flashbackCannotBeCastWithoutEnoughLife() {
        harness.setLife(player1, 2);
        harness.setGraveyard(player1, List.of(new AcornHarvest()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough life to pay 3 life (have 2)");
        harness.assertLife(player1, 2);
        harness.assertInGraveyard(player1, "Acorn Harvest");
        assertThat(findPermanents(player1, "Squirrel")).isEmpty();
    }
}
