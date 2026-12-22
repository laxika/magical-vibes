package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Keyword;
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

@CardUsed({AkroanConscriptor.class, GiantGrowth.class, GrizzlyBears.class, Shock.class})
class AkroanConscriptorTest extends BaseCardTest {

    @Test
    @DisplayName("Heroic gains control of another creature, untaps it, and grants haste")
    void heroicGainsControlUntapsAndHastesAnotherCreature() {
        harness.addToBattlefield(player1, new AkroanConscriptor());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        target.tap();
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, harness.getPermanentId(player1, "Akroan Conscriptor"));
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(p -> p.getId().equals(target.getId()));
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();

        harness.passBothPriorities();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).anyMatch(p -> p.getId().equals(target.getId()));
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Heroic cannot target Akroan Conscriptor itself")
    void heroicCannotTargetItself() {
        Permanent conscriptor = harness.addToBattlefieldAndReturn(player1, new AkroanConscriptor());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player1, 0, conscriptor.getId());

        assertThat(gqs.hasKeyword(gd, conscriptor, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("A spell that targets a player does not trigger heroic")
    void targetingPlayerDoesNotTriggerHeroic() {
        Permanent conscriptor = harness.addToBattlefieldAndReturn(player1, new AkroanConscriptor());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gqs.hasKeyword(gd, conscriptor, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Heroic can untap and grant haste to another creature you already control")
    void heroicCanTargetOwnCreature() {
        Permanent conscriptor = harness.addToBattlefieldAndReturn(player1, new AkroanConscriptor());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        target.tap();
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, conscriptor.getId());
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isFalse();
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("An opponent's spell targeting Akroan Conscriptor does not trigger heroic")
    void opponentsSpellDoesNotTriggerHeroic() {
        Permanent conscriptor = harness.addToBattlefieldAndReturn(player1, new AkroanConscriptor());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        target.tap();
        harness.setHand(player2, List.of(new GiantGrowth()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player2, 0, conscriptor.getId());

        assertThat(target.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isFalse();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Heroic can gain control of a different Akroan Conscriptor but not choose its own source")
    void heroicCanTargetAnotherAkroanConscriptor() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new AkroanConscriptor());
        Permanent other = harness.addToBattlefieldAndReturn(player2, new AkroanConscriptor());
        other.tap();
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, source.getId());
        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, source.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.handlePermanentChosen(player1, other.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(source, other);
        assertThat(other.isTapped()).isFalse();
        assertThat(gqs.hasKeyword(gd, other, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, source, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Your spell that targets a different creature does not trigger heroic")
    void targetingAnotherCreatureDoesNotTriggerHeroic() {
        harness.addToBattlefield(player1, new AkroanConscriptor());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, bears.getId());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Heroic does nothing when its target dies in response, and the original spell still resolves")
    void heroicDoesNothingWhenTargetDiesInResponse() {
        Permanent conscriptor = harness.addToBattlefieldAndReturn(player1, new AkroanConscriptor());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player1, 0, conscriptor.getId());
        harness.handlePermanentChosen(player1, target.getId());
        harness.castAndResolveInstant(player2, 0, target.getId());
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gqs.hasKeyword(gd, conscriptor, Keyword.HASTE)).isFalse();
        assertThat(gqs.getEffectivePower(gd, conscriptor)).isEqualTo(6);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Heroic resolves even when Akroan Conscriptor dies before its ability resolves")
    void heroicResolvesAfterSourceDies() {
        Permanent conscriptor = harness.addToBattlefieldAndReturn(player1, new AkroanConscriptor());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        target.tap();
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player1, 0, conscriptor.getId());
        harness.handlePermanentChosen(player1, target.getId());
        harness.castAndResolveInstant(player2, 0, conscriptor.getId());
        harness.assertNotOnBattlefield(player1, "Akroan Conscriptor");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(target.isTapped()).isFalse();
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();
    }
}
