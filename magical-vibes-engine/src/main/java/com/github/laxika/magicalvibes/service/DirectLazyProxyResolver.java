package com.github.laxika.magicalvibes.service;

import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.config.DependencyDescriptor;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.cglib.core.SpringNamingPolicy;
import org.springframework.cglib.proxy.Callback;
import org.springframework.cglib.proxy.Dispatcher;
import org.springframework.cglib.proxy.Enhancer;
import org.springframework.cglib.proxy.Factory;
import org.springframework.context.annotation.ContextAnnotationAutowireCandidateResolver;
import org.springframework.objenesis.SpringObjenesis;

/**
 * Injects a {@code @Lazy} service as a proxy that calls the service's methods directly. Spring's own proxy calls each
 * one by reflection through its interceptor chain, which is a large part of what a query costs that asks the services
 * thousands of small questions, as the AI's search does.
 *
 * <p>The proxy looks its service up at the first call and keeps it: every engine service is a singleton. A lookup two
 * threads make at once gives both the same one. Anything but a class (an interface, a collection of services) keeps
 * Spring's proxy.
 */
final class DirectLazyProxyResolver extends ContextAnnotationAutowireCandidateResolver {

    private static final SpringObjenesis OBJENESIS = new SpringObjenesis();

    @Override
    protected Object buildLazyResolutionProxy(DependencyDescriptor descriptor, String beanName) {
        Class<?> type = descriptor.getDependencyType();
        if (type.isInterface()) {
            return super.buildLazyResolutionProxy(descriptor, beanName);
        }
        Enhancer enhancer = new Enhancer();
        enhancer.setSuperclass(type);
        enhancer.setClassLoader(type.getClassLoader());
        enhancer.setNamingPolicy(SpringNamingPolicy.INSTANCE);
        enhancer.setCallbackType(Dispatcher.class);
        Object proxy = OBJENESIS.newInstance(enhancer.createClass(), true);
        ((Factory) proxy).setCallbacks(new Callback[]{
                new Target((DefaultListableBeanFactory) getBeanFactory(), descriptor, beanName)});
        return proxy;
    }

    private static final class Target implements Dispatcher {

        private final DefaultListableBeanFactory beanFactory;
        private final DependencyDescriptor descriptor;
        private final String beanName;
        private volatile Object service;

        private Target(DefaultListableBeanFactory beanFactory, DependencyDescriptor descriptor, String beanName) {
            this.beanFactory = beanFactory;
            this.descriptor = descriptor;
            this.beanName = beanName;
        }

        @Override
        public Object loadObject() {
            Object resolved = service;
            if (resolved == null) {
                resolved = beanFactory.doResolveDependency(descriptor, beanName, null, null);
                if (resolved == null) {
                    throw new NoSuchBeanDefinitionException(descriptor.getResolvableType(),
                            "Optional dependency not present for lazy injection point");
                }
                service = resolved;
            }
            return resolved;
        }
    }
}
