/*
 * Copyright (c) 2026 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */

package io.imunity.engine.group;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import pl.edu.icm.unity.base.attribute.Attribute;
import pl.edu.icm.unity.base.attribute.AttributeStatement;
import pl.edu.icm.unity.base.attribute.AttributeStatement.ConflictResolution;
import pl.edu.icm.unity.base.attribute.AttributeType;
import pl.edu.icm.unity.base.entity.EntityParam;
import pl.edu.icm.unity.base.entity.EntityState;
import pl.edu.icm.unity.base.group.Group;
import pl.edu.icm.unity.base.i18n.I18nString;
import pl.edu.icm.unity.base.identity.Identity;
import pl.edu.icm.unity.base.identity.IdentityParam;
import pl.edu.icm.unity.base.identity.IdentityTaV;
import pl.edu.icm.unity.engine.DBIntegrationTestBase;
import pl.edu.icm.unity.engine.api.authn.AuthorizationException;
import pl.edu.icm.unity.engine.authz.InternalAuthorizationManagerImpl;
import pl.edu.icm.unity.engine.authz.RoleAttributeTypeProvider;
import pl.edu.icm.unity.engine.server.EngineInitialization;
import pl.edu.icm.unity.stdext.attr.EnumAttribute;
import pl.edu.icm.unity.stdext.attr.StringAttribute;
import pl.edu.icm.unity.stdext.attr.StringAttributeSyntax;
import pl.edu.icm.unity.stdext.identity.UsernameIdentity;

class GroupAttributeStatementsAuthorizationTest extends DBIntegrationTestBase
{
	private static final String ATTRIBUTE = "statementAttribute";
	private static final String UNRESTRICTED_CONDITION = "groups.size() > 0";

	@BeforeEach
	void setupAttributeType() throws Exception
	{
		aTypeMan.addAttributeType(new AttributeType(ATTRIBUTE, StringAttributeSyntax.ID));
	}

	@Test
	void shouldNotAllowContentsManagerToAssignSystemManagerRoleWithStatement() throws Exception
	{
		groupsMan.addGroup(new Group("/A"));
		setAdminsRole(InternalAuthorizationManagerImpl.CONTENTS_MANAGER_ROLE);
		Group updated = groupWith("/A", fixedStatement("true", EnumAttribute.of(
				RoleAttributeTypeProvider.AUTHORIZATION_ROLE, "/A",
				InternalAuthorizationManagerImpl.SYSTEM_MANAGER_ROLE)));

		Throwable error = catchThrowable(() -> groupsMan.updateGroup("/A", updated));

		assertThat(error).isInstanceOf(AuthorizationException.class)
				.hasMessageContaining("not allowed to set roles with higher privileges");
	}

	@Test
	void shouldNotAllowContentsManagerToAddUnrestrictedCondition() throws Exception
	{
		setAdminsRole(InternalAuthorizationManagerImpl.CONTENTS_MANAGER_ROLE);

		Throwable error = catchThrowable(() -> groupsMan.addGroup(
				groupWith("/A", fixedStatement(UNRESTRICTED_CONDITION, attribute("/A")))));

		assertThat(error).isInstanceOf(AuthorizationException.class)
				.hasMessageContaining("Attribute statement condition");
	}

	@Test
	void shouldNotAllowContentsManagerToAddUnrestrictedDynamicExpression() throws Exception
	{
		setAdminsRole(InternalAuthorizationManagerImpl.CONTENTS_MANAGER_ROLE);

		Throwable error = catchThrowable(() -> groupsMan.addGroup(
				groupWith("/A", dynamicStatement("true", "groups.toString()"))));

		assertThat(error).isInstanceOf(AuthorizationException.class)
				.hasMessageContaining("Attribute statement dynamic attribute expression");
	}

	@Test
	void shouldNotAllowContentsManagerToAddUnrestrictedStatementWithBulkAdd() throws Exception
	{
		setAdminsRole(InternalAuthorizationManagerImpl.CONTENTS_MANAGER_ROLE);

		Throwable error = catchThrowable(() -> groupsMan.addGroups(Set.of(
				groupWith("/A", dynamicStatement("true", "groups.toString()")))));

		assertThat(error).isInstanceOf(AuthorizationException.class)
				.hasMessageContaining("Attribute statement dynamic attribute expression");
	}

