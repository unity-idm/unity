/*
 * Copyright (c) 2026 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */

package io.imunity.engine.group;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pl.edu.icm.unity.base.attribute.Attribute;
import pl.edu.icm.unity.base.attribute.AttributeStatement;
import pl.edu.icm.unity.base.attribute.AttributeStatement.ConflictResolution;
import pl.edu.icm.unity.base.group.Group;
import pl.edu.icm.unity.base.i18n.I18nString;
import pl.edu.icm.unity.engine.api.authn.AuthorizationException;
import pl.edu.icm.unity.engine.authz.AuthzCapability;
import pl.edu.icm.unity.engine.authz.InternalAuthorizationManager;
import pl.edu.icm.unity.engine.authz.RoleAttributeTypeProvider;
import pl.edu.icm.unity.stdext.attr.EnumAttribute;
import pl.edu.icm.unity.stdext.attr.StringAttribute;

@ExtendWith(MockitoExtension.class)
class AttributeStatementsAuthorizerTest
{
	private static final String GROUP = "/A";
	private static final String EXECUTING_EXPRESSION = "java.lang.Runtime.getRuntime().exec('touch /tmp/x')";
	private static final Set<AuthzCapability> CONTENTS_MANAGER_CAPABILITIES = EnumSet.of(
			AuthzCapability.attributeModify, AuthzCapability.groupModify, AuthzCapability.read);
	private static final Set<AuthzCapability> SYSTEM_MANAGER_CAPABILITIES = EnumSet.allOf(AuthzCapability.class);

	@Mock
	private InternalAuthorizationManager authz;

	@ParameterizedTest
	@MethodSource("statementsAllowedForContentsManager")
	void shouldAllowRestrictedStatementForCallerWithoutMaintenance(StatementCase statementCase) throws Exception
	{
		givenCallerCapabilities(CONTENTS_MANAGER_CAPABILITIES);
		AttributeStatementsAuthorizer authorizer = new AttributeStatementsAuthorizer(authz);

		assertThatCode(() -> authorizer.checkAddedGroup(groupWith(statementCase.statement())))
				.doesNotThrowAnyException();
	}

	@ParameterizedTest
	@MethodSource("statementsRejectedForContentsManager")
	void shouldRejectUnrestrictedStatementForCallerWithoutMaintenance(StatementCase statementCase)
			throws Exception
	{
		givenCallerCapabilities(CONTENTS_MANAGER_CAPABILITIES);
		AttributeStatementsAuthorizer authorizer = new AttributeStatementsAuthorizer(authz);

		assertThatThrownBy(() -> authorizer.checkAddedGroup(groupWith(statementCase.statement())))
				.isInstanceOf(AuthorizationException.class)
				.hasMessageContaining(statementCase.expectedReason());
	}

	@ParameterizedTest
	@MethodSource("statementsRejectedForContentsManager")
	void shouldAllowAnyStatementForCallerWithRootMaintenance(StatementCase statementCase) throws Exception
	{
		givenCallerCapabilities(SYSTEM_MANAGER_CAPABILITIES);
		AttributeStatementsAuthorizer authorizer = new AttributeStatementsAuthorizer(authz);

		assertThatCode(() -> authorizer.checkAddedGroup(groupWith(statementCase.statement())))
				.doesNotThrowAnyException();
	}

	@Test
	void shouldCheckRoleChangeAuthorizationForFixedAuthorizationRole() throws Exception
	{
		givenCallerCapabilities(CONTENTS_MANAGER_CAPABILITIES);
		Attribute role = systemManagerRole();
		doThrow(new AuthorizationException("higher privileges"))
				.when(authz).checkAuthZAttributeChangeAuthorization(false, role);
		AttributeStatementsAuthorizer authorizer = new AttributeStatementsAuthorizer(authz);

		assertThatThrownBy(() -> authorizer.checkAddedGroup(groupWith(fixed("true", role))))
				.isInstanceOf(AuthorizationException.class)
				.hasMessageContaining("higher privileges");
	}

	@Test
	void shouldCheckRoleChangeAuthorizationForFixedAuthorizationRoleOfSystemManager() throws Exception
	{
		givenCallerCapabilities(SYSTEM_MANAGER_CAPABILITIES);
		Attribute role = systemManagerRole();
		AttributeStatementsAuthorizer authorizer = new AttributeStatementsAuthorizer(authz);

		authorizer.checkAddedGroup(groupWith(fixed("true", role)));

		verify(authz).checkAuthZAttributeChangeAuthorization(false, role);
	}

	@Test
	void shouldNotCheckRoleChangeAuthorizationForOtherFixedAttribute() throws Exception
	{
		givenCallerCapabilities(CONTENTS_MANAGER_CAPABILITIES);
		AttributeStatementsAuthorizer authorizer = new AttributeStatementsAuthorizer(authz);

		authorizer.checkAddedGroup(groupWith(fixed("true", plainAttribute())));

		verify(authz, never()).checkAuthZAttributeChangeAuthorization(anyBoolean(), any());
	}

