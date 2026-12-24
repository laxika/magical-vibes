package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.testutil.Prevention;
import com.github.laxika.magicalvibes.cards.a.AnuridBarkripper;
import com.github.laxika.magicalvibes.cards.f.FledglingDragon;
import com.github.laxika.magicalvibes.cards.g.GoblinRaider;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IzzetCharm;
import com.github.laxika.magicalvibes.cards.l.LavaDart;
import com.github.laxika.magicalvibes.cards.s.SavannahLions;
import com.github.laxika.magicalvibes.cards.s.SuntailHawk;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnuridBarkripper.class, FledglingDragon.class, GoblinRaider.class, GrizzlyBears.class, IzzetCharm.class, LavaDart.class, PrismaticStrands.class, SavannahLions.class, SuntailHawk.class})
class PrismaticStrandsTest extends BaseCardTest {

    @Test
    @DisplayName("Choosing a color on resolution prevents damage from that color")
    void choosingColorOnResolutionPreventsMatchingDamage() {
        castAndChooseColor("RED");

        addCreatureReady(player1, new FledglingDragon());
        addCreatureReady(player1, new AnuridBarkripper());

        harness.setLife(player2, 20);
        declareAttackersAndPrepareBlockers(List.of(0, 1));
        gs.declareBlockers(gd, player2, List.of());
        resolveCombat();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Flashback taps an untapped white creature and exiles Prismatic Strands")
    void flashbackTapsWhiteCreatureAndExilesSpell() {
        Permanent hawk = addCreatureReady(player1, new SuntailHawk());
        harness.setGraveyard(player1, List.of(new PrismaticStrands()));

        harness.castFlashbackWithTapCost(player1, 0, List.of(hawk.getId()));

        assertThat(hawk.isTapped()).isTrue();
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "BLUE");

        harness.assertNotInGraveyard(player1, "Prismatic Strands");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Prismatic Strands"));
    }

    @Test
    @DisplayName("Flashback begun step by step asks which untapped white creature to tap")
    void flashbackNamingNoCreatureAsksWhichToTap() {
        Permanent hawk = addCreatureReady(player1, new SuntailHawk());
        Permanent other = addCreatureReady(player1, new SuntailHawk());
        harness.setGraveyard(player1, List.of(new PrismaticStrands()));

        harness.beginCast(player1, PlayCardRequest.forCard(0).flashback(true).build());

        harness.handleMultiplePermanentsChosen(player1, List.of(hawk.getId()));

        assertThat(hawk.isTapped()).isTrue();
        assertThat(other.isTapped()).isFalse();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Prismatic Strands"));
        harness.assertNotInGraveyard(player1, "Prismatic Strands");
    }

