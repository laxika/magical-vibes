package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.GameRandom;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.AccessTarget;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.util.Collections;
import java.util.Random;
import java.util.SplittableRandom;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Everything random in a game comes from its {@link GameRandom}, so the game can be played again from its seed and a test
 * can decide the next result. A draw from anywhere else breaks both, unnoticed.
 */
class GameRandomArchTest {

    private static final String BASE = "com.github.laxika.magicalvibes.";

    /** The engine, the cards and the model. The AI's search and the drafts have generators of their own. */
    private static final JavaClasses GAME = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .withImportOption(location -> !location.contains("testFixtures"))
            .importPackages(BASE + "service", BASE + "model", BASE + "cards");

    private static boolean isGameRandom(JavaClass type) {
        return type.isEquivalentTo(GameRandom.class);
    }

    private static boolean drawsElsewhere(JavaAccess<?> access) {
        AccessTarget target = access.getTarget();
        JavaClass owner = target.getOwner();
        return owner.isEquivalentTo(ThreadLocalRandom.class) || owner.isEquivalentTo(SplittableRandom.class)
                || owner.isEquivalentTo(Random.class) || owner.isEquivalentTo(SecureRandom.class)
                || owner.isEquivalentTo(Math.class) && target.getName().equals("random")
                || owner.isEquivalentTo(RandomGenerator.class) && target.getName().equals("getDefault")
                || owner.isEquivalentTo(Collections.class) && target.getName().equals("shuffle")
                && target instanceof AccessTarget.CodeUnitAccessTarget shuffle && shuffle.getRawParameterTypes().size() == 1;
    }

    @Test
    @DisplayName("The engine, the model and the cards draw nothing random but from the game's own source")
    void gameDrawsFromItsOwnSource() {
        noClasses().that(DescribedPredicate.describe("aren't GameRandom", type -> !isGameRandom(type)))
                .should().accessTargetWhere(DescribedPredicate.describe("a random source other than the game's",
                        GameRandomArchTest::drawsElsewhere))
                .because("everything random in a game follows from its seed: use GameData.random")
                .check(GAME);
    }

    @Test
    @DisplayName("Nothing refers to the one-argument shuffle or a foreign generator by method reference")
    void noMethodReferences() {
        noClasses().that(DescribedPredicate.describe("aren't GameRandom", type -> !isGameRandom(type)))
                .should(new ArchCondition<>("refer to another random source") {
                    @Override
                    public void check(JavaClass type, ConditionEvents events) {
                        type.getMethodReferencesFromSelf().stream().filter(GameRandomArchTest::drawsElsewhere)
                                .forEach(reference -> events.add(SimpleConditionEvent.satisfied(
                                        reference, reference.getDescription())));
                    }
                })
                .check(GAME);
    }
}
