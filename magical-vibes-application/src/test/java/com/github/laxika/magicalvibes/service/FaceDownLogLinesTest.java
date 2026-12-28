package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.a.ArgivianCavalier;
import com.github.laxika.magicalvibes.cards.c.ClaimOfErebos;
import com.github.laxika.magicalvibes.cards.e.ExaltedAngel;
import com.github.laxika.magicalvibes.cards.r.RealityRipple;
import com.github.laxika.magicalvibes.cards.s.StonewiseFortifier;
import com.github.laxika.magicalvibes.cards.v.VampireHexmage;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.networking.model.GameLogEntryView;
import com.github.laxika.magicalvibes.networking.model.GameLogSegmentView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.networking.service.GameLogViewFactory;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The engine's own log lines that name a face-down permanent: each is written with a reference, so its controller's
 * log names it (CR 708.5, 708.6) while every other player's log, and the line's public text, call it a face-down
 * permanent or card.
 */
@CardUsed({ArgivianCavalier.class, ClaimOfErebos.class, ExaltedAngel.class, RealityRipple.class,
        StonewiseFortifier.class, VampireHexmage.class})
@DisplayName("Log lines naming a face-down permanent")
class FaceDownLogLinesTest extends BaseCardTest {

    private static final String NAME = "Exalted Angel";

    private final GameLogViewFactory views = new GameLogViewFactory(new CardViewFactory());

    @Nested
    @DisplayName("Phasing")
    class Phasing {

        @Test
        @DisplayName("Its controller reads which face-down permanent phases out and in; the opponent doesn't")
        void phasingNamesItToItsController() {
            Permanent hidden = faceDownAngel();
            harness.setHand(player2, List.of(new RealityRipple()));
            harness.addMana(player2, ManaColor.BLUE, 2);
            harness.ensurePriority(player2);
            harness.castInstant(player2, 0, hidden.getId());
            harness.passBothPriorities();

            assertNamedToControllerOnly(line(" phases out."), "Exalted Angel phases out.",
                    "A face-down permanent phases out.");

            harness.forceActivePlayer(player1);
            harness.performUntapStep(player1);

            assertNamedToControllerOnly(line(" phases in."), "Exalted Angel phases in.",
                    "A face-down permanent phases in.");
        }
    }

    @Nested
    @DisplayName("Effects")
    class Effects {

        @Test
        @DisplayName("Removing its counters names it to its controller only")
        void counterRemovalNamesItToItsController() {
            Permanent hidden = faceDownAngel();
            hidden.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
            addCreatureReady(player2, new VampireHexmage());
            harness.ensurePriority(player2);
            harness.activateAbility(player2, 0, null, hidden.getId());
            harness.passBothPriorities();

            assertNamedToControllerOnly(line("removes all counters"),
                    "Vampire Hexmage removes all counters from Exalted Angel (1).",
                    "Vampire Hexmage removes all counters from a face-down permanent (1).");
        }

        @Test
        @DisplayName("A prevention shield aimed at it names it to its controller only")
        void preventionNamesItToItsController() {
            Permanent hidden = faceDownAngel();
            addCreatureReady(player2, new StonewiseFortifier());
            harness.addMana(player2, ManaColor.WHITE, 5);
            harness.ensurePriority(player2);
            harness.activateAbility(player2, 0, null, hidden.getId());
            harness.passBothPriorities();

            assertNamedToControllerOnly(line("is prevented this turn"),
                    "All damage that would be dealt to Stonewise Fortifier by Exalted Angel is prevented this turn.",
                    "All damage that would be dealt to Stonewise Fortifier by a face-down permanent is prevented "
                            + "this turn.");
        }
    }

    @Nested
    @DisplayName("Life and enlist")
    class LifeAndEnlist {

