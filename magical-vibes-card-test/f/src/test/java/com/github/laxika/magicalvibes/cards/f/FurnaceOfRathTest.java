package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.b.BenalishKnight;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.c.CircleOfFlame;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.m.MinimusContainment;
import com.github.laxika.magicalvibes.cards.s.SamiteHealer;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SkyhunterSkirmisher;
import com.github.laxika.magicalvibes.cards.t.TorbranThaneOfRedFell;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.Prevention;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FurnaceOfRath.class, BenalishKnight.class, Blaze.class, CircleOfFlame.class, FlamewaveInvoker.class, GrizzlyBears.class, JaceBeleren.class, MinimusContainment.class, SamiteHealer.class, SerraAngel.class, Shock.class, SkyhunterSkirmisher.class, TorbranThaneOfRedFell.class})
class FurnaceOfRathTest extends BaseCardTest {

    // ===== Casting and resolving =====

    @Test
    @DisplayName("Casting Furnace of Rath puts it on the stack")
    void castingPutsOnStack() {
        harness.setHand(player1, List.of(new FurnaceOfRath()));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castEnchantment(player1, 0);

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.ENCHANTMENT_SPELL);
    }

    @Test
    @DisplayName("Resolving Furnace of Rath puts it on the battlefield")
    void resolvingPutsOnBattlefield() {
        harness.setHand(player1, List.of(new FurnaceOfRath()));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Furnace of Rath");
    }

    // ===== Doubles spell damage to player =====

    @Test
    @DisplayName("Doubles X damage from Blaze to a player")
    void doublesSpellDamageToPlayer() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.setLife(player2, 20);

        harness.castSorcery(player1, 0, 3, player2.getId());
        harness.passBothPriorities();

        // 3 damage doubled to 6
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
    }

    @Test
    @DisplayName("Doubles damage from activated ability to a player")
    void doublesActivatedAbilityDamageToPlayer() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        addCreatureReady(player1, new FlamewaveInvoker());
        harness.addMana(player1, ManaColor.RED, 8);
        harness.setLife(player2, 20);

        harness.activateAbility(player1, 1, null, player2.getId());
        harness.passBothPriorities();

        // 5 damage doubled to 10
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(10);
    }

    // ===== Doubles spell damage to creatures =====

    @Test
    @DisplayName("Doubled spell damage destroys a creature that would survive base damage")
    void doublesSpellDamageToCreature() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        harness.addToBattlefield(player2, new SerraAngel()); // 4/4
        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 3);

        UUID serraId = harness.getPermanentId(player2, "Serra Angel");
        harness.castSorcery(player1, 0, 2, serraId);
        harness.passBothPriorities();

        // 2 damage doubled to 4 — kills Serra Angel (4/4)
        harness.assertNotOnBattlefield(player2, "Serra Angel");
        harness.assertInGraveyard(player2, "Serra Angel");
    }

    @Test
    @DisplayName("Creature survives doubled damage less than toughness")
    void creatureSurvivesDoubledDamageLessThanToughness() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        harness.addToBattlefield(player2, new SerraAngel()); // 4/4
        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 2);

        UUID serraId = harness.getPermanentId(player2, "Serra Angel");
        harness.castSorcery(player1, 0, 1, serraId);
        harness.passBothPriorities();

        // 1 damage doubled to 2 — Serra Angel (4/4) survives
        harness.assertOnBattlefield(player2, "Serra Angel");
    }

    @Test
    @DisplayName("Doubles spell damage to a planeswalker")
    void doublesSpellDamageToPlaneswalker() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        planeswalker.setCounterCount(CounterType.LOYALTY, 5);
        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castSorcery(player1, 0, 2, planeswalker.getId());
        harness.passBothPriorities();

        assertThat(planeswalker.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        harness.assertOnBattlefield(player2, "Jace Beleren");
    }

    @Test
    @DisplayName("Doubles damage from a triggered ability")
    void doublesTriggeredAbilityDamage() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        harness.addToBattlefield(player1, new CircleOfFlame());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(player2, List.of(0));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    // ===== Doubles combat damage =====

    @Test
    @DisplayName("Doubles unblocked combat damage to player")
    void doublesUnblockedCombatDamage() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new FurnaceOfRath());

        addCreatureReady(player1, new GrizzlyBears());
        declareAttackers(player1, List.of(1)); // bear is at index 1 (Furnace at 0)

        // 2 combat damage doubled to 4
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("Doubled combat damage kills blocker that would survive base damage")
    void doublesCombatDamageKillsBlocker() {
        harness.addToBattlefield(player1, new FurnaceOfRath());

        // 2/2 attacker
        addCreatureReady(player1, new GrizzlyBears());

        // 4/4 blocker — base 2 damage wouldn't kill it, but doubled 4 does
        addCreatureReady(player2, new SerraAngel());

        declareAttackersAndPrepareBlockers(List.of(1));

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        harness.passBothPriorities();

        // Serra Angel (4/4) takes 2*2=4 doubled damage — exactly lethal
        harness.assertInGraveyard(player2, "Serra Angel");

        // Grizzly Bears (2/2) takes 4*2=8 doubled damage — also dies
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    // ===== Doubles first-strike combat damage =====

    @Test
    @DisplayName("Doubles first-strike combat damage to player")
    void doublesFirstStrikeDamageToPlayer() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new FurnaceOfRath());
        addCreatureReady(player1, new BenalishKnight()); // 2/2 first strike

        declareAttackers(player1, List.of(1)); // Furnace at 0, knight at 1

        // 2 first strike damage doubled to 4
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("Doubled first strike kills blocker before it deals regular damage")
    void doubledFirstStrikeKillsBlockerBeforeRegularDamage() {
        harness.addToBattlefield(player1, new FurnaceOfRath());

        // 2/2 first strike attacker
        addCreatureReady(player1, new BenalishKnight());

        // 3/3 blocker — base 2 first-strike damage < 3, but doubled 4 >= 3
        GrizzlyBears creature3_3 = new GrizzlyBears();
        creature3_3.setPower(3);
        creature3_3.setToughness(3);
        addCreatureReady(player2, creature3_3);

        declareAttackersAndPrepareBlockers(List.of(1));

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        harness.passBothPriorities();

        // Doubled first strike (4) kills 3/3 before it can deal regular damage
        harness.assertInGraveyard(player2, "Grizzly Bears");
        // Knight survives since blocker died in first strike phase
        harness.assertOnBattlefield(player1, "Benalish Knight");
    }

    @Test
    @DisplayName("Blocker survives doubled first strike — no double-doubling across phases")
    void blockerSurvivesDoubledFirstStrike() {
        harness.addToBattlefield(player1, new FurnaceOfRath());

        // 2/2 first strike attacker
        addCreatureReady(player1, new BenalishKnight());

        // 3/5 blocker — doubled first strike deals 4 < 5, survives
        GrizzlyBears creature3_5 = new GrizzlyBears();
        creature3_5.setPower(3);
        creature3_5.setToughness(5);
        addCreatureReady(player2, creature3_5);

        declareAttackersAndPrepareBlockers(List.of(1));

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        harness.passBothPriorities();

        // Phase 1: 2 * 2 = 4 < 5, blocker survives first strike
        // Phase 2: blocker deals 3 * 2 = 6 >= 2, knight dies
        // Blocker total damage = 4 (FS attacker doesn't deal phase 2 damage), 4 < 5, survives
        harness.assertInGraveyard(player1, "Benalish Knight");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    // ===== Doubles double-strike combat damage =====

    @Test
    @DisplayName("Doubles both phases of double-strike damage to player")
    void doublesBothPhasesOfDoubleStrikeDamageToPlayer() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new FurnaceOfRath());
        addCreatureReady(player1, new SkyhunterSkirmisher()); // 1/1 double strike flying

        declareAttackers(player1, List.of(1)); // Furnace at 0, skirmisher at 1

        // Phase 1: 1 * 2 = 2, Phase 2: 1 * 2 = 2, Total: 4
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("Doubled double-strike kills blocker that would survive without Furnace")
    void doubledDoubleStrikeKillsBlockerThatWouldSurvive() {
        harness.addToBattlefield(player1, new FurnaceOfRath());

        // 1/1 double strike flying attacker
        addCreatureReady(player1, new SkyhunterSkirmisher());

        // 3/3 with reach — without Furnace: 1+1=2 < 3, survives. With Furnace: 2+2=4 >= 3, dies.
        GrizzlyBears creature3_3 = new GrizzlyBears();
        creature3_3.setPower(3);
        creature3_3.setToughness(3);
        creature3_3.setKeywords(Set.of(Keyword.REACH));
        addCreatureReady(player2, creature3_3);

        declareAttackersAndPrepareBlockers(List.of(1));

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        harness.passBothPriorities();

        // Phase 1: 1*2=2 < 3, survives. Phase 2: 1*2=2, total 4 >= 3, dies.
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Blocker survives doubled double-strike — no double-doubling across phases")
    void blockerSurvivesDoubledDoubleStrike() {
        harness.addToBattlefield(player1, new FurnaceOfRath());

        // 1/1 double strike flying attacker
        addCreatureReady(player1, new SkyhunterSkirmisher());

        // 3/5 with reach — total doubled damage 2+2=4 < 5, survives
        GrizzlyBears creature3_5 = new GrizzlyBears();
        creature3_5.setPower(3);
        creature3_5.setToughness(5);
        creature3_5.setKeywords(Set.of(Keyword.REACH));
        addCreatureReady(player2, creature3_5);

        declareAttackersAndPrepareBlockers(List.of(1));

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        harness.passBothPriorities();

        // Phase 1: 1*2=2 < 5, survives. Phase 2: 1*2=2, total 4 < 5, survives.
        // Blocker deals 3*2=6 >= 1, Skirmisher dies.
        harness.assertInGraveyard(player1, "Skyhunter Skirmisher");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    // ===== Affects all players symmetrically =====

    @Test
    @DisplayName("Doubles damage dealt to Furnace controller too")
    void doublesDamageToController() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        harness.setHand(player2, List.of(new Blaze()));
        harness.addMana(player2, ManaColor.RED, 4);
        harness.setLife(player1, 20);

        harness.forceActivePlayer(player2);
        harness.castSorcery(player2, 0, 3, player1.getId());
        harness.passBothPriorities();

        // 3 damage doubled to 6 — even against Furnace's controller
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(14);
    }

    @Test
    @DisplayName("Opponent's Furnace also doubles your damage")
    void opponentsFurnaceDoublesYourDamage() {
        harness.addToBattlefield(player2, new FurnaceOfRath());
        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.setLife(player2, 20);

        harness.castSorcery(player1, 0, 3, player2.getId());
        harness.passBothPriorities();

        // 3 damage doubled to 6
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
    }

    // ===== Multiple Furnaces stack multiplicatively =====

    @Test
    @DisplayName("Two Furnaces quadruple damage")
    void twoFurnacesQuadrupleDamage() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        harness.addToBattlefield(player2, new FurnaceOfRath());
        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.setLife(player2, 20);

        harness.castSorcery(player1, 0, 3, player2.getId());
        harness.passBothPriorities();

        // 3 damage * 2 * 2 = 12
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(8);
    }

    @Test
    @DisplayName("Two Furnaces quadruple combat damage")
    void twoFurnacesQuadrupleCombatDamage() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new FurnaceOfRath());
        harness.addToBattlefield(player2, new FurnaceOfRath());

        addCreatureReady(player1, new GrizzlyBears());
        declareAttackers(player1, List.of(1)); // bear is at index 1 (Furnace at 0; other Furnace is on player2's side)

        // 2 combat damage * 4 = 8
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(12);
    }

    // ===== Effect removed when Furnace leaves =====

    @Test
    @DisplayName("Removing Furnace from battlefield stops doubling")
    void removingFurnaceStopsDoubling() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        harness.setLife(player2, 20);

        // Deal doubled damage first
        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castSorcery(player1, 0, 2, player2.getId());
        harness.passBothPriorities();

        // 2 * 2 = 4 damage
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);

        // Remove Furnace from battlefield
        gd.playerBattlefields.get(player1.getId())
                .removeIf(p -> p.getCard().getName().equals("Furnace of Rath"));

        // Deal damage again without Furnace
        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castSorcery(player1, 0, 2, player2.getId());
        harness.passBothPriorities();

        // 2 damage (not doubled), life goes from 16 to 14
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
    }

    @Test
    @DisplayName("Does not double damage after Furnace loses all abilities")
    void losesAllAbilitiesStopsDoubling() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        UUID furnaceId = harness.getPermanentId(player1, "Furnace of Rath");

        harness.setHand(player1, List.of(new MinimusContainment()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castEnchantment(player1, 0, furnaceId);
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.setLife(player2, 20);
        harness.castSorcery(player1, 0, 3, player2.getId());
        harness.passBothPriorities();

        // Minimus Containment removes Furnace's ability, so 3 damage remains 3.
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    // ===== No damage means no doubling =====

    @Test
    @DisplayName("X=0 deals no damage even with Furnace")
    void zeroDamageNotDoubled() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setLife(player2, 20);

        harness.castSorcery(player1, 0, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Affected player chooses the order of doubling and partial prevention")
    @CardUsed({FurnaceOfRath.class, Blaze.class, SamiteHealer.class})
    void affectedPlayerChoosesDoublingAndPreventionOrder() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        addCreatureReady(player2, new SamiteHealer());
        harness.setLife(player2, 20);

        harness.activateAbility(player2, 0, null, player2.getId());
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castSorcery(player1, 0, 2, player2.getId());
        harness.passBothPriorities();

        // Prevention first yields 2 damage; doubling first yields 3. The player must choose.
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Furnace of Rath and a \"plus 2\" bonus apply in the order the damaged player chooses")
    void damagedPlayerOrdersDoublingAndBonus() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        harness.addToBattlefield(player1, new TorbranThaneOfRedFell());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        chooseReplacement(player2, "Furnace of Rath");

        harness.assertLife(player2, 14);
    }

    @Test
    void bonusBeforeDoublingDoublesTheBonusToo() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        harness.addToBattlefield(player1, new TorbranThaneOfRedFell());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        chooseReplacement(player2, "Deal 2 more damage");

        harness.assertLife(player2, 12);
    }

    @Test
    @DisplayName("A creature's controller can prevent before Furnace of Rath doubles the damage")
    void creatureControllerOrdersDoublingAndPrevention() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        addCreatureReady(player2, new SamiteHealer());
        harness.activateAbility(player2, 1, null, angel.getId());
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castSorcery(player1, 0, 2, angel.getId());
        harness.passBothPriorities();
        chooseReplacementNotStartingWith(player2, "Furnace of Rath");

        assertThat(angel.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    void doublingBeforePreventionLeavesMoreDamageOnTheCreature() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        addCreatureReady(player2, new SamiteHealer());
        harness.activateAbility(player2, 1, null, angel.getId());
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castSorcery(player1, 0, 2, angel.getId());
        harness.passBothPriorities();
        chooseReplacement(player2, "Furnace of Rath");

        assertThat(angel.getMarkedDamage()).isEqualTo(3);
    }

    @Test
    @DisplayName("The defending player orders Furnace of Rath against a prevention shield in combat")
    void defendingPlayerOrdersCombatDoublingAndPrevention() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        Prevention.preventNext(gd, player2.getId(), 1);
        addCreatureReady(player1, new GrizzlyBears()).setAttacking(true);

        resolveCombat(player1);
        chooseReplacement(player2, "Prevent the next 1 damage");

        harness.assertLife(player2, 18);
    }

    @Test
    void combatDoublingBeforePreventionDealsMore() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        Prevention.preventNext(gd, player2.getId(), 1);
        addCreatureReady(player1, new GrizzlyBears()).setAttacking(true);

        resolveCombat(player1);
        chooseReplacement(player2, "Furnace of Rath");

        harness.assertLife(player2, 17);
    }

    private void chooseReplacement(Player chooser, String labelPrefix) {
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(chooser.getId());
        harness.handleListChoice(chooser, choice.options().stream()
                .filter(option -> option.startsWith(labelPrefix))
                .findFirst().orElseThrow());
    }

    private void chooseReplacementNotStartingWith(Player chooser, String labelPrefix) {
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(chooser.getId());
        harness.handleListChoice(chooser, choice.options().stream()
                .filter(option -> !option.startsWith(labelPrefix))
                .findFirst().orElseThrow());
    }
}
