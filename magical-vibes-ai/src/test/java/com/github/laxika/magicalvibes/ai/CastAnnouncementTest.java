package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.a.ArcLightning;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.c.CometStorm;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KolaghansCommand;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BeginCastRequest;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.spell.StoppedCastQuestion;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
@DisplayName("What an AI's cast announces answers the questions the engine asks about the spell")
class CastAnnouncementTest {

    private GameTestHarness harness;
    private Player player1;
    private Player player2;
    private GameData gd;

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        player1 = harness.getPlayer1();
        player2 = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
        harness.setHand(player2, List.of());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    /** Begins casting {@code card} from hand with {@code red} red mana more. */
    private void begin(Card card, int red) {
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.RED, red);
        new PlayCardRequestDispatchService(harness.getGameService())
                .beginCast(gd, player1, BeginCastRequest.fromHand(0));
    }

    private static CastAnnouncement announcing(List<Integer> modes, Integer x, List<UUID> targets,
                                               Map<UUID, Integer> division) {
        return new CastAnnouncement(modes, x, targets, division, null);
    }

    private InteractionAnswer answerOf(CastAnnouncement announced) {
        return announced.answer(StoppedCastQuestion.of(gd), gd.interaction.activeInteraction());
    }

    private void answerWith(CastAnnouncement announced) {
        harness.getGameService().handleInteractionAnswer(gd, player1, answerOf(announced));
    }

    @Test
    @CardUsed({KolaghansCommand.class, GrizzlyBears.class})
    @DisplayName("Chooses the modes one after the other, then the target of each")
    void answersModesAndTheirTargets() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.BLACK, 1);
        begin(new KolaghansCommand(), 2);
        CastAnnouncement announced = announcing(List.of(1, 3), null, List.of(player2.getId(), bears.getId()), null);

        for (int i = 0; i < 6 && gd.stack.isEmpty(); i++) {
            answerWith(announced);
        }

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getTargetIds()).containsExactly(player2.getId(), bears.getId()));
    }

    @Test
    @CardUsed({Blaze.class})
    @DisplayName("Announces the X decided, or the greatest one that can be paid when it is smaller")
    void answersX() {
        begin(new Blaze(), 4);

        assertThat(answerOf(announcing(null, 2, null, null))).isEqualTo(new InteractionAnswer.NumberChosen(2));
        assertThat(answerOf(announcing(null, 9, null, null))).isEqualTo(new InteractionAnswer.NumberChosen(3));
        assertThat(answerOf(announcing(null, null, null, null))).isNull();
    }

    @Test
    @CardUsed({CometStorm.class})
    @DisplayName("Doesn't pay a multikicker with the mana its X was planned with, and leaves it open without an X")
    void leavesOptionalManaCostsToX() {
        begin(new CometStorm(), 6);

        CastAnnouncement planned = announcing(null, 4, List.of(player2.getId()), null);
        for (int i = 0; i < 6 && gd.stack.isEmpty(); i++) {
            answerWith(planned);
        }

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getXValue()).isEqualTo(4);
            assertThat(entry.getTargetId()).isEqualTo(player2.getId());
        });
    }

    @Test
    @CardUsed({ArcLightning.class, GrizzlyBears.class})
    @DisplayName("Chooses the targets of a division and gives each its share")
    void answersADivision() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        begin(new ArcLightning(), 3);
        Map<UUID, Integer> division = Map.of(first.getId(), 2, second.getId(), 1);

        for (int i = 0; i < 6 && gd.stack.isEmpty(); i++) {
            answerWith(announcing(null, null, List.of(), division));
        }

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getDamageAssignments()).isEqualTo(division));
    }

    @Test
    @CardUsed({ArcLightning.class, GrizzlyBears.class})
    @DisplayName("Misses its target when the spell must have one and offers none of those decided")
    void missesATargetNotOffered() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        begin(new ArcLightning(), 3);
        StoppedCastQuestion question = StoppedCastQuestion.of(gd);
        PendingInteraction asked = gd.interaction.activeInteraction();

        CastAnnouncement gone = announcing(null, null, List.of(), Map.of(UUID.randomUUID(), 3));
        assertThat(gone.missesTarget(question, asked)).isTrue();
        assertThat(gone.answer(question, asked)).isNull();
        assertThat(announcing(null, null, List.of(), Map.of(bears.getId(), 3)).missesTarget(question, asked)).isFalse();
        assertThat(announcing(null, null, List.of(), null).missesTarget(question, asked)).isFalse();
    }
}