        @Test
        @DisplayName("A life loss from an ability it was granted names it as the source to its controller only")
        void lifeLossSourceNamesItToItsController() {
            Permanent hidden = faceDownAngel();
            harness.addToBattlefieldAndReturn(player1, new ClaimOfErebos()).setAttachedTo(hidden.getId());
            harness.addMana(player1, ManaColor.BLACK, 2);
            harness.ensurePriority(player1);
            harness.activateAbility(player1, 0, null, player2.getId());
            harness.passBothPriorities();

            GameLogEntry line = line("loses 2 life");
            assertThat(line.renderFor(player1.getId())).endsWith("loses 2 life (Exalted Angel).");
            assertThat(line.renderFor(player2.getId())).endsWith("loses 2 life (a face-down card).");
            assertHiddenFromOpponent(line);
        }

        @Test
        @DisplayName("Paying life for it and gaining life from it name it to its controller only")
        void lifePaymentAndGainNameItToItsController() {
            Permanent hidden = faceDownAngel();
            LifeSupport lifeSupport = GameTestEngineContext.get().getBean(LifeSupport.class);
            GameText source = GameText.of(FaceDownVisibility.ref(gd, hidden));

            harness.inMutationScope(() -> lifeSupport.applyLifePayment(gd, player1.getId(), 2, source));
            GameLogEntry payment = gd.gameLog.getLast();
            harness.inMutationScope(() -> lifeSupport.applyGainLife(gd, player1.getId(), 3, source,
                    hidden.getCard(), StackEntryType.ACTIVATED_ABILITY, player1.getId()));
            GameLogEntry gain = gd.gameLog.getLast();

            assertNamedToControllerOnly(payment, player1.getUsername() + " loses 2 life (Exalted Angel).",
                    player1.getUsername() + " loses 2 life (a face-down permanent).");
            assertNamedToControllerOnly(gain, player1.getUsername() + " gains 3 life from Exalted Angel.",
                    player1.getUsername() + " gains 3 life from a face-down permanent.");
        }

        @Test
        @DisplayName("Enlisting it names it to its controller only")
        void enlistNamesItToItsController() {
            addCreatureReady(player1, new ArgivianCavalier());
            Permanent hidden = faceDownAngel();

            declareAttackers(List.of(0));
            harness.handleMultiplePermanentsChosen(player1, List.of(hidden.getId()));

            assertNamedToControllerOnly(line(" to enlist "),
                    player1.getUsername() + " taps Exalted Angel to enlist Argivian Cavalier.",
                    player1.getUsername() + " taps a face-down permanent to enlist Argivian Cavalier.");
        }
    }

    /**
     * {@code line} reads {@code named} to the face-down permanent's controller, who is sent the card, and
     * {@code hidden} to the opponent and as its public text.
     */
    private void assertNamedToControllerOnly(GameLogEntry line, String named, String hidden) {
        assertThat(line.renderFor(player1.getId())).isEqualTo(named);
        assertThat(read(line, player1.getId()).segments())
                .anyMatch(segment -> segment.card() != null && NAME.equals(segment.card().name()));
        assertThat(line.renderFor(player2.getId())).isEqualTo(hidden);
        assertThat(line.plainText()).isEqualTo(hidden);
        assertHiddenFromOpponent(line);
    }

    private void assertHiddenFromOpponent(GameLogEntry line) {
        assertThat(line.plainText()).doesNotContain(NAME);
        assertThat(read(line, player2.getId()).segments())
                .noneMatch(segment -> segment.card() != null && NAME.equals(segment.card().name()))
                .extracting(GameLogSegmentView::text)
                .noneMatch(text -> text != null && text.contains(NAME));
    }

    /** The last log line whose public text contains {@code fragment}. */
    private GameLogEntry line(String fragment) {
        List<GameLogEntry> lines = gd.gameLog.stream().filter(entry -> entry.plainText().contains(fragment)).toList();
        assertThat(lines).as("a log line containing \"%s\"", fragment).isNotEmpty();
        return lines.getLast();
    }

    private Permanent faceDownAngel() {
        Permanent permanent = addCreatureReady(player1, new ExaltedAngel());
        permanent.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        return permanent;
    }

    private GameLogEntryView read(GameLogEntry line, UUID viewerId) {
        return views.createAll(List.of(line), viewerId, (card, view) -> view).getFirst();
    }
}
