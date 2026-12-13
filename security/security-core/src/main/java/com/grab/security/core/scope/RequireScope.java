package com.grab.security.core.scope;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireScope {

    String[] allowedScopes();

    String scopeId() default "";

    String resourceType() default "";

    String resourceId() default "";
}
