package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.i.Imagecrafter;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GlintHawkIdol.class, Imagecrafter.class})
class GlintHawkIdolTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Glint Hawk Idol puts it on the battlefield")
    void castingPutsItOnBattlefield() {
        harness.setHand(player1, List.of(new GlintHawkIdol()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Glint Hawk Idol");
    }

    @Test
    @DisplayName("Glint Hawk Idol is not a creature before activation")
    void notACreatureBeforeActivation() {
        Permanent idolPerm = addIdolReady(player1);

        assertThat(gqs.isCreature(gd, idolPerm)).isFalse();
    }

    @Test
    @DisplayName("Activating {W} ability animates Idol as 2/2 Bird with flying")
    void activatingAbilityAnimatesIdol() {
        Permanent idolPerm = addIdolReady(player1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.animatedByFloatingEffect(idolPerm.getId())).isTrue();
        assertThat(gqs.getEffectivePower(gd, idolPerm)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, idolPerm)).isEqualTo(2);
        assertThat(gqs.isCreature(gd, idolPerm)).isTrue();
        assertThat(gqs.isArtifact(gd, idolPerm)).isTrue();
        assertThat(gqs.getEffectivePower(gd, idolPerm)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, idolPerm)).isEqualTo(2);
        assertThat(gqs.getEffectiveSubtypes(gd, idolPerm)).contains(CardSubtype.BIRD);
        assertThat(gqs.hasKeyword(gd, idolPerm, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Activating ability does NOT tap the permanent")
    void activatingAbilityDoesNotTap() {
        addIdolReady(player1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);

        Permanent idol = findPermanent(player1, "Glint Hawk Idol");
        assertThat(idol.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Animation resets at end of turn")
    void animationResetsAtEndOfTurn() {
        Permanent idolPerm = addIdolReady(player1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, idolPerm)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.animatedByFloatingEffect(idolPerm.getId())).isFalse();
        assertThat(gqs.isCreature(gd, idolPerm)).isFalse();
        assertThat(gqs.getEffectiveSubtypes(gd, idolPerm)).doesNotContain(CardSubtype.BIRD);
        assertThat(gqs.hasKeyword(gd, idolPerm, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Triggered ability fires when another artifact enters")
    void triggeredAbilityFiresOnArtifactEnter() {
        addIdolReady(player1);

        harness.setHand(player1, List.of(new GlintHawkIdol()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities(); // resolve artifact spell, artifact enters, trigger goes on stack
        harness.passBothPriorities(); // resolve trigger (MayEffect → PendingMayAbility → prompt)

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Accepting trigger animates Idol")
    void acceptingTriggerAnimatesIdol() {
        Permanent idolPerm = addIdolReady(player1);

        harness.setHand(player1, List.of(new GlintHawkIdol()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities(); // resolve artifact spell, trigger goes on stack
        harness.passBothPriorities(); // resolve trigger (MayEffect → prompt)

        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities(); // resolve AnimatePermanentsEffect

        assertThat(gd.animatedByFloatingEffect(idolPerm.getId())).isTrue();
        assertThat(gqs.getEffectivePower(gd, idolPerm)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, idolPerm)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, idolPerm, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Declining trigger does not animate Idol")
    void decliningTriggerDoesNotAnimateIdol() {
        Permanent idolPerm = addIdolReady(player1);

        harness.setHand(player1, List.of(new GlintHawkIdol()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities(); // resolve artifact spell, trigger goes on stack
        harness.passBothPriorities(); // resolve trigger (MayEffect → prompt)

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.animatedByFloatingEffect(idolPerm.getId())).isFalse();
        assertThat(gqs.isCreature(gd, idolPerm)).isFalse();
    }

    @Test
    @DisplayName("Trigger does not fire on itself")
    void triggerDoesNotFireOnItself() {
        harness.setHand(player1, List.of(new GlintHawkIdol()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
    }

    @Test
    @DisplayName("Can activate ability multiple times per turn")
    void canActivateMultipleTimesPerTurn() {
        Permanent idolPerm = addIdolReady(player1);
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, idolPerm)).isTrue();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, idolPerm)).isTrue();
        assertThat(gqs.getEffectivePower(gd, idolPerm)).isEqualTo(2);
    }

    @Test
    @DisplayName("Activated ability requires {W} mana")
    void activatedAbilityRequiresMana() {
        addIdolReady(player1);
        harness.addMana(player1, ManaColor.RED, 1);

        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalStateException.class,
                () -> harness.activateAbility(player1, 0, null, null)
        );
    }

    @Test
    @DisplayName("An opponent's artifact does not trigger Idol")
    void opposingArtifactDoesNotTrigger() {
        Permanent idol = addIdolReady(player1);

        harness.enterBattlefieldAndReturn(player2, new GlintHawkIdol());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gqs.isCreature(gd, idol)).isFalse();
    }

    @Test
    @DisplayName("A newly entered Idol can activate its ability without haste")
    void newlyEnteredIdolCanActivate() {
        harness.setHand(player1, List.of(new GlintHawkIdol()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        Permanent idol = findPermanent(player1, "Glint Hawk Idol");
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, idol)).isTrue();
        assertThat(gqs.hasKeyword(gd, idol, Keyword.FLYING)).isTrue();
        assertThat(idol.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Animation does not affect another Idol if its source leaves before resolution")
    void animationDoesNotMoveToAnotherIdol() {
        Permanent source = addIdolReady(player1);
        Permanent other = addIdolReady(player1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateAbility(player1, 0, null, null);

        gd.playerBattlefields.get(player1.getId()).remove(source);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, other)).isFalse();
        assertThat(gqs.hasKeyword(gd, other, Keyword.FLYING)).isFalse();
    }

    private Permanent addIdolReady(Player player) {
        return addCreatureReady(player, new GlintHawkIdol());
    }

    @Test
    @DisplayName("Becoming a Bird artifact creature replaces a creature type set by an earlier effect")
    void animationReplacesEarlierCreatureType() {
        Permanent idol = addIdolReady(player1);
        addCreatureReady(player1, new Imagecrafter());
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 1, null, idol.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.GOBLIN.name());
        assertThat(gqs.effectiveCreatureSubtypes(gd, idol)).containsExactly(CardSubtype.GOBLIN);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.effectiveCreatureSubtypes(gd, idol)).containsExactly(CardSubtype.BIRD);
    }
}
