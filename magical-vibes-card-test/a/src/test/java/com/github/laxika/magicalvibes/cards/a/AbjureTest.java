package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FugitiveWizard;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.PsychicVortex;
import com.github.laxika.magicalvibes.cards.s.Scragnoth;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Abjure.class, FugitiveWizard.class, GrizzlyBears.class, PsychicVortex.class, Scragnoth.class,
        Shock.class})
class AbjureTest extends BaseCardTest {

    @Test
    @DisplayName("Can sacrifice a blue noncreature permanent")
    void canSacrificeBlueNoncreaturePermanent() {
        Shock shock = new Shock();
        harness.setHand(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);
        Permanent enchantment = harness.addToBattlefieldAndReturn(player2, new PsychicVortex());
        harness.setHand(player2, List.of(new Abjure()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passPriority(player1);
        harness.castInstantWithSacrifice(player2, 0, shock.getId(), enchantment.getId());

        harness.assertNotOnBattlefield(player2, "Psychic Vortex");
        harness.assertInGraveyard(player2, "Psychic Vortex");
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Shock");
        harness.assertInGraveyard(player2, "Abjure");
        harness.assertLife(player2, 20);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can counter a spell controlled by its own caster")
    void canCounterOwnSpell() {
        Shock shock = new Shock();
        harness.setHand(player1, List.of(shock, new Abjure()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        Permanent wizard = harness.addToBattlefieldAndReturn(player1, new FugitiveWizard());

        harness.castInstant(player1, 0, player2.getId());
        harness.castInstantWithSacrifice(player1, 0, shock.getId(), wizard.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Fugitive Wizard");
        harness.assertInGraveyard(player1, "Shock");
        harness.assertInGraveyard(player1, "Abjure");
        harness.assertLife(player2, 20);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Sacrifices a blue permanent and counters the target spell")
    void sacrificesBluePermanentAndCountersSpell() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);

        Permanent wizard = harness.addToBattlefieldAndReturn(player2, new FugitiveWizard());
        harness.setHand(player2, List.of(new Abjure()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstantWithSacrifice(player2, 0, bears.getId(), wizard.getId());

        harness.assertNotOnBattlefield(player2, "Fugitive Wizard");
        harness.assertInGraveyard(player2, "Fugitive Wizard");

        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.stack).noneMatch(se -> se.getCard().getName().equals("Grizzly Bears"));
        harness.assertInGraveyard(player2, "Abjure");
    }

    @Test
    @DisplayName("Cannot cast without a permanent to sacrifice")
    void cannotCastWithoutSacrifice() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.setHand(player2, List.of(new Abjure()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castInstantWithSacrifice(player2, 0, bears.getId(), null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot sacrifice a nonblue permanent")
    void cannotSacrificeNonbluePermanent() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);

        Permanent greenCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new Abjure()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        assertThatThrownBy(() ->
                harness.castInstantWithSacrifice(player2, 0, bears.getId(), greenCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot sacrifice an opponent's blue permanent")
    void cannotSacrificeOpponentsBluePermanent() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);

        Permanent opponentWizard = harness.addToBattlefieldAndReturn(player1, new FugitiveWizard());
        harness.setHand(player2, List.of(new Abjure()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        assertThatThrownBy(() ->
                harness.castInstantWithSacrifice(player2, 0, bears.getId(), opponentWizard.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot sacrifice more than one blue permanent")
    void cannotSacrificeMoreThanOnePermanent() {
        Permanent wizard = harness.addToBattlefieldAndReturn(player2, new FugitiveWizard());
        Permanent enchantment = harness.addToBattlefieldAndReturn(player2, new PsychicVortex());
        Shock shock = new Shock();
        harness.setHand(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player2, List.of(new Abjure()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castInstantWithSacrifices(player2, 0, shock.getId(),
                List.of(wizard.getId(), enchantment.getId())))
                .isInstanceOf(IllegalArgumentException.class);
        harness.assertOnBattlefield(player2, "Fugitive Wizard");
        harness.assertOnBattlefield(player2, "Psychic Vortex");
        harness.assertInHand(player2, "Abjure");
    }

    @Test
    @DisplayName("Can target a spell that can't be countered, which still resolves after the sacrifice is paid")
    void uncounterableSpellStillResolves() {
        Permanent wizard = harness.addToBattlefieldAndReturn(player2, new FugitiveWizard());
        Scragnoth scragnoth = new Scragnoth();
        harness.setHand(player1, List.of(scragnoth));
        harness.addMana(player1, ManaColor.GREEN, 5);
        harness.setHand(player2, List.of(new Abjure()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstantWithSacrifice(player2, 0, scragnoth.getId(), wizard.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Fugitive Wizard");
        harness.assertInGraveyard(player2, "Abjure");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Scragnoth");
    }

    @Test
    @DisplayName("Counters a noncreature spell")
    void countersNoncreatureSpell() {
        Permanent wizard = harness.addToBattlefieldAndReturn(player2, new FugitiveWizard());
        Shock shock = new Shock();
        harness.setHand(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.setHand(player2, List.of(new Abjure()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passPriority(player1);
        harness.castInstantWithSacrifice(player2, 0, shock.getId(), wizard.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Shock");
        harness.assertInGraveyard(player2, "Abjure");
        assertThat(gd.stack).noneMatch(se -> se.getCard().getName().equals("Shock"));
    }
}
