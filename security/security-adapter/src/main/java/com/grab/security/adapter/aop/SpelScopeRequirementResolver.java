package com.grab.security.adapter.aop;

import com.grab.security.core.scope.*;

import com.grab.framework.id.Id;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.framework.AopProxyUtils;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.expression.MapAccessor;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.EvaluationException;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.ParseException;
import org.springframework.expression.PropertyAccessor;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.DataBindingPropertyAccessor;
import org.springframework.expression.spel.support.SimpleEvaluationContext;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class SpelScopeRequirementResolver {

    private static final Logger log = Loggers.getLogger(SpelScopeRequirementResolver.class);
    private static final String[] EMPTY_NAMES = new String[0];

    private final ExpressionParser expressionParser;
    private final ParameterNameDiscoverer parameterNameDiscoverer;
    private final Map<String, Expression> expressionCache;
    private final Map<Method, String[]> parameterNamesCache;

    public SpelScopeRequirementResolver() {
        this.expressionParser = new SpelExpressionParser();
        this.parameterNameDiscoverer = new DefaultParameterNameDiscoverer();
        this.expressionCache = new ConcurrentHashMap<>();
        this.parameterNamesCache = new ConcurrentHashMap<>();
    }

    public ScopeRequirement resolve(JoinPoint joinPoint, RequireScope requireScope) {
        String[] rawAllowedScopes = requireScope.allowedScopes();
        Set<String> allowedScopes = rawAllowedScopes == null ? Set.of() : Set.of(rawAllowedScopes);
        String scopeIdExpression = requireScope.scopeId();
        String resourceType = requireScope.resourceType();
        String resourceIdExpression = requireScope.resourceId();

        boolean scopeIdRequired = scopeIdExpression != null && !scopeIdExpression.isBlank();
        boolean resourceRequired = resourceType != null && !resourceType.isBlank();

        if (!scopeIdRequired && !resourceRequired) {
            return ScopeRequirement.ofScopes(allowedScopes);
        }

        SimpleEvaluationContext evaluationContext = createEvaluationContext(joinPoint);
        Optional<String> resolvedScopeId = scopeIdRequired
                ? evaluateText(evaluationContext, scopeIdExpression)
                : Optional.empty();
        Optional<ScopeRequirement.ResourceTarget> resourceTarget = Optional.empty();
        if (resourceRequired) {
            Optional<String> resolvedResourceId = evaluateText(evaluationContext, resourceIdExpression);
            ScopeRequirement.ResourceTarget target = new ScopeRequirement.ResourceTarget(resourceType, resolvedResourceId);
            resourceTarget = Optional.of(target);
        }
        return new ScopeRequirement(allowedScopes, scopeIdRequired, resolvedScopeId, resourceTarget);
    }

    private SimpleEvaluationContext createEvaluationContext(JoinPoint joinPoint) {
        Map<String, Object> argumentsByName = extractArgumentsByName(joinPoint);
        PropertyAccessor readOnlyBeanAccessor = DataBindingPropertyAccessor.forReadOnlyAccess();
        PropertyAccessor mapAccessor = new MapAccessor();
        SimpleEvaluationContext context = SimpleEvaluationContext
                .forPropertyAccessors(readOnlyBeanAccessor, mapAccessor)
                .withAssignmentDisabled()
                .withRootObject(argumentsByName)
                .build();
        Set<Map.Entry<String, Object>> entries = argumentsByName.entrySet();
        for (Map.Entry<String, Object> entry : entries) {
            String name = entry.getKey();
            Object value = entry.getValue();
            context.setVariable(name, value);
        }
        return context;
    }

    private Map<String, Object> extractArgumentsByName(JoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        if (args == null || args.length == 0) {
            return Map.of();
        }
        String[] parameterNames = resolveParameterNames(joinPoint);
        Map<String, Object> argumentsByName = new LinkedHashMap<>();
        for (int index = 0; index < args.length; index++) {
            String fallbackName = "arg" + index;
            String name = index < parameterNames.length && parameterNames[index] != null && !parameterNames[index].isBlank()
                    ? parameterNames[index]
                    : fallbackName;
            argumentsByName.put(name, args[index]);
        }
        return argumentsByName;
    }

    private String[] resolveParameterNames(JoinPoint joinPoint) {
        Signature rawSignature = joinPoint.getSignature();
        if (!(rawSignature instanceof MethodSignature methodSignature)) {
            return EMPTY_NAMES;
        }
        Method method = methodSignature.getMethod();
        String[] cached = parameterNamesCache.get(method);
        if (cached != null) {
            return cached;
        }
        Object target = joinPoint.getTarget();
        Class<?> targetClass = target != null
                ? AopProxyUtils.ultimateTargetClass(target)
                : method.getDeclaringClass();
        Method specificMethod = AopUtils.getMostSpecificMethod(method, targetClass);
        String[] discovered = parameterNameDiscoverer.getParameterNames(specificMethod);
        if (discovered != null) {
            parameterNamesCache.putIfAbsent(method, discovered);
            return discovered;
        }
        String[] signatureNames = methodSignature.getParameterNames();
        if (signatureNames != null) {
            parameterNamesCache.putIfAbsent(method, signatureNames);
            return signatureNames;
        }
        return EMPTY_NAMES;
    }

    private Optional<String> evaluateText(SimpleEvaluationContext context, String rawExpression) {
        if (rawExpression == null || rawExpression.isBlank()) {
            return Optional.empty();
        }
        String expressionText = rawExpression.trim();
        try {
            Expression parsed = expressionCache.computeIfAbsent(expressionText, expressionParser::parseExpression);
            Object rawValue = parsed.getValue(context);
            return convertToOptionalString(rawValue);
        } catch (ParseException | EvaluationException exception) {
            String message = exception.getMessage();
            log.warn("Scope expression evaluation failed for expression={}: {}", expressionText, message);
            return Optional.empty();
        }
    }

    private static Optional<String> convertToOptionalString(Object rawValue) {
        if (rawValue == null) {
            return Optional.empty();
        }
        String textValue;
        if (rawValue instanceof Id idValue) {
            textValue = idValue.getValue();
        } else {
            textValue = rawValue.toString();
        }
        if (textValue == null || textValue.isBlank()) {
            return Optional.empty();
        }
        String trimmed = textValue.trim();
        return Optional.of(trimmed);
    }
}
