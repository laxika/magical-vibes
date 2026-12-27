package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantAttackEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.RuleOverSetEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FloatedRuleFixingServiceTest {

    @Mock
    private SubjectResolutionService subjects;
    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private AmountEvaluationService amountEvaluationService;

    private FloatedRuleFixingService service;
    private GameData gd;
    private UUID playerId;
    private StackEntry entry;

    @BeforeEach
    void setUp() {
        service = new FloatedRuleFixingService(subjects, gameQueryService, amountEvaluationService);
        playerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        gd.playerIds.add(playerId);
        entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), playerId, "Source", new ArrayList<>(), 0);
        lenient().when(subjects.bindChosenValues(any(), any(), any(),
                        any(PermanentPredicate.class)))
                .thenAnswer(call -> call.getArgument(3));
    }

    @Test
    @DisplayName("\"Creatures target player controls attack\" keeps the player found now; with none, nothing floats")
    void fixesWhoseCreaturesMustAttack() {
        CardEffect rule = new MustAttackEffect(Subjects.creaturesTargetPlayerControls());
        when(subjects.players(gd, entry, rule, Subjects.targetPlayer())).thenReturn(List.of(playerId), List.of());

        assertThat(service.fixed(gd, entry, rule, rule)).isEqualTo(new MustAttackEffect(
                Subjects.controlledBy(Subjects.player(playerId), new PermanentIsCreaturePredicate())));
        assertThat(service.fixed(gd, entry, rule, rule)).isNull();
    }

    @Test
    @DisplayName("A set judged from the rule's controller needs nothing fixed")
    void leavesAStaticSetAlone() {
        CardEffect rule = new MustAttackEffect(Subjects.creaturesYourOpponentsControl());

        assertThat(service.fixed(gd, entry, rule, rule)).isEqualTo(rule);
    }

    @Test
    @DisplayName("A creature type this resolution chose is written into the set's filter")
    void fixesTheChosenType() {
        var chosen = new PermanentHasTypeChosenThisResolutionPredicate();
        var goblins = new PermanentHasSubtypePredicate(CardSubtype.GOBLIN);
        CardEffect rule = new MustAttackEffect(Subjects.allCreatures(), chosen);
        when(subjects.bindChosenValues(gd, entry, rule, chosen)).thenReturn(goblins);

        assertThat(service.fixed(gd, entry, rule, rule))
                .isEqualTo(new MustAttackEffect(Subjects.allCreatures(), goblins));
    }

    @Test
    @DisplayName("The player to attack is found now; one no longer in the game floats nothing")
    void fixesThePlayerToAttack() {
        CardEffect rule = new MustAttackEffect().attacking(Subjects.you());
        when(subjects.player(gd, entry, rule, Subjects.you())).thenReturn(playerId, UUID.randomUUID());

        assertThat(service.fixed(gd, entry, rule, rule)).isEqualTo(MustAttackEffect.target(playerId));
        assertThat(service.fixed(gd, entry, rule, rule)).isNull();
    }

    @Test
    @DisplayName("The planeswalker to attack is found now; one that has left floats nothing")
    void fixesThePlaneswalkerToAttack() {
        CardEffect rule = new MustAttackEffect().attacking(Subjects.source());
        Permanent gideon = new Permanent(new Card());
        when(subjects.permanents(gd, entry, rule, Subjects.source())).thenReturn(List.of(gideon), List.of());

        assertThat(service.fixed(gd, entry, rule, rule)).isEqualTo(MustAttackEffect.target(gideon.getId()));
        assertThat(service.fixed(gd, entry, rule, rule)).isNull();
    }

    @Test
    @DisplayName("\"Each of those creatures attacks its owner\" names the owner of the creature the rule floats on")
    void eachCreatureAttacksItsOwnOwner() {
        PermanentSubject those = Subjects.allTargets();
        PlayerSubject owner = Subjects.ownerOf(those);
        CardEffect rule = new MustAttackEffect().attacking(owner);
        CardEffect effect = ApplyRuleToPermanentEffect.untilEndOfTurn(rule, those);
        Permanent creature = new Permanent(new Card());
        when(subjects.player(eq(gd), eq(entry), eq(effect), eq(Subjects.ownerOf(Subjects.named(creature.getId())))))
                .thenReturn(playerId);

        assertThat(service.fixed(gd, entry, effect, rule, creature)).isEqualTo(MustAttackEffect.target(playerId));
    }

    @Test
    @DisplayName("A \"can't block\" or \"can't attack\" rule over a set floats over what the set's words fix now; without a player, nothing")
    void fixesTheSetOfARule() {
        var set = (PermanentSubject.ControlledBy) Subjects.controlledBy(Subjects.targetPlayer());
        var fixed = new PermanentIsCreaturePredicate();
        for (RuleOverSetEffect rule : List.of(new CantBlockEffect(set), new CantAttackEffect(set))) {
            when(subjects.lastingRule(gd, entry, rule, set)).thenReturn(fixed, (PermanentPredicate) null);

            CardEffect floated = service.fixed(gd, entry, rule, rule);

            assertThat(floated).isEqualTo(rule.withSubject(Subjects.controlledBy(Subjects.eachPlayer(), fixed)));
            assertThat(((RuleOverSetEffect) floated).floatedOver()).isEqualTo(fixed);
            assertThat(service.fixed(gd, entry, rule, rule)).isNull();
        }
    }

    @Test
    @DisplayName("A rule over a set but some permanents leaves out those named now")
    void fixesTheExceptionOfARule() {
        var others = (PermanentSubject.Except) Subjects.except(Subjects.allCreatures(), Subjects.source());
        var fixed = new PermanentIsCreaturePredicate();
        CardEffect rule = new CantAttackEffect(others);
        when(subjects.lastingRule(gd, entry, rule, others)).thenReturn(fixed);

        assertThat(service.fixed(gd, entry, rule, rule))
                .isEqualTo(new CantAttackEffect(Subjects.controlledBy(Subjects.eachPlayer(), fixed)));
    }

    @Test
    @DisplayName("The opponents of a targeting restriction are those of the effect's controller; one about everyone stays as it is")
    void fixesWhoseOpponentsCannotTarget() {
        var opponents = TargetingRestrictionEffect.opponentSpellsAndAbilities();
        var everyone = TargetingRestrictionEffect.fromSpellColors(Set.of(CardColor.BLACK));

        assertThat(service.fixed(gd, entry, opponents, opponents)).isEqualTo(opponents.withOpponentsOf(playerId));
        assertThat(service.fixed(gd, entry, everyone, everyone)).isEqualTo(everyone);
    }

    @Test
    @DisplayName("\"Can't block\" on one creature needs nothing fixed and isn't about a set")
    void leavesARuleOnOneCreatureAlone() {
        CardEffect rule = new CantBlockEffect();

        assertThat(service.fixed(gd, entry, rule, rule)).isEqualTo(rule);
        assertThat(new CantBlockEffect().floatedOver()).isNull();
        assertThatThrownBy(() -> new CantBlockEffect(Subjects.target())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CantAttackEffect(Subjects.source())).isInstanceOf(IllegalArgumentException.class);
    }
}
