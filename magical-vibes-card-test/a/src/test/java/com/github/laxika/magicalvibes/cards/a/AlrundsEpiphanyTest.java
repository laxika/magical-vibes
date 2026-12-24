package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.s.SawItComing;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.github.laxika.magicalvibes.testutil.ExtraTurnFixtures.extraTurnPlayers;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlrundsEpiphany.class, SawItComing.class})
class AlrundsEpiphanyTest extends BaseCardTest {

    @Test
    @DisplayName("Creates two flying Bird tokens, takes an extra turn, and is exiled")
    void resolvesItsEffects() {
        AlrundsEpiphany epiphany = new AlrundsEpiphany();
        harness.setHand(player1, List.of(epiphany));
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveSorcery(player1, 0, 0);

        List<Permanent> birds = findPermanents(player1, "Bird");
        assertThat(birds).hasSize(2);
        assertThat(birds).allSatisfy(bird -> {
            assertThat(bird.getCard().getColor()).isEqualTo(CardColor.BLUE);
            assertThat(bird.getCard().getSubtypes()).containsExactly(CardSubtype.BIRD);
            assertThat(gqs.getEffectivePower(gd, bird)).isEqualTo(1);
            assertThat(gqs.getEffectiveToughness(gd, bird)).isEqualTo(1);
            assertThat(gqs.hasKeyword(gd, bird, Keyword.FLYING)).isTrue();
        });
        assertThat(extraTurnPlayers(gd)).containsExactly(player1.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(epiphany.getId()));
        harness.assertNotInGraveyard(player1, "Alrund's Epiphany");
    }

    @Test
    @DisplayName("Can be foretold and cast for its foretell cost on a later turn")
    void foretellsAndCastsOnLaterTurn() {
        AlrundsEpiphany epiphany = new AlrundsEpiphany();
        harness.setHand(player1, List.of(epiphany));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.foretell(player1, 0);

        ExiledCardEntry entry = gd.findExiledCard(epiphany.getId());
        assertThat(entry).isNotNull();
        assertThat(entry.faceDown()).isTrue();

        gd.turnNumber++;
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castFromExile(player1, epiphany.getId());
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Bird")).hasSize(2);
        assertThat(extraTurnPlayers(gd)).containsExactly(player1.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(epiphany.getId()));
    }

    @Test
    @DisplayName("Cannot cast a foretold Epiphany during the turn it was foretold")
    void cannotCastOnForetellTurn() {
        AlrundsEpiphany epiphany = new AlrundsEpiphany();
        harness.setHand(player1, List.of(epiphany));
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.foretell(player1, 0);

        assertThatThrownBy(() -> harness.castFromExile(player1, epiphany.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.findExiledCard(epiphany.getId()).faceDown()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(findPermanents(player1, "Bird")).isEmpty();
        assertThat(gd.extraTurns).isEmpty();
    }

    @Test
    @DisplayName("An Epiphany foretold in response to another can be cast during the extra turn, and turn order then resumes")
    void foretoldInResponseIsCastDuringExtraTurn() {
        AlrundsEpiphany first = new AlrundsEpiphany();
        AlrundsEpiphany second = new AlrundsEpiphany();
        harness.setHand(player1, List.of(first, second));
        harness.addMana(player1, ManaColor.COLORLESS, 7);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castSorcery(player1, 0, 0);

        harness.foretell(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.findExiledCard(second.getId()).faceDown()).isTrue();
        harness.passBothPriorities();
        assertThat(extraTurnPlayers(gd)).containsExactly(player1.getId());

        advanceTurn();
        assertThat(gd.activePlayerId).isEqualTo(player1.getId());
        assertThat(gd.extraTurns).isEmpty();
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castFromExile(player1, second.getId());
        harness.passBothPriorities();
        assertThat(findPermanents(player1, "Bird")).hasSize(4);

        advanceTurn();
        assertThat(gd.activePlayerId).isEqualTo(player1.getId());
        advanceTurn();
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("A foretold Epiphany that resolves is exiled face up and can't be cast for its foretell cost again")
    void resolvedForetoldSpellIsNoLongerForetold() {
        AlrundsEpiphany epiphany = new AlrundsEpiphany();
        harness.setHand(player1, List.of(epiphany));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.foretell(player1, 0);
        gd.turnNumber++;
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castFromExile(player1, epiphany.getId());
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(epiphany.getId()).faceDown()).isFalse();

        gd.turnNumber++;
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.BLUE, 2);
        assertThatThrownBy(() -> harness.castFromExile(player1, epiphany.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(findPermanents(player1, "Bird")).hasSize(2);
    }

    @Test
    @DisplayName("A foretold Epiphany keeps sorcery timing and can't be cast during the opponent's turn")
    void cannotCastForetoldCardOnOpponentsTurn() {
        AlrundsEpiphany epiphany = new AlrundsEpiphany();
        harness.setHand(player1, List.of(epiphany));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.foretell(player1, 0);

        advanceTurn();
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.passPriority(player2);

        assertThatThrownBy(() -> harness.castFromExile(player1, epiphany.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(epiphany.getId()).faceDown()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    private void advanceTurn() {
        harness.forceStep(TurnStep.CLEANUP);
        harness.passUntil(TurnStep.PRECOMBAT_MAIN);
    }

    @Test
    @DisplayName("A countered foretold Epiphany goes to the graveyard without tokens or an extra turn")
    void counteredForetoldSpellDoesNotResolve() {
        AlrundsEpiphany epiphany = new AlrundsEpiphany();
        harness.setHand(player1, List.of(epiphany));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.foretell(player1, 0);
        gd.turnNumber++;
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.setHand(player2, List.of(new SawItComing()));
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castFromExile(player1, epiphany.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, epiphany.getId());

        harness.assertInGraveyard(player1, "Alrund's Epiphany");
        assertThat(gd.findExiledCard(epiphany.getId())).isNull();
        assertThat(findPermanents(player1, "Bird")).isEmpty();
        assertThat(gd.extraTurns).isEmpty();
        assertThat(gd.stack).isEmpty();
    }
}
