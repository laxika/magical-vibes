package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GreensideWatcher;
import com.github.laxika.magicalvibes.cards.p.PlatinumEmperion;
import com.github.laxika.magicalvibes.cards.p.PsychicStrike;
import com.github.laxika.magicalvibes.cards.w.WildwoodRebirth;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BasilicaScreecher.class, GreensideWatcher.class, PlatinumEmperion.class, PsychicStrike.class,
        WildwoodRebirth.class})
class BasilicaScreecherTest extends BaseCardTest {

    @Test
    @DisplayName("Casting a spell offers Extort and paying with white drains the opponent")
    void payingExtortWithWhiteDrainsOpponent() {
        harness.addToBattlefield(player1, new BasilicaScreecher());
        harness.setHand(player1, List.of(new GreensideWatcher()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castCreature(player1, 0);

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());

        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 19);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
    }

    @Test
    @DisplayName("Declining Extort spends no mana and changes no life totals")
    void decliningExtortDoesNothing() {
        harness.addToBattlefield(player1, new BasilicaScreecher());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castFromHand(player1, new GreensideWatcher(), "{1}{G}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
    }

    @Test
    @CardUsed({PsychicStrike.class})
    @DisplayName("Extort still resolves when the spell that triggered it is countered")
    void extortResolvesAfterTriggeringSpellIsCountered() {
        harness.addToBattlefield(player1, new BasilicaScreecher());
        harness.addMana(player1, ManaColor.WHITE, 1);
        var watcher = new GreensideWatcher();
        harness.castFromHand(player1, watcher, "{1}{G}");
        harness.setHand(player2, List.of(new PsychicStrike()));
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, watcher.getId());

        harness.assertInGraveyard(player1, "Greenside Watcher");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 19);
    }

    @Test
    @CardUsed({PlatinumEmperion.class})
    @DisplayName("Paying Extort gains no life when the opponent's life total can't change")
    void noLifeGainedWhenOpponentLosesNoLife() {
        harness.addToBattlefield(player1, new BasilicaScreecher());
        harness.addToBattlefield(player2, new PlatinumEmperion());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castFromHand(player1, new GreensideWatcher(), "{1}{G}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
    }

    @Test
    @DisplayName("Extort payment is not offered to a player who cannot pay it")
    void extortIsNotOfferedWithoutMana() {
        harness.addToBattlefield(player1, new BasilicaScreecher());
        harness.setHand(player1, List.of(new GreensideWatcher()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Basilica Screecher does not trigger for an opponent's spell")
    void opponentSpellDoesNotTriggerExtort() {
        harness.addToBattlefield(player1, new BasilicaScreecher());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new GreensideWatcher()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        harness.castCreature(player2, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Extort goes on the stack before its payment decision")
    void paymentDecisionWaitsForResolution() {
        harness.addToBattlefield(player1, new BasilicaScreecher());
        harness.setHand(player1, List.of(new GreensideWatcher()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).hasSize(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 19);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
    }

    @Test
    @DisplayName("Extort can be paid with black mana")
    void payingExtortWithBlackDrainsOpponent() {
        harness.addToBattlefield(player1, new BasilicaScreecher());
        harness.setHand(player1, List.of(new GreensideWatcher()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 19);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
    }

    @Test
    @DisplayName("Each Screecher offers a separate extort payment")
    void multipleScreechersTriggerSeparately() {
        harness.addToBattlefield(player1, new BasilicaScreecher());
        harness.addToBattlefield(player1, new BasilicaScreecher());
        harness.setHand(player1, List.of(new GreensideWatcher()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.assertLife(player1, 21);
        harness.assertLife(player2, 19);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 19);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
    }

    @Test
    @DisplayName("Casting Basilica Screecher does not trigger its own extort")
    void castingScreecherDoesNotTriggerItsOwnExtort() {
        harness.setHand(player1, List.of(new BasilicaScreecher()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castCreature(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Basilica Screecher");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
    }

    @Test
    @CardUsed({WildwoodRebirth.class})
    @DisplayName("Casting an instant also triggers extort")
    void instantSpellTriggersExtort() {
        harness.addToBattlefield(player1, new BasilicaScreecher());
        var creature = new GreensideWatcher();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new WildwoodRebirth()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castInstant(player1, 0, creature.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 19);
        harness.passBothPriorities();
        harness.assertInHand(player1, "Greenside Watcher");
    }
}
