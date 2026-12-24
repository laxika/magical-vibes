package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.cards.d.DarkRitual;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IdolOfEndurance;
import com.github.laxika.magicalvibes.cards.o.Omniscience;
import com.github.laxika.magicalvibes.cards.t.TemporalAperture;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.cast.CastCandidate;
import com.github.laxika.magicalvibes.service.cast.CastLegality;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Asking what a player could cast changes nothing of the game: the view, the AI's search and the engine ask it at any
 * time, any number of times. Compares the game by its values with a copy made before the question.
 */
@CardUsed({DarkRitual.class, GrizzlyBears.class, IdolOfEndurance.class, Omniscience.class, TemporalAperture.class})
@DisplayName("Cast availability changes nothing")
class CastAvailabilityChangesNothingTest extends BaseCardTest {

    private CastLegality castLegality;

    @BeforeEach
    void playerOnesTurn() {
        castLegality = GameTestEngineContext.get().getBean(CastLegality.class);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new GrizzlyBears()));
    }

    /** What player 1 could cast, once the game was found to be as it was before the question. */
    private List<CastOption> legalCasts() {
        harness.ensurePriority(player1);
        GameData before = gd.simulationCopy();

        List<CastOption> options = castLegality.legalCasts(gd, player1.getId(),
                gd.playerManaPools.get(player1.getId()));

        assertUnchangedSince(before);
        return options;
    }

    private void assertUnchangedSince(GameData before) {
        assertThat(SimulationCopyProbe.difference(gd, before, SimulationCopyCompletenessTest.EXCEPTIONS)).isNull();
    }

    private Card commander() {
        Card card = new Card();
        card.setName("Test Commander");
        card.setType(CardType.CREATURE);
        card.setSupertypes(Set.of(CardSupertype.LEGENDARY));
        card.setManaCost("{1}");
        card.setPower(2);
        card.setToughness(2);
        card.setOwnerId(player1.getId());
        card.freeze();
        gd.format = DeckFormat.COMMANDER;
        gd.makeCommander(player1.getId(), card);
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(card)));
        return card;
    }

    private static List<UUID> cardIds(List<CastOption> options) {
        return options.stream().map(CastOption::cardId).toList();
    }

    @Test
    @DisplayName("Judging a commander in the command zone, its tax included")
    void commander_inCommandZone() {
        Card commander = commander();
        gd.commanderTaxByCardId.put(commander.getId(), 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThat(cardIds(legalCasts())).doesNotContain(commander.getId());

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThat(cardIds(legalCasts())).contains(commander.getId());

        GameData before = gd.simulationCopy();
        assertThat(castLegality.cardAvailable(gd, new CastCandidate(player1.getId(), commander, Zone.COMMAND),
                gd.playerManaPools.get(player1.getId()), 0)).isTrue();
        assertUnchangedSince(before);
    }

    @Test
    @DisplayName("A commander isn't offered for the free cast Omniscience gives spells cast from hand")
    void commander_isNotCastFromHand() {
        Card commander = commander();
        harness.addToBattlefield(player1, new Omniscience());

        List<CastOption> options = legalCasts();

        assertThat(cardIds(options)).containsExactly(gd.playerHands.get(player1.getId()).getFirst().getId());
        assertThat(cardIds(options)).doesNotContain(commander.getId());
    }

    @Test
    @DisplayName("Judging a card a grant to cast one card exiled with its source covers")
    void cardExiledWithSource() {
        Card bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.castFromHand(player1, new IdolOfEndurance(), "{2}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        Card dead = new GrizzlyBears();
        gd.playerGraveyards.get(player1.getId()).add(dead);
        UUID idolId = gd.playerBattlefields.get(player1.getId()).getFirst().getId();
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        // Exiled with the Idol after the grant was made.
        gd.playerGraveyards.get(player1.getId()).remove(dead);
        gd.addToExile(player1.getId(), dead, idolId);

        assertThat(cardIds(legalCasts())).contains(dead.getId());
    }

    @Test
    @DisplayName("Judging a revealed top card that may be played for as long as it stays on top")
    void revealedTopCard() {
        Card ritual = new DarkRitual();
        harness.setLibrary(player1, List.of(ritual));
        harness.addToBattlefield(player1, new TemporalAperture());
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(cardIds(legalCasts())).contains(ritual.getId());

        gd.playerDecks.get(player1.getId()).addFirst(new GrizzlyBears());
        assertThat(cardIds(legalCasts())).doesNotContain(ritual.getId());
    }
}
