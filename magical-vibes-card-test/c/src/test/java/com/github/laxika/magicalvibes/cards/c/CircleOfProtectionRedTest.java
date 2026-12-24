package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.b.BalduvianBarbarians;
import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.g.GlacialCrevasses;
import com.github.laxika.magicalvibes.cards.g.GhostlyFlame;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.Incinerate;
import com.github.laxika.magicalvibes.cards.o.OrcishCannoneers;
import com.github.laxika.magicalvibes.cards.r.RazorBoomerang;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.Prevention;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CircleOfProtectionRed.class, BalduvianBarbarians.class, BalduvianBears.class, CentaurArcher.class,
        GlacialCrevasses.class, GhostlyFlame.class, Incinerate.class, OrcishCannoneers.class, RazorBoomerang.class, HillGiant.class})
class CircleOfProtectionRedTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving the ability prompts for a red source choice")
    void resolvingAbilityPromptsForRedSource() {
        addReadyCircle(player1);
        addReadyRedCreature(player2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
    }

    @Test
    @DisplayName("Choosing a red source records a one-shot prevention shield")
    void choosingRedSourceRecordsShield() {
        addReadyCircle(player1);
        Permanent redSource = addReadyRedCreature(player2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, redSource.getId());

        assertThat(Prevention.nextTime(gd))
                .anyMatch(s -> s.playerId().equals(player1.getId()) && s.sourceId().equals(redSource.getId()));
    }

    @Test
    @DisplayName("A chosen source that is gone before the answer is refused and the choice stays awaited")
    void goneSourceIsRefused() {
        addReadyCircle(player1);
        Permanent redSource = addReadyRedCreature(player2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        PendingInteraction.PermanentChoice prompt =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        gd.playerBattlefields.get(player2.getId()).remove(redSource);

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, redSource.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Chosen source no longer exists");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isSameAs(prompt);
        assertThat(Prevention.nextTime(gd)).isEmpty();
    }

    @Test
    @DisplayName("Prevents the next combat damage from the chosen source and consumes the shield")
    void preventsNextCombatDamageAndConsumesShield() {
        harness.setLife(player1, 20);
        addReadyCircle(player1);
        Permanent redSource = addReadyRedCreature(player2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, redSource.getId());

        redSource.setAttacking(true);
        resolveCombat(player2);

        harness.assertLife(player1, 20);
        assertThat(Prevention.nextTime(gd)).isEmpty();
    }

    @Test
    @DisplayName("Prevents the next noncombat damage from the chosen red source")
    void preventsNextNoncombatDamage() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        addReadyCircle(player1);
        Permanent redSource = addReadyRedDamageSource(player2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, redSource.getId());

        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 17);
        assertThat(Prevention.nextTime(gd)).isEmpty();
    }

    @Test
    @DisplayName("A red source dealing damage as colorless bypasses the red-source shield")
    void colorlessDamageFromChosenRedSourceBypassesShield() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        addReadyCircle(player1);
        Permanent cannoneers = addReadyRedDamageSource(player2);
        harness.addToBattlefield(player1, new GhostlyFlame());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, cannoneers.getId());

        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 17);
        assertThat(Prevention.nextTime(gd))
                .anyMatch(s -> s.playerId().equals(player1.getId()) && s.sourceId().equals(cannoneers.getId()));
    }

    @Test
    @DisplayName("Prevents only the next damage event from the chosen red source")
    void preventsOnlyNextDamageEventFromChosenSource() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        addReadyCircle(player1);
        Permanent cannoneers = addReadyRedDamageSource(player2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, cannoneers.getId());

        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 17);

        harness.performUntapStep(player2);
        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 14);
        assertThat(Prevention.nextTime(gd)).isEmpty();
    }

    @Test
    @DisplayName("Prevention applies only to damage dealt to the protected player")
    void onlyPreventsDamageToController() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        addReadyCircle(player1);
        Permanent creature = addReadyRedCreature(player1);
        Permanent cannoneers = addReadyRedDamageSource(player2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, cannoneers.getId());

        int cannoneersIndex = gd.playerBattlefields.get(player2.getId()).indexOf(cannoneers);
        harness.activateAbility(player2, cannoneersIndex, null, creature.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 17);
        assertThat(creature.getMarkedDamage()).isEqualTo(2);
        assertThat(Prevention.nextTime(gd))
                .anyMatch(s -> s.playerId().equals(player1.getId()) && s.sourceId().equals(cannoneers.getId()));
    }

    @Test
    @DisplayName("Only the chosen source is prevented; a different red source still deals damage")
    void differentSourceStillDealsDamage() {
        harness.setLife(player1, 20);
        addReadyCircle(player1);
        Permanent chosen = addReadyRedCreature(player2);
        Permanent other = addReadyRedCreature(player2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, chosen.getId());

        other.setAttacking(true);
        resolveCombat(player2);

        // The unchosen 3/2 deals its damage; the shield is untouched
        harness.assertLife(player1, 17);
        assertThat(Prevention.nextTime(gd))
                .anyMatch(s -> s.sourceId().equals(chosen.getId()));
    }

    @Test
    @DisplayName("Damage from the chosen source to another player does not consume the shield")
    void damageToAnotherPlayerDoesNotConsumeShield() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        addReadyCircle(player1);
        Permanent redSource = addReadyRedCreature(player1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, redSource.getId());

        redSource.setAttacking(true);
        resolveCombat(player1);

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 17);
        assertThat(Prevention.nextTime(gd))
                .anyMatch(s -> s.playerId().equals(player1.getId()) && s.sourceId().equals(redSource.getId()));
    }

    @Test
    @DisplayName("Non-red permanents are not valid source choices")
    void nonRedSourceNotValid() {
        addReadyCircle(player1);
        addReadyGreenCreature(player2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(Prevention.nextTime(gd)).isEmpty();
        assertThat(gameLogContains("there is no source to choose")).isTrue();
    }

    @Test
    @DisplayName("Multicolored sources with red in their colors are valid choices")
    void multicoloredRedSourceIsValid() {
        addReadyCircle(player1);
        Permanent redGreenSource = addReadyRedGreenCreature(player2);
        Permanent greenSource = addReadyGreenCreature(player2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).contains(redGreenSource.getId()).doesNotContain(greenSource.getId());
    }

    @Test
    @DisplayName("A red permanent is a valid source even when it cannot deal damage")
    void redPermanentNeedNotDealDamage() {
        addReadyCircle(player1);
        Permanent redPermanent = addReadyRedPermanent(player2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).contains(redPermanent.getId());
    }

    @Test
    @DisplayName("Allows choosing a red spell on the stack as the source")
    void allowsChoosingRedSpellOnStack() {
        addReadyCircle(player1);
        harness.forceActivePlayer(player2);
        Incinerate incinerate = new Incinerate();
        harness.setHand(player2, List.of(incinerate));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castInstant(player2, 0, player1.getId());
        harness.passPriority(player2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).contains(incinerate.getId());
    }

    @Test
    @DisplayName("Prevents the next damage from a chosen red spell on the stack")
    void preventsNextNoncombatDamageFromRedSpellOnStack() {
        harness.setLife(player1, 20);
        addReadyCircle(player1);
        Incinerate incinerate = new Incinerate();
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(incinerate));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castInstant(player2, 0, player1.getId());
        harness.passPriority(player2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).contains(incinerate.getId());

        harness.handlePermanentChosen(player1, incinerate.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        assertThat(Prevention.nextTime(gd)).isEmpty();
    }

    @Test
    @DisplayName("Shield is cleared at end of turn")
    void shieldClearedAtEndOfTurn() {
        addReadyCircle(player1);
        Permanent redSource = addReadyRedCreature(player2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, redSource.getId());

        assertThat(Prevention.nextTime(gd)).isNotEmpty();

        harness.passUntil(player1, TurnStep.POSTCOMBAT_MAIN);
        harness.passBothPriorities();

        assertThat(Prevention.nextTime(gd)).isEmpty();
    }

    @Test
    @DisplayName("A permanent spell remains the chosen source after it resolves")
    void preventsDamageFromPermanentSpellAfterItResolves() {
        harness.setLife(player1, 20);
        addReadyCircle(player1);
        OrcishCannoneers cannoneersSpell = new OrcishCannoneers();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player2, cannoneersSpell, "{1}{R}{R}");
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, cannoneersSpell.getId());
        harness.passBothPriorities();

        Permanent cannoneers = findPermanent(player2, "Orcish Cannoneers");
        cannoneers.setSummoningSick(false);
        int cannoneersIndex = gd.playerBattlefields.get(player2.getId()).indexOf(cannoneers);
        harness.activateAbility(player2, cannoneersIndex, null, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        assertThat(Prevention.nextTime(gd)).isEmpty();
    }

    @Test
    @DisplayName("In one combat damage step two shields for different sources each prevent their source's damage")
    void shieldsForTwoSourcesInOneCombatDamageStep() {
        harness.addToBattlefield(player1, new CircleOfProtectionRed());
        Permanent first = addCreatureReady(player2, new HillGiant());
        Permanent second = addCreatureReady(player2, new HillGiant());
        Permanent third = addCreatureReady(player2, new HillGiant());
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.WHITE, 2);
        for (Permanent chosen : List.of(first, second)) {
            harness.activateAbility(player1, 0, null, null);
            harness.passBothPriorities();
            harness.handlePermanentChosen(player1, chosen.getId());
        }

        List.of(first, second, third).forEach(attacker -> attacker.setAttacking(true));
        resolveCombat(player2);

        harness.assertLife(player1, 17);
        assertThat(gd.shields(PreventDamageEffect.class)).isEmpty();
    }

    private Permanent addReadyCircle(Player player) {
        return addCreatureReady(player, new CircleOfProtectionRed());
    }

    private Permanent addReadyRedCreature(Player player) {
        return addCreatureReady(player, new BalduvianBarbarians());
    }

    private Permanent addReadyRedDamageSource(Player player) {
        return addCreatureReady(player, new OrcishCannoneers());
    }

    private Permanent addReadyGreenCreature(Player player) {
        return addCreatureReady(player, new BalduvianBears());
    }

    private Permanent addReadyRedGreenCreature(Player player) {
        return addCreatureReady(player, new CentaurArcher());
    }

    private Permanent addReadyRedPermanent(Player player) {
        return addCreatureReady(player, new GlacialCrevasses());
    }

    @Test
    void preventsDamageFromChosenRedSpell() {
        harness.setLife(player1, 20);
        harness.addToBattlefield(player1, new CircleOfProtectionRed());
        harness.forceActivePlayer(player2);
        Incinerate incinerate = new Incinerate();
        harness.setHand(player2, List.of(incinerate));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castInstant(player2, 0, player1.getId());
        harness.passPriority(player2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
        harness.handlePermanentChosen(player1, incinerate.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        assertThat(Prevention.nextTime(gd)).isEmpty();
    }

    @Test
    @DisplayName("A departed red source referenced by an ability on the stack can be chosen")
    void preventsDamageFromDepartedSourceOfStackedAbility() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        addReadyCircle(player1);
        Permanent cannoneers = addReadyRedDamageSource(player2);
        harness.forceActivePlayer(player2);
        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passPriority(player2);

        harness.setHand(player1, List.of(new Incinerate()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveInstant(player1, 0, cannoneers.getId());
        harness.assertInGraveyard(player2, "Orcish Cannoneers");
        harness.assertNotOnBattlefield(player2, "Orcish Cannoneers");

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).contains(cannoneers.getId());
        harness.handlePermanentChosen(player1, cannoneers.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Two activations protect against two separate damage events from the same source")
    void multipleShieldsAreNotConsumedByOneDamageEvent() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        addReadyCircle(player1);
        Permanent cannoneers = addReadyRedDamageSource(player2);
        harness.addMana(player1, ManaColor.WHITE, 2);

        for (int activation = 0; activation < 2; activation++) {
            harness.activateAbility(player1, 0, null, null);
            harness.passBothPriorities();
            harness.handlePermanentChosen(player1, cannoneers.getId());
        }

        for (int activation = 0; activation < 2; activation++) {
            harness.performUntapStep(player2);
            harness.activateAbility(player2, 0, null, player1.getId());
            harness.passBothPriorities();
            harness.assertLife(player1, 20);
        }

        harness.performUntapStep(player2);
        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 11);
    }

    @Test
    @DisplayName("A shield for a creature is not used up by the damage an Equipment deals with its ability")
    void equipmentsDamageIsNotTheCreatures() {
        harness.setLife(player1, 20);
        harness.addToBattlefield(player1, new CircleOfProtectionRed());
        Permanent ogre = addCreatureReady(player2, new HillGiant());
        harness.addToBattlefieldAndReturn(player2, new RazorBoomerang()).setAttachedTo(ogre.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class) != null) {
            harness.handlePermanentChosen(player1, ogre.getId());
        }

        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();

        // CR 609.7: the colorless Equipment is the source, not the red creature with the ability.
        harness.assertLife(player1, 19);
        ogre.setAttacking(true);
        resolveCombat(player2);
        harness.assertLife(player1, 19);
    }
}