	@Test
	void shouldIgnoreUnchangedStatementsOnUpdate() throws Exception
	{
		AttributeStatement existing = fixed(EXECUTING_EXPRESSION, plainAttribute());
		Group stored = groupWith(existing);
		Group updated = groupWith(fixed(EXECUTING_EXPRESSION, plainAttribute()));
		updated.setDescription(new I18nString("changed"));
		AttributeStatementsAuthorizer authorizer = new AttributeStatementsAuthorizer(authz);

		assertThatCode(() -> authorizer.checkUpdatedGroup(stored, updated)).doesNotThrowAnyException();
		verify(authz, never()).getCapabilities(anyBoolean(), any());
	}

	@Test
	void shouldCheckChangedStatementOnUpdate() throws Exception
	{
		givenCallerCapabilities(CONTENTS_MANAGER_CAPABILITIES);
		Group stored = groupWith(fixed("true", plainAttribute()));
		Group updated = groupWith(fixed("true", plainAttribute()), fixed(EXECUTING_EXPRESSION, plainAttribute()));
		AttributeStatementsAuthorizer authorizer = new AttributeStatementsAuthorizer(authz);

		assertThatThrownBy(() -> authorizer.checkUpdatedGroup(stored, updated))
				.isInstanceOf(AuthorizationException.class)
				.hasMessageContaining("condition");
	}

	@Test
	void shouldAllowRemovingStatementsOnUpdate() throws Exception
	{
		Group stored = groupWith(fixed(EXECUTING_EXPRESSION, plainAttribute()));
		Group updated = groupWith();
		AttributeStatementsAuthorizer authorizer = new AttributeStatementsAuthorizer(authz);

		assertThatCode(() -> authorizer.checkUpdatedGroup(stored, updated)).doesNotThrowAnyException();
	}

	private static Stream<StatementCase> statementsAllowedForContentsManager()
	{
		return Stream.of(
				StatementCase.builder()
						.withStatement(fixed("true", plainAttribute()))
						.build(),
				StatementCase.builder()
						.withStatement(fixed("groups contains '/staff'", plainAttribute()))
						.build(),
				StatementCase.builder()
						.withStatement(fixed("eattrs contains 'phoneNumber' && entityId > 1", plainAttribute()))
						.build(),
				StatementCase.builder()
						.withStatement(dynamic("idsByType contains 'userName'", "name", "idsByType['userName']"))
						.build(),
				StatementCase.builder()
						.withStatement(dynamic("true", "name", "eattrs['phoneNumber']"))
						.build());
	}

	private static Stream<StatementCase> statementsRejectedForContentsManager()
	{
		return Stream.of(
				StatementCase.builder()
						.withStatement(fixed(EXECUTING_EXPRESSION, plainAttribute()))
						.withExpectedReason("condition")
						.build(),
				StatementCase.builder()
						.withStatement(fixed("groups.size() > 1", plainAttribute()))
						.withExpectedReason("calling 'size' is not allowed")
						.build(),
				StatementCase.builder()
						.withStatement(dynamic("true", "name", EXECUTING_EXPRESSION))
						.withExpectedReason("dynamic attribute expression")
						.build(),
				StatementCase.builder()
						.withStatement(dynamic("true", RoleAttributeTypeProvider.AUTHORIZATION_ROLE,
								"'System Manager'"))
						.withExpectedReason("with a dynamic expression")
						.build());
	}

	private void givenCallerCapabilities(Set<AuthzCapability> capabilities) throws AuthorizationException
	{
		when(authz.getCapabilities(false, "/")).thenReturn(capabilities);
	}

	private static Group groupWith(AttributeStatement... statements)
	{
		Group group = new Group(GROUP);
		group.setAttributeStatements(statements);
		return group;
	}

	private static AttributeStatement fixed(String condition, Attribute attribute)
	{
		return new AttributeStatement(condition, null, ConflictResolution.skip, attribute);
	}

	private static AttributeStatement dynamic(String condition, String attributeType, String expression)
	{
		return new AttributeStatement(condition, null, ConflictResolution.skip, attributeType, expression);
	}

	private static Attribute plainAttribute()
	{
		return StringAttribute.of("name", GROUP, "value");
	}

	private static Attribute systemManagerRole()
	{
		return EnumAttribute.of(RoleAttributeTypeProvider.AUTHORIZATION_ROLE, GROUP, "System Manager");
	}

	record StatementCase(AttributeStatement statement, String expectedReason)
	{
		static Builder builder()
		{
			return new Builder();
		}

		@Override
		public String toString()
		{
			return statement.toString();
		}

		static class Builder
		{
			private AttributeStatement statement;
			private String expectedReason;

			Builder withStatement(AttributeStatement statement)
			{
				this.statement = statement;
				return this;
			}

			Builder withExpectedReason(String expectedReason)
			{
				this.expectedReason = expectedReason;
				return this;
			}

			StatementCase build()
			{
				return new StatementCase(statement, expectedReason);
			}
		}
	}
}
