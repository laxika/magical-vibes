package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantNonAbilityEffectEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.effect.GrantControllerSpellsCantBeCounteredByColorsEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.d.Discombobulate;
import com.github.laxika.magicalvibes.cards.d.DoomBlade;
import com.github.laxika.magicalvibes.cards.e.Enslave;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.PaintersServant;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SwirlTheMists;
import com.github.laxika.magicalvibes.cards.w.WarpingWail;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.turn.TurnCleanupService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.cards.v.Voidslime;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AutumnsVeil.class, Cancel.class, Discombobulate.class, DoomBlade.class, Enslave.class, GrizzlyBears.class, Shock.class, AlluringSiren.class, Voidslime.class, Unsummon.class,
        SwirlTheMists.class, ArtifactBlast.class, Ornithopter.class, PaintersServant.class, Divination.class, WarpingWail.class})
class AutumnsVeilTest extends BaseCardTest {

    // ===== Casting =====

    @Test
    @DisplayName("Casting Autumn's Veil puts it on the stack")
    void castingPutsItOnStack() {
        harness.setHand(player1, List.of(new AutumnsVeil()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.INSTANT_SPELL);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(AutumnsVeil.class);
    }

    // ===== Counter protection =====

    @Nested
    @DisplayName("Spells can't be countered by blue or black spells")
    @CardUsed({AutumnsVeil.class, Cancel.class, Discombobulate.class, DoomBlade.class, Enslave.class, GrizzlyBears.class, Shock.class, AlluringSiren.class, Voidslime.class, Unsummon.class})
    class CounterProtection {

        @Test
        @DisplayName("Blue counter spell fails to counter after Autumn's Veil resolves")
        void blueCounterSpellFails() {
            // Cast and resolve Autumn's Veil first
            harness.setHand(player1, List.of(new AutumnsVeil()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.castAndResolveInstant(player1, 0);

            // Reset game state for new spell cast
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();

            // Now cast a creature spell
            GrizzlyBears bears = new GrizzlyBears();
            harness.setHand(player1, List.of(bears));
            harness.addMana(player1, ManaColor.GREEN, 2);

            harness.setHand(player2, List.of(new Cancel()));
            harness.addMana(player2, ManaColor.BLUE, 3);

            harness.castCreature(player1, 0);
            harness.passPriority(player1);
            harness.castInstant(player2, 0, bears.getId());
            // Cancel resolves first (top of stack) but fails to counter
            harness.passBothPriorities();
            // Bears is still on the stack — resolve it
            harness.passBothPriorities();

            // Creature should enter the battlefield since Cancel couldn't counter it
            harness.assertOnBattlefield(player1, "Grizzly Bears");
            harness.assertNotInGraveyard(player1, "Grizzly Bears");
        }

        @Test
        @DisplayName("Counter protection sets game data flags correctly")
        void setsGameDataFlags() {
            harness.setHand(player1, List.of(new AutumnsVeil()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.castAndResolveInstant(player1, 0);

            assertThat(protectedColors(player1)).containsExactlyInAnyOrder(CardColor.BLUE, CardColor.BLACK);
        }

        @Test
        @DisplayName("Autumn's Veil itself can be countered by blue spell before it resolves")
        void autumnsVeilItselfCanBeCountered() {
            AutumnsVeil veil = new AutumnsVeil();
            harness.setHand(player1, List.of(veil));
            harness.addMana(player1, ManaColor.GREEN, 1);

            harness.setHand(player2, List.of(new Cancel()));
            harness.addMana(player2, ManaColor.BLUE, 3);

            harness.castInstant(player1, 0);
            harness.passPriority(player1);
            harness.castInstant(player2, 0, veil.getId());
            // Cancel resolves first (top of stack), countering Autumn's Veil
            harness.passBothPriorities();

            // Protection flags should NOT be set since Autumn's Veil was countered
            assertThat(protectedColors(player1)).isEmpty();
            assertThat(colorsOfSpellsThatCantTarget(player1)).isEmpty();

            // Autumn's Veil should be in graveyard
            harness.assertInGraveyard(player1, "Autumn's Veil");
        }

        @Test
        @DisplayName("Counter spell with additional effects — counter fails but other effects still resolve")
        void counterWithExtraEffectsPartiallyWorks() {
            // Cast and resolve Autumn's Veil first
            harness.setHand(player1, List.of(new AutumnsVeil()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.castAndResolveInstant(player1, 0);

            // Reset game state for new spell cast
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();

            // Cast a creature spell
            GrizzlyBears bears = new GrizzlyBears();
            harness.setHand(player1, List.of(bears));
            harness.addMana(player1, ManaColor.GREEN, 2);

            harness.setHand(player2, List.of(new Discombobulate()));
            harness.addMana(player2, ManaColor.BLUE, 4);

            harness.castCreature(player1, 0);
            harness.passPriority(player1);
            harness.castInstant(player2, 0, bears.getId());
            // Discombobulate resolves: counter part fails, library reorder still works
            harness.passBothPriorities();

            // Library reorder should still trigger (counter failed but other effects work)
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class).playerId()).isEqualTo(player2.getId());

            // Complete the library reorder so game can continue
            gs.handleInteractionAnswer(gd, player2, new InteractionAnswer.CardOrder(List.of(0, 1, 2, 3)));

            // Bears is still on the stack — resolve it
            harness.passBothPriorities();

            // Creature should enter the battlefield (counter failed)
            harness.assertOnBattlefield(player1, "Grizzly Bears");
        }

        @Test
        @DisplayName("Red counter spell can still counter (only blue/black blocked)")
        void redCounterSpellStillWorks() {
            harness.setHand(player1, List.of(new AutumnsVeil()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.castAndResolveInstant(player1, 0);

            // Verify protection is set — but only protects from blue/black
            Set<CardColor> protectedColors = protectedColors(player1);
            assertThat(protectedColors).doesNotContain(CardColor.RED);
        }
    }

    // ===== Creature targeting protection =====

    @Nested
    @DisplayName("Creatures can't be targeted by blue or black spells")
    @CardUsed({AutumnsVeil.class, Cancel.class, Discombobulate.class, DoomBlade.class, Enslave.class, GrizzlyBears.class, Shock.class, AlluringSiren.class, Voidslime.class, Unsummon.class})
    class CreatureTargetingProtection {

        @Test
        @DisplayName("Black spell can't target controller's creature after Autumn's Veil")
        void blackSpellCantTargetCreature() {
            // Put a creature on the battlefield
            Permanent bears = addCreature(player1);

            // Cast and resolve Autumn's Veil
            harness.setHand(player1, List.of(new AutumnsVeil()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.castAndResolveInstant(player1, 0);

            // Reset game state for opponent's spell cast
            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();

            // Opponent tries to Doom Blade the creature (black spell)
            harness.setHand(player2, List.of(new DoomBlade()));
            harness.addMana(player2, ManaColor.BLACK, 2);

            assertThatThrownBy(() -> harness.castInstant(player2, 0, bears.getId()))
                    .isInstanceOf(IllegalStateException.class);

            // Creature should still be alive
            harness.assertOnBattlefield(player1, "Grizzly Bears");
        }

        @Test
        @DisplayName("Red spell can still target controller's creature after Autumn's Veil")
        void redSpellCanStillTargetCreature() {
            // Put a creature on the battlefield
            Permanent bears = addCreature(player1);

            // Cast and resolve Autumn's Veil
            harness.setHand(player1, List.of(new AutumnsVeil()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.castAndResolveInstant(player1, 0);

            // Reset game state for opponent's spell cast
            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();

            // Opponent tries to Shock the creature (red spell) — should work
            harness.setHand(player2, List.of(new Shock()));
            harness.addMana(player2, ManaColor.RED, 1);
            harness.setLife(player1, 20);
            harness.setLife(player2, 20);

            harness.castInstant(player2, 0, bears.getId());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Shock");
        }

        @Test
        @DisplayName("Opponent's creatures are not protected by controller's Autumn's Veil")
        void opponentCreaturesNotProtected() {
            // Put a creature on opponent's battlefield
            Permanent oppBears = addCreature(player2);

            // Player 1 casts and resolves Autumn's Veil
            harness.setHand(player1, List.of(new AutumnsVeil()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.castAndResolveInstant(player1, 0);

            // Reset game state for player1's spell cast
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();

            // Player 1 tries to Doom Blade opponent's creature — should work
            harness.setHand(player1, List.of(new DoomBlade()));
            harness.addMana(player1, ManaColor.BLACK, 2);

            harness.castInstant(player1, 0, oppBears.getId());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Doom Blade");
        }

        @Test
        @DisplayName("Black spell already on stack fizzles after Autumn's Veil resolves")
        void blackSpellOnStackFizzlesAfterVeil() {
            // Put a creature on the battlefield
            Permanent bears = addCreature(player1);

            // Opponent casts Doom Blade targeting the creature
            harness.setHand(player2, List.of(new DoomBlade()));
            harness.addMana(player2, ManaColor.BLACK, 2);
            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            harness.castInstant(player2, 0, bears.getId());

            // Player 1 casts Autumn's Veil in response
            harness.setHand(player1, List.of(new AutumnsVeil()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.passPriority(player2);
            harness.castInstant(player1, 0);

            // Autumn's Veil resolves first (top of stack)
            harness.passBothPriorities();
            // Doom Blade tries to resolve but creature is now protected — fizzles
            harness.passBothPriorities();

            // Creature should still be alive (Doom Blade fizzled)
            harness.assertOnBattlefield(player1, "Grizzly Bears");
        }

        @Test
        @DisplayName("Black aura can't enchant a protected creature")
        void blackAuraCantEnchantProtectedCreature() {
            // Put a creature on the battlefield
            Permanent bears = addCreature(player1);

            // Cast and resolve Autumn's Veil
            harness.setHand(player1, List.of(new AutumnsVeil()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.castAndResolveInstant(player1, 0);

            // Reset game state for opponent's spell cast
            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();

            // Opponent tries to cast Enslave (black aura) targeting the creature
            harness.setHand(player2, List.of(new Enslave()));
            harness.addMana(player2, ManaColor.BLACK, 6);

            assertThatThrownBy(() -> harness.castEnchantment(player2, 0, bears.getId()))
                    .isInstanceOf(IllegalStateException.class);

            // Creature should still be alive and unenchanted
            harness.assertOnBattlefield(player1, "Grizzly Bears");
        }

        @Test
        @DisplayName("Creature entering battlefield after Autumn's Veil is still protected")
        void creatureEnteringLaterIsStillProtected() {
            // Cast and resolve Autumn's Veil first (no creatures on battlefield yet)
            harness.setHand(player1, List.of(new AutumnsVeil()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.castAndResolveInstant(player1, 0);

            // Now add a creature AFTER Autumn's Veil resolved
            Permanent bears = addCreature(player1);

            // Reset game state for opponent's spell cast
            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();

            // Opponent tries to Doom Blade the creature — should fail
            harness.setHand(player2, List.of(new DoomBlade()));
            harness.addMana(player2, ManaColor.BLACK, 2);

            assertThatThrownBy(() -> harness.castInstant(player2, 0, bears.getId()))
                    .isInstanceOf(IllegalStateException.class);

            // Creature should still be alive
            harness.assertOnBattlefield(player1, "Grizzly Bears");
        }

        @Test
        @DisplayName("Activated ability of blue creature can still target protected creature")
        void activatedAbilityCanStillTarget() {
            // Put a creature on player1's battlefield
            Permanent bears = addCreature(player1);

            // Cast and resolve Autumn's Veil for player1
            harness.setHand(player1, List.of(new AutumnsVeil()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.castAndResolveInstant(player1, 0);

            // Put AlluringSiren (blue creature) on player2's battlefield
            addCreatureReady(player2, new AlluringSiren());

            // Reset game state for ability activation
            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();

            // Activate AlluringSiren's ability targeting player1's creature
            // This should work — abilities are not spells
            harness.activateAbility(player2, 0, null, bears.getId());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
        }

        @Test
        @DisplayName("Creature targeting protection sets game data flags correctly")
        void setsGameDataFlags() {
            harness.setHand(player1, List.of(new AutumnsVeil()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.castAndResolveInstant(player1, 0);

            assertThat(colorsOfSpellsThatCantTarget(player1))
                    .containsExactlyInAnyOrder(CardColor.BLUE, CardColor.BLACK);
        }
    }

    // ===== End of turn cleanup =====

    @Nested
    @DisplayName("Effects expire at end of turn")
    @CardUsed({AutumnsVeil.class, Cancel.class, Discombobulate.class, DoomBlade.class, Enslave.class, GrizzlyBears.class, Shock.class, AlluringSiren.class, Voidslime.class, Unsummon.class})
    class EndOfTurnCleanup {

        @Test
        @DisplayName("Protection flags are cleared at end of turn")
        void protectionClearedAtEndOfTurn() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1.getId(),
                new GrantControllerSpellsCantBeCounteredByColorsEffect(Set.of(CardColor.BLUE, CardColor.BLACK)), player1.getId(), Duration.UNTIL_END_OF_TURN));

            gd.addFloatingEffect(new FloatingContinuousEffect(java.util.UUID.randomUUID(), "Test", null, player1.getId(),
                    new GrantNonAbilityEffectEffect(
                            TargetingRestrictionEffect.fromSpellColors(Set.of(CardColor.BLUE, CardColor.BLACK)),
                            Subjects.target()),
                    null, null, new PermanentControlledBySourceControllerPredicate(), Duration.UNTIL_END_OF_TURN, 0));
            assertThat(colorsOfSpellsThatCantTarget(player1)).containsExactlyInAnyOrder(CardColor.BLUE, CardColor.BLACK);

            TurnCleanupService svc = GameTestEngineContext.get().getBean(TurnCleanupService.class);
            svc.resetEndOfTurnModifiers(gd);
            gd.rulesEvents.occur(new TurnEvent.Cleanup(gd.activePlayerId));

            assertThat(protectedColors(player1)).isEmpty();
            assertThat(colorsOfSpellsThatCantTarget(player1)).isEmpty();
        }
    }

    // ===== Helper methods =====

    @Test
    @DisplayName("A green and blue counterspell cannot counter a protected spell")
    void multicoloredBlueCounterCannotCounter() {
        harness.setHand(player1, List.of(new AutumnsVeil()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.setHand(player2, List.of(new Voidslime()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, bears.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(bears);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Autumn's Veil also prohibits its controller's black spells from targeting their creatures")
    void ownBlackSpellCannotTargetProtectedCreature() {
        Permanent bears = addCreature(player1);
        harness.setHand(player1, List.of(new AutumnsVeil()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new DoomBlade()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }
    @Test
    @DisplayName("Blue spells cannot target protected creatures")
    void blueSpellCannotTargetProtectedCreature() {
        Permanent bears = addCreature(player1);
        harness.setHand(player1, List.of(new AutumnsVeil()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Black spells can target creatures again after turn cleanup")
    void targetingProtectionExpiresAfterCleanup() {
        Permanent bears = addCreature(player1);
        harness.setHand(player1, List.of(new AutumnsVeil()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0);

        GameTestEngineContext.get().getBean(TurnCleanupService.class).resetEndOfTurnModifiers(gd);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new DoomBlade()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.castAndResolveInstant(player2, 0, bears.getId());

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }
    @Test
    @DisplayName("Under Swirl the Mists naming red, its rules read red spells (CR 612.1)")
    @CardUsed({AutumnsVeil.class, SwirlTheMists.class, GrizzlyBears.class})
    void colorWordChangeRewritesBothRules() {
        Permanent swirl = harness.addToBattlefieldAndReturn(player2, new SwirlTheMists());
        swirl.setChosenColor(CardColor.RED);
        harness.setHand(player1, List.of(new AutumnsVeil()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0);

        assertThat(protectedColors(player1)).containsExactly(CardColor.RED);
        assertThat(colorsOfSpellsThatCantTarget(player1)).containsExactly(CardColor.RED);
    }

    @Test
    @DisplayName("A red spell can still counter a spell its controller casts after Autumn's Veil")
    @CardUsed({AutumnsVeil.class, ArtifactBlast.class, Ornithopter.class})
    void redSpellCountersSpellAfterVeil() {
        harness.setHand(player1, List.of(new AutumnsVeil()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        Ornithopter ornithopter = new Ornithopter();
        harness.setHand(player1, List.of(ornithopter));
        harness.setHand(player2, List.of(new ArtifactBlast()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, ornithopter.getId());

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Ornithopter");
        harness.assertNotOnBattlefield(player1, "Ornithopter");
    }

    @Test
    @DisplayName("A colorless counterspell that Painter's Servant made blue can't counter a protected spell")
    @CardUsed({AutumnsVeil.class, PaintersServant.class, Divination.class, WarpingWail.class})
    void colorlessCounterspellMadeBlueCannotCounter() {
        harness.addToBattlefieldAndReturn(player2, new PaintersServant()).setChosenColor(CardColor.BLUE);
        harness.setHand(player1, List.of(new AutumnsVeil()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        Divination divination = new Divination();
        harness.setHand(player1, List.of(divination));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.setHand(player2, List.of(new WarpingWail()));
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, 1, divination.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Warping Wail");
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(divination);
        harness.assertNotInGraveyard(player1, "Divination");
    }

    private Permanent addCreature(Player player) {
        return addCreatureReady(player, new GrizzlyBears());
    }

    /** The colors of spells that can't target a creature {@code player} controls, as a creature arriving now shows. */
    private Set<CardColor> colorsOfSpellsThatCantTarget(Player player) {
        Permanent creature = addCreature(player);
        return java.util.Arrays.stream(CardColor.values())
                .filter(color -> gqs.cantBeTargetedBySpellColor(gd, creature, color, player.getId()))
                .collect(java.util.stream.Collectors.toSet());
    }

    private Set<CardColor> protectedColors(com.github.laxika.magicalvibes.model.Player player) {
        return gd.floatingEffectsOnPlayer(player.getId(), GrantControllerSpellsCantBeCounteredByColorsEffect.class)
                .stream()
                .flatMap(fe -> ((GrantControllerSpellsCantBeCounteredByColorsEffect) fe.effect()).colors().stream())
                .collect(java.util.stream.Collectors.toSet());
    }
}