	@Test
	void shouldAllowContentsManagerToAddRestrictedStatements() throws Exception
	{
		setAdminsRole(InternalAuthorizationManagerImpl.CONTENTS_MANAGER_ROLE);
		Group group = groupWith("/A",
				fixedStatement("groups contains '/A'", attribute("/A")),
				dynamicStatement("eattrs contains 'x'", "eattrs['x']"));

		groupsMan.addGroup(group);

		assertThat(groupsMan.getContents("/A", 8).getGroup().getAttributeStatements()).hasSize(2);
	}

	@Test
	void shouldAllowContentsManagerToUpdateGroupWithExistingUnrestrictedStatement() throws Exception
	{
		groupsMan.addGroup(groupWith("/A", fixedStatement(UNRESTRICTED_CONDITION, attribute("/A"))));
		setAdminsRole(InternalAuthorizationManagerImpl.CONTENTS_MANAGER_ROLE);
		Group updated = groupWith("/A", fixedStatement(UNRESTRICTED_CONDITION, attribute("/A")));
		updated.setDescription(new I18nString("changed"));

		groupsMan.updateGroup("/A", updated);

		assertThat(groupsMan.getContents("/A", 8).getGroup().getDescription().getDefaultValue())
				.isEqualTo("changed");
	}

	@Test
	void shouldAllowSystemManagerToAddUnrestrictedStatements() throws Exception
	{
		Group group = groupWith("/A",
				fixedStatement(UNRESTRICTED_CONDITION, attribute("/A")),
				dynamicStatement("true", "groups.toString()"));

		groupsMan.addGroup(group);

		assertThat(groupsMan.getContents("/A", 8).getGroup().getAttributeStatements()).hasSize(2);
	}

	@Test
	void shouldNotAllowSystemManagerOfSubgroupToAddUnrestrictedStatement() throws Exception
	{
		addUserWithSystemManagerRoleIn("/A");
		setupUserContext("user1", null);

		Throwable error = catchThrowable(() -> groupsMan.addGroup(
				groupWith("/A/B", fixedStatement(UNRESTRICTED_CONDITION, attribute("/A/B")))));

		assertThat(error).isInstanceOf(AuthorizationException.class)
				.hasMessageContaining("Attribute statement condition");
	}

	private void addUserWithSystemManagerRoleIn(String group) throws Exception
	{
		Identity added = idsMan.addEntity(new IdentityParam(UsernameIdentity.ID, "user1"),
				EngineInitialization.DEFAULT_CREDENTIAL_REQUIREMENT, EntityState.valid);
		EntityParam entity = new EntityParam(added.getEntityId());
		groupsMan.addGroup(new Group(group));
		groupsMan.addMemberFromParent(group, entity);
		attrsMan.createAttribute(entity, EnumAttribute.of(RoleAttributeTypeProvider.AUTHORIZATION_ROLE,
				group, InternalAuthorizationManagerImpl.SYSTEM_MANAGER_ROLE));
	}

	private void setAdminsRole(String role) throws Exception
	{
		EntityParam admin = new EntityParam(new IdentityTaV(UsernameIdentity.ID, "admin"));
		insecureAttrsMan.setAttribute(admin, EnumAttribute.of(RoleAttributeTypeProvider.AUTHORIZATION_ROLE,
				"/", role));
		authzMan.clearCache();
	}

	private static Group groupWith(String path, AttributeStatement... statements)
	{
		Group group = new Group(path);
		group.setAttributeStatements(statements);
		return group;
	}

	private static AttributeStatement fixedStatement(String condition, Attribute attribute)
	{
		return new AttributeStatement(condition, null, ConflictResolution.skip, attribute);
	}

	private static AttributeStatement dynamicStatement(String condition, String expression)
	{
		return new AttributeStatement(condition, null, ConflictResolution.skip, ATTRIBUTE, expression);
	}

	private static Attribute attribute(String group)
	{
		return StringAttribute.of(ATTRIBUTE, group, "value");
	}
}
