package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DragonFodder;
import com.github.laxika.magicalvibes.cards.g.GlazeFiend;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.OpenTheVaults;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AuthorityOfTheConsuls.class, GrizzlyBears.class, DragonFodder.class, GlazeFiend.class,
        OpenTheVaults.class})
class AuthorityOfTheConsulsTest extends BaseCardTest {

    @Test
    @DisplayName("Opponent's creatures enter tapped and Authority's controller gains life")
    void opponentsCreaturesEnterTappedAndGainLife() {
        harness.addToBattlefield(player1, new AuthorityOfTheConsuls());
        harness.setLife(player1, 20);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent bears = findPermanent(player2, "Grizzly Bears");
        assertThat(bears.isTapped()).isTrue();
        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("Controller's creatures enter untapped and do not cause life gain")
    void controllersCreaturesEnterUntappedWithoutLifeGain() {
        harness.addToBattlefield(player1, new AuthorityOfTheConsuls());
        harness.setLife(player1, 20);

        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(bears.isTapped()).isFalse();
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Life gain waits for the trigger to resolve")
    void lifeGainUsesTheStack() {
        harness.addToBattlefield(player1, new AuthorityOfTheConsuls());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        Permanent bears = harness.enterBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(bears.isTapped()).isTrue();
        harness.assertLife(player1, 20);
        harness.passBothPriorities();
        harness.assertLife(player1, 21);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Each Authority gains life independently for the same creature")
    void multipleAuthoritiesEachTrigger() {
        harness.addToBattlefield(player1, new AuthorityOfTheConsuls());
        harness.addToBattlefield(player1, new AuthorityOfTheConsuls());
        harness.setLife(player1, 20);

        Permanent bears = harness.enterBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(bears.isTapped()).isTrue();
        harness.passBothPriorities();
        harness.assertLife(player1, 21);
        harness.passBothPriorities();
        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("Opponent's noncreature permanents enter untapped without life gain")
    void noncreaturePermanentDoesNotTrigger() {
        harness.addToBattlefield(player1, new AuthorityOfTheConsuls());
        harness.setLife(player1, 20);

        Permanent authority = harness.enterBattlefieldAndReturn(player2, new AuthorityOfTheConsuls());

        assertThat(authority.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Each creature token an opponent creates enters tapped and gains 1 life")
    void opponentsTokensEnterTappedAndEachTrigger() {
        harness.addToBattlefield(player1, new AuthorityOfTheConsuls());
        harness.setLife(player1, 20);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player2, new DragonFodder(), "{1}{R}");
        harness.passBothPriorities();

        assertThat(findPermanents(player2, "Goblin")).hasSize(2).allMatch(Permanent::isTapped);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.assertLife(player1, 21);
        harness.passBothPriorities();
        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("A creature entering at the same time as Authority enters untapped but still causes life gain")
    void simultaneouslyEnteringCreatureIsUntappedButTriggers() {
        harness.setLife(player1, 20);
        harness.setGraveyard(player1, List.of(new AuthorityOfTheConsuls()));
        harness.setGraveyard(player2, List.of(new GlazeFiend()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castFromHand(player1, new OpenTheVaults(), "{4}{W}{W}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Authority of the Consuls");
        assertThat(findPermanent(player2, "Glaze Fiend").isTapped()).isFalse();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("Authority entering does not affect creatures already on the battlefield")
    void existingCreaturesAreUnaffected() {
        harness.setLife(player1, 20);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.enterBattlefieldAndReturn(player1, new AuthorityOfTheConsuls());

        assertThat(bears.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
    }
}
