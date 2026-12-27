package com.github.laxika.magicalvibes.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Lazy;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** How the engine's {@code @Lazy} services are injected ({@link DirectLazyProxyResolver}). */
class DirectLazyProxyResolverTest {

    interface Greeter {
        String greet();
    }

    static class First {
        final Second second;

        First(@Lazy Second second) {
            this.second = second;
        }

        String name() {
            return "first";
        }
    }

    static class Second implements Greeter {
        final First first;

        Second(@Lazy First first) {
            this.first = first;
        }

        String nameOfFirst() {
            return first.name();
        }

        void fail() throws IOException {
            throw new IOException("as thrown");
        }

        @Override
        public String greet() {
            return "hello";
        }
    }

    static class WithInterface {
        final Greeter greeter;

        WithInterface(@Lazy Greeter greeter) {
            this.greeter = greeter;
        }
    }

    static class Missing {
    }

    static class NeedsMissing {
        final Missing missing;

        NeedsMissing(@Lazy Missing missing) {
            this.missing = missing;
        }
    }

    private AnnotationConfigApplicationContext context;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext();
        context.getDefaultListableBeanFactory().setAutowireCandidateResolver(new DirectLazyProxyResolver());
        context.register(First.class, Second.class, WithInterface.class, NeedsMissing.class);
        context.refresh();
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    @DisplayName("Two services that need each other reach each other's methods, package-private ones included")
    void mutualServicesReachEachOther() {
        assertThat(context.getBean(First.class).second.nameOfFirst()).isEqualTo("first");
    }

    @Test
    @DisplayName("A lazily injected class is no Spring AOP proxy, so its methods are called without reflection")
    void classIsCalledDirectly() {
        assertThat(AopUtils.isAopProxy(context.getBean(First.class).second)).isFalse();
    }

    @Test
    @DisplayName("An exception of the service reaches the caller as it was thrown")
    void exceptionIsPassedOn() {
        assertThatThrownBy(() -> context.getBean(First.class).second.fail())
                .isExactlyInstanceOf(IOException.class).hasMessage("as thrown");
    }

    @Test
    @DisplayName("A lazily injected interface still reaches its service")
    void interfaceStillWorks() {
        assertThat(context.getBean(WithInterface.class).greeter.greet()).isEqualTo("hello");
    }

    @Test
    @DisplayName("A service that doesn't exist is reported when it is first called, not when it is injected")
    void missingServiceFailsAtFirstCall() {
        NeedsMissing bean = context.getBean(NeedsMissing.class);

        assertThatThrownBy(() -> bean.missing.toString()).isInstanceOf(NoSuchBeanDefinitionException.class);
    }
}