    @Test
    @DisplayName("Flashback cannot tap a nonwhite creature")
    void flashbackRequiresWhiteCreature() {
        Permanent barkripper = addCreatureReady(player1, new AnuridBarkripper());
        harness.setGraveyard(player1, List.of(new PrismaticStrands()));

        assertThatThrownBy(() -> harness.castFlashbackWithTapCost(player1, 0, List.of(barkripper.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Chosen-color prevention stops matching noncombat damage to players and creatures")
    void chosenColorPreventsMatchingNoncombatDamage() {
        castAndChooseColor("RED");

        Permanent targetCreature = addCreatureReady(player2, new SuntailHawk());
        harness.setHand(player1, List.of(new LavaDart(), new LavaDart()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.castInstant(player1, 0, targetCreature.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
        assertThat(targetCreature.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Flashback requires an untapped white creature controlled by the caster")
    void flashbackRequiresUntappedWhiteCreatureYouControl() {
        Permanent tappedHawk = addCreatureReady(player1, new SuntailHawk());
        tappedHawk.tap();
        Permanent opponentHawk = addCreatureReady(player2, new SuntailHawk());
        harness.setGraveyard(player1, List.of(new PrismaticStrands()));

        assertThatThrownBy(() -> harness.castFlashbackWithTapCost(player1, 0, List.of(tappedHawk.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.castFlashbackWithTapCost(player1, 0, List.of(opponentHawk.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(tappedHawk.isTapped()).isTrue();
        assertThat(opponentHawk.isTapped()).isFalse();
        harness.assertInGraveyard(player1, "Prismatic Strands");
    }

    @Test
    @DisplayName("Flashback can tap a summoning-sick white creature")
    void flashbackCanTapSummoningSickWhiteCreature() {
        Permanent hawk = harness.addToBattlefieldAndReturn(player1, new SuntailHawk());
        harness.setGraveyard(player1, List.of(new PrismaticStrands()));

        harness.castFlashbackWithTapCost(player1, 0, List.of(hawk.getId()));

        assertThat(hawk.isTapped()).isTrue();
        harness.passBothPriorities();
        harness.handleListChoice(player1, "GREEN");

        harness.assertNotInGraveyard(player1, "Prismatic Strands");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Prismatic Strands"));
    }

    private void castAndChooseColor(String color) {
        harness.castFromHand(player1, new PrismaticStrands(), "{2}{W}");
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, color);
    }

    @Test
    @DisplayName("Choosing a color on resolution prevents damage from that color")
    void choosingColorOnResolutionPreventsMatchingDamageJudReview() {
        castAndChooseColorForJudReview("RED");

        Permanent redAttacker = addCreatureReady(player1, new GoblinRaider());
        Permanent greenAttacker = addCreatureReady(player1, new GrizzlyBears());
        redAttacker.setAttacking(true);
        greenAttacker.setAttacking(true);

        harness.setLife(player2, 20);
        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(Prevention.sourceColors(gd)).containsExactly(CardColor.RED);
    }

    @Test
    @DisplayName("Flashback cannot tap a tapped white creature")
    void flashbackRequiresUntappedWhiteCreature() {
        Permanent lions = addCreatureReady(player1, new SavannahLions());
        lions.tap();
        harness.setGraveyard(player1, List.of(new PrismaticStrands()));

        assertThatThrownBy(() -> harness.castFlashbackWithTapCost(player1, 0, List.of(lions.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Flashback cannot tap a white creature another player controls")
    void flashbackRequiresCreatureYouControl() {
        Permanent lions = addCreatureReady(player2, new SavannahLions());
        harness.setGraveyard(player1, List.of(new PrismaticStrands()));

        assertThatThrownBy(() -> harness.castFlashbackWithTapCost(player1, 0, List.of(lions.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Prevents damage from either color of a multicolored source")
    void preventsDamageFromEitherColorOfMulticoloredSource() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castAndChooseColorForJudReview("BLUE");

        harness.setHand(player1, List.of(new IzzetCharm()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, 1, bears.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    private void castAndChooseColorForJudReview(String color) {
        castAndChooseColor(color);
    }

    @Test
    @DisplayName("Prevention applies to matching sources controlled by the opponent")
    void preventsOpponentsMatchingDamage() {
        castAndChooseColor("RED");
        Permanent hawk = harness.addToBattlefieldAndReturn(player1, new SuntailHawk());
        harness.setHand(player2, List.of(new LavaDart(), new LavaDart()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castInstant(player2, 0, player1.getId());
        harness.passBothPriorities();
        harness.castInstant(player2, 0, hawk.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertOnBattlefield(player1, "Suntail Hawk");
        assertThat(hawk.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Flashback establishes the same chosen-color damage prevention")
    void flashbackPreventsMatchingDamage() {
        Permanent hawk = harness.addToBattlefieldAndReturn(player1, new SuntailHawk());
        harness.setGraveyard(player1, List.of(new PrismaticStrands()));
        harness.castFlashbackWithTapCost(player1, 0, List.of(hawk.getId()));
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");

        harness.setHand(player2, List.of(new LavaDart()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Chosen-color prevention expires when the turn ends")
    void preventionExpiresAtEndOfTurn() {
        castAndChooseColor("RED");
        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player2, TurnStep.UPKEEP);

        harness.setHand(player2, List.of(new LavaDart()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 19);
    }
}
