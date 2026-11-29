/*
 * Copyright (c) 2026 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */

package io.imunity.engine.group;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import io.imunity.engine.api.mvel.RestrictedMvelExpressionException;
import io.imunity.engine.api.mvel.RestrictedMvelExpressionValidator;
import pl.edu.icm.unity.base.attribute.AttributeStatement;
import pl.edu.icm.unity.base.group.Group;
import pl.edu.icm.unity.engine.api.attributes.AttributeStatementMVELContextKey;
import pl.edu.icm.unity.engine.api.authn.AuthorizationException;
import pl.edu.icm.unity.engine.authz.AuthzCapability;
import pl.edu.icm.unity.engine.authz.InternalAuthorizationManager;
import pl.edu.icm.unity.engine.authz.RoleAttributeTypeProvider;

/**
 * Authorizes new or modified group attribute statements. Callers without the root-level maintenance
 * capability can use only the restricted MVEL subset and can not assign authorization roles dynamically.
 * Fixed authorization roles can not exceed the caller's own privileges.
 */
public class AttributeStatementsAuthorizer
{
	private static final String ROOT_GROUP = "/";
	private static final RestrictedMvelExpressionValidator EXPRESSION_VALIDATOR =
			RestrictedMvelExpressionValidator.forContextKeys(AttributeStatementMVELContextKey.values());

	private final InternalAuthorizationManager authz;

	public AttributeStatementsAuthorizer(InternalAuthorizationManager authz)
	{
		this.authz = authz;
	}

	public void checkAddedGroup(Group added) throws AuthorizationException
	{
		checkStatements(List.of(added.getAttributeStatements()));
	}

	public void checkUpdatedGroup(Group stored, Group updated) throws AuthorizationException
	{
		Set<AttributeStatement> storedStatements = Set.copyOf(List.of(stored.getAttributeStatements()));
		List<AttributeStatement> changedStatements = Stream.of(updated.getAttributeStatements())
				.filter(statement -> !storedStatements.contains(statement))
				.toList();
		checkStatements(changedStatements);
	}

	private void checkStatements(List<AttributeStatement> statements) throws AuthorizationException
	{
		if (statements.isEmpty())
			return;
		boolean unrestrictedMvel = hasRootMaintenanceCapability();
		for (AttributeStatement statement : statements)
			checkStatement(statement, unrestrictedMvel);
	}

	private boolean hasRootMaintenanceCapability() throws AuthorizationException
	{
		return authz.getCapabilities(false, ROOT_GROUP).contains(AuthzCapability.maintenance);
	}

	private void checkStatement(AttributeStatement statement, boolean unrestrictedMvel) throws AuthorizationException
	{
		if (!statement.dynamicAttributeMode() && isAuthorizationRole(statement.getFixedAttribute().getName()))
			authz.checkAuthZAttributeChangeAuthorization(false, statement.getFixedAttribute());
		if (unrestrictedMvel)
			return;
		assertRestrictedExpression(statement.getCondition(), "condition");
		if (statement.dynamicAttributeMode())
			checkDynamicAttribute(statement);
	}

	private void checkDynamicAttribute(AttributeStatement statement) throws AuthorizationException
	{
		if (isAuthorizationRole(statement.getDynamicAttributeType()))
			throw new AuthorizationException("Access is denied. Assigning attribute "
					+ RoleAttributeTypeProvider.AUTHORIZATION_ROLE
					+ " with a dynamic expression in an attribute statement requires the '"
					+ AuthzCapability.maintenance + "' capability");
		assertRestrictedExpression(statement.getDynamicAttributeExpression(), "dynamic attribute expression");
	}

	private static void assertRestrictedExpression(String expression, String usage) throws AuthorizationException
	{
		try
		{
			EXPRESSION_VALIDATOR.validate(expression);
		} catch (RestrictedMvelExpressionException e)
		{
			throw new AuthorizationException("Access is denied. Attribute statement " + usage + " '" + expression
					+ "' requires the '" + AuthzCapability.maintenance + "' capability: " + e.getMessage());
		}
	}

	private static boolean isAuthorizationRole(String attributeName)
	{
		return RoleAttributeTypeProvider.AUTHORIZATION_ROLE.equals(attributeName);
	}
}
