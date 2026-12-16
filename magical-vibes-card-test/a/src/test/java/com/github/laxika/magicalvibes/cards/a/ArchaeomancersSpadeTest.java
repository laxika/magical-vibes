package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.v.VexyrIchTekiksHeir;
import com.github.laxika.magicalvibes.cards.f.FlaringPain;
import com.github.laxika.magicalvibes.cards.c.CosisTrickster;
import com.github.laxika.magicalvibes.cards.s.ShivanDragon;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({VexyrIchTekiksHeir.class, ArchaeomancersSpade.class, FlaringPain.class, ThinkTwice.class, Shock.class,
        CosisTrickster.class, ShivanDragon.class})
class ArchaeomancersSpadeTest extends BaseCardTest {

    @Test
    void seeksTwoFlashbackCardsIntoTheGraveyard() {
        FlaringPain flaringPain = new FlaringPain();
        ThinkTwice thinkTwice = new ThinkTwice();
        Shock shock = new Shock();
        harness.setHand(player1, List.of(new ArchaeomancersSpade()));
        harness.setLibrary(player1, List.of(flaringPain, shock, thinkTwice));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .containsExactlyInAnyOrder(flaringPain, thinkTwice);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(shock);
    }

    @Test
    void addsRedAndWhiteManaRestrictedToSpellsCastFromOutsideTheHand() {
        harness.addToBattlefield(player1, new ArchaeomancersSpade());
        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.NonHandSpells.class::isInstance, ManaColor.RED))
                .isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.NonHandSpells.class::isInstance, ManaColor.WHITE))
                .isEqualTo(1);
    }

    @Test
    void restrictedManaCannotPayForHandSpellButCanPayForFlashback() {
        harness.addToBattlefield(player1, new ArchaeomancersSpade());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.setHand(player1, List.of(new FlaringPain()));

        assertThatThrownBy(() -> harness.castInstant(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        FlaringPain flaringPain = new FlaringPain();
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(flaringPain));
        harness.castAndResolveFlashback(player1, 0, null);

        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.NonHandSpells.class::isInstance, ManaColor.RED))
                .isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.NonHandSpells.class::isInstance, ManaColor.WHITE))
                .isEqualTo(1);
    }

    @Test
    void seeksTheOnlyFlashbackCardWhenFewerThanTwoAreAvailable() {
        FlaringPain flaringPain = new FlaringPain();
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(shock, flaringPain));

        harness.enterBattlefieldAndReturn(player1, new ArchaeomancersSpade());
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(flaringPain);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(shock);
    }

    @Test
    void doesNotPutNonFlashbackCardsIntoTheGraveyard() {
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(shock));

        harness.enterBattlefieldAndReturn(player1, new ArchaeomancersSpade());
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(shock);
    }

    @Test
    void seekingDoesNotTriggerOpponentShuffleAbilities() {
        harness.addToBattlefield(player2, new CosisTrickster());
        harness.setLibrary(player1, List.of(new FlaringPain(), new ThinkTwice(), new Shock()));

        harness.enterBattlefieldAndReturn(player1, new ArchaeomancersSpade());
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
    }

    @Test
    void manaCanPayForActivatedAbilities() {
        harness.addToBattlefield(player1, new ArchaeomancersSpade());
        var dragon = harness.addToBattlefieldAndReturn(player1, new ShivanDragon());
        harness.activateAbility(player1, 0, 0, null, null);

        harness.activateAbility(player1, 1, 0, null, null);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, dragon)).isEqualTo(6);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.NonHandSpells.class::isInstance, ManaColor.RED))
                .isZero();
    }

    @Test
    void manaAbilityTapsTheArtifactAndDoesNotUseTheStack() {
        var spade = harness.addToBattlefieldAndReturn(player1, new ArchaeomancersSpade());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(spade.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.NonHandSpells.class::isInstance, ManaColor.RED))
                .isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.NonHandSpells.class::isInstance, ManaColor.WHITE))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("Seeking the two flashback cards is one seek: a \"whenever you seek\" ability triggers once")
    void seekingTheFlashbackCardsIsOneSeek() {
        harness.addToBattlefield(player1, new VexyrIchTekiksHeir());
        harness.setLibrary(player1, List.of(new FlaringPain(), new ThinkTwice()));

        harness.enterBattlefieldAndReturn(player1, new ArchaeomancersSpade());
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Phyrexian Golem")).isEqualTo(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
    }
}
